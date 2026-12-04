package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { RequestFormViewModel(container) }

    LaunchedEffect(vm.sessionExpired) {
        if (vm.sessionExpired) {
            vm.consumeSessionExpired()
            onSessionExpired()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.testTag(TestIds.FORM_BACK),
            ) {
                Text(stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.form_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            FormField(
                label = stringResource(R.string.form_full_name),
                value = vm.fullName,
                onValueChange = vm::onFullNameChange,
                tag = TestIds.FORM_FULL_NAME,
                error = errorFor(vm, RequestFormViewModel.KEY_FULL_NAME),
                errorTag = TestIds.FORM_ERROR_FULL_NAME,
            )
            FormField(
                label = stringResource(R.string.form_phone),
                value = vm.phone,
                onValueChange = vm::onPhoneChange,
                tag = TestIds.FORM_PHONE,
                error = errorFor(vm, RequestFormViewModel.KEY_PHONE),
                errorTag = TestIds.FORM_ERROR_PHONE,
                keyboardType = KeyboardType.Phone,
            )
            FormField(
                label = stringResource(R.string.form_organization),
                value = vm.organization,
                onValueChange = vm::onOrganizationChange,
                tag = TestIds.FORM_ORGANIZATION,
                error = errorFor(vm, RequestFormViewModel.KEY_ORGANIZATION),
                errorTag = TestIds.FORM_ERROR_ORGANIZATION,
            )
            FormField(
                label = stringResource(R.string.form_purpose),
                value = vm.purpose,
                onValueChange = vm::onPurposeChange,
                tag = TestIds.FORM_PURPOSE,
                error = errorFor(vm, RequestFormViewModel.KEY_PURPOSE),
                errorTag = TestIds.FORM_ERROR_PURPOSE,
            )
            FormField(
                label = stringResource(R.string.form_date),
                value = vm.date,
                onValueChange = vm::onDateChange,
                tag = TestIds.FORM_DATE,
                error = vm.clientErrors[RequestFormViewModel.KEY_DATE],
                errorTag = TestIds.FORM_ERROR_DATE,
                keyboardType = KeyboardType.Number,
            )
            FormField(
                label = stringResource(R.string.form_time_from),
                value = vm.timeFrom,
                onValueChange = vm::onTimeFromChange,
                tag = TestIds.FORM_TIME_FROM,
                error = errorFor(vm, RequestFormViewModel.KEY_VALID_FROM),
                errorTag = TestIds.FORM_ERROR_VALID_FROM,
                keyboardType = KeyboardType.Number,
            )
            FormField(
                label = stringResource(R.string.form_time_to),
                value = vm.timeTo,
                onValueChange = vm::onTimeToChange,
                tag = TestIds.FORM_TIME_TO,
                error = errorFor(vm, RequestFormViewModel.KEY_VALID_TO),
                errorTag = TestIds.FORM_ERROR_VALID_TO,
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(8.dp))
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            vm.commonError?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag(TestIds.FORM_ERROR_COMMON),
                )
            }
            if (vm.submitting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .width(24.dp)
                            .height(24.dp)
                            .testTag(TestIds.FORM_LOADING),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Отправка…",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = { vm.submit(onCreated) },
                enabled = !vm.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.FORM_SUBMIT),
            ) {
                Text(stringResource(R.string.form_submit))
            }
        }
    }
}

private fun errorFor(vm: RequestFormViewModel, field: String): String? =
    vm.serverErrors[field] ?: vm.clientErrors[field]

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    error: String?,
    errorTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag(tag),
    )
    if (error != null) {
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .testTag(errorTag),
        )
    }
}
