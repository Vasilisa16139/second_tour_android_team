package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class RequestListViewModel(private val container: AppContainer) : ViewModel() {

    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    /** `null` — фильтр «Все». */
    var filter by mutableStateOf<RequestStatus?>(null)
        private set

    /** `null` — данные ещё ни разу не были получены. */
    var items by mutableStateOf<List<RequestSummary>?>(null)
        private set

    var initialError by mutableStateOf(false)
        private set

    var offline by mutableStateOf(false)
        private set

    var sessionExpired by mutableStateOf(false)
        private set

    /** Перечитывание при открытии/возврате на экран и по кнопке обновления. */
    fun reload() {
        gate.launch(viewModelScope) { load() }
    }

    fun selectFilter(status: RequestStatus?) {
        if (status == filter) return
        filter = status
        items = null
        initialError = false
        offline = false
        gate.cancel()
        gate.launch(viewModelScope) { load() }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            container.session.clear()
            onLoggedOut()
        }
    }

    fun consumeSessionExpired() {
        sessionExpired = false
    }

    private suspend fun load() {
        val code = container.session.current()
        if (code == null) {
            sessionExpired = true
            return
        }
        initialError = false
        when (val result = api.list(code, filter)) {
            is ApiResult.Success -> {
                items = result.value
                initialError = false
                offline = false
            }

            is ApiResult.Unauthorized -> {
                container.session.clear()
                sessionExpired = true
            }

            else -> {
                if (items == null) {
                    initialError = true
                    offline = false
                } else {
                    offline = true
                    initialError = false
                }
            }
        }
    }
}
