package com.example.ui.converter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.currency.CountryCurrencyCatalog
import com.example.core.currency.CurrencyInfo
import com.example.core.currency.RateRules
import com.example.core.currency.WorldRegion
import com.example.core.units.UnitCategory
import com.example.core.units.UnitDef
import com.example.core.units.UnitTable
import com.example.ui.components.AppSnackbarHost
import com.example.ui.components.CircularIconButton
import com.example.ui.components.FlagIcon
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.SegmentedControl
import com.example.ui.components.sleekGlassCard
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.PopupSurfaceTheme
import com.example.ui.theme.asPopup

@Composable
fun ConverterScreen(
    viewModel: ConverterViewModel,
    onBack: () -> Unit,
    onOpenRates: () -> Unit,
    onSheetVisibilityChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = CalcTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pickingFromUnit by remember { mutableStateOf<Boolean?>(null) }
    var pickingFromCurrency by remember { mutableStateOf<Boolean?>(null) }

    val anySheetOpen = pickingFromUnit != null || pickingFromCurrency != null
    LaunchedEffect(anySheetOpen) {
        onSheetVisibilityChange(anySheetOpen)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ConverterEvent.RefreshFailed -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.refresh_failed_snackbar, event.lastDateText)
                    )
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        val availWidth = maxWidth
        val availHeight = maxHeight
        val horizontalPad = when {
            availWidth < 330.dp -> 12.dp
            availWidth < 370.dp -> 16.dp
            else -> 20.dp
        }
        val isNarrow = availWidth < 360.dp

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
                    testTag = "converter_back_button"
                )
                Text(
                    text = if (state.activeTab == ConverterTab.UNIT) {
                        stringResource(R.string.converter_title)
                    } else {
                        stringResource(R.string.currency_title)
                    },
                    style = CalcTheme.typography.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                if (state.activeTab == ConverterTab.CURRENCY) {
                    CircularIconButton(
                        icon = Icons.Outlined.BarChart,
                        contentDescription = stringResource(R.string.cd_rates),
                        onClick = onOpenRates,
                        testTag = "converter_rates_button"
                    )
                } else {
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }

            // Segmented control
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.segment_unit_converter),
                    stringResource(R.string.segment_currency_converter)
                ),
                selectedIndex = if (state.activeTab == ConverterTab.UNIT) 0 else 1,
                onSelect = { idx ->
                    viewModel.selectTab(if (idx == 0) ConverterTab.UNIT else ConverterTab.CURRENCY)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 6.dp),
                testTagPrefix = "converter_segment"
            )

            if (state.activeTab == ConverterTab.UNIT) {
                UnitConverterContent(
                    state = state,
                    horizontalPad = horizontalPad,
                    isNarrow = isNarrow,
                    availHeight = availHeight,
                    bottomBarClearance = bottomBarClearance,
                    onSelectCategory = { viewModel.selectUnitCategory(it) },
                    onInputChange = { viewModel.onUnitInputChange(it) },
                    onPickFromUnit = { pickingFromUnit = true },
                    onPickToUnit = { pickingFromUnit = false },
                    onSelectEquivUnit = { viewModel.selectToUnitById(it) },
                    onSwap = { viewModel.swapUnits() },
                    onCopyLine = { line -> copyLine(context, line) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                CurrencyConverterContent(
                    state = state,
                    viewModel = viewModel,
                    horizontalPad = horizontalPad,
                    isNarrow = isNarrow,
                    bottomBarClearance = bottomBarClearance,
                    onInputChange = { viewModel.onCurrencyInputChange(it) },
                    onPickFromCurrency = { pickingFromCurrency = true },
                    onPickToCurrency = { pickingFromCurrency = false },
                    onSwap = { viewModel.swapCurrencies() },
                    onRefresh = { viewModel.refreshRates() },
                    onSelectPopularTo = { viewModel.selectToCurrency(it) },
                    onSelectPopularFrom = { viewModel.selectFromCurrency(it) },
                    onCopyResult = {
                        if (state.currencyOutput.isNotEmpty()) {
                            copyLine(context, state.currencyOutput)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomBarClearance)
        )
    }

    if (pickingFromUnit != null) {
        val isFrom = pickingFromUnit == true
        UnitPickerSheet(
            category = state.unitCategory,
            selectedUnitId = if (isFrom) state.fromUnit.id else state.toUnit.id,
            onSelect = { unit ->
                if (isFrom) viewModel.selectFromUnit(unit) else viewModel.selectToUnit(unit)
                pickingFromUnit = null
            },
            onDismiss = { pickingFromUnit = null }
        )
    }

    if (pickingFromCurrency != null) {
        val isFrom = pickingFromCurrency == true
        CurrencyPickerDialog(
            rates = state.rates,
            favourites = state.favouriteCurrencies,
            selectedCode = if (isFrom) state.fromCurrencyCode else state.toCurrencyCode,
            onSelect = { code ->
                if (isFrom) viewModel.selectFromCurrency(code) else viewModel.selectToCurrency(code)
                pickingFromCurrency = null
            },
            onToggleFavourite = { viewModel.toggleFavouriteCurrency(it) },
            onDismiss = { pickingFromCurrency = null }
        )
    }
}

@Composable
private fun UnitConverterContent(
    state: ConverterUiState,
    horizontalPad: Dp,
    isNarrow: Boolean,
    availHeight: Dp,
    bottomBarClearance: Dp,
    onSelectCategory: (UnitCategory) -> Unit,
    onInputChange: (String) -> Unit,
    onPickFromUnit: () -> Unit,
    onPickToUnit: () -> Unit,
    onSelectEquivUnit: (String) -> Unit,
    onSwap: () -> Unit,
    onCopyLine: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val scrollState = rememberScrollState()
    val equivMaxHeight = if (availHeight < 680.dp) 294.dp else 342.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Category Chips (horizontal scroll)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitCategory.entries.forEach { cat ->
                LiquidGlassChip(
                    label = categoryLabel(cat),
                    selected = cat == state.unitCategory,
                    onClick = { onSelectCategory(cat) },
                    testTag = "category_chip_${cat.id}"
                )
            }
        }

        // From + To Cards with overlapping Swap Button
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // From Card
                ConversionValueCard(
                    label = stringResource(R.string.label_from),
                    value = state.unitInput,
                    editable = true,
                    isNarrow = isNarrow,
                    onValueChange = onInputChange,
                    inputTestTag = "unit_from_input",
                    pickerContent = {
                        UnitPillButton(
                            label = state.fromUnit.name,
                            onClick = onPickFromUnit,
                            testTag = "unit_from_picker"
                        )
                    }
                )
                // To Card
                ConversionValueCard(
                    label = stringResource(R.string.label_to),
                    value = state.unitOutput,
                    editable = false,
                    isNarrow = isNarrow,
                    onValueChange = {},
                    onCopyValue = if (state.unitInput.isNotBlank() && state.unitOutput.isNotEmpty()) {
                        { onCopyLine(state.unitOutput) }
                    } else null,
                    inputTestTag = "unit_to_output",
                    pickerContent = {
                        UnitPillButton(
                            label = state.toUnit.name,
                            onClick = onPickToUnit,
                            testTag = "unit_to_picker"
                        )
                    }
                )
            }

            // Overlapping Swap Button
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(44.dp)
                    .sleekGlassCard(CircleShape, elevation = 6.dp)
                    .clickable(onClick = onSwap)
                    .testTag("unit_swap_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = stringResource(R.string.cd_swap),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // All Conversions List Card (6-7 visible rows, remaining scroll smoothly inside container)
        Text(
            text = stringResource(R.string.all_conversions),
            style = CalcTheme.typography.sectionHeader.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 2.dp)
        )

        val equivScrollState = rememberScrollState()
        LaunchedEffect(state.unitCategory, state.fromUnit.id) {
            equivScrollState.scrollTo(0)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = equivMaxHeight)
                .sleekGlassCard(RoundedCornerShape(22.dp))
                .testTag("equiv_list_container")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(equivScrollState)
            ) {
                state.equivalenceRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onSelectEquivUnit(row.unitId) }
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = row.text,
                            style = CalcTheme.typography.rowValue.copy(fontSize = 15.sp),
                            color = if (row.unitId == state.toUnit.id) colors.accent else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("equiv_row_$idx")
                        )
                        IconButton(
                            onClick = { onCopyLine(row.text) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("copy_equiv_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy),
                                tint = colors.copyButtonIcon,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < state.equivalenceRows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 1.dp,
                            color = colors.divider
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp + bottomBarClearance))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyConverterContent(
    state: ConverterUiState,
    viewModel: ConverterViewModel,
    horizontalPad: Dp,
    isNarrow: Boolean,
    bottomBarClearance: Dp,
    onInputChange: (String) -> Unit,
    onPickFromCurrency: () -> Unit,
    onPickToCurrency: () -> Unit,
    onSwap: () -> Unit,
    onRefresh: () -> Unit,
    onSelectPopularTo: (String) -> Unit,
    onSelectPopularFrom: (String) -> Unit,
    onCopyResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val scrollState = rememberScrollState()

    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    val fromMeta = remember(state.fromCurrencyCode) { CountryCurrencyCatalog.find(state.fromCurrencyCode) }
    val toMeta = remember(state.toCurrencyCode) { CountryCurrencyCatalog.find(state.toCurrencyCode) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Header Card ($ € glyph + All countries badge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 76.dp)
                .sleekGlassCard(RoundedCornerShape(22.dp))
                .clickable(onClick = onPickToCurrency)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (isNarrow) 46.dp else 54.dp)
                    .sleekPillButton(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$ €",
                    style = CalcTheme.typography.keyLabelSmall.copy(fontSize = if (isNarrow) 18.sp else 21.sp),
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.segment_currency_converter),
                    style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.currency_converter_subtitle),
                    style = CalcTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .sleekPillButton(CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Public,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${state.rates.size.coerceAtLeast(153)}",
                    style = CalcTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            }
        }

        // From + To Cards with Swap
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ConversionValueCard(
                    label = buildString {
                        append(stringResource(R.string.label_from))
                        fromMeta?.let { append(" • ${it.name}") }
                    },
                    value = state.currencyInput,
                    editable = true,
                    isNarrow = isNarrow,
                    onValueChange = onInputChange,
                    inputTestTag = "currency_from_input",
                    pickerContent = {
                        CurrencyPillButton(
                            code = state.fromCurrencyCode,
                            onClick = onPickFromCurrency,
                            testTag = "currency_from_picker"
                        )
                    }
                )
                ConversionValueCard(
                    label = buildString {
                        append(stringResource(R.string.label_to))
                        toMeta?.let { append(" • ${it.name}") }
                    },
                    value = state.currencyOutput,
                    editable = false,
                    isNarrow = isNarrow,
                    onValueChange = {},
                    onCopyValue = if (state.currencyInput.isNotBlank() && state.currencyOutput.isNotEmpty()) onCopyResult else null,
                    inputTestTag = "currency_to_output",
                    pickerContent = {
                        CurrencyPillButton(
                            code = state.toCurrencyCode,
                            onClick = onPickToCurrency,
                            testTag = "currency_to_picker"
                        )
                    }
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(44.dp)
                    .sleekGlassCard(CircleShape, elevation = 6.dp)
                    .clickable(onClick = onSwap)
                    .testTag("currency_swap_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = stringResource(R.string.cd_swap),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Rate Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .sleekPillButton(RoundedCornerShape(18.dp))
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.unitRateDisplay,
                    style = CalcTheme.typography.rowValue.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("currency_unit_rate")
                )
                val subtitle = when {
                    state.ratesAreBuiltIn -> stringResource(
                        R.string.builtin_rates_note,
                        viewModel.formatShortDate(state.ratesFetchedAt)
                    )
                    state.ratesAreStale -> "${stringResource(R.string.last_updated_prefix, viewModel.formatDate(state.ratesFetchedAt))} • ${stringResource(R.string.stale_rates_note)}"
                    else -> stringResource(R.string.last_updated_prefix, viewModel.formatDate(state.ratesFetchedAt))
                }
                Text(
                    text = subtitle,
                    style = CalcTheme.typography.caption.copy(fontSize = 12.sp),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("currency_rate_timestamp")
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("currency_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (state.isRefreshing) spinAngle else 0f)
                )
            }
        }

        // Popular Currencies
        Text(
            text = stringResource(R.string.popular_currencies),
            style = CalcTheme.typography.sectionHeader.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )

        val rateMap = state.rates.associateBy { it.code }
        val combinedCodes = (state.favouriteCurrencies.toList() + RateRules.POPULAR_CODES).distinct()
        val popularList = combinedCodes.mapNotNull { rateMap[it] }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sleekGlassCard(RoundedCornerShape(22.dp))
        ) {
            popularList.forEachIndexed { idx, info ->
                val countryText = CountryCurrencyCatalog.countriesFor(info.code)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .combinedClickable(
                            onClick = { onSelectPopularTo(info.code) },
                            onLongClick = { onSelectPopularFrom(info.code) }
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("popular_currency_${info.code}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlagIcon(currencyCode = info.code, size = 30.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.name,
                            style = CalcTheme.typography.rowTitle,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (countryText.isNotEmpty()) {
                            Text(
                                text = countryText,
                                style = CalcTheme.typography.caption.copy(fontSize = 12.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = info.code,
                        style = CalcTheme.typography.rowValue.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                }
                if (idx < popularList.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        thickness = 1.dp,
                        color = colors.divider
                    )
                }
            }
        }

        // Browse All World Countries Pill Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .sleekPillButton(CircleShape)
                .clickable(onClick = onPickToCurrency)
                .padding(horizontal = 18.dp)
                .testTag("browse_all_currencies_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.browse_all_currencies, state.rates.size.coerceAtLeast(153)),
                style = CalcTheme.typography.segmentLabel,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp + bottomBarClearance))
    }
}

@Composable
private fun ConversionValueCard(
    label: String,
    value: String,
    editable: Boolean,
    isNarrow: Boolean,
    onValueChange: (String) -> Unit,
    inputTestTag: String,
    onCopyValue: (() -> Unit)? = null,
    pickerContent: @Composable () -> Unit
) {
    val colors = CalcTheme.colors
    val baseMaxSp = if (isNarrow) 36f else 44f
    val textStyle = when {
        value.length > 16 -> CalcTheme.typography.displayMainTiny.copy(fontSize = 20.sp, lineHeight = 26.sp)
        value.length > 12 -> CalcTheme.typography.displayMainTiny.copy(fontSize = 25.sp, lineHeight = 31.sp)
        value.length > 8 -> CalcTheme.typography.displayMainTiny.copy(fontSize = 30.sp, lineHeight = 36.sp)
        value.length > 5 -> CalcTheme.typography.displayMainTiny.copy(fontSize = 34.sp, lineHeight = 42.sp)
        else -> CalcTheme.typography.displayMainSmall.copy(fontSize = baseMaxSp.sp, lineHeight = (baseMaxSp * 1.18f).sp)
    }
    val outputScrollState = rememberScrollState()
    LaunchedEffect(value) {
        if (!editable) {
            outputScrollState.scrollTo(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp)
            .sleekGlassCard(RoundedCornerShape(22.dp))
            .padding(horizontal = if (isNarrow) 14.dp else 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = CalcTheme.typography.caption,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                if (editable) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = textStyle.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(inputTestTag)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(outputScrollState)
                    ) {
                        SelectionContainer {
                            Text(
                                text = value,
                                style = textStyle,
                                color = colors.textPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.testTag(inputTestTag)
                            )
                        }
                    }
                }
            }
            if (onCopyValue != null) {
                Box(
                    modifier = Modifier
                        .size(if (isNarrow) 40.dp else 46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCopyValue, role = Role.Button),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.copyButtonBg)
                            .border(1.dp, colors.copyButtonBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = colors.copyButtonIcon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            pickerContent()
        }
    }
}

@Composable
private fun UnitPillButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .widthIn(max = 152.dp)
            .defaultMinSize(minHeight = 48.dp)
            .height(40.dp)
            .sleekPillButton(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CurrencyPillButton(
    code: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .height(40.dp)
            .sleekPillButton(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlagIcon(currencyCode = code, size = 24.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = code,
            style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitPickerSheet(
    category: UnitCategory,
    selectedUnitId: String,
    onSelect: (UnitDef) -> Unit,
    onDismiss: () -> Unit
) {
    val popupColors = CalcTheme.colors.asPopup()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val units = remember(category, query) {
        UnitTable.unitsFor(category).filter {
            query.isBlank() || it.name.contains(query, true) || it.symbol.contains(query, true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = popupColors.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(popupColors.divider)
            )
        }
    ) {
        PopupSurfaceTheme { colors ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = categoryLabel(category),
                    style = CalcTheme.typography.sectionHeader.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.search_unit)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(units, key = { it.id }) { unit ->
                        val isSelected = unit.id == selectedUnitId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.pillGlassTop else colors.surface)
                                .clickable { onSelect(unit) }
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                                .testTag("unit_option_${unit.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unit.name,
                                style = CalcTheme.typography.rowTitle,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = unit.symbol,
                                style = CalcTheme.typography.caption,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyPickerDialog(
    rates: List<CurrencyInfo>,
    favourites: Set<String>,
    selectedCode: String,
    onSelect: (String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(WorldRegion.ALL) }

    val sortedFiltered = remember(rates, favourites, query, selectedRegion) {
        rates.filter {
            CountryCurrencyCatalog.matches(it, query, selectedRegion)
        }.sortedWith(
            compareByDescending<CurrencyInfo> { it.code in favourites }
                .thenBy { it.name }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PopupSurfaceTheme { colors ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                val dlgPad = when {
                    maxWidth < 330.dp -> 12.dp
                    maxWidth < 370.dp -> 16.dp
                    else -> 20.dp
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = dlgPad)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CircularIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            onClick = onDismiss
                        )
                        Text(
                            text = stringResource(R.string.currency_title),
                            style = CalcTheme.typography.screenTitle,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Box(
                            modifier = Modifier
                                .sleekPillButton(CircleShape)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${sortedFiltered.size}",
                                style = CalcTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    SearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(R.string.search_currency)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Region Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorldRegion.entries.forEach { region ->
                            LiquidGlassChip(
                                label = region.label,
                                selected = region == selectedRegion,
                                onClick = { selectedRegion = region },
                                testTag = "currency_region_${region.name}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (sortedFiltered.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .sleekGlassCard(RoundedCornerShape(22.dp))
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.no_matching_countries),
                                style = CalcTheme.typography.rowTitle,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .sleekGlassCard(RoundedCornerShape(22.dp))
                                .testTag("currency_picker_list")
                        ) {
                            items(sortedFiltered, key = { it.code }) { info ->
                                val isFav = info.code in favourites
                                val countries = CountryCurrencyCatalog.countriesFor(info.code)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 58.dp)
                                        .background(colors.surfaceGlassTop)
                                        .clickable { onSelect(info.code) }
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                        .testTag("currency_option_${info.code}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlagIcon(currencyCode = info.code, size = 30.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info.name,
                                            style = CalcTheme.typography.rowTitle,
                                            color = if (info.code == selectedCode) colors.accent else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (countries.isNotEmpty()) {
                                            Text(
                                                text = countries,
                                                style = CalcTheme.typography.caption.copy(fontSize = 12.sp),
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .sleekPillButton(CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = info.code,
                                            style = CalcTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavourite(info.code) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                            contentDescription = null,
                                            tint = if (isFav) colors.accent else colors.textSecondary
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 58.dp),
                                    color = colors.divider
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .sleekPillButton(RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = CalcTheme.typography.rowTitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = CalcTheme.typography.rowTitle.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.clear),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun categoryLabel(category: UnitCategory): String = when (category) {
    UnitCategory.LENGTH -> stringResource(R.string.cat_length)
    UnitCategory.WEIGHT -> stringResource(R.string.cat_weight)
    UnitCategory.TEMPERATURE -> stringResource(R.string.cat_temperature)
    UnitCategory.AREA -> stringResource(R.string.cat_area)
    UnitCategory.VOLUME -> stringResource(R.string.cat_volume)
    UnitCategory.SPEED -> stringResource(R.string.cat_speed)
    UnitCategory.TIME -> stringResource(R.string.cat_time)
    UnitCategory.DATA -> stringResource(R.string.cat_data)
    UnitCategory.ENERGY -> stringResource(R.string.cat_energy)
    UnitCategory.POWER -> stringResource(R.string.cat_power)
    UnitCategory.PRESSURE -> stringResource(R.string.cat_pressure)
    UnitCategory.ANGLE -> stringResource(R.string.cat_angle)
    UnitCategory.FREQUENCY -> stringResource(R.string.cat_frequency)
    UnitCategory.FORCE -> stringResource(R.string.cat_force)
}

internal fun copyLine(context: Context, line: String): Boolean {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("Conversion", line))
    return true
}
