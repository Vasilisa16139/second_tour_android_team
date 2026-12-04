package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { RequestListViewModel(container) }

    ResumeEffect { vm.reload() }

    LaunchedEffect(vm.sessionExpired) {
        if (vm.sessionExpired) {
            vm.consumeSessionExpired()
            onSessionExpired()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.list_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { vm.reload() },
                modifier = Modifier.testTag(TestIds.REQUESTS_REFRESH),
            ) {
                Text(stringResource(R.string.action_refresh))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onAddRequest,
                modifier = Modifier.testTag(TestIds.REQUESTS_ADD),
            ) {
                Text(stringResource(R.string.action_add))
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { vm.logout(onLogout) },
                modifier = Modifier.testTag(TestIds.REQUESTS_LOGOUT),
            ) {
                Text(stringResource(R.string.action_logout))
            }
        }

        Spacer(Modifier.height(8.dp))
        Filters(selected = vm.filter, onSelect = vm::selectFilter)
        Spacer(Modifier.height(8.dp))

        if (vm.offline) {
            Text(
                text = stringResource(R.string.offline),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag(TestIds.REQUESTS_OFFLINE),
            )
        }

        val items = vm.items
        when {
            items == null && vm.initialError -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.list_error),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag(TestIds.REQUESTS_ERROR),
                    )
                }
            }

            items == null -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            items.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.list_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag(TestIds.REQUESTS_EMPTY),
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                        RequestCard(index = index, item = item, onOpen = onOpenDetails)
                    }
                }
            }
        }
    }
}

@Composable
private fun Filters(selected: RequestStatus?, onSelect: (RequestStatus?) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.filter_all)) },
            modifier = Modifier.testTag(TestIds.REQUESTS_FILTER_ALL),
        )
        FilterChip(
            selected = selected == RequestStatus.PENDING,
            onClick = { onSelect(RequestStatus.PENDING) },
            label = { Text(stringResource(R.string.filter_pending)) },
            modifier = Modifier.testTag(TestIds.REQUESTS_FILTER_PENDING),
        )
        FilterChip(
            selected = selected == RequestStatus.APPROVED,
            onClick = { onSelect(RequestStatus.APPROVED) },
            label = { Text(stringResource(R.string.filter_approved)) },
            modifier = Modifier.testTag(TestIds.REQUESTS_FILTER_APPROVED),
        )
        FilterChip(
            selected = selected == RequestStatus.REJECTED,
            onClick = { onSelect(RequestStatus.REJECTED) },
            label = { Text(stringResource(R.string.filter_rejected)) },
            modifier = Modifier.testTag(TestIds.REQUESTS_FILTER_REJECTED),
        )
        FilterChip(
            selected = selected == RequestStatus.CANCELLED,
            onClick = { onSelect(RequestStatus.CANCELLED) },
            label = { Text(stringResource(R.string.filter_cancelled)) },
            modifier = Modifier.testTag(TestIds.REQUESTS_FILTER_CANCELLED),
        )
    }
}

@Composable
private fun RequestCard(index: Int, item: RequestSummary, onOpen: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestIds.requestsPos(index))
            // pointerInput, а не clickable: клик по карточке не должен объединять семантику потомков.
            .pointerInput(item.id) {
                detectTapGestures { onOpen(item.id) }
            }
            // Действие для тестов доступно без слияния семантики: вложенные теги остаются видимыми.
            .semantics {
                onClick {
                    onOpen(item.id)
                    true
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(TestIds.REQUEST_NAME),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatDate(item.validFrom),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(TestIds.REQUEST_DATE),
                    )
                    Text(
                        text = "  ",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = formatInterval(item.validFrom, item.validTo),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(TestIds.REQUEST_TIME),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusLabel(status = item.status, tag = TestIds.REQUEST_STATUS)
        }
    }
}
