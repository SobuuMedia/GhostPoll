package com.sobuu.ghostpoll.features.createpoll

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconAdd
import com.sobuu.ghostpoll.ui.IconEdit
import com.sobuu.ghostpoll.ui.IconGlobe
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.add_language
import ghostpoll.composeapp.generated.resources.add_option
import ghostpoll.composeapp.generated.resources.allow_other_hint
import ghostpoll.composeapp.generated.resources.allow_other_label
import ghostpoll.composeapp.generated.resources.answer_options_label
import ghostpoll.composeapp.generated.resources.answer_style
import ghostpoll.composeapp.generated.resources.base_label
import ghostpoll.composeapp.generated.resources.base_language_hint
import ghostpoll.composeapp.generated.resources.cancel
import ghostpoll.composeapp.generated.resources.create_poll_subtitle
import ghostpoll.composeapp.generated.resources.create_poll_title
import ghostpoll.composeapp.generated.resources.duration_1d
import ghostpoll.composeapp.generated.resources.duration_1h
import ghostpoll.composeapp.generated.resources.duration_1w
import ghostpoll.composeapp.generated.resources.duration_3d
import ghostpoll.composeapp.generated.resources.duration_6h
import ghostpoll.composeapp.generated.resources.error_failed_create
import ghostpoll.composeapp.generated.resources.error_fill_translation
import ghostpoll.composeapp.generated.resources.error_no_apps_available
import ghostpoll.composeapp.generated.resources.error_select_app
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
import ghostpoll.composeapp.generated.resources.got_it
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
import ghostpoll.composeapp.generated.resources.languages_section
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.multiple_choice_hint
import ghostpoll.composeapp.generated.resources.option_placeholder
import ghostpoll.composeapp.generated.resources.other
import ghostpoll.composeapp.generated.resources.other_field_info
import ghostpoll.composeapp.generated.resources.other_field_info_title
import ghostpoll.composeapp.generated.resources.picker_activation_date_time
import ghostpoll.composeapp.generated.resources.picker_day
import ghostpoll.composeapp.generated.resources.picker_hour
import ghostpoll.composeapp.generated.resources.picker_minute
import ghostpoll.composeapp.generated.resources.picker_month
import ghostpoll.composeapp.generated.resources.picker_year
import ghostpoll.composeapp.generated.resources.poll_duration
import ghostpoll.composeapp.generated.resources.poll_duration_hint
import ghostpoll.composeapp.generated.resources.publish_now
import ghostpoll.composeapp.generated.resources.publish_section
import ghostpoll.composeapp.generated.resources.question_label
import ghostpoll.composeapp.generated.resources.schedule
import ghostpoll.composeapp.generated.resources.select_app_placeholder
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.single_choice_hint
import ghostpoll.composeapp.generated.resources.target_app
import ghostpoll.composeapp.generated.resources.target_app_hint
import ghostpoll.composeapp.generated.resources.title_placeholder
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private fun languageFlag(lang: String): DrawableResource = when (lang) {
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

@Composable
private fun durationLabel(hours: Int): String = when (hours) {
    1 -> stringResource(Res.string.duration_1h)
    6 -> stringResource(Res.string.duration_6h)
    24 -> stringResource(Res.string.duration_1d)
    72 -> stringResource(Res.string.duration_3d)
    168 -> stringResource(Res.string.duration_1w)
    else -> "$hours h"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollScreen(
    viewModel: CreatePollViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onBack: () -> Unit,
    onPollCreated: () -> Unit
) {
    LaunchedEffect(viewModel.state.success) {
        if (viewModel.state.success) onPollCreated()
    }

    var activeTab by remember { mutableStateOf(0) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    val fieldShape = RoundedCornerShape(10.dp)
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        disabledContainerColor = Color.Gray,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    val errorText = when (val err = viewModel.state.error) {
        is CreatePollError.FillTranslation -> stringResource(Res.string.error_fill_translation)
        is CreatePollError.SelectApp -> stringResource(Res.string.error_select_app)
        is CreatePollError.NoAppsAvailable -> stringResource(Res.string.error_no_apps_available)
        is CreatePollError.FailedCreate -> err.message.ifBlank { stringResource(Res.string.error_failed_create) }
        null -> null
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AppHeader(
            title = stringResource(Res.string.create_poll_title),
            subtitle = stringResource(Res.string.create_poll_subtitle),
            onMenuClick = onMenuClick.takeIf { !isWide }
        )

        Row(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    viewModel.state.forms.forEachIndexed { index, form ->
                        val isActive = index == activeTab
                        LanguageTab(
                            code = form.language,
                            isBase = index == 0,
                            isActive = isActive,
                            onClick = { activeTab = index }
                        )
                    }
                    val availableLanguages = viewModel.availableLanguages
                    if (availableLanguages.isNotEmpty()) {
                        var langMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable { langMenuExpanded = true }
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        IconAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        stringResource(Res.string.add_language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = langMenuExpanded,
                                onDismissRequest = { langMenuExpanded = false }
                            ) {
                                availableLanguages.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(languageFlag(lang)),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(
                                                        width = 20.dp,
                                                        height = 14.dp
                                                    ).clip(RoundedCornerShape(2.dp)),
                                                    contentScale = ContentScale.FillBounds
                                                )
                                                Text(
                                                    languageName(lang),
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        onClick = {
                                            viewModel.addLanguage(lang)
                                            langMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                AppCard {
                    val activeForm = viewModel.state.forms.getOrNull(activeTab)
                    if (activeForm != null) {
                        if (activeTab == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.base_language_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        Text(
                            text = stringResource(Res.string.question_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextField(
                            value = activeForm.question,
                            onValueChange = { viewModel.onQuestionChanged(activeTab, it) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = fieldShape,
                            colors = fieldColors,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    stringResource(Res.string.title_placeholder),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = stringResource(Res.string.answer_options_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        activeForm.options.forEachIndexed { optIndex, option ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${optIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextField(
                                    value = option,
                                    onValueChange = {
                                        viewModel.onOptionChanged(
                                            activeTab,
                                            optIndex,
                                            it
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            stringResource(
                                                Res.string.option_placeholder,
                                                optIndex + 1
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.5f
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        TextButton(
                            onClick = { viewModel.addOption(activeTab) },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(
                                IconAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(Res.string.add_option),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Editable "Other" write-in option, pinned at the bottom of the list
                        // when the write-in toggle is on. Blank falls back to a localized "Other".
                        if (viewModel.state.allowOther) {
                            var showOtherInfo by remember { mutableStateOf(false) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            ) {
                                // Tapping the badge opens a dialog explaining the write-in field.
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                        .clickable { showOtherInfo = true }
                                        .pointerHoverIcon(PointerIcon.Hand),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        IconEdit,
                                        contentDescription = stringResource(Res.string.other_field_info_title),
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextField(
                                    value = activeForm.otherLabel,
                                    onValueChange = {
                                        viewModel.onOtherLabelChanged(activeTab, it)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            stringResource(Res.string.other),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.5f
                                            )
                                        )
                                    }
                                )
                            }
                            if (showOtherInfo) {
                                androidx.compose.material3.AlertDialog(
                                    onDismissRequest = { showOtherInfo = false },
                                    title = {
                                        Text(
                                            stringResource(Res.string.other_field_info_title),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    },
                                    text = {
                                        Text(
                                            stringResource(Res.string.other_field_info),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(
                                            onClick = { showOtherInfo = false },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                        ) {
                                            Text(
                                                stringResource(Res.string.got_it),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            modifier = Modifier.widthIn(min = 200.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Row(
                                modifier = Modifier
                                    .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(languageFlag(activeForm.language)),
                                    contentDescription = null,
                                    modifier = Modifier.size(width = 24.dp, height = 16.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    contentScale = ContentScale.FillBounds
                                )
                                Text(
                                    text = languageName(activeForm.language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = if (expanded) "▲" else "▼",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }) {
                                viewModel.supportedLanguages.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(languageFlag(lang)),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(
                                                        width = 20.dp,
                                                        height = 14.dp
                                                    ).clip(RoundedCornerShape(2.dp)),
                                                    contentScale = ContentScale.FillBounds
                                                )
                                                Text(
                                                    languageName(lang),
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        onClick = {
                                            viewModel.onLanguageChanged(activeTab, lang)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // App selector — a poll must belong to exactly one app so only that
                // app receives it. Required: the Release/Schedule actions stay disabled
                // until an app is chosen.
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(Res.string.target_app).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        var appExpanded by remember { mutableStateOf(false) }
                        val selectedApp =
                            viewModel.state.apps.firstOrNull { it.id == viewModel.state.appId }
                        ExposedDropdownMenuBox(
                            expanded = appExpanded,
                            onExpandedChange = { appExpanded = it }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { appExpanded = true }
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = selectedApp?.name
                                        ?: stringResource(Res.string.select_app_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selectedApp != null) MaterialTheme.colorScheme.onBackground
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ExposedDropdownMenu(
                                expanded = appExpanded,
                                onDismissRequest = { appExpanded = false }
                            ) {
                                viewModel.state.apps.forEach { appOption ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                appOption.name,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        },
                                        onClick = {
                                            viewModel.onAppChanged(appOption.id)
                                            appExpanded = false
                                        },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (viewModel.state.apps.isEmpty())
                                stringResource(Res.string.error_no_apps_available)
                            else stringResource(Res.string.target_app_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    // Duration dropdown
                    AppCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = stringResource(Res.string.poll_duration).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            var durationExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = durationExpanded,
                                onExpandedChange = { durationExpanded = it }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { durationExpanded = true }
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = durationLabel(viewModel.state.duration),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                ExposedDropdownMenu(
                                    expanded = durationExpanded,
                                    onDismissRequest = { durationExpanded = false }
                                ) {
                                    viewModel.durationOptions.forEach { hours ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    durationLabel(hours),
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            },
                                            onClick = {
                                                viewModel.onDurationChanged(hours)
                                                durationExpanded = false
                                            },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(Res.string.poll_duration_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    // Answer type dropdown
                    AppCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = stringResource(Res.string.answer_style).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            var typeExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = typeExpanded,
                                onExpandedChange = { typeExpanded = it }
                            ) {
                                val typeLabel =
                                    if (viewModel.state.pollType == "single") stringResource(Res.string.single_choice)
                                    else stringResource(Res.string.multiple_choice)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { typeExpanded = true }
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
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
                                                viewModel.onPollTypeChanged(type)
                                                typeExpanded = false
                                            },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (viewModel.state.pollType == "single") stringResource(Res.string.single_choice_hint)
                                else stringResource(Res.string.multiple_choice_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Write-in ("Other") toggle — adds a free-text option for respondents.
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.allow_other_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(Res.string.allow_other_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Switch(
                            checked = viewModel.state.allowOther,
                            onCheckedChange = { viewModel.onAllowOtherChanged(it) },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        )
                    }
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (isWide) {
                Spacer(modifier = Modifier.width(24.dp))
                Column(modifier = Modifier.width(240.dp)) {
                    AppCard {
                        Text(
                            text = stringResource(Res.string.publish_section),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = viewModel::release,
                                modifier = Modifier.fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                enabled = viewModel.state.appId != null && !viewModel.state.isLoading
                            ) {
                                Icon(
                                    IconGlobe,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(Res.string.publish_now))
                            }
                            OutlinedButton(
                                onClick = { showScheduleDialog = true },
                                modifier = Modifier.fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                ),
                                enabled = viewModel.state.appId != null && !viewModel.state.isLoading
                            ) {
                                Text(
                                    stringResource(Res.string.schedule),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Button(
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(Res.string.cancel))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AppCard {
                        Text(
                            text = stringResource(Res.string.languages_section),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.state.forms.forEach { form ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(languageFlag(form.language)),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 20.dp, height = 14.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        contentScale = ContentScale.FillBounds
                                    )
                                    Text(
                                        languageName(form.language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showScheduleDialog) {
            ScheduleDialog(
                onConfirm = { timestamp ->
                    viewModel.schedule(timestamp)
                    showScheduleDialog = false
                },
                onDismiss = { showScheduleDialog = false }
            )
        }
    }
}

@Composable
private fun ScheduleDialog(
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val now = Clock.System.now()
    val localNow = now.toLocalDateTime(TimeZone.currentSystemDefault())

    var year by remember { mutableStateOf(localNow.year.toString()) }
    var month by remember { mutableStateOf(localNow.monthNumber.toString()) }
    var day by remember { mutableStateOf(localNow.dayOfMonth.toString()) }
    var hour by remember { mutableStateOf(localNow.hour.toString()) }
    var minute by remember { mutableStateOf(localNow.minute.toString()) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.picker_activation_date_time),
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.picker_month),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = month,
                            onValueChange = { month = it.filter { c -> c.isDigit() } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.picker_day),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = day,
                            onValueChange = { day = it.filter { c -> c.isDigit() } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.picker_year),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = year,
                            onValueChange = { year = it.filter { c -> c.isDigit() } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.picker_hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = hour,
                            onValueChange = { hour = it.filter { c -> c.isDigit() } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.picker_minute),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = minute,
                            onValueChange = { minute = it.filter { c -> c.isDigit() } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.4f
                                ),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val y = year.toIntOrNull() ?: localNow.year
                    val m = month.toIntOrNull() ?: localNow.monthNumber
                    val d = day.toIntOrNull() ?: localNow.dayOfMonth
                    val h = hour.toIntOrNull() ?: localNow.hour
                    val min = minute.toIntOrNull() ?: localNow.minute
                    try {
                        val dateTime = LocalDateTime(y, m, d, h, min)
                        val instant = dateTime.toInstant(TimeZone.currentSystemDefault())
                        onConfirm(instant.toEpochMilliseconds())
                    } catch (_: Exception) {
                        // Invalid date — dismiss without scheduling
                        onDismiss()
                    }
                }
            ) {
                Text(
                    stringResource(Res.string.schedule),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(Res.string.cancel),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    )
}

@Composable
private fun LanguageTab(
    code: String,
    isBase: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isActive) primary.copy(alpha = 0.1f) else Color.Transparent)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = 0.25f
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
            painter = painterResource(languageFlag(code)),
            contentDescription = null,
            modifier = Modifier.size(width = 18.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)),
            contentScale = ContentScale.FillBounds
        )
        Text(
            text = languageName(code),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal),
            color = if (isActive) primary else MaterialTheme.colorScheme.onBackground
        )
        if (isBase) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(primary.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(Res.string.base_label),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = primary
                )
            }
        }
    }
}
