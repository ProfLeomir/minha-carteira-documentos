package com.leomir.minhacarteira.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class WalletRepository(private val context: Context) {

    private val mutex = Mutex()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val stateFile: File
        get() = File(context.filesDir, "wallet_data.json")

    private val docsRootDir: File
        get() = File(context.filesDir, "docs").apply { mkdirs() }

    fun resolveAttachmentFile(relativePath: String): File {
        return File(context.filesDir, relativePath)
    }

    fun createCameraTempFile(): File {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    suspend fun loadState(): WalletStateData = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!stateFile.exists()) {
                return@withContext WalletStateData()
            }
            try {
                val raw = stateFile.readText(Charsets.UTF_8)
                json.decodeFromString<WalletStateData>(raw)
            } catch (_: Exception) {
                WalletStateData()
            }
        }
    }

    suspend fun saveState(state: WalletStateData) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val encoded = json.encodeToString(WalletStateData.serializer(), state)
            val tmpFile = File(context.filesDir, "wallet_data.json.tmp")
            tmpFile.writeText(encoded, Charsets.UTF_8)
            if (stateFile.exists()) {
                stateFile.delete()
            }
            tmpFile.renameTo(stateFile)
        }
    }

    suspend fun importAttachmentFromUri(
        docId: String,
        uri: Uri,
        preferredLabel: String? = null
    ): Result<DocumentAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase().orEmpty()
            val displayName = queryDisplayName(uri)
            val isPdf = mimeType.contains("pdf") || displayName.lowercase().endsWith(".pdf")

            val ext = if (isPdf) {
                "pdf"
            } else {
                when {
                    mimeType.contains("png") || displayName.lowercase().endsWith(".png") -> "png"
                    mimeType.contains("webp") || displayName.lowercase().endsWith(".webp") -> "webp"
                    else -> "jpg"
                }
            }

            val attachmentId = UUID.randomUUID().toString()
            val docDir = File(docsRootDir, docId).apply { mkdirs() }
            val destFile = File(docDir, "$attachmentId.$ext")

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Não foi possível ler o arquivo selecionado.")

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                error("O arquivo importado está vazio.")
            }

            val pageCount = if (isPdf) countPdfPages(destFile) else 1
            val defaultLabel = preferredLabel?.takeIf { it.isNotBlank() }
                ?: displayName.substringBeforeLast('.').takeIf { it.isNotBlank() }
                ?: if (isPdf) "Documento PDF" else "Imagem"

            DocumentAttachment(
                id = attachmentId,
                label = defaultLabel,
                relativePath = "docs/$docId/$attachmentId.$ext",
                type = if (isPdf) AttachmentType.PDF else AttachmentType.IMAGE,
                pageCount = pageCount,
                addedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun importCameraFile(
        docId: String,
        tempFile: File,
        label: String
    ): Result<DocumentAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            if (!tempFile.exists() || tempFile.length() == 0L) {
                error("Nenhuma foto capturada.")
            }
            val attachmentId = UUID.randomUUID().toString()
            val docDir = File(docsRootDir, docId).apply { mkdirs() }
            val destFile = File(docDir, "$attachmentId.jpg")
            tempFile.inputStream().use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            tempFile.delete()

            DocumentAttachment(
                id = attachmentId,
                label = label.ifBlank { "Foto do Documento" },
                relativePath = "docs/$docId/$attachmentId.jpg",
                type = AttachmentType.IMAGE,
                pageCount = 1,
                addedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun deleteAttachmentFile(relativePath: String) = withContext(Dispatchers.IO) {
        val file = resolveAttachmentFile(relativePath)
        if (file.exists()) {
            file.delete()
        }
    }

    suspend fun deleteDocumentFolder(docId: String) = withContext(Dispatchers.IO) {
        val docDir = File(docsRootDir, docId)
        if (docDir.exists()) {
            docDir.deleteRecursively()
        }
    }

    suspend fun exportBackupZip(outputUri: Uri): Result<Int> = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                var fileCount = 0
                context.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
                    ZipOutputStream(BufferedOutputStream(rawOut)).use { zipOut ->
                        if (stateFile.exists()) {
                            writeFileToZip(stateFile, "wallet_data.json", zipOut)
                            fileCount++
                        }
                        if (docsRootDir.exists()) {
                            docsRootDir.walkTopDown().filter { it.isFile }.forEach { file ->
                                val relPath = file.relativeTo(context.filesDir).path.replace('\\', '/')
                                writeFileToZip(file, relPath, zipOut)
                                fileCount++
                            }
                        }
                    }
                } ?: error("Não foi possível criar o arquivo de backup.")
                fileCount
            }
        }
    }

    suspend fun importBackupZip(inputUri: Uri): Result<WalletStateData> = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val stagingDir = File(context.cacheDir, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
                try {
                    val canonicalRoot = stagingDir.canonicalPath + File.separator
                    context.contentResolver.openInputStream(inputUri)?.use { rawIn ->
                        ZipInputStream(BufferedInputStream(rawIn)).use { zipIn ->
                            var entry = zipIn.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory) {
                                    val target = File(stagingDir, entry.name)
                                    val canonicalTarget = target.canonicalPath
                                    if (!canonicalTarget.startsWith(canonicalRoot)) {
                                        error("Arquivo de backup inválido.")
                                    }
                                    target.parentFile?.mkdirs()
                                    FileOutputStream(target).use { out ->
                                        zipIn.copyTo(out)
                                    }
                                }
                                zipIn.closeEntry()
                                entry = zipIn.nextEntry
                            }
                        }
                    } ?: error("Não foi possível abrir o arquivo de backup.")

                    val restoredJsonFile = File(stagingDir, "wallet_data.json")
                    if (!restoredJsonFile.exists()) {
                        error("Este arquivo não é um backup válido da Minha Carteira.")
                    }
                    val restoredState = json.decodeFromString<WalletStateData>(
                        restoredJsonFile.readText(Charsets.UTF_8)
                    )

                    // Substitui os arquivos locais pelos do backup validado
                    if (docsRootDir.exists()) {
                        docsRootDir.deleteRecursively()
                    }
                    docsRootDir.mkdirs()

                    val stagedDocs = File(stagingDir, "docs")
                    if (stagedDocs.exists()) {
                        stagedDocs.copyRecursively(docsRootDir, overwrite = true)
                    }
                    restoredJsonFile.copyTo(stateFile, overwrite = true)
                    restoredState
                } finally {
                    stagingDir.deleteRecursively()
                }
            }
        }
    }

    private fun writeFileToZip(file: File, entryName: String, zipOut: ZipOutputStream) {
        zipOut.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    private fun countPdfPages(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount.coerceAtLeast(1)
                }
            }
        } catch (_: Exception) {
            1
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else {
                    ""
                }
            }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
