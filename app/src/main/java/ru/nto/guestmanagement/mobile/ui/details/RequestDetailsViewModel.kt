package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class RequestDetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long,
) : ViewModel() {

    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    var details by mutableStateOf<RequestDetails?>(null)
        private set

    var initialError by mutableStateOf(false)
        private set

    var offline by mutableStateOf(false)
        private set

    var cancelMessage by mutableStateOf<String?>(null)
        private set

    var cancelling by mutableStateOf(false)
        private set

    var confirmVisible by mutableStateOf(false)
        private set

    var sessionExpired by mutableStateOf(false)
        private set

    fun reload() {
        gate.launch(viewModelScope) { load() }
    }

    fun askCancel() {
        confirmVisible = true
    }

    fun dismissCancel() {
        confirmVisible = false
    }

    fun confirmCancel() {
        confirmVisible = false
        cancel()
    }

    fun consumeSessionExpired() {
        sessionExpired = false
    }

    private fun cancel() {
        if (cancelling) return
        cancelling = true
        viewModelScope.launch {
            val code = container.session.current()
            if (code == null) {
                cancelling = false
                sessionExpired = true
                return@launch
            }
            when (val result = api.cancel(code, requestId)) {
                is ApiResult.Success -> {
                    cancelMessage = null
                    details = result.value
                    initialError = false
                    offline = false
                    cancelling = false
                }

                is ApiResult.Conflict -> {
                    cancelMessage = CONFLICT_TEXT
                    cancelling = false
                    load()
                }

                is ApiResult.Unauthorized -> {
                    container.session.clear()
                    cancelling = false
                    sessionExpired = true
                }

                is ApiResult.Network -> {
                    cancelling = false
                    cancelMessage = NETWORK_TEXT
                }

                else -> {
                    cancelling = false
                    cancelMessage = OTHER_TEXT
                }
            }
        }
    }

    private suspend fun load() {
        val code = container.session.current()
        if (code == null) {
            sessionExpired = true
            return
        }
        when (val result = api.get(code, requestId)) {
            is ApiResult.Success -> {
                details = result.value
                initialError = false
                offline = false
            }

            is ApiResult.Unauthorized -> {
                container.session.clear()
                sessionExpired = true
            }

            else -> {
                if (details == null) {
                    initialError = true
                    offline = false
                } else {
                    offline = true
                    initialError = false
                }
            }
        }
    }

    companion object {
        const val CONFLICT_TEXT = "Заявка уже рассмотрена"
        private const val NETWORK_TEXT = "Не удалось отменить заявку: нет связи"
        private const val OTHER_TEXT = "Не удалось отменить заявку. Попробуйте ещё раз"
    }
}
