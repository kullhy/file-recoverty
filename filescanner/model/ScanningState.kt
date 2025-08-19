package com.wayfu.filescanner.model

sealed class ScanningState {
    data object Idle : ScanningState()
    data class Scanning(
        val currentFile: IFile,
        val totalScannedFile: Int,
    ) : ScanningState()

    data class Completed(
        val totalScannedFile: Int
    ) : ScanningState()
    data class Failed(val throwable: Throwable) : ScanningState()
}