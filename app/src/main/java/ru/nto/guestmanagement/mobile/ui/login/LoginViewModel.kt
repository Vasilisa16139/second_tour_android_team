package ru.nto.guestmanagement.mobile.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer

/**
 * Состояние экрана входа. Код не нормализуется: формат проверяется как есть,
 * пробелы и лишние символы не удаляются.
 */
class LoginViewModel(private val container: AppContainer) : ViewModel() {

    private val api = RequestsApi(container.httpClient)

    var code by mutableStateOf("")
        private set

    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    val isFormatValid: Boolean get() = CODE_PATTERN.matches(code)

    fun onCodeChange(value: String) {
        code = value
        if (error != null) error = null
    }

    fun submit(onLoggedIn: () -> Unit) {
        if (loading) return
        if (!isFormatValid) return
        val entered = code
        error = null
        loading = true
        viewModelScope.launch {
            when (val result = api.auth(entered)) {
                is ApiResult.Success -> {
                    container.session.save(entered)
                    loading = false
                    onLoggedIn()
                }

                is ApiResult.Unauthorized -> {
                    loading = false
                    error = ERROR_UNKNOWN_CODE
                }

                is ApiResult.Network -> {
                    loading = false
                    error = ERROR_NETWORK
                }

                is ApiResult.Failure -> {
                    loading = false
                    error = ERROR_OTHER
                }

                else -> {
                    loading = false
                    error = ERROR_OTHER
                }
            }
        }
    }

    companion object {
        private val CODE_PATTERN = Regex("^[A-Za-z0-9]{4}$")

        // Тексты сообщений свободные; важны только наличие элемента и непустой текст.
        private const val ERROR_UNKNOWN_CODE = "Неверный код сотрудника"
        private const val ERROR_NETWORK = "Нет связи с сервером. Попробуйте ещё раз"
        private const val ERROR_OTHER = "Не удалось войти. Попробуйте ещё раз"
    }
}
