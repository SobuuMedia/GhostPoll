package com.sobuu.ghostpoll.features.createpoll

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.sobuu.ghostpoll.theme.LightBlue
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.add_languages
import ghostpoll.composeapp.generated.resources.answer_style
import ghostpoll.composeapp.generated.resources.app_name
import ghostpoll.composeapp.generated.resources.back
import ghostpoll.composeapp.generated.resources.cancel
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
import ghostpoll.composeapp.generated.resources.month_1
import ghostpoll.composeapp.generated.resources.month_10
import ghostpoll.composeapp.generated.resources.month_11
import ghostpoll.composeapp.generated.resources.month_12
import ghostpoll.composeapp.generated.resources.month_2
import ghostpoll.composeapp.generated.resources.month_3
import ghostpoll.composeapp.generated.resources.month_4
import ghostpoll.composeapp.generated.resources.month_5
import ghostpoll.composeapp.generated.resources.month_6
import ghostpoll.composeapp.generated.resources.month_7
import ghostpoll.composeapp.generated.resources.month_8
import ghostpoll.composeapp.generated.resources.month_9
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.multiple_choice_hint
import ghostpoll.composeapp.generated.resources.next
import ghostpoll.composeapp.generated.resources.option_placeholder
import ghostpoll.composeapp.generated.resources.picker_activation_date
import ghostpoll.composeapp.generated.resources.picker_activation_date_time
import ghostpoll.composeapp.generated.resources.picker_day
import ghostpoll.composeapp.generated.resources.picker_hour
import ghostpoll.composeapp.generated.resources.picker_minute
import ghostpoll.composeapp.generated.resources.picker_month
import ghostpoll.composeapp.generated.resources.picker_year
import ghostpoll.composeapp.generated.resources.poll_duration
import ghostpoll.composeapp.generated.resources.poll_duration_hint
import ghostpoll.composeapp.generated.resources.poll_language_hint
import ghostpoll.composeapp.generated.resources.release
import ghostpoll.composeapp.generated.resources.schedule
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.single_choice_hint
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

/** Minimum width at which the sidebar is shown as a fixed right panel. */
private val SIDEBAR_BREAKPOINT = 700.dp

// ---------------------------------------------------------------------------
// Date/time helpers
// ---------------------------------------------------------------------------

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    else -> 30
}

@Composable
private fun monthName(m: Int): String = when (m) {
    1 -> stringResource(Res.string.month_1)
    2 -> stringResource(Res.string.month_2)
    3 -> stringResource(Res.string.month_3)
    4 -> stringResource(Res.string.month_4)
    5 -> stringResource(Res.string.month_5)
    6 -> stringResource(Res.string.month_6)
    7 -> stringResource(Res.string.month_7)
    8 -> stringResource(Res.string.month_8)
    9 -> stringResource(Res.string.month_9)
    10 -> stringResource(Res.string.month_10)
    11 -> stringResource(Res.string.month_11)
    else -> stringResource(Res.string.month_12)
}

/**
 * A label + ‹ value › stepper row used inside the date/time picker card.
 */
@Composable
private fun PickerStepper(
    label: String,
    value: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.width(72.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPrev, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
                Text("‹", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                value,
                modifier = Modifier.widthIn(min = 96.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
            TextButton(onClick = onNext, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/**
 * Two-step date → time picker.
 *
 * Rendered as a plain Box overlay inside the composable tree — no Dialog or
 * Popup window layers, which are unreliable on CMP browser (WasmJS) targets.
 *
 * Step 0 — pick a date (month / day / year).
 * Step 1 — pick a time (hour / minute).
 * On "Schedule", [onConfirm] receives the combined Unix epoch milliseconds.
 */
@Composable
private fun ScheduleDateTimeOverlay(
    onDismiss: () -> Unit,
    onConfirm: (scheduledAtMs: Long) -> Unit
) {
    val tz = TimeZone.currentSystemDefault()
    val now = remember { Clock.System.now().toLocalDateTime(tz) }

    var step by remember { mutableStateOf(0) }
    var year by remember { mutableStateOf(now.year) }
    var month by remember { mutableStateOf(now.monthNumber) }
    var day by remember { mutableStateOf(now.dayOfMonth) }
    var hour by remember { mutableStateOf(now.hour) }
    var minute by remember { mutableStateOf((now.minute / 5) * 5) }

    // Clamp day when month or year changes
    LaunchedEffect(year, month) {
        val max = daysInMonth(year, month)
        if (day > max) day = max
    }

    // Full-screen scrim — clicking it closes the picker
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        // Wrapper Box consumes clicks so they don't reach the scrim
        Box(modifier = Modifier.clickable {}) {
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step == 0) {
                        // ── Step 0: Date ─────────────────────────────────
                        Text(
                            stringResource(Res.string.picker_activation_date),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            "${monthName(month)} ${day.toString().padStart(2, '0')}, $year",
                            style = MaterialTheme.typography.titleMedium
                        )
                        HorizontalDivider()

                        PickerStepper(
                            label = stringResource(Res.string.picker_month),
                            value = monthName(month),
                            onPrev = { month = if (month > 1) month - 1 else 12 },
                            onNext = { month = if (month < 12) month + 1 else 1 }
                        )
                        PickerStepper(
                            label = stringResource(Res.string.picker_day),
                            value = day.toString().padStart(2, '0'),
                            onPrev = { day = if (day > 1) day - 1 else daysInMonth(year, month) },
                            onNext = { day = if (day < daysInMonth(year, month)) day + 1 else 1 }
                        )
                        PickerStepper(
                            label = stringResource(Res.string.picker_year),
                            value = year.toString(),
                            onPrev = { if (year > now.year) year-- },
                            onNext = { if (year < now.year + 5) year++ }
                        )

                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) { Text(stringResource(Res.string.cancel)) }
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = { step = 1 },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) { Text(stringResource(Res.string.next)) }
                        }
                    } else {
                        // ── Step 1: Time ─────────────────────────────────
                        Text(
                            stringResource(Res.string.picker_activation_date_time),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            "${monthName(month)} ${day.toString().padStart(2, '0')}, $year" +
                                    "  ·  ${hour.toString().padStart(2, '0')}:${
                                        minute.toString().padStart(2, '0')
                                    }",
                            style = MaterialTheme.typography.titleMedium
                        )
                        HorizontalDivider()

                        PickerStepper(
                            label = stringResource(Res.string.picker_hour),
                            value = hour.toString().padStart(2, '0'),
                            onPrev = { hour = (hour + 23) % 24 },
                            onNext = { hour = (hour + 1) % 24 }
                        )
                        val minuteSteps = 60 / 5
                        PickerStepper(
                            label = stringResource(Res.string.picker_minute),
                            value = minute.toString().padStart(2, '0'),
                            onPrev = {
                                minute = ((minute / 5 + minuteSteps - 1) % minuteSteps) * 5
                            },
                            onNext = { minute = ((minute / 5 + 1) % minuteSteps) * 5 }
                        )

                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { step = 0 },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) { Text(stringResource(Res.string.back)) }
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = {
                                    val ldt = LocalDateTime(year, month, day, hour, minute)
                                    onConfirm(ldt.toInstant(tz).toEpochMilliseconds())
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) { Text(stringResource(Res.string.schedule)) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Create-poll screen.
 *
 * Layout adapts to available width:
 * - **≥ 700 dp** — horizontally-scrollable language columns with a fixed right sidebar.
 * - **< 700 dp**  — same content area, sidebar controls moved to a bottom action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollScreen(
    viewModel: CreatePollViewModel,
    onBack: () -> Unit,
    onPollCreated: () -> Unit
) {
    LaunchedEffect(viewModel.state.success) {
        if (viewModel.state.success) onPollCreated()
    }

    var showSchedulePicker by remember { mutableStateOf(false) }

    val fieldShape = RoundedCornerShape(50)
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
        unfocusedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        disabledContainerColor = Color.Gray
    )

    // Outer Box so the overlay can sit in front of the entire layout
    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= SIDEBAR_BREAKPOINT

            if (isWide) {
                WideLayout(
                    viewModel = viewModel,
                    onBack = onBack,
                    fieldShape = fieldShape,
                    fieldColors = fieldColors,
                    onScheduleClick = { showSchedulePicker = true }
                )
            } else {
                NarrowLayout(
                    viewModel = viewModel,
                    onBack = onBack,
                    fieldShape = fieldShape,
                    fieldColors = fieldColors,
                    onScheduleClick = { showSchedulePicker = true }
                )
            }
        }

        if (showSchedulePicker) {
            ScheduleDateTimeOverlay(
                onDismiss = { showSchedulePicker = false },
                onConfirm = { scheduledAtMs ->
                    showSchedulePicker = false
                    viewModel.schedule(scheduledAtMs)
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Layout variants
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WideLayout(
    viewModel: CreatePollViewModel,
    onBack: () -> Unit,
    fieldShape: RoundedCornerShape,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onScheduleClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.background)
        ) {
            TopBar(onBack = onBack)
            LanguageColumnsArea(viewModel, fieldShape, fieldColors, modifier = Modifier.weight(1f))
            BottomBar(viewModel)
        }
        Sidebar(viewModel = viewModel, onBack = onBack, onScheduleClick = onScheduleClick)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NarrowLayout(
    viewModel: CreatePollViewModel,
    onBack: () -> Unit,
    fieldShape: RoundedCornerShape,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onScheduleClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(onBack = onBack)

        Button(
            onClick = viewModel::addLanguage,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .pointerHoverIcon(PointerIcon.Hand),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = stringResource(Res.string.add_languages),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelSmall
            )
        }

        LanguageColumnsArea(viewModel, fieldShape, fieldColors, modifier = Modifier.weight(1f))
        BottomBar(viewModel)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(LightBlue)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val errorText = when (val err = viewModel.state.error) {
                is CreatePollError.FillTranslation -> stringResource(Res.string.error_fill_translation)
                is CreatePollError.FailedCreate -> err.message.ifBlank { stringResource(Res.string.error_failed_create) }
                null -> null
            }
            if (errorText != null) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SidebarButton(
                    text = stringResource(Res.string.schedule),
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    enabled = !viewModel.state.isLoading,
                    modifier = Modifier.weight(1f),
                    onClick = onScheduleClick
                )
                SidebarButton(
                    text = if (viewModel.state.isLoading) "..." else stringResource(Res.string.release),
                    containerColor = MaterialTheme.colorScheme.primary,
                    enabled = !viewModel.state.isLoading,
                    modifier = Modifier.weight(1f),
                    onClick = viewModel::release
                )
                SidebarButton(
                    text = stringResource(Res.string.cancel),
                    containerColor = MaterialTheme.colorScheme.error,
                    enabled = true,
                    modifier = Modifier.weight(1f),
                    onClick = onBack
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared sub-components
// ---------------------------------------------------------------------------

@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
        ) {
            Text(
                stringResource(Res.string.app_name),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageColumnsArea(
    viewModel: CreatePollViewModel,
    fieldShape: RoundedCornerShape,
    fieldColors: androidx.compose.material3.TextFieldColors,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    Row(
        modifier = modifier
            .horizontalScroll(hScroll)
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        viewModel.state.forms.forEachIndexed { index, form ->
            LanguageColumn(
                form = form,
                index = index,
                viewModel = viewModel,
                fieldShape = fieldShape,
                fieldColors = fieldColors
            )
        }
    }
}

@Composable
private fun BottomBar(viewModel: CreatePollViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(64.dp)
    ) {
        DurationPicker(viewModel)
        PollTypePicker(viewModel)
    }
}

@Composable
private fun Sidebar(
    viewModel: CreatePollViewModel,
    onBack: () -> Unit,
    onScheduleClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .fillMaxHeight()
            .background(LightBlue)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Button(
            onClick = viewModel::addLanguage,
            modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = stringResource(Res.string.add_languages),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val errorText = when (val err = viewModel.state.error) {
                is CreatePollError.FillTranslation -> stringResource(Res.string.error_fill_translation)
                is CreatePollError.FailedCreate -> err.message.ifBlank { stringResource(Res.string.error_failed_create) }
                null -> null
            }
            if (errorText != null) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            SidebarButton(
                text = stringResource(Res.string.schedule),
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                enabled = !viewModel.state.isLoading,
                onClick = onScheduleClick
            )
            SidebarButton(
                text = if (viewModel.state.isLoading) "..." else stringResource(Res.string.release),
                containerColor = MaterialTheme.colorScheme.primary,
                enabled = !viewModel.state.isLoading,
                onClick = viewModel::release
            )
            SidebarButton(
                text = stringResource(Res.string.cancel),
                containerColor = MaterialTheme.colorScheme.error,
                enabled = true,
                onClick = onBack
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageColumn(
    form: LanguageForm,
    index: Int,
    viewModel: CreatePollViewModel,
    fieldShape: RoundedCornerShape,
    fieldColors: androidx.compose.material3.TextFieldColors
) {
    Column(
        modifier = Modifier.width(360.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextField(
            value = form.question,
            onValueChange = { viewModel.onQuestionChanged(index, it) },
            modifier = Modifier.fillMaxWidth(),
            shape = fieldShape,
            colors = fieldColors,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.title_placeholder)) }
        )

        form.options.forEachIndexed { optIndex, option ->
            TextField(
                value = option,
                onValueChange = { viewModel.onOptionChanged(index, optIndex, it) },
                modifier = Modifier.fillMaxWidth(),
                shape = fieldShape,
                colors = fieldColors,
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.option_placeholder, optIndex + 1)) }
            )
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .pointerHoverIcon(PointerIcon.Hand),
            contentAlignment = Alignment.Center
        ) {
            TextButton(
                onClick = { viewModel.addOption(index) },
                modifier = Modifier.fillMaxSize()
            ) {
                Text("+", color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
        }

        Spacer(Modifier.height(8.dp))

        val currentLangName = languageName(form.language)

        // Language selector with flag
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier
                .widthIn(min = 180.dp)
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
                androidx.compose.foundation.Image(
                    painter = painterResource(languageFlag(form.language)),
                    contentDescription = currentLangName,
                    modifier = Modifier
                        .size(width = 28.dp, height = 20.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Text(
                    text = currentLangName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            }
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                viewModel.supportedLanguages.forEach { lang ->
                    val name = languageName(lang)
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(languageFlag(lang)),
                                    contentDescription = name,
                                    modifier = Modifier
                                        .size(width = 24.dp, height = 16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                                Text(name)
                            }
                        },
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        onClick = {
                            viewModel.onLanguageChanged(index, lang)
                            expanded = false
                        }
                    )
                }
            }
        }

        Text(
            text = stringResource(Res.string.poll_language_hint, currentLangName),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DurationPicker(viewModel: CreatePollViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val label = durationLabel(viewModel.state.duration)

    Column {
        Text(
            stringResource(Res.string.poll_duration),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Box {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (expanded) {
                Popup(
                    alignment = Alignment.TopStart,
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            )
                            .background(Color.White)
                            .padding(vertical = 4.dp)
                    ) {
                        viewModel.durationOptions.forEach { hours ->
                            TextButton(
                                onClick = {
                                    viewModel.onDurationChanged(hours)
                                    expanded = false
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Text(
                                    durationLabel(hours),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            stringResource(Res.string.poll_duration_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun PollTypePicker(viewModel: CreatePollViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val multipleChoiceStr = stringResource(Res.string.multiple_choice)
    val singleChoiceStr = stringResource(Res.string.single_choice)
    val options = listOf("multiple" to multipleChoiceStr, "single" to singleChoiceStr)
    val label = options.find { it.first == viewModel.state.pollType }?.second ?: multipleChoiceStr

    Column {
        Text(
            stringResource(Res.string.answer_style),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Box {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (expanded) {
                Popup(
                    alignment = Alignment.TopStart,
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            )
                            .background(Color.White)
                            .padding(vertical = 4.dp)
                    ) {
                        options.forEach { (value, optLabel) ->
                            TextButton(
                                onClick = {
                                    viewModel.onPollTypeChanged(value)
                                    expanded = false
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Text(optLabel, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        Text(
            if (viewModel.state.pollType == "single") stringResource(Res.string.single_choice_hint) else stringResource(
                Res.string.multiple_choice_hint
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun SidebarButton(
    text: String,
    containerColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor)
    ) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
}
