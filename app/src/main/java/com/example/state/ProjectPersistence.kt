package com.example.state

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.model.AudioLayer
import com.example.model.ProjectState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ProjectPersistence {
    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "project_media").apply { mkdirs() }
    }

    fun getDisplayName(context: Context, uri: Uri, fallback: String): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: fallback
    }

    suspend fun importMediaFromUri(
        context: Context,
        uri: Uri,
        prefix: String,
        fallbackName: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val displayName = getDisplayName(context, uri, fallbackName)
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(mediaDir(context), "${prefix}_${UUID.randomUUID()}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("No se pudo abrir el archivo seleccionado.")
        displayName to destFile.absolutePath
    }

    suspend fun saveProjectArchive(
        context: Context,
        uri: Uri,
        project: ProjectState,
        asTemplate: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val portableProject = if (asTemplate) {
            project.copy(
                audio = AudioLayer(
                    name = project.audio.name,
                    volume = project.audio.volume,
                    fadeIn = project.audio.fadeIn,
                    fadeOut = project.audio.fadeOut
                ),
                background = project.background.copy(localPath = null)
            )
        } else {
            project.copy(
                audio = project.audio.copy(localPath = null),
                background = project.background.copy(localPath = null)
            )
        }

        val projectJson = ProjectMigration.jsonCodec.encodeToString(ProjectState.serializer(), portableProject)
        val outStream = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo escribir el archivo de proyecto.")

        outStream.use { rawOut ->
            ZipOutputStream(rawOut).use { zip ->
                zip.putNextEntry(ZipEntry("project.json"))
                zip.write(projectJson.toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("metadata.json"))
                zip.write("""{"format":"vproj","version":1}""".toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                if (!asTemplate) {
                    val audioPath = project.audio.localPath
                    if (!audioPath.isNullOrBlank()) {
                        val audioFile = File(audioPath)
                        if (audioFile.exists()) {
                            val name = (project.audio.fileName ?: audioFile.name).replace("/", "_")
                            zip.putNextEntry(ZipEntry("audio/$name"))
                            FileInputStream(audioFile).use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }

                val bgPath = project.background.localPath
                if (!bgPath.isNullOrBlank()) {
                    val bgFile = File(bgPath)
                    if (bgFile.exists()) {
                        val name = (project.background.fileName ?: bgFile.name).replace("/", "_")
                        zip.putNextEntry(ZipEntry("background/$name"))
                        FileInputStream(bgFile).use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    suspend fun openProjectArchive(context: Context, uri: Uri): ProjectState = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("No se pudo leer el archivo seleccionado.")

        // Try ZIP archive first
        var projectJsonText: String? = null
        var extractedAudioPath: String? = null
        var extractedBgPath: String? = null

        val isZip = rawBytes.size >= 4 &&
            rawBytes[0] == 0x50.toByte() &&
            rawBytes[1] == 0x4B.toByte()

        if (isZip) {
            ZipInputStream(rawBytes.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name == "project.json" -> {
                                projectJsonText = readEntryString(zip)
                            }
                            entry.name.startsWith("audio/") -> {
                                val fileName = entry.name.substringAfter("audio/").ifBlank { "audio.bin" }
                                    .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                val outFile = File(mediaDir(context), "vproj_audio_${UUID.randomUUID()}_$fileName")
                                FileOutputStream(outFile).use { zip.copyTo(it) }
                                extractedAudioPath = outFile.absolutePath
                            }
                            entry.name.startsWith("background/") -> {
                                val fileName = entry.name.substringAfter("background/").ifBlank { "bg.png" }
                                    .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                val outFile = File(mediaDir(context), "vproj_bg_${UUID.randomUUID()}_$fileName")
                                FileOutputStream(outFile).use { zip.copyTo(it) }
                                extractedBgPath = outFile.absolutePath
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } else {
            projectJsonText = rawBytes.toString(Charsets.UTF_8)
        }

        val jsonText = projectJsonText?.takeIf { it.isNotBlank() }
            ?: error("El archivo no contiene project.json válido.")
        if (!ProjectMigration.isValidRawProject(jsonText)) {
            error("El archivo no tiene un formato .vproj compatible.")
        }

        val root = ProjectMigration.jsonCodec.parseToJsonElement(jsonText) as? JsonObject
            ?: error("El archivo no tiene un formato JSON válido.")
        var migrated = ProjectMigration.migrate(root)

        if (extractedAudioPath == null) {
            val dataUrl = ((root["audio"] as? JsonObject)?.get("dataUrl") as? JsonPrimitive)
                ?.takeIf { it.isString }?.content
            if (!dataUrl.isNullOrBlank()) {
                extractedAudioPath = decodeDataUrlToFile(
                    context = context,
                    dataUrl = dataUrl,
                    prefix = "vproj_audio",
                    fallbackName = migrated.audio.fileName ?: "audio.mp3"
                )
            }
        }
        if (extractedBgPath == null) {
            val dataUrl = ((root["background"] as? JsonObject)?.get("dataUrl") as? JsonPrimitive)
                ?.takeIf { it.isString }?.content
            if (!dataUrl.isNullOrBlank()) {
                extractedBgPath = decodeDataUrlToFile(
                    context = context,
                    dataUrl = dataUrl,
                    prefix = "vproj_bg",
                    fallbackName = migrated.background.fileName ?: "background.png"
                )
            }
        }

        migrated = migrated.copy(
            audio = migrated.audio.copy(localPath = extractedAudioPath),
            background = migrated.background.copy(localPath = extractedBgPath)
        )
        migrated
    }

    private fun decodeDataUrlToFile(
        context: Context,
        dataUrl: String,
        prefix: String,
        fallbackName: String
    ): String? {
        val base64Part = dataUrl.substringAfter(",", "")
        if (base64Part.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val safeName = fallbackName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val file = File(mediaDir(context), "${prefix}_${UUID.randomUUID()}_$safeName")
            file.writeBytes(bytes)
            file.absolutePath
        }.getOrNull()
    }

    private fun readEntryString(zip: ZipInputStream): String {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var read = zip.read(buf)
        while (read > 0) {
            baos.write(buf, 0, read)
            read = zip.read(buf)
        }
        return baos.toString(Charsets.UTF_8.name())
    }
}
