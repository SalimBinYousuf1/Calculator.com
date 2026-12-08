package com.example.ui.history

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.ui.components.AppSnackbarHost
import com.example.ui.components.CircularIconButton
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.SegmentedControl
import com.example.ui.components.sleekGlassCard
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.PopupSurfaceTheme
import com.example.ui.theme.asPopup
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onSelectEntry: (HistoryEntity) -> Unit,
    onAtTopChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = CalcTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val isAtTop by remember(state.entries) {
        derivedStateOf { state.entries.isEmpty() || !listState.canScrollBackward }
    }
    LaunchedEffect(isAtTop) {
        onAtTopChange(isAtTop)
    }
    var showClearDialog by remember { mutableStateOf(false) }

    val groupedEntries = remember(state.entries, context) {
        groupEntriesByDay(state.entries, context)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        val horizontalPad = when {
            maxWidth < 330.dp -> 12.dp
            maxWidth < 370.dp -> 16.dp
            else -> 20.dp
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = horizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    testTag = "history_back_button"
                )
                Text(
                    text = stringResource(R.string.history_title),
                    style = CalcTheme.typography.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                CircularIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_clear_history),
                    onClick = { if (state.entries.isNotEmpty()) showClearDialog = true },
                    testTag = "history_top_clear_button"
                )
            }

            // Segmented Filter
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.filter_all),
                    stringResource(R.string.filter_calculations),
                    stringResource(R.string.filter_conversions)
                ),
                selectedIndex = state.filter.ordinal,
                onSelect = { idx ->
                    viewModel.setFilter(HistoryFilter.entries[idx])
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 8.dp),
                testTagPrefix = "history_filter"
            )

            if (state.entries.isEmpty()) {
                val emptyTitle = when (state.filter) {
                    HistoryFilter.ALL -> stringResource(R.string.history_empty_title)
                    HistoryFilter.CALCULATIONS -> stringResource(R.string.history_empty_calculations)
                    HistoryFilter.CONVERSIONS -> stringResource(R.string.history_empty_conversions)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = emptyTitle,
                        style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.history_empty_body),
                        style = CalcTheme.typography.caption,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 8.dp,
                        bottom = 12.dp + bottomBarClearance
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    groupedEntries.forEach { (dayLabel, itemsInDay) ->
                        item(key = "header_$dayLabel") {
                            Text(
                                text = dayLabel,
                                style = CalcTheme.typography.sectionHeader,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                        }
                        item(key = "card_$dayLabel") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sleekGlassCard(RoundedCornerShape(20.dp))
                            ) {
                                itemsInDay.forEachIndexed { idx, entry ->
                                    HistoryRowItem(
                                        entry = entry,
                                        onClick = { onSelectEntry(entry) },
                                        onCopyResult = { copyText(context, entry.displayResult) },
                                        onCopyExpression = { copyText(context, entry.expression) },
                                        onDelete = {
                                            viewModel.deleteEntry(entry)
                                            scope.launch {
                                                val dismissJob = launch {
                                                    delay(4000)
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                }
                                                val res = snackbarHostState.showSnackbar(
                                                    message = context.getString(R.string.history_deleted),
                                                    actionLabel = context.getString(R.string.undo),
                                                    duration = SnackbarDuration.Indefinite
                                                )
                                                dismissJob.cancel()
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    viewModel.restoreEntry(entry)
                                                }
                                            }
                                        }
                                    )
                                    if (idx < itemsInDay.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 16.dp),
                                            color = colors.divider
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Clear History pill button in scrollable list so items pass behind floating tab bar
                    item(key = "clear_history_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .height(52.dp)
                                .sleekPillButton(CircleShape)
                                .clickable { showClearDialog = true }
                                .testTag("clear_history_bottom_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.clear_history_btn),
                                style = CalcTheme.typography.segmentLabel,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomBarClearance)
        )
    }

    if (showClearDialog) {
        val confirmMessage = when (state.filter) {
            HistoryFilter.ALL -> stringResource(R.string.clear_history_confirm)
            HistoryFilter.CALCULATIONS -> stringResource(R.string.clear_calculations_confirm)
            HistoryFilter.CONVERSIONS -> stringResource(R.string.clear_conversions_confirm)
        }
        ConfirmDialog(
            message = confirmMessage,
            confirmLabel = stringResource(R.string.clear),
            isDestructive = true,
            onConfirm = {
                viewModel.clearCurrentFilter()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HistoryRowItem(
    entry: HistoryEntity,
    onClick: () -> Unit,
    onCopyResult: () -> Unit,
    onCopyExpression: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = CalcTheme.colors
    var showMenu by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    val isSwiping = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isSwiping) colors.errorText else Color.Transparent)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (isSwiping) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.delete),
                        tint = Color.White
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.background(if (isSwiping) colors.surface else Color.Transparent)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 72.dp)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { showMenu = true }
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("history_item_${entry.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.expression,
                        style = CalcTheme.typography.expression.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "= ${entry.displayResult}",
                        style = CalcTheme.typography.caption.copy(fontSize = 14.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatTime(entry.createdAt),
                        style = CalcTheme.typography.caption,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val popupColors = colors.asPopup()
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                containerColor = popupColors.surface,
                tonalElevation = 0.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, popupColors.glassHighlight)
            ) {
                PopupSurfaceTheme { pColors ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_result), color = pColors.textPrimary) },
                        onClick = {
                            showMenu = false
                            onCopyResult()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_expression), color = pColors.textPrimary) },
                        onClick = {
                            showMenu = false
                            onCopyExpression()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete), color = pColors.errorText) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

private fun groupEntriesByDay(
    entries: List<HistoryEntity>,
    context: Context
): List<Pair<String, List<HistoryEntity>>> {
    if (entries.isEmpty()) return emptyList()
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

    val groups = linkedMapOf<String, MutableList<HistoryEntity>>()
    for (entry in entries) {
        val cal = Calendar.getInstance().apply { timeInMillis = entry.createdAt }
        val label = when {
            isSameDay(cal, todayCal) -> context.getString(R.string.history_today)
            isSameDay(cal, yesterdayCal) -> context.getString(R.string.history_yesterday)
            else -> dateFormat.format(Date(entry.createdAt))
        }
        groups.getOrPut(label) { mutableListOf() }.add(entry)
    }
    return groups.entries.map { it.key to it.value }
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

private fun formatTime(epochMs: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))

private fun copyText(context: Context, text: String): Boolean {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("Calculator", text))
    return true
}
