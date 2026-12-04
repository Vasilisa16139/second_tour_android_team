package ru.nto.guestmanagement.mobile.ui.refresh

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Гейт обновления: пока предыдущий запуск выполняется, новый не создаётся ([launch] вернёт `null`).
 * [cancel] прерывает текущий запуск.
 */
class RefreshGate {

    private var current: Job? = null

    fun launch(scope: CoroutineScope, block: suspend () -> Unit): Job? {
        if (current?.isActive == true) return null
        lateinit var started: Job
        started = scope.launch(start = CoroutineStart.LAZY) { block() }
        current = started
        started.invokeOnCompletion { if (current === started) current = null }
        started.start()
        return started
    }

    fun cancel() {
        val job = current
        current = null
        job?.cancel()
    }
}
