package org.howshine.gitjuggler.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.howshine.gitjuggler.model.Settings
import org.howshine.gitjuggler.model.WindowGeometry
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

internal val settingsJsonFormat =
    Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true // 即使字段为 null 也会显式写出，让配置文件更完整
    }

actual object DotGitJugglerDirectoryUtils {
    private val dotGitJugglerPath: Path = Path.of(System.getProperty("user.home"), ".git-juggler")
    private val settingsJsonPath: Path = dotGitJugglerPath.resolve("settings.json")

    // 配置 JSON 序列化器：启用美化打印（方便用户手动查看/编辑）
    private val json = settingsJsonFormat

    // 串行化写入，避免连续修改时后一次保存被前一次覆盖
    private val writeMutex = Mutex()

    init {
        if (Files.notExists(dotGitJugglerPath)) Files.createDirectories(dotGitJugglerPath)
        if (Files.notExists(settingsJsonPath)) {
            Files.createFile(settingsJsonPath)
            Files.writeString(settingsJsonPath, json.encodeToString(Settings()))
        }
    }

    actual suspend fun loadSettings(): Settings =
        withContext(Dispatchers.IO) {
            json.decodeFromString(Files.readString(settingsJsonPath))
        }

    actual suspend fun saveSettings(settings: Settings) {
        writeMutex.withLock {
            withContext(Dispatchers.IO) {
                writeAtomic(settingsJsonPath, json.encodeToString(settings))
            }
        }
    }

    actual suspend fun backupAndReset(): Result<Unit> =
        try {
            writeMutex.withLock {
                withContext(Dispatchers.IO) {
                    Files.createDirectories(dotGitJugglerPath)
                    if (Files.exists(settingsJsonPath)) {
                        val backup = dotGitJugglerPath.resolve("settings.json.bak-${System.currentTimeMillis()}")
                        Files.copy(settingsJsonPath, backup, StandardCopyOption.REPLACE_EXISTING)
                    }
                    writeAtomic(settingsJsonPath, json.encodeToString(Settings()))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    /** 先写临时文件再原子替换：进程崩溃时不会留下半截 JSON。 */
    private fun writeAtomic(
        target: Path,
        content: String,
    ) {
        val directory = target.parent ?: dotGitJugglerPath
        Files.createDirectories(directory)
        val temp = Files.createTempFile(directory, "settings", ".tmp")
        try {
            Files.writeString(temp, content)
            try {
                Files.move(
                    temp,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    actual fun getSettingsPath(): String = settingsJsonPath.toString()

    actual fun getConfigDirPath(): String = dotGitJugglerPath.toString()

    actual fun loadWindowGeometry(): WindowGeometry =
        try {
            val geometry =
                if (!Files.exists(settingsJsonPath)) {
                    WindowGeometry()
                } else {
                    json.decodeFromString<Settings>(Files.readString(settingsJsonPath)).window.normalized()
                }
            ensureWindowVisibleOnScreens(geometry, currentScreenBounds())
        } catch (e: Exception) {
            AppLog.write("Failed to load window geometry: ${e.message}")
            WindowGeometry()
        }

    actual fun saveWindowGeometry(geometry: WindowGeometry) {
        runBlocking {
            writeMutex.withLock {
                withContext(Dispatchers.IO) {
                    try {
                        if (!Files.exists(settingsJsonPath)) return@withContext
                        val current = json.decodeFromString<Settings>(Files.readString(settingsJsonPath))
                        writeAtomic(
                            settingsJsonPath,
                            json.encodeToString(current.copy(window = geometry.normalized())),
                        )
                    } catch (e: Exception) {
                        AppLog.write("Failed to save window geometry: ${e.message}")
                    }
                }
            }
        }
    }
}

private const val MIN_VISIBLE_WIDTH = 120
private const val MIN_VISIBLE_HEIGHT = 60

internal fun ensureWindowVisibleOnScreens(
    geometry: WindowGeometry,
    screens: List<Rectangle>,
): WindowGeometry {
    val x = geometry.x ?: return geometry
    val y = geometry.y ?: return geometry
    if (screens.isEmpty()) return geometry
    val windowRect = Rectangle(x, y, geometry.width, geometry.height)
    val hasVisiblePart =
        screens.any { screen ->
            val intersection = screen.intersection(windowRect)
            intersection.width >= MIN_VISIBLE_WIDTH && intersection.height >= MIN_VISIBLE_HEIGHT
        }
    if (hasVisiblePart) return geometry
    val primary = screens.first()
    val centeredX = primary.x + ((primary.width - geometry.width) / 2).coerceAtLeast(0)
    val centeredY = primary.y + ((primary.height - geometry.height) / 2).coerceAtLeast(0)
    return geometry.copy(x = centeredX, y = centeredY)
}

private fun currentScreenBounds(): List<Rectangle> =
    try {
        GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .screenDevices
            .map { it.defaultConfiguration.bounds }
    } catch (_: Exception) {
        emptyList()
    }
