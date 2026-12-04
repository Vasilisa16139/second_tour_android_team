package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.data.toApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

class RequestFormViewModel(private val container: AppContainer) : ViewModel() {

    private val api = RequestsApi(container.httpClient)

    var fullName by mutableStateOf("")
        private set
    var phone by mutableStateOf("")
        private set
    var organization by mutableStateOf("")
        private set
    var purpose by mutableStateOf("")
        private set
    var date by mutableStateOf("")
        private set
    var timeFrom by mutableStateOf("")
        private set
    var timeTo by mutableStateOf("")
        private set

    /** Клиентские ошибки по ключам полей. */
    var clientErrors by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Ошибки полей от сервера (`400 errors`). */
    var serverErrors by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    var commonError by mutableStateOf<String?>(null)
        private set

    var submitting by mutableStateOf(false)
        private set

    var sessionExpired by mutableStateOf(false)
        private set

    private var attempted = false

    fun onFullNameChange(value: String) {
        fullName = value
        clearServer("fullName")
        refreshClientErrors()
    }

    fun onPhoneChange(value: String) {
        phone = value
        clearServer("phone")
        refreshClientErrors()
    }

    fun onOrganizationChange(value: String) {
        organization = value
        clearServer("organization")
        refreshClientErrors()
    }

    fun onPurposeChange(value: String) {
        purpose = value
        clearServer("purpose")
        refreshClientErrors()
    }

    fun onDateChange(value: String) {
        date = value
        // Правка даты не сбрасывает серверные ошибки validFrom/validTo.
        refreshClientErrors()
    }

    fun onTimeFromChange(value: String) {
        timeFrom = value
        clearServer("validFrom")
        refreshClientErrors()
    }

    fun onTimeToChange(value: String) {
        timeTo = value
        clearServer("validTo")
        refreshClientErrors()
    }

    fun consumeSessionExpired() {
        sessionExpired = false
    }

    fun submit(onCreated: () -> Unit) {
        if (submitting) return
        attempted = true
        val validation = validate()
        clientErrors = validation
        if (validation.isNotEmpty()) return
        val day = parseDate(date) ?: return
        val from = parseTime(timeFrom) ?: return
        val to = parseTime(timeTo) ?: return

        submitting = true
        commonError = null
        viewModelScope.launch {
            val code = container.session.current()
            if (code == null) {
                submitting = false
                sessionExpired = true
                return@launch
            }
            val body = CreateRequestBody(
                fullName = fullName.trim(),
                phone = phone.trim(),
                organization = organization.trim().ifEmpty { null },
                purpose = purpose.trim(),
                validFrom = day.atTime(from).toApi(),
                validTo = day.atTime(to).toApi(),
            )
            when (val result = api.create(code, body)) {
                is ApiResult.Success -> {
                    submitting = false
                    onCreated()
                }

                is ApiResult.FieldErrors -> {
                    serverErrors = result.errors
                    submitting = false
                }

                is ApiResult.Conflict -> {
                    submitting = false
                    commonError = if (result.message == DUPLICATE_CODE) DUPLICATE_TEXT else OTHER_TEXT
                }

                is ApiResult.Unauthorized -> {
                    container.session.clear()
                    submitting = false
                    sessionExpired = true
                }

                is ApiResult.Network -> {
                    submitting = false
                    commonError = NETWORK_TEXT
                }

                is ApiResult.Failure -> {
                    submitting = false
                    commonError = NETWORK_TEXT
                }

                is ApiResult.NotFound -> {
                    submitting = false
                    commonError = OTHER_TEXT
                }
            }
        }
    }

    private fun clearServer(field: String) {
        if (serverErrors.containsKey(field)) serverErrors = serverErrors - field
    }

    private fun refreshClientErrors() {
        if (attempted) clientErrors = validate()
    }

    private fun validate(): Map<String, String> {
        val result = linkedMapOf<String, String>()

        if (fullName.trim().length !in 5..150) {
            result[KEY_FULL_NAME] = "ФИО должно содержать от 5 до 150 символов"
        }
        if (!PHONE_PATTERN.matches(phone.trim())) {
            result[KEY_PHONE] = "Телефон в формате +7XXXXXXXXXX"
        }
        if (organization.trim().length > 150) {
            result[KEY_ORGANIZATION] = "Организация — не более 150 символов"
        }
        if (purpose.trim().length !in 5..200) {
            result[KEY_PURPOSE] = "Цель должна содержать от 5 до 200 символов"
        }

        val day = parseDate(date)
        if (day == null) {
            result[KEY_DATE] = "Введите существующую дату в формате ДД.ММ.ГГГГ"
        }

        val from = parseTime(timeFrom)
        val to = parseTime(timeTo)

        if (from == null) {
            result[KEY_VALID_FROM] = "Введите время начала в формате ЧЧ:ММ"
        } else if (day != null && day.atTime(from).isBefore(container.timeProvider.now())) {
            result[KEY_VALID_FROM] = "Начало не может быть раньше текущего времени"
        }

        if (to == null) {
            result[KEY_VALID_TO] = "Введите время окончания в формате ЧЧ:ММ"
        } else if (from != null && !to.isAfter(from)) {
            result[KEY_VALID_TO] = "Окончание должно быть позже начала"
        }

        return result
    }

    private fun parseDate(value: String): LocalDate? = try {
        LocalDate.parse(value, DATE_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }

    private fun parseTime(value: String): LocalTime? = try {
        LocalTime.parse(value, TIME_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }

    companion object {
        const val KEY_FULL_NAME = "fullName"
        const val KEY_PHONE = "phone"
        const val KEY_ORGANIZATION = "organization"
        const val KEY_PURPOSE = "purpose"
        const val KEY_DATE = "date"
        const val KEY_VALID_FROM = "validFrom"
        const val KEY_VALID_TO = "validTo"

        private val PHONE_PATTERN = Regex("^\\+7[0-9]{10}$")

        private val DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)

        private val TIME_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)

        private const val DUPLICATE_CODE = "Duplicate request"
        private const val DUPLICATE_TEXT = "На это время уже есть заявка для указанного телефона"
        private const val NETWORK_TEXT = "Не удалось отправить заявку. Проверьте соединение и повторите попытку"
        private const val OTHER_TEXT = "Не удалось отправить заявку. Попробуйте ещё раз"
    }
}
