package com.wayfu.filescanner

import com.wayfu.filescanner.model.IFile
import java.io.File

class NonVisualScanner(root: File? = null) : FileScanner<IFile>() {

    init {
        if (root != null) {
            this.root = root
        }
    }

    private val fileExtensions = setOf(
        "pdf", "doc", "docx", "txt", "rtf", "odt", "html", "xls", "xlsx",
        "mp3", "wav", "aac", "ogg", "zip", "rar", "7z", "csv", "json", "xml",
    )

    override fun isValidExtension(ext: String): Boolean = ext in fileExtensions

    override fun convertToIFile(file: File, isSample: Boolean): IFile {
        return IFile.NonVisual(
            path = file.path,
            lastModified = file.lastModified(),
            size = file.length(),
            isSample = isSample,
        )
    }
}