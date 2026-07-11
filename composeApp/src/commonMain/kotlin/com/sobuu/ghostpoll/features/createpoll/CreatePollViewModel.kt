package com.sobuu.ghostpoll.features.createpoll

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.AppWithMaskedKey
import com.sobuu.ghostpoll.CreatePollRequest
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.PollTranslation
import com.sobuu.ghostpoll.loadStringPreference
import kotlinx.coroutines.launch
import kotlin.time.Clock

class CreatePollViewModel(
    private val createPoll: suspend (CreatePollRequest) -> Unit = { PollClient.createPoll(it) },
    private val listApps: suspend () -> List<AppWithMaskedKey> = { PollClient.listApps() },
) : ViewModel() {

    var state by mutableStateOf(
        CreatePollState(
            duration = loadStringPreference("default_duration", "24").toIntOrNull() ?: 24,
            pollType = loadStringPreference("default_poll_type", "multiple")
        )
    )

    init {
        loadApps()
    }

    /**
     * Loads the apps this poll can target. When exactly one app exists it is
     * auto-selected, so the common single-app case needs no manual choice.
     * Failures are swallowed — the picker simply shows no apps.
     */
    private fun loadApps() {
        viewModelScope.launch {
            try {
                val apps = listApps().map { AppOption(it.id, it.name) }
                state = state.copy(
                    apps = apps,
                    appId = state.appId ?: apps.singleOrNull()?.id
                )
            } catch (_: Exception) {
                // Leave apps empty; publish() will surface NoAppsAvailable.
            }
        }
    }

    /** Selects the target app for the poll. */
    fun onAppChanged(appId: String) {
        state = state.copy(appId = appId, error = null)
    }

    val supportedLanguages =
        listOf("en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar", "hi")

    val durationOptions = listOf(1, 6, 24, 72, 168)

    /** Supported languages not yet used by any form, in [supportedLanguages] order. */
    val availableLanguages: List<String>
        get() {
            val used = state.forms.map { it.language }.toSet()
            return supportedLanguages.filter { it !in used }
        }

    /** Adds a form for [lang]. No-op if [lang] is unsupported or already in use. */
    fun addLanguage(lang: String) {
        if (lang !in supportedLanguages) return
        if (state.forms.any { it.language == lang }) return
        state = state.copy(forms = state.forms + LanguageForm(language = lang))
    }

    fun removeLanguage(index: Int) {
        if (state.forms.size <= 1) return
        state = state.copy(forms = state.forms.filterIndexed { i, _ -> i != index })
    }

    fun onLanguageChanged(index: Int, lang: String) {
        state = state.copy(forms = state.forms.mapIndexed { i, f ->
            if (i == index) f.copy(language = lang) else f
        })
    }

    fun onQuestionChanged(index: Int, value: String) {
        state = state.copy(
            error = null,
            forms = state.forms.mapIndexed { i, f ->
                if (i == index) f.copy(question = value) else f
            }
        )
    }

    fun onOptionChanged(formIndex: Int, optionIndex: Int, value: String) {
        state = state.copy(forms = state.forms.mapIndexed { i, f ->
            if (i == formIndex) {
                f.copy(options = f.options.mapIndexed { j, o -> if (j == optionIndex) value else o })
            } else f
        })
    }

    fun addOption(formIndex: Int) {
        state = state.copy(forms = state.forms.mapIndexed { i, f ->
            if (i == formIndex) f.copy(options = f.options + "") else f
        })
    }

    fun removeOption(formIndex: Int, optionIndex: Int) {
        val form = state.forms.getOrNull(formIndex) ?: return
        if (form.options.size <= 2) return
        state = state.copy(forms = state.forms.mapIndexed { i, f ->
            if (i == formIndex) {
                f.copy(options = f.options.filterIndexed { j, _ -> j != optionIndex })
            } else f
        })
    }

    fun onDurationChanged(hours: Int) {
        state = state.copy(duration = hours)
    }

    fun onPollTypeChanged(type: String) {
        state = state.copy(pollType = type)
    }

    fun onAllowOtherChanged(enabled: Boolean) {
        state = state.copy(allowOther = enabled)
    }

    fun onOtherLabelChanged(index: Int, value: String) {
        state = state.copy(forms = state.forms.mapIndexed { i, f ->
            if (i == index) f.copy(otherLabel = value) else f
        })
    }

    /**
     * Builds the valid [PollTranslation]s to publish: forms with a non-blank question and
     * at least two non-blank options. The per-language "Other" label is included only when
     * [CreatePollState.allowOther] is on; a blank label maps to null (localized fallback).
     */
    fun buildTranslations(): List<PollTranslation> = state.forms.mapNotNull { form ->
        if (form.question.isBlank()) return@mapNotNull null
        val options = form.options.filter { it.isNotBlank() }
        if (options.size < 2) return@mapNotNull null
        val otherLabel = form.otherLabel.trim().ifBlank { null }.takeIf { state.allowOther }
        PollTranslation(form.language, form.question, options, otherLabel)
    }

    fun release() = publish(scheduledAt = Clock.System.now().toEpochMilliseconds())

    fun schedule(scheduledAt: Long) = publish(scheduledAt = scheduledAt)

    private fun publish(scheduledAt: Long) {
        val translations = buildTranslations()
        if (translations.isEmpty()) {
            state = state.copy(error = CreatePollError.FillTranslation)
            return
        }

        val appId = state.appId
        if (appId == null) {
            state = state.copy(
                error = if (state.apps.isEmpty()) CreatePollError.NoAppsAvailable
                else CreatePollError.SelectApp
            )
            return
        }

        viewModelScope.launch {
            state = state.copy(isLoading = true, error = null)
            try {
                createPoll(
                    CreatePollRequest(
                        translations = translations,
                        duration = state.duration,
                        scheduledAt = scheduledAt,
                        multipleChoice = state.pollType == "multiple",
                        allowOther = state.allowOther,
                        appId = appId
                    )
                )
                state = state.copy(isLoading = false, success = true)
            } catch (e: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = CreatePollError.FailedCreate(e.message ?: "")
                )
            }
        }
    }
}
