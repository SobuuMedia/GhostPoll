package com.sobuu.ghostpoll.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.sobuu.ghostpoll.Poll
import com.sobuu.ghostpoll.PollResults
import com.sobuu.ghostpoll.features.login.LoginState
import com.sobuu.ghostpoll.ui.IconArchive
import com.sobuu.ghostpoll.ui.IconArrowBack
import com.sobuu.ghostpoll.ui.IconArrowForward
import com.sobuu.ghostpoll.ui.IconPeople
import com.sobuu.ghostpoll.ui.IconSettings
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.active_polls
import ghostpoll.composeapp.generated.resources.app_name
import ghostpoll.composeapp.generated.resources.archive
import ghostpoll.composeapp.generated.resources.archived_polls
import ghostpoll.composeapp.generated.resources.error_failed_load
import ghostpoll.composeapp.generated.resources.finished_polls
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
import ghostpoll.composeapp.generated.resources.logout
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.new_poll
import ghostpoll.composeapp.generated.resources.no_active_polls
import ghostpoll.composeapp.generated.resources.no_finished_polls
import ghostpoll.composeapp.generated.resources.no_scheduled_polls
import ghostpoll.composeapp.generated.resources.retry
import ghostpoll.composeapp.generated.resources.scheduled_polls
import ghostpoll.composeapp.generated.resources.settings
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.tab_active
import ghostpoll.composeapp.generated.resources.tab_finished
import ghostpoll.composeapp.generated.resources.tab_scheduled
import ghostpoll.composeapp.generated.resources.time_finished
import ghostpoll.composeapp.generated.resources.time_left
import ghostpoll.composeapp.generated.resources.time_starting_now
import ghostpoll.composeapp.generated.resources.time_starts_in
import ghostpoll.composeapp.generated.resources.total_responses
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Option bar colours, cycling per index
private val optionColors = listOf(
    Color(0xFF4ECDC4),
    Color(0xFFBB6BD9),
    Color(0xFFC5D86D),
    Color(0xFFD4956A),
    Color(0xFF6C9DE8),
    Color(0xFFFF8C42)
)

/** Minimum width at which the 3-column layout is used instead of tabs. */
private val MULTI_COLUMN_BREAKPOINT = 800.dp

@Composable
private fun TimeLabel.toDisplayString(): String = when (this) {
    is TimeLabel.Finished -> stringResource(Res.string.time_finished)
    is TimeLabel.StartingNow -> stringResource(Res.string.time_starting_now)
    is TimeLabel.StartsIn -> stringResource(Res.string.time_starts_in, amount)
    is TimeLabel.Left -> stringResource(Res.string.time_left, amount)
}

/**
 * Home screen that lists polls grouped into Scheduled / Active / Finished.
 *
 * Layout adapts to available width:
 * - **≥ 800 dp** — three side-by-side columns (desktop / tablet landscape)
 * - **< 800 dp**  — single column with a tab bar at the top (mobile / tablet portrait)
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreatePoll: () -> Unit,
    onViewResults: (String) -> Unit,
    onLogout: () -> Unit,
    onSettings: () -> Unit,
    onViewArchive: () -> Unit,
    onUsers: () -> Unit = {},
    currentUser: LoginState = LoginState()
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= MULTI_COLUMN_BREAKPOINT

        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                onLogout = onLogout,
                onSettings = onSettings,
                onViewArchive = onViewArchive,
                onUsers = onUsers,
                showUsers = currentUser.role == "admin"
            )

            when {
                viewModel.isLoading -> LoadingState()
                viewModel.error != null -> ErrorState(
                    message = stringResource(Res.string.error_failed_load),
                    onRetry = viewModel::loadPolls,
                    retryLabel = stringResource(Res.string.retry)
                )

                isWide -> WideLayout(viewModel = viewModel, onCreatePoll = onCreatePoll)
                else -> NarrowLayout(viewModel = viewModel, onCreatePoll = onCreatePoll)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Layout variants
// ---------------------------------------------------------------------------

@Composable
private fun WideLayout(viewModel: HomeViewModel, onCreatePoll: () -> Unit) {
    NewPollButton(label = stringResource(Res.string.new_poll), onCreatePoll = onCreatePoll)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PollColumn(
            title = stringResource(Res.string.scheduled_polls),
            polls = viewModel.scheduledPolls,
            results = emptyMap(),
            timeLabel = { viewModel.getTimeLabel(it) },
            showEmptyResults = true,
            emptyMessage = stringResource(Res.string.no_scheduled_polls),
            modifier = Modifier.weight(1f)
        )
        PollColumn(
            title = stringResource(Res.string.active_polls),
            polls = viewModel.activePolls,
            results = viewModel.results,
            timeLabel = { viewModel.getTimeLabel(it) },
            showEmptyResults = false,
            emptyMessage = stringResource(Res.string.no_active_polls),
            modifier = Modifier.weight(1f)
        )
        PollColumn(
            title = stringResource(Res.string.finished_polls),
            polls = viewModel.finishedPolls,
            results = viewModel.results,
            timeLabel = { TimeLabel.Finished },
            showEmptyResults = false,
            emptyMessage = stringResource(Res.string.no_finished_polls),
            onArchive = viewModel::archivePoll,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NarrowLayout(viewModel: HomeViewModel, onCreatePoll: () -> Unit) {
    val tabs = listOf(
        stringResource(Res.string.tab_scheduled),
        stringResource(Res.string.tab_active),
        stringResource(Res.string.tab_finished)
    )
    var selectedTab by remember { mutableStateOf(0) }

    @Suppress("DEPRECATION")
    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedTab == index,
                onClick = { selectedTab = index },
                text = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            )
        }
    }

    NewPollButton(label = stringResource(Res.string.new_poll), onCreatePoll = onCreatePoll)

    val noFinished = stringResource(Res.string.no_finished_polls)
    val (polls, showEmpty, emptyMsg, showResults) = when (selectedTab) {
        0 -> TabData(
            viewModel.scheduledPolls,
            false,
            stringResource(Res.string.no_scheduled_polls),
            true
        )

        1 -> TabData(
            viewModel.activePolls,
            false,
            stringResource(Res.string.no_active_polls),
            false
        )

        else -> TabData(viewModel.finishedPolls, false, noFinished, false)
    }

    PollColumn(
        title = "",
        polls = polls,
        results = if (showResults) emptyMap() else viewModel.results,
        timeLabel = { poll ->
            if (selectedTab == 2) TimeLabel.Finished
            else viewModel.getTimeLabel(poll)
        },
        showEmptyResults = showResults,
        emptyMessage = emptyMsg,
        onArchive = if (selectedTab == 2) viewModel::archivePoll else null,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/** Helper to keep the when-expression tidy. */
private data class TabData(
    val polls: List<Poll>,
    val showEmptyResults: Boolean,
    val emptyMessage: String,
    val useEmptyResults: Boolean
)

// ---------------------------------------------------------------------------
// Shared sub-components
// ---------------------------------------------------------------------------

@Composable
private fun TopBar(
    onLogout: () -> Unit,
    onSettings: () -> Unit,
    onViewArchive: () -> Unit,
    onUsers: () -> Unit = {},
    showUsers: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(start = 8.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onViewArchive,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Icon(
                    imageVector = IconArchive,
                    contentDescription = stringResource(Res.string.archived_polls),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            if (showUsers) {
                IconButton(
                    onClick = onUsers,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(
                        imageVector = IconPeople,
                        contentDescription = "Manage users",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            IconButton(
                onClick = onSettings,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Icon(
                    imageVector = IconSettings,
                    contentDescription = stringResource(Res.string.settings),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            TextButton(
                onClick = onLogout,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text(
                    text = stringResource(Res.string.logout),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Icon(
                    imageVector = IconArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(start = 4.dp).size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun NewPollButton(label: String, onCreatePoll: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 24.dp, top = 16.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Button(
            onClick = onCreatePoll,
            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit, retryLabel: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRetry) { Text(retryLabel) }
        }
    }
}

@Composable
private fun PollColumn(
    title: String,
    polls: List<Poll>,
    results: Map<String, PollResults>,
    timeLabel: (Poll) -> TimeLabel,
    showEmptyResults: Boolean,
    modifier: Modifier = Modifier,
    emptyMessage: String = "",
    onArchive: ((Poll) -> Unit)? = null
) {
    var page by remember(polls) { mutableStateOf(0) }

    Column(modifier = modifier) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (polls.isEmpty() && emptyMessage.isNotEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        if (polls.isNotEmpty()) {
            val poll = polls.getOrNull(page) ?: return@Column
            val fullResults = if (showEmptyResults) null else results[poll.id]
            val pollResults = fullResults?.results ?: emptyMap()
            val byLanguage = fullResults?.byLanguage ?: emptyMap()
            val resultsByLanguage = fullResults?.resultsByLanguage ?: emptyMap()

            PollCard(
                poll = poll,
                results = pollResults,
                byLanguage = byLanguage,
                resultsByLanguage = resultsByLanguage,
                timeLabel = timeLabel(poll),
                onArchive = onArchive?.let { archive -> { archive(poll) } },
                modifier = Modifier.weight(1f)
            )

            if (polls.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (page > 0) page-- },
                        enabled = page > 0,
                        modifier = Modifier.pointerHoverIcon(
                            if (page > 0) PointerIcon.Hand else PointerIcon.Default
                        )
                    ) {
                        Icon(
                            imageVector = IconArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (page > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    }
                    polls.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (i == page) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == page) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                )
                                .clickable { page = i }
                                .pointerHoverIcon(PointerIcon.Hand)
                        )
                    }
                    IconButton(
                        onClick = { if (page < polls.lastIndex) page++ },
                        enabled = page < polls.lastIndex,
                        modifier = Modifier.pointerHoverIcon(
                            if (page < polls.lastIndex) PointerIcon.Hand else PointerIcon.Default
                        )
                    ) {
                        Icon(
                            imageVector = IconArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (page < polls.lastIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }
}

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
private fun LanguageBreakdownTooltip(breakdown: Map<String, Int>, total: Int) {
    Column(
        modifier = Modifier
            .shadow(8.dp, RoundedCornerShape(8.dp))
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        breakdown.entries.sortedByDescending { it.value }.forEach { (lang, count) ->
            val pct = if (total > 0) (count.toFloat() / total * 100).toInt() else 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(languageFlag(lang)),
                    contentDescription = lang,
                    modifier = Modifier
                        .size(width = 16.dp, height = 11.dp)
                        .clip(RoundedCornerShape(1.dp))
                )
                Text(
                    text = "$lang: $count ($pct%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF374151)
                )
            }
        }
    }
}

@Composable
private fun LanguageChip(code: String) {
    Image(
        painter = painterResource(languageFlag(code)),
        contentDescription = code,
        modifier = Modifier
            .size(width = 22.dp, height = 15.dp)
            .clip(RoundedCornerShape(2.dp))
    )
}

@Composable
private fun StatusBadge(poll: Poll, timeLabel: TimeLabel) {
    val timeLabelStr = timeLabel.toDisplayString()
    val (badgeBg, badgeText) = when (poll.status) {
        "active" -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        "scheduled" -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
        else -> Color(0xFFF3F4F6) to Color(0xFF4B5563)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(badgeBg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = timeLabelStr,
            style = MaterialTheme.typography.labelSmall,
            color = badgeText
        )
    }
}

@Composable
private fun PollTypeBadge(multipleChoice: Boolean) {
    val typeBg = if (multipleChoice) Color(0xFFEDE9FE) else Color(0xFFFFF7ED)
    val typeText = if (multipleChoice) Color(0xFF5B21B6) else Color(0xFF92400E)
    val typeLabel =
        if (multipleChoice) stringResource(Res.string.multiple_choice) else stringResource(Res.string.single_choice)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(typeBg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = typeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = typeText
        )
    }
}

@Composable
private fun PollCard(
    poll: Poll,
    results: Map<String, Int>,
    byLanguage: Map<String, Int> = emptyMap(),
    resultsByLanguage: Map<String, Map<String, Int>> = emptyMap(),
    timeLabel: TimeLabel,
    onArchive: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val translation = poll.translations.firstOrNull()
    val options = translation?.options ?: emptyList()
    val maxCount = results.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val isMultilingual = byLanguage.size > 1

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(24.dp)
    ) {
        // Status + poll type badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(poll = poll, timeLabel = timeLabel)
            PollTypeBadge(multipleChoice = poll.multipleChoice)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = translation?.question ?: "",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            poll.translations.forEach { LanguageChip(it.language) }
        }

        val hasResults = results.isNotEmpty()
        Row(modifier = Modifier.fillMaxWidth()) {
            // Label column — width = widest option text so all bars start at the same x
            Column(modifier = Modifier.width(IntrinsicSize.Max).padding(end = 12.dp)) {
                options.forEach { option ->
                    Box(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(text = option, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            // Bar column — fills remaining space
            Column(modifier = Modifier.weight(1f)) {
                options.forEachIndexed { index, option ->
                    val count = results[option] ?: 0
                    val fraction = (count.toFloat() / maxCount).coerceIn(0.05f, 1f)
                    val color = optionColors[index % optionColors.size]
                    val barInteraction = remember { MutableInteractionSource() }
                    val isBarHovered by barInteraction.collectIsHoveredAsState()
                    Box(
                        modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (hasResults) fraction else 0f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(color)
                                .hoverable(barInteraction),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasResults && count > 0) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                        if (isBarHovered && isMultilingual) {
                            val langBreakdown = resultsByLanguage[option] ?: emptyMap()
                            if (langBreakdown.isNotEmpty()) {
                                Popup(
                                    alignment = Alignment.BottomStart,
                                    offset = IntOffset(0, -4),
                                    properties = PopupProperties(focusable = false)
                                ) {
                                    LanguageBreakdownTooltip(
                                        breakdown = langBreakdown,
                                        total = count
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom row: total responses (left) + archive button (right, finished only)
        if (hasResults || onArchive != null) {
            Spacer(modifier = Modifier.height(8.dp))
            val totalInteraction = remember { MutableInteractionSource() }
            val isTotalHovered by totalInteraction.collectIsHoveredAsState()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f).hoverable(totalInteraction)
                ) {
                    Text(
                        text = if (hasResults) "${stringResource(Res.string.total_responses)}: ${results.values.sum()}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    if (isTotalHovered && isMultilingual && byLanguage.isNotEmpty()) {
                        Popup(
                            alignment = Alignment.BottomStart,
                            offset = IntOffset(0, -4),
                            properties = PopupProperties(focusable = false)
                        ) {
                            LanguageBreakdownTooltip(
                                breakdown = byLanguage,
                                total = results.values.sum()
                            )
                        }
                    }
                }
                if (onArchive != null) {
                    TextButton(
                        onClick = onArchive,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Icon(
                            imageVector = IconArchive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(Res.string.archive),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
