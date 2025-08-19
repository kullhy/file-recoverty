package com.wayfu.filescanner.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Parcelable
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import java.io.File
import java.io.FileOutputStream

@Parcelize
sealed class IFile(
    open val path: String,
    open val lastModified: Long,
    open val size: Long,
    open val isSample: Boolean = false,
    open var isError: Boolean = false,
) : Parcelable {

    val name
        get() = path.substringAfterLast("/")

    fun toFile(): File? {
        val file = File(path)
        return if (file.exists()) file else null
    }

    fun isTrashed(): Boolean {
        val file = toFile() ?: return false
        return file.run {
            parentFile?.name?.lowercase()?.equals("trash", ignoreCase = true) == true ||
                    name.startsWith(".trash") || path.lowercase().contains("trash")
        }
    }

    fun isHided(): Boolean {
        val file = toFile() ?: return false
        // Check if the file is hidden
        return file.isHidden && !isTrashed()
    }

    @Parcelize
    data class Photo(
        override val path: String,
        override val lastModified: Long,
        override val size: Long,
        override val isSample: Boolean = false,
        override var isError: Boolean = false,
    ) : IFile(
        path, lastModified, size, isSample, isError
    ) {
        fun getBitmap(): Bitmap? {
            return try {
                BitmapFactory.decodeFile(path) // Decode the file into a bitmap
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    @Parcelize
    data class Video(
        override val path: String,
        override val lastModified: Long,
        override val size: Long,
        override val isSample: Boolean = false,
        override var isError: Boolean = false,
        val duration: Long?,
    ) : IFile(
        path, lastModified, size, isSample, isError
    ) {
        suspend fun getThumbnailUri(context: Context): Uri? {
            val cachedFile = File(context.cacheDir, "thumb_${path.hashCode()}.jpg")
            if (cachedFile.exists()) {
                return cachedFile.toUri()
            }

            return withContext(Dispatchers.IO) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(path)
                    val bmp =
                        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()

                    if (bmp != null) {
                        FileOutputStream(cachedFile).use {
                            bmp.compress(Bitmap.CompressFormat.JPEG, 80, it)
                        }
                        cachedFile.toUri()
                    } else null
                } catch (e: Exception) {
                    Log.e("Video", "Thumbnail error: ${e.message}")
                    null
                }
            }
        }

    }

    @Parcelize
    data class NonVisual(
        override val path: String,
        override val lastModified: Long,
        override val size: Long,
        override val isSample: Boolean = false,
        override var isError: Boolean = false,
    ) : IFile(path, lastModified, size, isSample, isError)

    @Parcelize
    data class Audio(
        override val path: String,
        override val lastModified: Long,
        override val size: Long,
        override var isError: Boolean = false,
        val duration: Long?,
    ) : IFile(
        path, lastModified, size, isError
    )
}