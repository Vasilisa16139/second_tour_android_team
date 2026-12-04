package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.formatDateTime
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@Composable
fun RequestDetailsScreen(
    container: AppContainer,
    requestId: Long,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { RequestDetailsViewModel(container, requestId) }

    ResumeEffect { vm.reload() }

    LaunchedEffect(vm.sessionExpired) {
        if (vm.sessionExpired) {
            vm.consumeSessionExpired()
            onSessionExpired()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.testTag(TestIds.DETAILS_BACK),
            ) {
                Text(stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.details_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { vm.reload() },
                modifier = Modifier.testTag(TestIds.DETAILS_REFRESH),
            ) {
                Text(stringResource(R.string.action_refresh))
            }
        }

        if (vm.offline) {
            Text(
                text = stringResource(R.string.offline),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag(TestIds.DETAILS_OFFLINE),
            )
        }

        val details = vm.details
        when {
            details == null && vm.initialError -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.details_error),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag(TestIds.DETAILS_ERROR),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.reload() },
                            modifier = Modifier.testTag(TestIds.DETAILS_RETRY),
                        ) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }

            details == null -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                DetailsContent(details, Modifier.weight(1f))

                vm.cancelMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag(TestIds.DETAILS_CANCEL_ERROR),
                    )
                }

                if (details.status == RequestStatus.PENDING) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { vm.askCancel() },
                        enabled = !vm.cancelling,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(TestIds.DETAILS_CANCEL),
                    ) {
                        Text(stringResource(R.string.details_cancel))
                    }
                }
            }
        }
    }

    if (vm.confirmVisible) {
        AlertDialog(
            onDismissRequest = { vm.dismissCancel() },
            title = { Text(stringResource(R.string.details_cancel_title)) },
            text = { Text(stringResource(R.string.details_cancel_text)) },
            confirmButton = {
                TextButton(
                    onClick = { vm.confirmCancel() },
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_CONFIRM),
                ) {
                    Text(stringResource(R.string.details_cancel))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { vm.dismissCancel() },
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_DISMISS),
                ) {
                    Text(stringResource(R.string.action_back))
                }
            },
        )
    }
}

@Composable
private fun DetailsContent(details: RequestDetails, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DetailRow(stringResource(R.string.details_label_id), details.id.toString(), TestIds.DETAILS_ID)
        DetailRow(stringResource(R.string.details_label_name), details.fullName, TestIds.DETAILS_NAME)
        DetailRow(stringResource(R.string.details_label_phone), details.phone, TestIds.DETAILS_PHONE)
        details.organization?.takeIf { it.isNotBlank() }?.let { organization ->
            DetailRow(
                stringResource(R.string.details_label_organization),
                organization,
                TestIds.DETAILS_ORGANIZATION,
            )
        }
        DetailRow(stringResource(R.string.details_label_purpose), details.purpose, TestIds.DETAILS_PURPOSE)
        DetailRow(
            stringResource(R.string.details_label_from),
            formatDateTime(details.validFrom),
            TestIds.DETAILS_VALID_FROM,
        )
        DetailRow(
            stringResource(R.string.details_label_to),
            formatDateTime(details.validTo),
            TestIds.DETAILS_VALID_TO,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.details_label_status),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(110.dp),
            )
            StatusLabel(status = details.status, tag = TestIds.DETAILS_STATUS)
        }
        DetailRow(
            stringResource(R.string.details_label_created),
            formatDateTime(details.createdAt),
            TestIds.DETAILS_CREATED_AT,
        )
        DetailRow(
            stringResource(R.string.details_label_updated),
            formatDateTime(details.updatedAt),
            TestIds.DETAILS_UPDATED_AT,
        )
        if (details.status == RequestStatus.REJECTED && !details.comment.isNullOrBlank()) {
            DetailRow(
                stringResource(R.string.details_label_comment),
                details.comment,
                TestIds.DETAILS_COMMENT,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String, tag: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
    }
}
