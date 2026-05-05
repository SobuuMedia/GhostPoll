package com.sobuu.ghostpoll.features.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.IS_DEV_MODE
import com.sobuu.ghostpoll.reloadPage
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.api_key_copied
import ghostpoll.composeapp.generated.resources.api_key_copy
import ghostpoll.composeapp.generated.resources.api_key_rotate
import ghostpoll.composeapp.generated.resources.api_key_rotate_confirm
import ghostpoll.composeapp.generated.resources.api_key_rotate_title
import ghostpoll.composeapp.generated.resources.cancel
import ghostpoll.composeapp.generated.resources.dev_options
import ghostpoll.composeapp.generated.resources.dev_options_label
import ghostpoll.composeapp.generated.resources.duration_1d
import ghostpoll.composeapp.generated.resources.duration_1h
import ghostpoll.composeapp.generated.resources.duration_1w
import ghostpoll.composeapp.generated.resources.duration_3d
import ghostpoll.composeapp.generated.resources.duration_6h
import ghostpoll.composeapp.generated.resources.error_load_api_key
import ghostpoll.composeapp.generated.resources.error_rotate_api_key
import ghostpoll.composeapp.generated.resources.flag_ar
import ghostpoll.composeapp.generated.resources.flag_de
import ghostpoll.composeapp.generated.resources.flag_en
import ghostpoll.composeapp.generated.resources.flag_es
import ghostpoll.composeapp.generated.resources.flag_fr
import ghostpoll.composeapp.generated.resources.flag_hi
import ghostpoll.composeapp.generated.resources.flag_it
import ghostpoll.composeapp.generated.resources.flag_ja
import ghostpoll.composeapp.generated.resources.flag_ko
import ghostpoll.composeapp.generated.resources.flag_pt
import ghostpoll.composeapp.generated.resources.flag_zh
import ghostpoll.composeapp.generated.resources.lang_ar
import ghostpoll.composeapp.generated.resources.lang_de
import ghostpoll.composeapp.generated.resources.lang_en
import ghostpoll.composeapp.generated.resources.lang_es
import ghostpoll.composeapp.generated.resources.lang_fr
import ghostpoll.composeapp.generated.resources.lang_hi
import ghostpoll.composeapp.generated.resources.lang_it
import ghostpoll.composeapp.generated.resources.lang_ja
import ghostpoll.composeapp.generated.resources.lang_ko
import ghostpoll.composeapp.generated.resources.lang_pt
import ghostpoll.composeapp.generated.resources.lang_zh
import ghostpoll.composeapp.generated.resources.loading
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.rotate
import ghostpoll.composeapp.generated.resources.settings
import ghostpoll.composeapp.generated.resources.settings_api_key
import ghostpoll.composeapp.generated.resources.settings_api_key_hint
import ghostpoll.composeapp.generated.resources.settings_appearance
import ghostpoll.composeapp.generated.resources.settings_compact_mode
import ghostpoll.composeapp.generated.resources.settings_compact_mode_hint
import ghostpoll.composeapp.generated.resources.settings_dark_mode
import ghostpoll.composeapp.generated.resources.settings_dark_mode_hint
import ghostpoll.composeapp.generated.resources.settings_default_answer_type
import ghostpoll.composeapp.generated.resources.settings_default_answer_type_hint
import ghostpoll.composeapp.generated.resources.settings_default_duration
import ghostpoll.composeapp.generated.resources.settings_default_duration_hint
import ghostpoll.composeapp.generated.resources.settings_language
import ghostpoll.composeapp.generated.resources.settings_language_hint
import ghostpoll.composeapp.generated.resources.settings_poll_defaults
import ghostpoll.composeapp.generated.resources.settings_poll_defaults_hint
import ghostpoll.composeapp.generated.resources.settings_subtitle
import ghostpoll.composeapp.generated.resources.simulation_mode
import ghostpoll.composeapp.generated.resources.simulation_mode_hint
import ghostpoll.composeapp.generated.resources.single_choice
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun durationLabel(hours: Int): String = when (hours) {
    1 -> stringResource(Res.string.duration_1h)
    6 -> stringResource(Res.string.duration_6h)
    24 -> stringResource(Res.string.duration_1d)
    72 -> stringResource(Res.string.duration_3d)
    168 -> stringResource(Res.string.duration_1w)
    else -> "$hours h"
}

private data class Language(val code: String, val flagRes: DrawableResource)

@Composable
private fun languageName(code: String): String = when (code) {
    "es" -> stringResource(Res.string.lang_es)
    "fr" -> stringResource(Res.string.lang_fr)
    "de" -> stringResource(Res.string.lang_de)
    "pt" -> stringResource(Res.string.lang_pt)
    "it" -> stringResource(Res.string.lang_it)
    "zh" -> stringResource(Res.string.lang_zh)
    "ja" -> stringResource(Res.string.lang_ja)
    "ko" -> stringResource(Res.string.lang_ko)
    "ar" -> stringResource(Res.string.lang_ar)
    "hi" -> stringResource(Res.string.lang_hi)
    else -> stringResource(Res.string.lang_en)
}

private val languages = listOf(
    Language("en", Res.drawable.flag_en),
    Language("es", Res.drawable.flag_es),
    Language("fr", Res.drawable.flag_fr),
    Language("de", Res.drawable.flag_de),
    Language("it", Res.drawable.flag_it),
    Language("pt", Res.drawable.flag_pt),
    Language("ar", Res.drawable.flag_ar),
    Language("hi", Res.drawable.flag_hi),
    Language("ja", Res.drawable.flag_ja),
    Language("zh", Res.drawable.flag_zh),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        AppHeader(
            title = stringResource(Res.string.settings),
            subtitle = stringResource(Res.string.settings_subtitle),
            onMenuClick = onMenuClick.takeIf { !isWide }
        )

        var showRotateDialog by remember { mutableStateOf(false) }
        var copied by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            viewModel.loadApiKey()
        }

        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Language card
            AppCard {
                Text(
                    text = stringResource(Res.string.settings_language),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Text(
                    text = stringResource(Res.string.settings_language_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    languages.forEach { lang ->
                        LanguageChip(
                            code = lang.code,
                            isSelected = lang.code == viewModel.locale,
                            onClick = {
                                viewModel.changeLocale(lang.code)
                                reloadPage()
                            }
                        )
                    }
                }
            }

            // Appearance card
            AppCard {
                Text(
                    text = stringResource(Res.string.settings_appearance),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                ToggleRow(
                    title = stringResource(Res.string.settings_dark_mode),
                    subtitle = stringResource(Res.string.settings_dark_mode_hint),
                    checked = viewModel.isDarkMode,
                    onCheckedChange = viewModel::setDarkMode
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = stringResource(Res.string.settings_compact_mode),
                    subtitle = stringResource(Res.string.settings_compact_mode_hint),
                    checked = false,
                    onCheckedChange = {}
                )
            }

            // Poll defaults card
            AppCard {
                Text(
                    text = stringResource(Res.string.settings_poll_defaults),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = stringResource(Res.string.settings_poll_defaults_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                // Duration dropdown
                var durationExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = durationExpanded,
                    onExpandedChange = { durationExpanded = it }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { durationExpanded = true }
                            .pointerHoverIcon(PointerIcon.Hand)
                            .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_default_duration),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(Res.string.settings_default_duration_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = durationLabel(viewModel.defaultDuration),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    ExposedDropdownMenu(
                        expanded = durationExpanded,
                        onDismissRequest = { durationExpanded = false }
                    ) {
                        listOf(1, 6, 24, 72, 168).forEach { hours ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        durationLabel(hours),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                },
                                onClick = {
                                    viewModel.setDefaultDuration(hours)
                                    durationExpanded = false
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))
                // Answer type dropdown
                var typeExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { typeExpanded = true }
                            .pointerHoverIcon(PointerIcon.Hand)
                            .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_default_answer_type),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(Res.string.settings_default_answer_type_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            val typeLabel = if (viewModel.defaultPollType == "single")
                                stringResource(Res.string.single_choice)
                            else stringResource(Res.string.multiple_choice)
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        listOf(
                            "single" to Res.string.single_choice,
                            "multiple" to Res.string.multiple_choice
                        ).forEach { (type, labelRes) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(labelRes),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                },
                                onClick = {
                                    viewModel.setDefaultPollType(type)
                                    typeExpanded = false
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            )
                        }
                    }
                }
            }

            // API Key card
            AppCard {
                Text(
                    text = stringResource(Res.string.settings_api_key),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = stringResource(Res.string.settings_api_key_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                when {
                    viewModel.isLoadingKey -> {
                        Text(
                            text = stringResource(Res.string.loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    viewModel.keyError != null -> {
                        Text(
                            text = stringResource(
                                if (viewModel.keyError is ApiKeyError.Load) Res.string.error_load_api_key
                                else Res.string.error_rotate_api_key
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    viewModel.apiKey != null -> {
                        val key = viewModel.apiKey!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${key.take(8)}…${key.takeLast(8)}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            // Copy to clipboard would need platform-specific impl
                                            copied = true
                                        }
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (copied) stringResource(Res.string.api_key_copied)
                                        else stringResource(Res.string.api_key_copy),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { showRotateDialog = true }
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.api_key_rotate),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (IS_DEV_MODE) {
                AppCard {
                    val amber = Color(0xFFF59E0B)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(amber)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                stringResource(Res.string.dev_options_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "  ${stringResource(Res.string.dev_options)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ToggleRow(
                        title = stringResource(Res.string.simulation_mode),
                        subtitle = stringResource(Res.string.simulation_mode_hint),
                        checked = viewModel.isSimulationEnabled,
                        onCheckedChange = viewModel::setSimulationEnabled
                    )
                }
            }
        }

        if (showRotateDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showRotateDialog = false },
                title = {
                    Text(
                        stringResource(Res.string.api_key_rotate_title),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                text = {
                    Text(
                        stringResource(Res.string.api_key_rotate_confirm),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.rotateApiKey()
                            showRotateDialog = false
                            copied = false
                        }
                    ) {
                        Text(
                            stringResource(Res.string.rotate),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRotateDialog = false }) {
                        Text(
                            stringResource(Res.string.cancel),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun LanguageChip(code: String, isSelected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) primary.copy(alpha = 0.1f) else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = 0.2f
                ),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(
                when (code) {
                    "es" -> Res.drawable.flag_es
                    "fr" -> Res.drawable.flag_fr
                    "de" -> Res.drawable.flag_de
                    "pt" -> Res.drawable.flag_pt
                    "it" -> Res.drawable.flag_it
                    "zh" -> Res.drawable.flag_zh
                    "ja" -> Res.drawable.flag_ja
                    "ko" -> Res.drawable.flag_ko
                    "ar" -> Res.drawable.flag_ar
                    "hi" -> Res.drawable.flag_hi
                    else -> Res.drawable.flag_en
                }
            ),
            contentDescription = null,
            modifier = Modifier.size(width = 20.dp, height = 14.dp).clip(RoundedCornerShape(2.dp))
        )
        Text(
            text = languageName(code),
            style = MaterialTheme.typography.bodySmall,
            color = if (isSelected) primary else MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
        )
    }
}

@Composable
private fun DefaultOptionRow(title: String, subtitle: String?, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
