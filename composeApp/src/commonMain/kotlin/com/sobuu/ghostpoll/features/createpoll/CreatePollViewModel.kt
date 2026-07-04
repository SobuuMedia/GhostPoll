package com.sobuu.ghostpoll.features.createpoll

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.CreatePollRequest
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.PollTranslation
import com.sobuu.ghostpoll.loadStringPreference
import kotlinx.coroutines.launch
import kotlin.time.Clock

class CreatePollViewModel : ViewModel() {

    var state by mutableStateOf(
        CreatePollState(
            duration = loadStringPreference("default_duration", "24").toIntOrNull() ?: 24,
            pollType = loadStringPreference("default_poll_type", "multiple")
        )
    )

    val supportedLanguages =
        listOf("en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar", "hi")

    val durationOptions = listOf(1, 6, 24, 72, 168)

    fun addLanguage() {
        val usedLanguages = state.forms.map { it.language }.toSet()
        val next = supportedLanguages.firstOrNull { it !in usedLanguages } ?: return
        state = state.copy(forms = state.forms + LanguageForm(language = next))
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

    fun release() = publish(scheduledAt = Clock.System.now().toEpochMilliseconds())

    fun schedule(scheduledAt: Long) = publish(scheduledAt = scheduledAt)

    private fun publish(scheduledAt: Long) {
        val translations = state.forms.mapNotNull { form ->
            if (form.question.isBlank()) return@mapNotNull null
            val options = form.options.filter { it.isNotBlank() }
            if (options.size < 2) return@mapNotNull null
            PollTranslation(form.language, form.question, options)
        }
        if (translations.isEmpty()) {
            state = state.copy(error = CreatePollError.FillTranslation)
            return
        }

        viewModelScope.launch {
            state = state.copy(isLoading = true, error = null)
            try {
                PollClient.createPoll(
                    CreatePollRequest(
                        translations = translations,
                        duration = state.duration,
                        scheduledAt = scheduledAt,
                        multipleChoice = state.pollType == "multiple",
                        allowOther = state.allowOther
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
