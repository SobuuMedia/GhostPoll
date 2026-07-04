package com.sobuu.ghostpoll.features.results

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.by_language
import ghostpoll.composeapp.generated.resources.error_failed_load_results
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
import ghostpoll.composeapp.generated.resources.poll_results
import ghostpoll.composeapp.generated.resources.results_other
import ghostpoll.composeapp.generated.resources.results_write_ins
import ghostpoll.composeapp.generated.resources.retry
import ghostpoll.composeapp.generated.resources.total_responses
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollResultsScreen(
    viewModel: PollResultsViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AppHeader(
            title = stringResource(Res.string.poll_results),
            subtitle = viewModel.results?.let { it.results.keys.firstOrNull() ?: "" } ?: "",
            onMenuClick = onMenuClick.takeIf { !isWide }
        )

        Box(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                viewModel.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                viewModel.error != null -> {
                    AppCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        ) {
                            Text(
                                text = viewModel.error
                                    ?: stringResource(Res.string.error_failed_load_results),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = viewModel::loadResults) { Text(stringResource(Res.string.retry)) }
                        }
                    }
                }
                viewModel.results != null -> {
                    val results = viewModel.results!!
                    val writeInCount = results.writeIns.size
                    val total = results.results.values.sum() + writeInCount
                    val isMultilingual = results.byLanguage.size > 1

                    Column(
                        modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isMultilingual) {
                            AppCard {
                                LanguageSummarySection(
                                    byLanguage = results.byLanguage,
                                    total = total
                                )
                            }
                        }

                        AppCard {
                            val sortedEntries =
                                results.results.entries.sortedByDescending { it.value }
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                sortedEntries.forEach { (option, count) ->
                                    ResultRow(
                                        option = option,
                                        count = count,
                                        total = total,
                                        langBreakdown = if (isMultilingual) results.resultsByLanguage[option]
                                            ?: emptyMap() else emptyMap()
                                    )
                                }
                                // Free-text ("Other") write-ins: a single aggregate bar plus
                                // the list of individual typed answers.
                                if (writeInCount > 0) {
                                    ResultRow(
                                        option = stringResource(Res.string.results_other),
                                        count = writeInCount,
                                        total = total,
                                        langBreakdown = emptyMap()
                                    )
                                    WriteInsSection(writeIns = results.writeIns)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${stringResource(Res.string.total_responses)}: $total",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun WriteInsSection(writeIns: List<String>) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(Res.string.results_write_ins),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        writeIns.forEach { text ->
            Text(
                text = "• $text",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LanguageSummarySection(byLanguage: Map<String, Int>, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(Res.string.by_language),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        byLanguage.entries.sortedByDescending { it.value }.forEach { (lang, count) ->
            val pct = if (total > 0) count.toFloat() / total else 0f
            LanguageRow(lang = lang, count = count, pct = pct)
        }
    }
}

@Composable
private fun LanguageRow(lang: String, count: Int, pct: Float) {
    val barColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(languageFlag(lang)),
                contentDescription = lang,
                modifier = Modifier.size(width = 20.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp)),
                contentScale = ContentScale.FillBounds
            )
            Text(
                text = lang,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count (${(pct * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(bgColor)) {
            Box(modifier = Modifier.fillMaxWidth(pct).fillMaxHeight().background(barColor))
        }
    }
}

@Composable
private fun ResultRow(
    option: String,
    count: Int,
    total: Int,
    langBreakdown: Map<String, Int>
) {
    val pct = if (total > 0) count.toFloat() / total else 0f
    val barColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                option,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count (${(pct * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
                .background(bgColor)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
        }

        if (langBreakdown.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 2.dp)
            ) {
                langBreakdown.entries.sortedByDescending { it.value }.forEach { (lang, langCount) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Image(
                            painter = painterResource(languageFlag(lang)),
                            contentDescription = lang,
                            modifier = Modifier.size(width = 14.dp, height = 10.dp)
                                .clip(RoundedCornerShape(1.dp)),
                            contentScale = ContentScale.FillBounds
                        )
                        Text(
                            text = "$lang: $langCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
