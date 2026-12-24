package com.mindtick.app.ui.screens

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mindtick.app.BuildConfig
import com.mindtick.app.R
import com.mindtick.app.data.model.AccentColor
import com.mindtick.app.data.model.AiProvider
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.model.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    geminiKeyHint: String,
    openAiKeyHint: String,
    isWidgetPinned: Boolean,
    onSelectProvider: (AiProvider) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onSaveOpenAiKey: (String) -> Unit,
    onSaveGeminiModel: (String) -> Unit,
    onSaveOpenAiModel: (String) -> Unit,
    onSaveOpenAiBaseUrl: (String) -> Unit,
    onToggleAutoAnalyze: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccentColor: (AccentColor) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleShowCompletedWidget: (Boolean) -> Unit,
    onToggleShowDueDatesWidget: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    onForceSyncWidget: () -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "title") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Section 1: AI & Intelligence
        item(key = "ai_intelligence") {
            SettingsSection(title = "AI & INTELLIGENCE") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Provider",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AiProvider.entries.forEachIndexed { index, provider ->
                            SegmentedButton(
                                selected = settings.aiProvider == provider,
                                onClick = { onSelectProvider(provider) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AiProvider.entries.size
                                ),
                                icon = {}
                            ) {
                                Text(
                                    text = when (provider) {
                                        AiProvider.GEMINI -> "Gemini"
                                        AiProvider.OPENAI -> "OpenAI"
                                        AiProvider.ON_DEVICE -> "On-Device"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (settings.aiProvider != AiProvider.ON_DEVICE) {
                    SettingsDivider()
                    val keyConfigured = if (settings.aiProvider == AiProvider.GEMINI) settings.hasGeminiKey else settings.hasOpenAiKey
                    val keyHint = if (settings.aiProvider == AiProvider.GEMINI) geminiKeyHint else openAiKeyHint
                    SettingsRowItem(
                        iconRes = R.drawable.ic_mt_key,
                        title = "API key",
                        subtitle = if (keyConfigured) "Saved securely ($keyHint)" else "Tap to add your API key",
                        onClick = { showApiKeyDialog = true }
                    )

                    SettingsDivider()
                    SettingsRowItem(
                        iconRes = R.drawable.ic_mt_cpu,
                        title = "Model",
                        subtitle = if (settings.aiProvider == AiProvider.GEMINI) {
                            settings.geminiModel
                        } else {
                            "${settings.openAiModel} · ${settings.openAiBaseUrl}"
                        },
                        onClick = { showModelDialog = true }
                    )
                }

                SettingsDivider()
                SettingsToggleRow(
                    iconRes = R.drawable.ic_mt_sparkle_outline,
                    title = "Auto-analyze",
                    subtitle = "Extract reminders automatically on paste or pause",
                    checked = settings.autoAnalyze,
                    onCheckedChange = onToggleAutoAnalyze
                )
            }
        }

        // Section 2: Home Screen Widget
        item(key = "widget") {
            SettingsSection(title = "HOME SCREEN WIDGET") {
                SettingsToggleRow(
                    iconRes = R.drawable.ic_mt_check,
                    title = "Show completed tasks",
                    subtitle = "Keep checked items visible with strikethrough",
                    checked = settings.showCompletedInWidget,
                    onCheckedChange = onToggleShowCompletedWidget
                )
                SettingsDivider()
                SettingsToggleRow(
                    iconRes = R.drawable.ic_mt_schedule,
                    title = "Show due dates",
                    subtitle = "Display Today and Tomorrow labels on rows",
                    checked = settings.showDueDatesInWidget,
                    onCheckedChange = onToggleShowDueDatesWidget
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_mt_widgets,
                    title = if (isWidgetPinned) "Add another widget" else "Add to home screen",
                    subtitle = "Place the frosted checklist on your launcher",
                    onClick = onPinWidget
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_mt_refresh,
                    title = "Sync widget",
                    subtitle = "Updates immediately on change · zero polling",
                    onClick = onForceSyncWidget
                )
            }
        }

        // Section 3: Appearance
        item(key = "appearance") {
            SettingsSection(title = "APPEARANCE") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ThemeMode.entries.size
                                ),
                                icon = {}
                            ) {
                                Text(mode.displayName, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsDivider()
                    SettingsToggleRow(
                        iconRes = R.drawable.ic_mt_palette,
                        title = "Dynamic color",
                        subtitle = "Match app accents to your wallpaper",
                        checked = settings.dynamicColor,
                        onCheckedChange = onToggleDynamicColor
                    )
                }

                if (!settings.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Accent color",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = settings.accentColor.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AccentColor.entries.forEach { accent ->
                                val selected = settings.accentColor == accent
                                val swatchColor = Color(if (isDark) accent.darkHex else accent.lightHex)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectAccentColor(accent) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_mt_check),
                                            contentDescription = accent.displayName,
                                            tint = if (isDark) Color(0xFF101218) else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: General
        item(key = "general") {
            SettingsSection(title = "GENERAL") {
                SettingsToggleRow(
                    iconRes = R.drawable.ic_mt_bell,
                    title = "Notifications",
                    subtitle = "No background service runs when disabled",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onToggleNotifications
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_mt_shield,
                    title = "Data & privacy",
                    subtitle = "Local-first storage · Keystore-encrypted keys",
                    onClick = { showPrivacyDialog = true }
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_mt_clear_all,
                    title = "Clear completed tasks",
                    subtitle = "Remove checked reminders from app and widget",
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showClearDialog = true }
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_mt_info,
                    title = "About MindTick",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} · Lightweight & battery-friendly",
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showApiKeyDialog) {
        val isGemini = settings.aiProvider == AiProvider.GEMINI
        var keyText by remember { mutableStateOf("") }
        var showPlain by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text(if (isGemini) "Gemini API key" else "OpenAI API key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = keyText,
                        onValueChange = { keyText = it },
                        label = { Text(if (isGemini) "AIza…" else "sk-…") },
                        singleLine = true,
                        visualTransformation = if (showPlain) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPlain = !showPlain }) {
                                Icon(
                                    painter = painterResource(
                                        if (showPlain) R.drawable.ic_mt_visibility_off else R.drawable.ic_mt_visibility
                                    ),
                                    contentDescription = "Toggle visibility",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Encrypted with Android Keystore (AES-256-GCM) and excluded from cloud backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isGemini) onSaveGeminiKey(keyText) else onSaveOpenAiKey(keyText)
                        showApiKeyDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (keyText.isBlank()) "Remove" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showApiKeyDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showModelDialog) {
        val isGemini = settings.aiProvider == AiProvider.GEMINI
        var modelText by remember { mutableStateOf(if (isGemini) settings.geminiModel else settings.openAiModel) }
        var baseUrlText by remember { mutableStateOf(settings.openAiBaseUrl) }

        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            title = { Text(if (isGemini) "Gemini model" else "OpenAI endpoint & model") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isGemini) {
                        OutlinedTextField(
                            value = baseUrlText,
                            onValueChange = { baseUrlText = it },
                            label = { Text("Base URL") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = modelText,
                        onValueChange = { modelText = it },
                        label = { Text("Model name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isGemini) {
                            onSaveGeminiModel(modelText)
                        } else {
                            onSaveOpenAiModel(modelText)
                            onSaveOpenAiBaseUrl(baseUrlText)
                        }
                        showModelDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showModelDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear completed tasks?") },
            text = { Text("This permanently deletes all completed reminders from your app and home screen widget.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearCompleted()
                }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Data & privacy") },
            text = {
                Text(
                    "All reminders and note history are stored locally on your device using Room SQLite. " +
                        "API keys are encrypted with Android Keystore and excluded from cloud backups. " +
                        "Text leaves your device only when you explicitly choose Gemini or OpenAI extraction."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Done") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("MindTick ${BuildConfig.VERSION_NAME}") },
            text = {
                Text(
                    "Native Android productivity app built with Kotlin, Jetpack Compose, Material 3, Jetpack Glance, and Room.\n\n" +
                        "Designed to stay lightweight with zero background services, zero periodic widget wakeups, and minimal battery usage."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier.border(
                    width = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp)
                )
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (titleColor == MaterialTheme.colorScheme.error) titleColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_mt_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 48.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}
