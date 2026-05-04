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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconAdd
import com.sobuu.ghostpoll.ui.IconEye
import com.sobuu.ghostpoll.ui.IconGlobe
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.add_language
import ghostpoll.composeapp.generated.resources.add_option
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
import ghostpoll.composeapp.generated.resources.languages_section
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.multiple_choice_hint
import ghostpoll.composeapp.generated.resources.option_placeholder
import ghostpoll.composeapp.generated.resources.poll_duration
import ghostpoll.composeapp.generated.resources.poll_duration_hint
import ghostpoll.composeapp.generated.resources.preview
import ghostpoll.composeapp.generated.resources.publish_now
import ghostpoll.composeapp.generated.resources.publish_section
import ghostpoll.composeapp.generated.resources.question_label
import ghostpoll.composeapp.generated.resources.release
import ghostpoll.composeapp.generated.resources.save_draft
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.single_choice_hint
import ghostpoll.composeapp.generated.resources.title_placeholder
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
        is CreatePollError.FailedCreate -> err.message.ifBlank { stringResource(Res.string.error_failed_create) }
        null -> null
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AppHeader(
            title = stringResource(Res.string.create_poll_title),
            subtitle = stringResource(Res.string.create_poll_subtitle),
            onMenuClick = onMenuClick.takeIf { !isWide }
        ) {
            TextButton(onClick = onBack) {
                Text(
                    stringResource(Res.string.cancel),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            OutlinedButton(
                onClick = { },
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Text(
                    stringResource(Res.string.save_draft),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Button(
                onClick = viewModel::release,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = !viewModel.state.isLoading
            ) {
                Icon(IconGlobe, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (viewModel.state.isLoading) "..." else stringResource(Res.string.release))
            }
        }

        Row(modifier = Modifier.fillMaxSize().padding(24.dp)) {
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
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { viewModel.addLanguage() }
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
                            placeholder = { Text(stringResource(Res.string.title_placeholder)) }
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
                                        .clip(RoundedCornerShape(2.dp))
                                )
                                Text(
                                    text = languageName(activeForm.language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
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
                                                    ).clip(RoundedCornerShape(2.dp))
                                                )
                                                Text(languageName(lang))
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

                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    AppCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = stringResource(Res.string.poll_duration).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = durationLabel(viewModel.state.duration),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(Res.string.poll_duration_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    AppCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = stringResource(Res.string.answer_style).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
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
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(text = typeLabel, style = MaterialTheme.typography.bodyMedium)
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
                                enabled = !viewModel.state.isLoading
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
                                onClick = { },
                                modifier = Modifier.fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            ) {
                                Icon(
                                    IconEye,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(Res.string.preview),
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
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                    Text(
                                        languageName(form.language),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            TextButton(
                                onClick = viewModel::addLanguage,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(
                                    IconAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    stringResource(Res.string.add_language),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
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
            modifier = Modifier.size(width = 18.dp, height = 12.dp).clip(RoundedCornerShape(2.dp))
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
