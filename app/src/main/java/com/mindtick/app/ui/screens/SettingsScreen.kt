package com.mindtick.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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
    onToggleShowCompletedWidget: (Boolean) -> Unit,
    onToggleShowDueDatesWidget: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    onForceSyncWidget: () -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var geminiKeyInput by remember { mutableStateOf("") }
    var openAiKeyInput by remember { mutableStateOf("") }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showOpenAiKey by remember { mutableStateOf(false) }
    var geminiModelInput by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var openAiModelInput by remember(settings.openAiModel) { mutableStateOf(settings.openAiModel) }
    var openAiBaseUrlInput by remember(settings.openAiBaseUrl) { mutableStateOf(settings.openAiBaseUrl) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // AI Engine Card
        item(key = "ai_section") {
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "AI Text Analysis"
            ) {
                Text(
                    text = "Choose how MindTick converts pasted notes into reminders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = settings.aiProvider == provider,
                            onClick = { onSelectProvider(provider) },
                            label = {
                                Text(
                                    when (provider) {
                                        AiProvider.GEMINI -> "Gemini"
                                        AiProvider.OPENAI -> "OpenAI"
                                        AiProvider.ON_DEVICE -> "On-Device"
                                    }
                                )
                            },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }

                when (settings.aiProvider) {
                    AiProvider.GEMINI -> {
                        OutlinedTextField(
                            value = geminiKeyInput,
                            onValueChange = { geminiKeyInput = it },
                            label = {
                                Text(if (settings.hasGeminiKey) "Gemini API Key ($geminiKeyHint)" else "Gemini API Key")
                            },
                            placeholder = { Text("Paste AIza… key") },
                            singleLine = true,
                            visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                    Icon(
                                        imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = geminiModelInput,
                            onValueChange = { geminiModelInput = it },
                            label = { Text("Model") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (geminiKeyInput.isNotBlank()) {
                                        onSaveGeminiKey(geminiKeyInput)
                                        geminiKeyInput = ""
                                    }
                                    onSaveGeminiModel(geminiModelInput)
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Save Gemini")
                            }
                            if (settings.hasGeminiKey) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveGeminiKey("")
                                        geminiKeyInput = ""
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Remove key")
                                }
                            }
                        }
                    }

                    AiProvider.OPENAI -> {
                        OutlinedTextField(
                            value = openAiKeyInput,
                            onValueChange = { openAiKeyInput = it },
                            label = {
                                Text(if (settings.hasOpenAiKey) "API Key ($openAiKeyHint)" else "API Key")
                            },
                            placeholder = { Text("Paste sk-… key") },
                            singleLine = true,
                            visualTransformation = if (showOpenAiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOpenAiKey = !showOpenAiKey }) {
                                    Icon(
                                        imageVector = if (showOpenAiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openAiBaseUrlInput,
                            onValueChange = { openAiBaseUrlInput = it },
                            label = { Text("Base URL") },
                            placeholder = { Text("https://api.openai.com/v1") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openAiModelInput,
                            onValueChange = { openAiModelInput = it },
                            label = { Text("Model") },
                            placeholder = { Text("gpt-4o-mini") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (openAiKeyInput.isNotBlank()) {
                                        onSaveOpenAiKey(openAiKeyInput)
                                        openAiKeyInput = ""
                                    }
                                    onSaveOpenAiModel(openAiModelInput)
                                    onSaveOpenAiBaseUrl(openAiBaseUrlInput)
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Save OpenAI")
                            }
                            if (settings.hasOpenAiKey) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveOpenAiKey("")
                                        openAiKeyInput = ""
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Remove key")
                                }
                            }
                        }
                    }

                    AiProvider.ON_DEVICE -> {
                        Text(
                            text = "Runs completely offline on your phone — zero API key required. Great for fast lists, errands, chat messages, and dates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (settings.aiProvider != AiProvider.ON_DEVICE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Encrypted with Android Keystore & excluded from cloud backups.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    title = "Auto-analyze notes",
                    subtitle = "Automatically extract reminders when you paste or pause typing",
                    checked = settings.autoAnalyze,
                    onCheckedChange = onToggleAutoAnalyze
                )
            }
        }

        // Home Screen Widget Card
        item(key = "widget_section") {
            SettingsCard(
                icon = Icons.Rounded.Widgets,
                title = "Home Screen Widget"
            ) {
                SettingsSwitchRow(
                    title = "Show completed tasks",
                    subtitle = "Keep checked reminders visible with checkmark & strikethrough",
                    checked = settings.showCompletedInWidget,
                    onCheckedChange = onToggleShowCompletedWidget
                )
                SettingsSwitchRow(
                    title = "Show due dates",
                    subtitle = "Display date & time labels on medium and large widgets",
                    checked = settings.showDueDatesInWidget,
                    onCheckedChange = onToggleShowDueDatesWidget
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPinWidget,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isWidgetPinned) "Add another widget" else "Pin to Home Screen")
                    }
                    OutlinedButton(
                        onClick = onForceSyncWidget,
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync")
                    }
                }
            }
        }

        // Appearance Card
        item(key = "theme_section") {
            SettingsCard(
                icon = Icons.Rounded.Palette,
                title = "Appearance"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(mode.displayName) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsSwitchRow(
                        title = "Material You dynamic colors",
                        subtitle = "Match app accents to your Android wallpaper palette",
                        checked = settings.dynamicColor,
                        onCheckedChange = onToggleDynamicColor
                    )
                }
            }
        }

        // Storage Card
        item(key = "data_section") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clear completed tasks",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "All reminders are persisted locally in Room database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onClearCompleted,
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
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
