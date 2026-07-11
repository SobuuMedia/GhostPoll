package com.sobuu.ghostpoll.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.Poll
import com.sobuu.ghostpoll.PollResults
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconAdd
import com.sobuu.ghostpoll.ui.IconArchive
import com.sobuu.ghostpoll.ui.IconArrowBack
import com.sobuu.ghostpoll.ui.IconArrowForward
import com.sobuu.ghostpoll.ui.IconPoll
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.active_polls
import ghostpoll.composeapp.generated.resources.all_apps
import ghostpoll.composeapp.generated.resources.app_name
import ghostpoll.composeapp.generated.resources.archive
import ghostpoll.composeapp.generated.resources.by_removed_user
import ghostpoll.composeapp.generated.resources.by_user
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
import ghostpoll.composeapp.generated.resources.new_poll
import ghostpoll.composeapp.generated.resources.no_active_polls
import ghostpoll.composeapp.generated.resources.no_finished_polls
import ghostpoll.composeapp.generated.resources.no_scheduled_polls
import ghostpoll.composeapp.generated.resources.results_other
import ghostpoll.composeapp.generated.resources.results_write_ins
import ghostpoll.composeapp.generated.resources.retry
import ghostpoll.composeapp.generated.resources.scheduled_polls
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.tab_active
import ghostpoll.composeapp.generated.resources.tab_finished
import ghostpoll.composeapp.generated.resources.tab_scheduled
import ghostpoll.composeapp.generated.resources.time_finished
import ghostpoll.composeapp.generated.resources.time_left
import ghostpoll.composeapp.generated.resources.time_starting_now
import ghostpoll.composeapp.generated.resources.time_starts_in
import ghostpoll.composeapp.generated.resources.total_responses
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private val TealBar = Color(0xFF247BA0)
private val GrayBar = Color(0xFFF3F4F6)
private val GrayBarDark = Color(0xFF374151)

/**
 * Builds the per-write-in display lines for the home dashboard card.
 *
 * Free-text ("Other") write-in answers are stored verbatim from the SDK; this
 * helper formats each one as a bullet line without mutating the typed text,
 * so the dashboard surfaces exactly what the respondent entered.
 */
internal fun writeInBulletLines(writeIns: List<String>): List<String> =
    writeIns.map { "• $it" }

/**
 * Decides whether a result bar should use the accent fill colour.
 *
 * A bar with any non-zero percentage uses the accent fill regardless of
 * whether the poll is still active or has finished, so live polls show
 * coloured bars (matching the dedicated results screen) instead of grey track.
 */
internal fun barUsesAccentFill(isFinished: Boolean, pct: Int): Boolean = pct > 0

/** The back arrow is shown only when there is a previous poll to move to. */
internal fun showBackArrow(page: Int): Boolean = page > 0

/** The forward arrow is shown only when there is a next poll to move to. */
internal fun showForwardArrow(page: Int, count: Int): Boolean = page < count - 1

@Composable
private fun monthString(m: Int): String = stringResource(
    when (m) {
        1 -> Res.string.month_1
        2 -> Res.string.month_2
        3 -> Res.string.month_3
        4 -> Res.string.month_4
        5 -> Res.string.month_5
        6 -> Res.string.month_6
        7 -> Res.string.month_7
        8 -> Res.string.month_8
        9 -> Res.string.month_9
        10 -> Res.string.month_10
        11 -> Res.string.month_11
        else -> Res.string.month_12
    }
)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onCreatePoll: () -> Unit,
    onOpenQuarantine: (pollId: String) -> Unit = {}
) {
    val now = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    val dateSubtitle = "${monthString(now.monthNumber)} ${now.dayOfMonth}, ${now.year}"

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = stringResource(Res.string.app_name),
            subtitle = dateSubtitle,
            onMenuClick = onMenuClick.takeIf { !isWide }
        ) {
            // Filter polls by app. Hidden until at least one app exists.
            if (viewModel.apps.isNotEmpty()) {
                var filterExpanded by remember { mutableStateOf(false) }
                val selectedName = viewModel.apps
                    .firstOrNull { it.id == viewModel.selectedAppId }
                    ?.name
                    ?: stringResource(Res.string.all_apps)
                Box {
                    OutlinedButton(
                        onClick = { filterExpanded = true },
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = selectedName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = filterExpanded,
                        onDismissRequest = { filterExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(Res.string.all_apps),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            },
                            onClick = {
                                viewModel.onAppFilterChanged(null)
                                filterExpanded = false
                            },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        )
                        viewModel.apps.forEach { app ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        app.name,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                },
                                onClick = {
                                    viewModel.onAppFilterChanged(app.id)
                                    filterExpanded = false
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Button(
                onClick = onCreatePoll,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(IconAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.new_poll),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        when {
            viewModel.isLoading -> LoadingState()
            viewModel.error != null -> ErrorState(
                message = stringResource(Res.string.error_failed_load),
                onRetry = viewModel::loadPolls,
                retryLabel = stringResource(Res.string.retry)
            )

            isWide -> WideLayout(viewModel = viewModel, onOpenQuarantine = onOpenQuarantine)
            else -> NarrowLayout(viewModel = viewModel, onOpenQuarantine = onOpenQuarantine)
        }
    }
}

// ---------------------------------------------------------------------------
// Layout variants
// ---------------------------------------------------------------------------

@Composable
private fun WideLayout(viewModel: HomeViewModel, onOpenQuarantine: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        DashboardColumn(
            title = stringResource(Res.string.scheduled_polls),
            count = viewModel.scheduledPolls.size,
            polls = viewModel.scheduledPolls,
            results = emptyMap(),
            timeLabel = { viewModel.getTimeLabel(it) },
            showResults = false,
            emptyMessage = stringResource(Res.string.no_scheduled_polls),
            modifier = Modifier.weight(1f)
        )
        DashboardColumn(
            title = stringResource(Res.string.active_polls),
            count = viewModel.activePolls.size,
            polls = viewModel.activePolls,
            results = viewModel.results,
            timeLabel = { viewModel.getTimeLabel(it) },
            showResults = true,
            emptyMessage = stringResource(Res.string.no_active_polls),
            modifier = Modifier.weight(1f)
        )
        DashboardColumn(
            title = stringResource(Res.string.finished_polls),
            count = viewModel.finishedPolls.size,
            polls = viewModel.finishedPolls,
            results = viewModel.results,
            timeLabel = { TimeLabel.Finished },
            showResults = true,
            emptyMessage = stringResource(Res.string.no_finished_polls),
            onArchive = viewModel::archivePoll,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NarrowLayout(viewModel: HomeViewModel, onOpenQuarantine: (String) -> Unit) {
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
        contentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedTab == index,
                onClick = { selectedTab = index },
                text = { Text(title, style = MaterialTheme.typography.labelLarge) }
            )
        }
    }

    val (polls, showResults, emptyMsg, onArchive) = when (selectedTab) {
        0 -> Quad(
            viewModel.scheduledPolls,
            false,
            stringResource(Res.string.no_scheduled_polls),
            null
        )

        1 -> Quad(viewModel.activePolls, true, stringResource(Res.string.no_active_polls), null)
        else -> Quad(
            viewModel.finishedPolls,
            true,
            stringResource(Res.string.no_finished_polls),
            viewModel::archivePoll
        )
    }

    DashboardColumn(
        title = "",
        count = polls.size,
        polls = polls,
        results = if (showResults) viewModel.results else emptyMap(),
        timeLabel = { if (selectedTab == 2) TimeLabel.Finished else viewModel.getTimeLabel(it) },
        showResults = showResults,
        emptyMessage = emptyMsg,
        onArchive = onArchive,
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    )
}

private data class Quad(
    val polls: List<Poll>,
    val showResults: Boolean,
    val emptyMessage: String,
    val onArchive: ((Poll) -> Unit)?
)

// ---------------------------------------------------------------------------
// Column
// ---------------------------------------------------------------------------

@Composable
private fun DashboardColumn(
    title: String,
    count: Int,
    polls: List<Poll>,
    results: Map<String, PollResults>,
    timeLabel: (Poll) -> TimeLabel,
    showResults: Boolean,
    modifier: Modifier = Modifier,
    emptyMessage: String = "",
    onArchive: ((Poll) -> Unit)? = null,
    onOpenQuarantine: ((String) -> Unit)? = null
) {
    var page by remember(polls) { mutableStateOf(0) }

    AppCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (title.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CountBadge(count = count)
                }
            }

            if (polls.isEmpty()) {
                EmptyColumnState(message = emptyMessage)
                return@AppCard
            }

            val poll = polls.getOrNull(page) ?: return@AppCard
            val fullResults = if (showResults) results[poll.id] else null
            val pollResults = fullResults?.results ?: emptyMap()

            NewPollResultCard(
                poll = poll,
                results = pollResults,
                writeIns = fullResults?.writeIns ?: emptyList(),
                timeLabel = timeLabel(poll),
                onArchive = onArchive?.let { { it(poll) } },
                onOpenQuarantine = onOpenQuarantine
            )

            if (polls.size > 1) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reserve the IconButton's touch-target width when an arrow is
                    // hidden so the dots stay horizontally centered regardless of
                    // which arrows are visible.
                    if (showBackArrow(page)) {
                        IconButton(
                            onClick = { page = (page - 1).coerceAtLeast(0) },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(
                                imageVector = IconArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    PageDots(
                        count = polls.size,
                        current = page,
                        onSelect = { page = it },
                        modifier = Modifier.weight(1f)
                    )
                    if (showForwardArrow(page, polls.size)) {
                        IconButton(
                            onClick = { page = (page + 1).coerceAtMost(polls.size - 1) },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(
                                imageVector = IconArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Poll card (new design)
// ---------------------------------------------------------------------------

@Composable
private fun NewPollResultCard(
    poll: Poll,
    results: Map<String, Int>,
    writeIns: List<String> = emptyList(),
    timeLabel: TimeLabel,
    onArchive: (() -> Unit)? = null,
    onOpenQuarantine: ((String) -> Unit)? = null
) {
    val translation = poll.translations.firstOrNull()
    val options = translation?.options ?: emptyList()
    val writeInCount = writeIns.size
    val responseTotal = results.values.sum() + writeInCount
    val total = responseTotal.coerceAtLeast(1)
    val hasResults = results.isNotEmpty() || writeInCount > 0

    Column(modifier = Modifier.fillMaxWidth()) {
        // Title + flags
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = translation?.question ?: "",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                poll.translations.forEach { LanguageChip(it.language) }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Badges + creator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(timeLabel)
                PollTypeBadge(poll.multipleChoice)
                if (poll.quarantineCount > 0 && onOpenQuarantine != null) {
                    QuarantineBadge(
                        count = poll.quarantineCount,
                        onClick = { onOpenQuarantine(poll.id) }
                    )
                }
            }
            val creatorText = if (poll.createdBy != null) {
                stringResource(Res.string.by_user, poll.createdBy)
            } else {
                stringResource(Res.string.by_removed_user)
            }
            Text(
                text = creatorText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Result bars
        val isFinished = timeLabel is TimeLabel.Finished
        options.forEach { option ->
            val count = results[option] ?: 0
            val pct = if (total > 0) (count * 100 / total) else 0
            ResultBarRow(
                label = option,
                pct = pct,
                isFinished = isFinished
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        // Aggregate "Other" write-in bar.
        if (writeInCount > 0) {
            ResultBarRow(
                label = stringResource(Res.string.results_other),
                pct = if (total > 0) (writeInCount * 100 / total) else 0,
                isFinished = isFinished
            )
            Spacer(modifier = Modifier.height(10.dp))
            // Surface the individual typed write-in answers so the dashboard
            // shows what respondents actually wrote, not just the aggregate count.
            WriteInsListSection(writeIns = writeIns)
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Bottom row
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasResults) "$responseTotal ${stringResource(Res.string.total_responses)}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onArchive != null) {
                TextButton(
                    onClick = onArchive,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(
                        imageVector = IconArchive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.archive),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun WriteInsListSection(writeIns: List<String>) {
    if (writeIns.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(Res.string.results_write_ins),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        writeInBulletLines(writeIns).forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ResultBarRow(label: String, pct: Int, isFinished: Boolean) {
    val trackColor =
        if (MaterialTheme.colorScheme.background == Color(0xFFF1F5F9)) GrayBar else GrayBarDark
    val fillColor = if (barUsesAccentFill(isFinished, pct)) TealBar else trackColor

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.width(IntrinsicSize.Max)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
        ) {
            if (pct > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(fillColor)
                )
            }
        }
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
            textAlign = TextAlign.End
        )
    }
}

// ---------------------------------------------------------------------------
// Badges & chips
// ---------------------------------------------------------------------------

@Composable
private fun StatusBadge(timeLabel: TimeLabel) {
    val labelStr = timeLabel.toDisplayString()
    val bg = when (timeLabel) {
        is TimeLabel.Finished -> MaterialTheme.colorScheme.primary
        is TimeLabel.StartingNow -> Color(0xFF22C55E)
        is TimeLabel.StartsIn -> Color(0xFFDBEAFE)
        is TimeLabel.Left -> Color(0xFFD1FAE5)
    }
    val textColor = when (timeLabel) {
        is TimeLabel.Finished -> Color.White
        is TimeLabel.StartingNow -> Color.White
        is TimeLabel.StartsIn -> Color(0xFF1D4ED8)
        is TimeLabel.Left -> Color(0xFF065F46)
    }
    BadgePill(text = labelStr, bg = bg, textColor = textColor)
}

@Composable
private fun PollTypeBadge(multipleChoice: Boolean) {
    val label = if (multipleChoice) stringResource(Res.string.multiple_choice)
    else stringResource(Res.string.single_choice)
    BadgePill(
        text = label,
        bg = MaterialTheme.colorScheme.surfaceVariant,
        textColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CountBadge(count: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BadgePill(text: String, bg: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = textColor
        )
    }
}

@Composable
private fun LanguageChip(code: String) {
    Image(
        painter = painterResource(languageFlag(code)),
        contentDescription = code,
        modifier = Modifier
            .size(width = 22.dp, height = 15.dp)
            .clip(RoundedCornerShape(2.dp)),
        contentScale = ContentScale.FillBounds
    )
}

// ---------------------------------------------------------------------------
// Empty state
// ---------------------------------------------------------------------------

@Composable
private fun EmptyColumnState(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconPoll,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pagination dots
// ---------------------------------------------------------------------------

@Composable
private fun PageDots(
    count: Int,
    current: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { i ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (i == current) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    .clickable { onSelect(i) }
                    .pointerHoverIcon(PointerIcon.Hand)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Loading / Error
// ---------------------------------------------------------------------------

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
private fun QuarantineBadge(count: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFFEF3C7))
            .clickable { onClick() }
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("\u26A0", style = MaterialTheme.typography.labelSmall)
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFF92400E)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

@Composable
private fun TimeLabel.toDisplayString(): String = when (this) {
    is TimeLabel.Finished -> stringResource(Res.string.time_finished)
    is TimeLabel.StartingNow -> stringResource(Res.string.time_starting_now)
    is TimeLabel.StartsIn -> stringResource(Res.string.time_starts_in, amount)
    is TimeLabel.Left -> stringResource(Res.string.time_left, amount)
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
