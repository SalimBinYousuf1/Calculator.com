package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.PopupSurfaceTheme

@Composable
fun isReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun SilkGlassBackdrop(modifier: Modifier = Modifier) {
    val colors = CalcTheme.colors
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.background, colors.backgroundBottom)
                )
            )
    ) {
        val w = size.width
        val h = size.height
        val radiusPrimary = maxOf(w, h) * 0.74f
        val radiusSecondary = maxOf(w, h) * 0.66f
        val radiusTertiary = maxOf(w, h) * 0.60f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientBloomPrimary, Color.Transparent),
                center = Offset(w * 0.86f, h * 0.14f),
                radius = radiusPrimary
            ),
            radius = radiusPrimary,
            center = Offset(w * 0.86f, h * 0.14f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientBloomSecondary, Color.Transparent),
                center = Offset(w * 0.12f, h * 0.52f),
                radius = radiusSecondary
            ),
            radius = radiusSecondary,
            center = Offset(w * 0.12f, h * 0.52f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientBloomTertiary, Color.Transparent),
                center = Offset(w * 0.78f, h * 0.88f),
                radius = radiusTertiary
            ),
            radius = radiusTertiary,
            center = Offset(w * 0.78f, h * 0.88f)
        )
    }
}

@Composable
fun Modifier.sleekGlassCard(
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 8.dp
): Modifier {
    val colors = CalcTheme.colors
    val isPopup = CalcTheme.isPopupSurface
    if (isPopup) {
        return this
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = colors.softShadow,
                spotColor = colors.softShadow
            )
            .clip(shape)
            .background(colors.surfaceGlassTop)
            .border(
                width = 1.dp,
                color = colors.glassHighlight,
                shape = shape
            )
    }
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.softShadow,
            spotColor = colors.softShadow
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(colors.surfaceGlassTop, colors.surfaceGlassBottom)
            )
        )
        .drawWithContent {
            drawContent()
            // Top specular glass refraction sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.glassSpecularSheen, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.34f
                ),
                size = Size(size.width, size.height * 0.34f)
            )
        }
        .border(
            width = 0.95.dp,
            brush = Brush.verticalGradient(
                listOf(colors.glassHighlight, colors.glassRimBottom)
            ),
            shape = shape
        )
}

@Composable
fun Modifier.sleekPillButton(
    shape: Shape = CircleShape
): Modifier {
    val colors = CalcTheme.colors
    val isPopup = CalcTheme.isPopupSurface
    if (isPopup) {
        return this
            .shadow(
                elevation = 4.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.softShadow,
                spotColor = colors.softShadow
            )
            .clip(shape)
            .background(colors.pillGlassTop)
            .border(
                width = 1.dp,
                color = colors.glassHighlight,
                shape = shape
            )
    }
    return this
        .shadow(
            elevation = 5.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.softShadow,
            spotColor = colors.softShadow
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(colors.pillGlassTop, colors.pillGlassBottom)
            )
        )
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.glassSpecularSheen, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.45f
                ),
                size = Size(size.width, size.height * 0.45f)
            )
        }
        .border(
            width = 0.95.dp,
            brush = Brush.verticalGradient(
                listOf(colors.glassHighlight, colors.glassRimBottom)
            ),
            shape = shape
        )
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = CalcTheme.colors
    val isPopup = CalcTheme.isPopupSurface
    Box(
        modifier = modifier
            .height(36.dp)
            .then(
                if (selected) {
                    Modifier
                        .shadow(4.dp, CircleShape, clip = false, ambientColor = colors.softShadow, spotColor = colors.softShadow)
                        .clip(CircleShape)
                        .background(colors.segmentActive)
                        .border(
                            width = 0.8.dp,
                            color = if (isPopup) colors.divider else Color.White.copy(alpha = if (colors.isDark) 0.40f else 0.18f),
                            shape = CircleShape
                        )
                } else {
                    Modifier.sleekGlassCard(CircleShape, elevation = 3.dp)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CalcTheme.typography.segmentLabel.copy(
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.segmentActiveText else colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun CircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = CalcTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .size(44.dp)
            .sleekGlassCard(shape = CircleShape, elevation = 5.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    val colors = CalcTheme.colors
    val reduceMotion = isReduceMotionEnabled()

    BoxWithConstraints(
        modifier = modifier
            .height(42.dp)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = colors.softShadow,
                spotColor = colors.softShadow
            )
            .clip(CircleShape)
            .background(colors.segmentTrack)
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(listOf(colors.glassHighlight, colors.glassRimBottom)),
                shape = CircleShape
            )
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val targetOffset = segmentWidth * selectedIndex
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reduceMotion) tween(0) else spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segment_slide"
        )

        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(4.dp, CircleShape, clip = false, ambientColor = colors.softShadow, spotColor = colors.softShadow)
                .clip(CircleShape)
                .background(colors.segmentActive)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.16f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.45f
                        ),
                        size = Size(size.width, size.height * 0.45f)
                    )
                }
                .border(0.65.dp, Color.White.copy(alpha = if (colors.isDark) 0.38f else 0.18f), CircleShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        )
                        .semantics { selected = isSelected }
                        .testTag("${testTagPrefix}_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = CalcTheme.typography.segmentLabel.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.segmentActiveText else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

enum class MainTab(val route: String) {
    CALCULATOR("calculator"),
    CONVERTER("converter"),
    ADVANCED("advanced"),
    SETTINGS("settings")
}

@Composable
fun BottomTabBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false
) {
    val colors = CalcTheme.colors
    val reduceMotion = isReduceMotionEnabled()

    // Floating translucent Apple Liquid Glass pill shell (blur-like frosted translucency in both themes)
    val pillTop = if (colors.isDark) Color(0xA82B2E39) else Color(0xB2FFFFFF)
    val pillBottom = if (colors.isDark) Color(0x8C151821) else Color(0x8FF0F3FA)
    val rimTop = if (colors.isDark) Color(0x5EFFFFFF) else Color(0xFCFFFFFF)
    val rimBottom = if (colors.isDark) Color(0x1AFFFFFF) else Color(0x70C4C9D9)

    // Sliding liquid glass lens indicator (monochrome frosted sheen, no yellow accent)
    val lensTop = if (colors.isDark) Color(0x57FFFFFF) else Color(0xF5FFFFFF)
    val lensBottom = if (colors.isDark) Color(0x28FFFFFF) else Color(0xCCE9ECF6)
    val lensBorderTop = if (colors.isDark) Color(0x78FFFFFF) else Color(0xFFFFFFFF)
    val lensBorderBottom = if (colors.isDark) Color(0x24FFFFFF) else Color(0x7AD0D5E3)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        val isNarrow = maxWidth < 360.dp
        val horizontalPad = if (isNarrow) 10.dp else 18.dp
        val verticalPad = if (compactHeight) 4.dp else 6.dp
        val pillHeight = when {
            compactHeight -> 54.dp
            isNarrow -> 58.dp
            else -> 64.dp
        }
        val iconSize = if (isNarrow || compactHeight) 19.dp else 21.dp
        val labelSize = if (isNarrow) 9.5.sp else 11.sp

        BoxWithConstraints(
            modifier = Modifier
                .padding(horizontal = horizontalPad, vertical = verticalPad)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(pillHeight)
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (colors.isDark) Color(0x7A000000) else Color(0x26000000),
                    spotColor = if (colors.isDark) Color(0x90000000) else Color(0x30000000)
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(pillTop, pillBottom)))
                .drawWithContent {
                    drawContent()
                    // Subtle upper-rim refractive glass gloss inside pill
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(colors.glassSpecularSheen, Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.36f
                        ),
                        size = Size(size.width, size.height * 0.36f)
                    )
                }
                .border(
                    width = 1.05.dp,
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    shape = CircleShape
                )
                .padding(4.dp)
        ) {
            val tabCount = MainTab.entries.size
            val tabWidth = maxWidth / tabCount
            val targetOffset = tabWidth * currentTab.ordinal
            val animatedOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (reduceMotion) {
                    tween(durationMillis = 0)
                } else {
                    spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium
                    )
                },
                label = "liquid_tab_slide"
            )

            // Liquid glass active circle/capsule lens behind selected tab
            Box(
                modifier = Modifier
                    .offset(x = animatedOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = colors.softShadow,
                        spotColor = colors.softShadow
                    )
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(lensTop, lensBottom)))
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = if (colors.isDark) 0.24f else 0.45f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.5f
                            ),
                            size = Size(size.width, size.height * 0.5f)
                        )
                    }
                    .border(
                        width = 0.95.dp,
                        brush = Brush.verticalGradient(listOf(lensBorderTop, lensBorderBottom)),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabBarItem(
                    icon = if (currentTab == MainTab.CALCULATOR) Icons.Filled.Calculate else Icons.Outlined.Calculate,
                    label = stringResource(R.string.tab_calculator),
                    selected = currentTab == MainTab.CALCULATOR,
                    reduceMotion = reduceMotion,
                    iconSize = iconSize,
                    labelSize = labelSize,
                    onClick = { onSelectTab(MainTab.CALCULATOR) },
                    testTag = "tab_calculator",
                    modifier = Modifier.weight(1f)
                )
                TabBarItem(
                    icon = if (currentTab == MainTab.CONVERTER) Icons.Filled.SwapHoriz else Icons.Outlined.SwapHoriz,
                    label = stringResource(R.string.tab_converter),
                    selected = currentTab == MainTab.CONVERTER,
                    reduceMotion = reduceMotion,
                    iconSize = iconSize,
                    labelSize = labelSize,
                    onClick = { onSelectTab(MainTab.CONVERTER) },
                    testTag = "tab_converter",
                    modifier = Modifier.weight(1f)
                )
                TabBarItem(
                    icon = if (currentTab == MainTab.ADVANCED) Icons.Filled.Science else Icons.Outlined.Science,
                    label = stringResource(R.string.tab_advanced),
                    selected = currentTab == MainTab.ADVANCED,
                    reduceMotion = reduceMotion,
                    iconSize = iconSize,
                    labelSize = labelSize,
                    onClick = { onSelectTab(MainTab.ADVANCED) },
                    testTag = "tab_advanced",
                    modifier = Modifier.weight(1f)
                )
                TabBarItem(
                    icon = if (currentTab == MainTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                    label = stringResource(R.string.tab_settings),
                    selected = currentTab == MainTab.SETTINGS,
                    reduceMotion = reduceMotion,
                    iconSize = iconSize,
                    labelSize = labelSize,
                    onClick = { onSelectTab(MainTab.SETTINGS) },
                    testTag = "tab_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TabBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    reduceMotion: Boolean,
    iconSize: Dp,
    labelSize: TextUnit,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val tint = if (selected) colors.textPrimary else colors.textSecondary
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 0.96f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_icon_scale"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = CalcTheme.typography.caption.copy(
                fontSize = labelSize,
                lineHeight = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppIconBadge(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val corner = size * 0.22f
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(corner), clip = false)
            .clip(RoundedCornerShape(corner))
            .background(Color.White)
            .border(0.8.dp, Color(0xFFEAEAEF), RoundedCornerShape(corner))
            .padding(size * 0.14f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gap = this.size.width * 0.10f
            val keySize = (this.size.width - gap) / 2f
            val keyRadius = CornerRadius(keySize * 0.24f, keySize * 0.24f)
            val darkKey = Color(0xFF2C2C2E)
            val orangeKey = Color(0xFFFF9500)
            val strokeW = keySize * 0.11f

            // Top-left: +
            drawRoundRect(darkKey, Offset(0f, 0f), Size(keySize, keySize), keyRadius)
            val cx1 = keySize / 2f
            val cy1 = keySize / 2f
            val arm = keySize * 0.24f
            drawLine(Color.White, Offset(cx1 - arm, cy1), Offset(cx1 + arm, cy1), strokeW, StrokeCap.Round)
            drawLine(Color.White, Offset(cx1, cy1 - arm), Offset(cx1, cy1 + arm), strokeW, StrokeCap.Round)

            // Top-right: ÷
            val x2 = keySize + gap
            drawRoundRect(darkKey, Offset(x2, 0f), Size(keySize, keySize), keyRadius)
            val cx2 = x2 + keySize / 2f
            drawLine(Color.White, Offset(cx2 - arm, cy1), Offset(cx2 + arm, cy1), strokeW, StrokeCap.Round)
            drawCircle(Color.White, strokeW * 0.65f, Offset(cx2, cy1 - arm * 0.72f))
            drawCircle(Color.White, strokeW * 0.65f, Offset(cx2, cy1 + arm * 0.72f))

            // Bottom-left: ×
            val y2 = keySize + gap
            drawRoundRect(darkKey, Offset(0f, y2), Size(keySize, keySize), keyRadius)
            val cy2 = y2 + keySize / 2f
            val xArm = arm * 0.8f
            drawLine(Color.White, Offset(cx1 - xArm, cy2 - xArm), Offset(cx1 + xArm, cy2 + xArm), strokeW, StrokeCap.Round)
            drawLine(Color.White, Offset(cx1 + xArm, cy2 - xArm), Offset(cx1 - xArm, cy2 + xArm), strokeW, StrokeCap.Round)

            // Bottom-right: =
            drawRoundRect(orangeKey, Offset(x2, y2), Size(keySize, keySize), keyRadius)
            val eqGap = keySize * 0.13f
            drawLine(Color.White, Offset(cx2 - arm, cy2 - eqGap), Offset(cx2 + arm, cy2 - eqGap), strokeW, StrokeCap.Round)
            drawLine(Color.White, Offset(cx2 - arm, cy2 + eqGap), Offset(cx2 + arm, cy2 + eqGap), strokeW, StrokeCap.Round)
        }
    }
}

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { snackbarData ->
        PopupSurfaceTheme { popupColors ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = popupColors.surface,
                contentColor = popupColors.textPrimary,
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, popupColors.glassHighlight),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 4.dp)
                    .testTag("app_snackbar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(popupColors.accent)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = snackbarData.visuals.message,
                        style = CalcTheme.typography.rowTitle.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = popupColors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val actionLabel = snackbarData.visuals.actionLabel
                    if (actionLabel != null) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                .clip(CircleShape)
                                .background(popupColors.accent)
                                .clickable(
                                    role = Role.Button,
                                    onClick = { snackbarData.performAction() }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("app_snackbar_action"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = actionLabel,
                                style = CalcTheme.typography.segmentLabel.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    PopupSurfaceTheme { popupColors ->
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = popupColors.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(24.dp),
            text = {
                Text(
                    text = message,
                    style = CalcTheme.typography.rowTitle,
                    color = popupColors.textPrimary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("dialog_confirm_button")
                ) {
                    Text(
                        text = confirmLabel,
                        color = if (isDestructive) popupColors.errorText else popupColors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("dialog_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = popupColors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
fun GestureGuideDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PopupSurfaceTheme { popupColors ->
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = popupColors.surface,
                contentColor = popupColors.textPrimary,
                shadowElevation = 16.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, popupColors.glassHighlight),
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 380.dp)
                    .heightIn(max = 520.dp)
                    .testTag("gesture_guide_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.gesture_guide_title),
                            style = CalcTheme.typography.screenTitle,
                            color = popupColors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.gesture_guide_subtitle),
                            style = CalcTheme.typography.caption,
                            color = popupColors.textSecondary
                        )
                    }

                    GestureTipCard(
                        primaryIcon = Icons.Outlined.ArrowUpward,
                        secondaryIcon = Icons.Outlined.DarkMode,
                        title = stringResource(R.string.gesture_guide_theme_title),
                        description = stringResource(R.string.gesture_guide_theme_desc)
                    )

                    GestureTipCard(
                        primaryIcon = Icons.Outlined.SwapHoriz,
                        secondaryIcon = Icons.Outlined.Functions,
                        title = stringResource(R.string.gesture_guide_scientific_title),
                        description = stringResource(R.string.gesture_guide_scientific_desc)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(popupColors.accent)
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(vertical = 12.dp)
                            .testTag("gesture_guide_dismiss"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.gesture_guide_got_it),
                            style = CalcTheme.typography.segmentLabel.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureTipCard(
    primaryIcon: ImageVector,
    secondaryIcon: ImageVector,
    title: String,
    description: String
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sleekGlassCard(RoundedCornerShape(16.dp), elevation = 2.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.pillGlassTop)
                .border(1.dp, colors.glassHighlight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = secondaryIcon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = description,
                style = CalcTheme.typography.caption,
                color = colors.textSecondary
            )
        }
    }
}
