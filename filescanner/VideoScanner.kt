package com.wayfu.filescanner

import com.wayfu.filescanner.extension.getMediaDuration
import com.wayfu.filescanner.model.IFile
import java.io.File


class VideoScanner(root: File? = null) : FileScanner<IFile>() {

    init {
        if (root != null) {
            this.root = root
        }
    }

    private val videoExtensions = setOf("mp4", "m4v", "m4p", "mkv", "avi", "mov", "webm")

    override fun isValidExtension(ext: String): Boolean = ext in videoExtensions

    override fun convertToIFile(file: File, isSample: Boolean): IFile {
        val duration = file.getMediaDuration()
        return IFile.Video(
            path = file.path,
            lastModified = file.lastModified(),
            size = file.length(),
            isSample = isSample,
            duration = duration,
        )
    }
}