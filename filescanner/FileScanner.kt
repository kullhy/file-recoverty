package com.wayfu.filescanner

import android.os.Environment
import android.util.Log
import com.wayfu.filescanner.model.IFile
import com.wayfu.filescanner.model.ScanningState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

abstract class FileScanner<T : IFile> {

    protected var root: File = Environment.getExternalStorageDirectory()
    private val _scannedFiles = CopyOnWriteArrayList<T>()
    val scannedFiles
        get() = _scannedFiles.toList()
    private val _scanningState = MutableStateFlow<ScanningState>(ScanningState.Idle)
    val scanningState = _scanningState.asStateFlow()

    protected abstract fun isValidExtension(ext: String): Boolean
    abstract fun convertToIFile(file: File, isSample: Boolean): T

    inline fun <reified T : IFile> getFileType(): Class<T> {
        return T::class.java
    }

    suspend fun scan(
        onFileFound: (file: T) -> Unit = {},
        onCompleted: (Throwable?) -> Unit = {},
        alternativeFiles: List<File> = emptyList(),
    ) {
        _scannedFiles.clear()
        scan(
            file = root,
            onFileFound = onFileFound,
            onCompleted = onCompleted,
        )
        alternativeFiles.forEach { file ->
            collectFiles(file = file, isSampleFile = true, onFileFound = onFileFound)
        }
        _scanningState.emit(ScanningState.Completed(_scannedFiles.size))
        onCompleted(null)
    }

    private suspend fun scan(
        file: File,
        onFileFound: (file: T) -> Unit,
        onCompleted: ((Throwable?) -> Unit)? = null,
    ) {
        withContext(Dispatchers.IO) {
            Log.d(
                this::class.simpleName,
                "root exist ${file.path} ${file.exists()} ${file.canRead()}"
            )
            if (!file.exists() || !file.canRead()) {
                IllegalArgumentException("Your file File is not existed or can't read!").let {
                    onCompleted?.invoke(it)
                    if (file == root) {
                        _scanningState.emit(ScanningState.Failed(it))
                    }
                }
                return@withContext
            }

            file.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    scan(file, onFileFound)
                } else {
                    collectFiles(file = file, isSampleFile = false, onFileFound = onFileFound)
                }
            }
        }
    }

    private suspend fun collectFiles(
        file: File,
        isSampleFile: Boolean,
        onFileFound: (file: T) -> Unit
    ) {
        val extension = file.path.substringAfterLast('.', "").lowercase()
        if (isValidExtension(extension)) {
            val iFileConverted = convertToIFile(file, isSampleFile)
            _scannedFiles.add(iFileConverted)
            onFileFound.invoke(iFileConverted)
            _scanningState.emit(
                ScanningState.Scanning(
                    iFileConverted,
                    _scannedFiles.size,
                )
            )
        }
    }

    fun resetState() {
        _scanningState.value = ScanningState.Idle
    }
}