package com.wayfu.filescanner.extension

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.annotation.DrawableRes
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.wayfu.filerecoveryexpert.R
import com.wayfu.filerecoveryexpert.common.model.FileType
import com.wayfu.filescanner.model.IFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun File.getMediaDuration(): Long? {
    val retriever = MediaMetadataRetriever()
    var duration: Long? = null
    try {
        retriever.setDataSource(path)
        val durationStr =
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        if (!durationStr.isNullOrEmpty()) {
            duration = durationStr.toLong() // Duration in milliseconds
        }
    } catch (e: Exception) {
        e.printStackTrace()
    } finally {
        retriever.release() // Always release resources
    }
    return duration
}

suspend fun File.copyToInternalStorage(context: Context): File? {
    val file = this
    return withContext(Dispatchers.IO) {
        runCatching {
            // Use the file's parent directory name or default to the root folder
            val targetDir = File(context.filesDir, file.parentFile?.name ?: "").apply { mkdirs() }
            val targetFile =
                File(targetDir, if (extension == "opus") "${nameWithoutExtension}.mp3" else name)
            if (targetFile.exists()) return@runCatching targetFile

            inputStream().use { input -> targetFile.outputStream().use { input.copyTo(it) } }
            targetFile
        }.getOrNull()
    }
}

fun IFile.getThumbnail(context: Context): Any {
    if (this.size == 0L) return ""
    return when (this) {
        is IFile.Photo -> {
            this.path
        }

        is IFile.Video -> {
            val frameMillis = 100.coerceAtMost(this.duration?.toInt() ?: 100).toLong()
            ImageRequest.Builder(context)
                .data(this.path)
                .videoFrameMillis(frameMillis)
                .decoderFactory { result, options, _ ->
                    VideoFrameDecoder(
                        result.source,
                        options
                    )
                }
                .error(R.drawable.img_error_image)
                .build()
        }

        else -> {
            ImageRequest.Builder(context)
                .data(R.drawable.ic_file_doc)
                .build()
        }
    }
}

fun IFile.getType(): FileType {
    return when (this) {
        is IFile.Photo -> FileType.PHOTO
        is IFile.Video -> FileType.VIDEO
        else -> FileType.FILE
    }
}

@DrawableRes
fun File?.getThumbnailOfficeFile(): Int {
    return when (this?.extension) {
        "doc", "docx" -> R.drawable.ic_file_doc
        "xls", "xlsx" -> R.drawable.ic_file_xls
        "ppt", "pptx" -> R.drawable.ic_file_ppt
        "pdf" -> R.drawable.ic_file_pdf
        "csv" -> R.drawable.ic_file_csv
        else -> R.drawable.ic_file_unknow
    }
}

