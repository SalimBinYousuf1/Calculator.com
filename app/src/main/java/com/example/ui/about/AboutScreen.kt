package com.example.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CircularIconButton
import com.example.ui.components.sleekGlassCard
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.PopupSurfaceTheme

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val context = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }
    var showPercentHelp by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                    onClick = onBack
                )
                Text(
                    text = stringResource(R.string.about_title),
                    style = CalcTheme.typography.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.width(44.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPad, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // App card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sleekGlassCard(RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppIconBadge(size = 72.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = CalcTheme.typography.appName,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${stringResource(R.string.app_version)} • ${stringResource(R.string.about_build_date)}",
                        style = CalcTheme.typography.caption,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.about_pledge),
                        style = CalcTheme.typography.rowTitle,
                        color = colors.textPrimary
                    )
                }

                // Data sources
                Text(
                    text = stringResource(R.string.about_data_sources),
                    style = CalcTheme.typography.sectionHeader,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 6.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sleekGlassCard(RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_rates_source),
                        style = CalcTheme.typography.caption,
                        color = colors.textPrimary
                    )
                    HorizontalDivider(color = colors.divider)
                    Text(
                        text = stringResource(R.string.about_flags_source),
                        style = CalcTheme.typography.caption,
                        color = colors.textPrimary
                    )
                    HorizontalDivider(color = colors.divider)
                    Text(
                        text = stringResource(R.string.about_font_source),
                        style = CalcTheme.typography.caption,
                        color = colors.textPrimary
                    )
                }

                // Help, Licenses, Privacy, Feedback
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sleekGlassCard(RoundedCornerShape(20.dp))
                ) {
                    AboutActionRow(
                        icon = Icons.Outlined.HelpOutline,
                        title = stringResource(R.string.about_help_percent),
                        onClick = { showPercentHelp = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
                    AboutActionRow(
                        icon = Icons.Outlined.Description,
                        title = stringResource(R.string.about_licenses),
                        onClick = { showLicenses = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
                    AboutActionRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = stringResource(R.string.about_privacy),
                        onClick = {
                            val url = context.getString(R.string.privacy_url)
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
                    AboutActionRow(
                        icon = Icons.Outlined.Email,
                        title = stringResource(R.string.about_feedback),
                        onClick = {
                            val email = context.getString(R.string.feedback_email)
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$email")
                                putExtra(Intent.EXTRA_SUBJECT, "Calculator Feedback")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    )
                }
            }
        }
    }

    if (showPercentHelp) {
        PopupSurfaceTheme { popupColors ->
            AlertDialog(
                onDismissRequest = { showPercentHelp = false },
                containerColor = popupColors.surface,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = stringResource(R.string.about_help_percent),
                        style = CalcTheme.typography.screenTitle,
                        color = popupColors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("200 + 10% = 220", style = CalcTheme.typography.rowValue, color = popupColors.textPrimary)
                        Text("200 − 10% = 180", style = CalcTheme.typography.rowValue, color = popupColors.textPrimary)
                        Text("200 × 10% = 20", style = CalcTheme.typography.rowValue, color = popupColors.textPrimary)
                        Text("200 ÷ 10% = 2,000", style = CalcTheme.typography.rowValue, color = popupColors.textPrimary)
                        Text("50% = 0.5", style = CalcTheme.typography.rowValue, color = popupColors.textPrimary)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showPercentHelp = false },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.close), color = popupColors.accent)
                    }
                }
            )
        }
    }

    if (showLicenses) {
        PopupSurfaceTheme { popupColors ->
            AlertDialog(
                onDismissRequest = { showLicenses = false },
                containerColor = popupColors.surface,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = stringResource(R.string.about_licenses),
                        style = CalcTheme.typography.screenTitle,
                        color = popupColors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "• Inter Font Family — SIL Open Font License 1.1\n• AndroidX & Jetpack Compose — Apache License 2.0\n• OkHttp — Apache License 2.0\n• Frankfurter / ECB Rates — MIT License\n• Vector Currency Flags — MIT License",
                            style = CalcTheme.typography.caption,
                            color = popupColors.textPrimary
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showLicenses = false },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.close), color = popupColors.accent)
                    }
                }
            )
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.Normal),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
