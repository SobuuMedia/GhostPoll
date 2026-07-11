package com.sobuu.ghostpoll.features.archive

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ArchivedEntry
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconArrowBack
import com.sobuu.ghostpoll.ui.IconArrowForward
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.archived_at
import ghostpoll.composeapp.generated.resources.archived_polls
import ghostpoll.composeapp.generated.resources.by_language
import ghostpoll.composeapp.generated.resources.by_removed_user
import ghostpoll.composeapp.generated.resources.by_user
import ghostpoll.composeapp.generated.resources.created_at
import ghostpoll.composeapp.generated.resources.finished_at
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
import ghostpoll.composeapp.generated.resources.multiple_choice
import ghostpoll.composeapp.generated.resources.no_archived_polls
import ghostpoll.composeapp.generated.resources.page_of
import ghostpoll.composeapp.generated.resources.per_page
import ghostpoll.composeapp.generated.resources.single_choice
import ghostpoll.composeapp.generated.resources.time_finished
import ghostpoll.composeapp.generated.resources.total_responses
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val optionColors = listOf(
    Color(0xFF247BA0),
    Color(0xFFBB6BD9),
    Color(0xFFC5D86D),
    Color(0xFFD4956A),
    Color(0xFF6C9DE8),
    Color(0xFFFF8C42)
)

@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onBack: () -> Unit
) {
    val entries = viewModel.currentPageEntries

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AppHeader(
            title = stringResource(Res.string.archived_polls),
            subtitle = "${viewModel.entries.size} archived polls",
            onMenuClick = onMenuClick.takeIf { !isWide }
        )

        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (viewModel.entries.isEmpty()) {
                AppCard {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.no_archived_polls),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                entries.forEach { entry ->
                    AppCard {
                        ArchivedPollCard(entry = entry)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                PaginationBar(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ArchivedPollCard(entry: ArchivedEntry) {
    val poll = entry.poll
    val resultMap = entry.results.results
    val byLanguage = entry.results.byLanguage
    val translation = poll.translations.firstOrNull()
    val options = translation?.options ?: emptyList()
    val maxCount = resultMap.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val hasResults = resultMap.isNotEmpty()
    val isMultilingual = poll.translations.size > 1

    val typeLabel = if (poll.multipleChoice) stringResource(Res.string.multiple_choice)
    else stringResource(Res.string.single_choice)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BadgePill(
                text = stringResource(Res.string.time_finished),
                bg = MaterialTheme.colorScheme.surfaceVariant,
                textColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BadgePill(
                text = typeLabel,
                bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                textColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Dates & creator
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (poll.createdAt > 0) {
                Text(
                    text = "${stringResource(Res.string.created_at)}: ${formatDate(poll.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (poll.finishedAt != null) {
                Text(
                    text = "${stringResource(Res.string.finished_at)}: ${formatDate(poll.finishedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (poll.archivedAt != null) {
                Text(
                    text = "${stringResource(Res.string.archived_at)}: ${formatDate(poll.archivedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = translation?.question ?: "",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            poll.translations.forEach { LanguageChip(it.language) }
        }

        // Creator
        val creatorText = if (poll.createdBy != null) {
            stringResource(Res.string.by_user, poll.createdBy)
        } else {
            stringResource(Res.string.by_removed_user)
        }
        Text(
            text = creatorText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Results
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.width(IntrinsicSize.Max).padding(end = 12.dp)) {
                options.forEach { option ->
                    Box(
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                options.forEachIndexed { index, option ->
                    val count = resultMap[option] ?: 0
                    val fraction = (count.toFloat() / maxCount).coerceIn(0.05f, 1f)
                    val color = optionColors[index % optionColors.size]
                    Box(
                        modifier = Modifier.fillMaxWidth().height(44.dp).padding(vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (hasResults) fraction else 0f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(color),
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
                    }
                }
            }
        }

        if (hasResults) {
            val total = resultMap.values.sum()
            Text(
                text = "${stringResource(Res.string.total_responses)}: $total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )

            if (isMultilingual && byLanguage.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.by_language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    byLanguage.entries.sortedByDescending { it.value }.forEach { (lang, count) ->
                        val pct = if (total > 0) (count * 100 / total) else 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(languageFlag(lang)),
                                contentDescription = lang,
                                modifier = Modifier.size(width = 18.dp, height = 12.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                contentScale = ContentScale.FillBounds
                            )
                            Text(
                                text = "$lang $count ($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationBar(viewModel: ArchiveViewModel) {
    val pageCount = viewModel.pageCount
    val currentPage = viewModel.currentPage

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(Res.string.per_page),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PAGE_SIZE_OPTIONS.forEach { size ->
                val selected = size == viewModel.pageSize
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { viewModel.changePageSize(size) }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$size",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = viewModel::previousPage,
                enabled = currentPage > 0,
                modifier = Modifier.pointerHoverIcon(if (currentPage > 0) PointerIcon.Hand else PointerIcon.Default)
            ) {
                Icon(
                    imageVector = IconArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (currentPage > 0) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }
            Text(
                text = stringResource(Res.string.page_of, currentPage + 1, pageCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = viewModel::nextPage,
                enabled = currentPage < pageCount - 1,
                modifier = Modifier.pointerHoverIcon(if (currentPage < pageCount - 1) PointerIcon.Hand else PointerIcon.Default)
            ) {
                Icon(
                    imageVector = IconArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (currentPage < pageCount - 1) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, bg: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = textColor)
    }
}

private fun formatDate(timestamp: Long): String {
    val instant = kotlinx.datetime.Instant.fromEpochMilliseconds(timestamp)
    val dateTime = instant.toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault())
    val month = dateTime.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
    return "${month} ${dateTime.dayOfMonth}, ${dateTime.year}"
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
private fun LanguageChip(code: String) {
    Image(
        painter = painterResource(languageFlag(code)),
        contentDescription = code,
        modifier = Modifier.size(width = 22.dp, height = 15.dp).clip(RoundedCornerShape(2.dp)),
        contentScale = ContentScale.FillBounds
    )
}
