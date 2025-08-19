package com.wayfu.filescanner.extension

import com.wayfu.filescanner.model.ScanningState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun StateFlow<ScanningState>.ensureDynamicScanningFlowWithFakeProcess(
    scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    minTime: Long = 5000
) = flow<Pair<ScanningState, Progress?>> {
    val queue = mutableListOf<ScanningState>() // Local queue to store states
    val mainDelay: Long = (minTime * 0.8).toLong()
    val finalDelay: Long = (minTime * 0.2f).toLong()
    var startTime = 0L
    var progress: Progress? = null
    scope.launch {
        // Collect from the original flow and add to the queue
        this@ensureDynamicScanningFlowWithFakeProcess.collect { state ->
            synchronized(queue) {
                queue.add(state)
            }
        }
    }
    while (scope.isActive) {
        val currentState = synchronized(queue) { queue.removeFirstOrNull() }
        if (currentState == null) {
            delay(100)
            continue
        }
        val elapsedTime = System.currentTimeMillis() - startTime

        when (currentState) {
            is ScanningState.Idle -> {
                this@flow.emit(currentState to null)
            }

            is ScanningState.Scanning -> {
                if (startTime == 0L) {
                    progress = 0
                    startTime = System.currentTimeMillis()
                }
                val delayToNextEmit: Long
                if (elapsedTime >= minTime) {
                    delayToNextEmit = 1
                    progress = 99
                } else if (elapsedTime >= mainDelay) {
                    delayToNextEmit = mainDelay / 200
                    progress = (elapsedTime * 200 / minTime).toInt().coerceAtMost(99)
                } else {
                    delayToNextEmit = finalDelay / 200
                    progress = (elapsedTime * 200 / minTime).toInt().coerceAtMost(99)
                }
                emit(currentState to progress)
                delay(delayToNextEmit)
            }

            is ScanningState.Completed, is ScanningState.Failed -> {
                delay((minTime - elapsedTime).coerceAtLeast(0))
                emit(currentState to 100)
                scope.cancel()
            }
        }
    }
}.stateIn(
    scope = scope,
    started = SharingStarted.Lazily, // StateFlow will start collecting when there's an observer
    initialValue = ScanningState.Idle to null // Provide the initial value
)

typealias Progress = Int