package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Notice
import com.example.ui.components.DetailErrorBoundary
import com.example.ui.components.FestCard
import com.example.ui.components.StateContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun NoticesScreen(
    noticesState: UiState<List<Notice>>,
    readNoticeIds: Set<String>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<Notice>) -> Unit,
    onOpenNotice: (String) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    val listState = rememberLazyListState()
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FestSpacing.md, vertical = FestSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
        ) {
            val filters = listOf(
                "all" to R.string.filter_all,
                "general" to R.string.filter_general,
                "event" to R.string.filter_event,
                "alert" to R.string.filter_alert
            )
            items(filters) { (key, labelRes) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("notice_filter_$key")
                )
            }
        }
        if (noticesState is UiState.Success && noticesState.data.any { !readNoticeIds.contains(it.id) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FestSpacing.md),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { onMarkAllRead(noticesState.data) },
                    modifier = Modifier
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag("mark_all_notices_read")
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(FestSpacing.xxs))
                    Text(
                        text = stringResource(R.string.mark_all_read),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        StateContainer(
            state = noticesState,
            emptyMessage = stringResource(R.string.notices_publish_soon)
        ) { notices ->
            val filtered = remember(notices, selectedFilter) {
                if (selectedFilter == "all") notices
                else notices.filter { it.type.equals(selectedFilter, ignoreCase = true) }
            }

            if (filtered.isEmpty()) {
                StateContainer(
                    state = UiState.Success(emptyList<Notice>()),
                    emptyMessage = stringResource(R.string.empty_results)
                ) {}
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                ) {
                    items(filtered, key = { it.id }) { notice ->
                        val isUnread = !readNoticeIds.contains(notice.id)
                        val isAlert = notice.type.equals("alert", ignoreCase = true)

                        FestCard(
                            onClick = {
                                onMarkRead(notice.id)
                                onOpenNotice(notice.id)
                            },
                            containerColor = if (isAlert) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            borderColor = when {
                                isAlert -> AlertCrimson.copy(alpha = 0.7f)
                                isUnread -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.testTag("notice_card_${notice.id}")
                        ) {
                            Column(modifier = Modifier.padding(FestSpacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isAlert) Icons.Rounded.WarningAmber else Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = if (isAlert) AlertCrimson else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Surface(
                                            color = if (isAlert) AlertCrimson else MaterialTheme.colorScheme.secondaryContainer,
                                            shape = FestDimens.PillShape
                                        ) {
                                            Text(
                                                text = if (isAlert) stringResource(R.string.alert_badge) else notice.type.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isAlert) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = 2.dp)
                                            )
                                        }
                                        if (notice.pinned) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = FestDimens.PillShape
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PushPin,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(11.dp),
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                                    Text(
                                                        text = stringResource(R.string.pinned_badge),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (isUnread) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(BhuSaffronDeep)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(FestSpacing.xs))
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                Text(
                                    text = notice.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.sm))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = notice.createdAt?.toDate()?.let { dateFormatter.format(it) }
                                            ?: stringResource(R.string.just_now),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!notice.eventId.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = stringResource(R.string.view_details),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeDetailScreen(
    noticesState: UiState<List<Notice>>,
    notice: Notice?,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_notices)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notice_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (noticesState is UiState.Loading && notice == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(FestSpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                Text(
                    text = stringResource(R.string.loading_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        if (noticesState is UiState.Error || notice == null) {
            DetailErrorBoundary(
                message = (noticesState as? UiState.Error)?.message,
                containerTag = "notice_error_boundary",
                buttonTag = "notice_error_go_back",
                onBack = onBack,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val isAlert = notice.type.equals("alert", ignoreCase = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isAlert) AlertCrimson else MaterialTheme.colorScheme.secondaryContainer,
                    shape = FestDimens.PillShape
                ) {
                    Text(
                        text = if (isAlert) stringResource(R.string.alert_badge) else notice.type.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAlert) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                    )
                }
                Text(
                    text = notice.createdAt?.toDate()?.let { dateFormatter.format(it) }
                        ?: stringResource(R.string.just_now),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = notice.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            FestCard {
                Text(
                    text = notice.body,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(FestSpacing.md)
                )
            }

            val linkedEventId = notice.eventId
            if (!linkedEventId.isNullOrBlank()) {
                Button(
                    onClick = { onOpenEvent(linkedEventId) },
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag("notice_open_linked_event")
                ) {
                    Icon(Icons.Rounded.Event, contentDescription = null)
                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                    Text(stringResource(R.string.view_linked_event))
                }
            }
        }
    }
}
