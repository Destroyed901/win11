package com.novadesk.coredata

import android.content.Context
import android.os.Environment
import java.io.*
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class NovaFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

class NovaStorageManager(private val context: Context) {

    val rootDir: File by lazy {
        File(context.filesDir, "NOVADESK_FS").apply { mkdirs() }
    }

    val desktopDir: File get() = File(rootDir, "Desktop").apply { mkdirs() }
    val documentsDir: File get() = File(rootDir, "Documents").apply { mkdirs() }
    val downloadsDir: File get() = File(rootDir, "Downloads").apply { mkdirs() }
    val picturesDir: File get() = File(rootDir, "Pictures").apply { mkdirs() }
    val videosDir: File get() = File(rootDir, "Videos").apply { mkdirs() }
    val musicDir: File get() = File(rootDir, "Music").apply { mkdirs() }
    val backupsDir: File get() = File(rootDir, "Backups").apply { mkdirs() }

    val externalStorageDir: File?
        get() = Environment.getExternalStorageDirectory()?.takeIf { it.exists() && it.canRead() }

    init {
        ensureInitialStructure()
    }

    private fun ensureInitialStructure() {
        listOf(desktopDir, documentsDir, downloadsDir, picturesDir, videosDir, musicDir, backupsDir)
        val welcomeFile = File(documentsDir, "Welcome_to_NOVADESK.md")
        if (!welcomeFile.exists()) {
            welcomeFile.writeText(
                """
                # Welcome to NOVADESK Ultimate
                
                NOVADESK is your self-contained desktop environment designed for Lenovo Tab M11 (1920x1200, Helio G88, Mali-G52).
                
                ## Quick Tips
                - **Double-click** or **Double-tap** icons on the Desktop to launch applications.
                - Use **Snap Layouts** in any window title bar to arrange windows (50/50, 70/30, 4-quadrant).
                - Press **Alt + Tab** on a Bluetooth keyboard or click the Task Switcher to cycle windows.
                - Use **File Explorer** with Storage Access Framework to browse internal & external storage.
                """.trimIndent()
            )
        }
        val notesSample = File(documentsDir, "Study_Notes.txt")
        if (!notesSample.exists()) {
            notesSample.writeText("NOVADESK NotePad Sample\n- Prepared for tablet productivity.\n- Supports auto-save and file export.")
        }
    }

    fun listDirectory(dir: File): List<NovaFileEntry> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val files = dir.listFiles() ?: return emptyList()
        return files.map { file ->
            NovaFileEntry(
                name = file.name,
                path = file.absolutePath,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) 0L else file.length(),
                lastModified = file.lastModified(),
                extension = file.extension.lowercase()
            )
        }.sortedWith(compareBy<NovaFileEntry> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun createFolder(parent: File, folderName: String): Boolean {
        val clean = folderName.trim().replace("/", "_")
        if (clean.isEmpty()) return false
        val target = File(parent, clean)
        return if (!target.exists()) target.mkdirs() else false
    }

    fun createTextFile(parent: File, fileName: String, content: String): File {
        val clean = fileName.trim().replace("/", "_")
        val target = File(parent, clean)
        target.writeText(content)
        return target
    }

    fun renameFile(file: File, newName: String): Boolean {
        val clean = newName.trim().replace("/", "_")
        if (clean.isEmpty() || !file.exists()) return false
        val dest = File(file.parentFile, clean)
        return if (!dest.exists()) file.renameTo(dest) else false
    }

    fun deleteRecursively(file: File): Boolean {
        if (!file.exists()) return false
        return file.deleteRecursively()
    }

    fun copyFileOrDir(source: File, targetDir: File): Boolean {
        if (!source.exists() || !targetDir.isDirectory) return false
        val dest = File(targetDir, source.name)
        return runCatching {
            if (source.isDirectory) {
                source.copyRecursively(dest, overwrite = true)
            } else {
                source.copyTo(dest, overwrite = true)
            }
            true
        }.getOrDefault(false)
    }

    fun moveFileOrDir(source: File, targetDir: File): Boolean {
        if (copyFileOrDir(source, targetDir)) {
            return deleteRecursively(source)
        }
        return false
    }

    fun searchFiles(query: String, baseDir: File = rootDir): List<NovaFileEntry> {
        if (query.isBlank()) return emptyList()
        val results = mutableListOf<NovaFileEntry>()
        baseDir.walkTopDown().maxDepth(5).forEach { f ->
            if (f != baseDir && f.name.contains(query, ignoreCase = true)) {
                results.add(
                    NovaFileEntry(
                        name = f.name,
                        path = f.absolutePath,
                        isDirectory = f.isDirectory,
                        sizeBytes = if (f.isDirectory) 0L else f.length(),
                        lastModified = f.lastModified(),
                        extension = f.extension.lowercase()
                    )
                )
            }
        }
        return results.take(80)
    }

    fun compressToZip(sources: List<File>, outputZip: File): Boolean {
        return runCatching {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputZip))).use { zos ->
                for (src in sources) {
                    if (!src.exists()) continue
                    if (src.isDirectory) {
                        src.walkTopDown().forEach { child ->
                            val rel = src.parentFile?.let { child.relativeTo(it).path } ?: child.name
                            if (child.isDirectory) {
                                zos.putNextEntry(ZipEntry("$rel/"))
                                zos.closeEntry()
                            } else {
                                zos.putNextEntry(ZipEntry(rel))
                                child.inputStream().use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    } else {
                        zos.putNextEntry(ZipEntry(src.name))
                        src.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    fun extractZip(zipFile: File, destDir: File): Boolean {
        if (!zipFile.exists()) return false
        destDir.mkdirs()
        val canonicalDest = destDir.canonicalPath
        return runCatching {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val outFile = File(destDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                        throw SecurityException("Blocked Zip Slip path traversal: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        }.getOrDefault(false)
    }

    fun computeSha256(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun createEnvironmentBackup(): File {
        val stamp = System.currentTimeMillis()
        val backupZip = File(backupsDir, "novadesk_backup_$stamp.zip")
        val items = listOf(desktopDir, documentsDir, picturesDir, musicDir, videosDir).filter { it.exists() }
        compressToZip(items, backupZip)
        return backupZip
    }

    fun verifyInternalIntegrity(): IntegrityReport {
        val requiredDirs = listOf(rootDir, desktopDir, documentsDir, downloadsDir, picturesDir, videosDir, musicDir, backupsDir)
        val missing = requiredDirs.filter { !it.exists() || !it.canWrite() }.map { it.name }
        val totalFiles = rootDir.walkTopDown().count { it.isFile }
        val totalBytes = rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return IntegrityReport(
            isHealthy = missing.isEmpty(),
            missingDirectories = missing,
            totalFiles = totalFiles,
            totalSizeBytes = totalBytes
        )
    }
}

data class IntegrityReport(
    val isHealthy: Boolean,
    val missingDirectories: List<String>,
    val totalFiles: Int,
    val totalSizeBytes: Long
)
