package com.wayfu.filescanner

import com.wayfu.filescanner.model.IFile
import java.io.File

class PhotoScanner(root: File? = null) : FileScanner<IFile>() {

    init {
        if (root != null) {
            this.root = root
        }
    }

    private val photoExtensions = setOf("jpg", "jpeg", "png", "bmp", "gif", "webp", "heic")

    override fun isValidExtension(ext: String): Boolean = ext in photoExtensions

    override fun convertToIFile(file: File, isSample: Boolean): IFile {
        return IFile.Photo(
            path = file.path,
            lastModified = file.lastModified(),
            size = file.length(),
            isSample = isSample
        )
    }
}