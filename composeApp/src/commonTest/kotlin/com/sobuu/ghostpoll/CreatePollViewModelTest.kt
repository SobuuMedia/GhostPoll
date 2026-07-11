package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.features.createpoll.CreatePollError
import com.sobuu.ghostpoll.features.createpoll.CreatePollViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Unit tests for [CreatePollViewModel] covering all synchronous state transitions.
 *
 * Tests that require a running server (publish / create-poll success path) are
 * covered by [ApplicationTest].
 */
class CreatePollViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose single form is valid (question + two options). */
    private fun validFormVm(): CreatePollViewModel {
        val vm = CreatePollViewModel()
        vm.onQuestionChanged(0, "Favourite colour?")
        vm.onOptionChanged(0, 0, "Red")
        vm.onOptionChanged(0, 1, "Blue")
        return vm
    }

    // -----------------------------------------------------------------------
    // Initial state
    // -----------------------------------------------------------------------

    @Test
    fun `initial state has one english form with two empty options`() {
        val vm = CreatePollViewModel()
        assertEquals(1, vm.state.forms.size)
        assertEquals("en", vm.state.forms[0].language)
        assertEquals(2, vm.state.forms[0].options.size)
        assertEquals(24, vm.state.duration)
        assertNull(vm.state.error)
    }

    // -----------------------------------------------------------------------
    // Language management
    // -----------------------------------------------------------------------

    @Test
    fun `addLanguage appends a form with the chosen language`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("fr")
        assertEquals(2, vm.state.forms.size)
        assertEquals("fr", vm.state.forms[1].language)
    }

    @Test
    fun `availableLanguages excludes languages already in use, preserving order`() {
        val vm = CreatePollViewModel()
        // "en" is used by the initial form.
        assertEquals(vm.supportedLanguages.filter { it != "en" }, vm.availableLanguages)
        vm.addLanguage("fr")
        assertEquals(
            vm.supportedLanguages.filter { it != "en" && it != "fr" },
            vm.availableLanguages
        )
    }

    @Test
    fun `addLanguage does nothing when the language is already in use`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("en") // already used by the initial form
        assertEquals(1, vm.state.forms.size)
    }

    @Test
    fun `addLanguage does nothing for an unsupported language`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("xx")
        assertEquals(1, vm.state.forms.size)
    }

    @Test
    fun `availableLanguages is empty once every supported language is in use`() {
        val vm = CreatePollViewModel()
        vm.availableLanguages.toList().forEach { vm.addLanguage(it) }
        assertEquals(vm.supportedLanguages.size, vm.state.forms.size)
        assertTrue(vm.availableLanguages.isEmpty())
    }

    @Test
    fun `removeLanguage removes the form at the given index`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("es") // adds "es" at index 1
        vm.removeLanguage(1)
        assertEquals(1, vm.state.forms.size)
        assertEquals("en", vm.state.forms[0].language)
    }

    @Test
    fun `removeLanguage does not remove the last remaining form`() {
        val vm = CreatePollViewModel()
        vm.removeLanguage(0)
        assertEquals(1, vm.state.forms.size)
    }

    @Test
    fun `onLanguageChanged updates only the specified form`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("es")
        vm.onLanguageChanged(0, "fr")
        assertEquals("fr", vm.state.forms[0].language)
        assertEquals("es", vm.state.forms[1].language)
    }

    // -----------------------------------------------------------------------
    // Question and option editing
    // -----------------------------------------------------------------------

    @Test
    fun `onQuestionChanged updates question for the correct form`() {
        val vm = CreatePollViewModel()
        vm.onQuestionChanged(0, "What is your favourite colour?")
        assertEquals("What is your favourite colour?", vm.state.forms[0].question)
    }

    @Test
    fun `onQuestionChanged clears existing error`() {
        val vm = CreatePollViewModel()
        vm.release() // blank form → sets error
        vm.onQuestionChanged(0, "Valid question")
        assertNull(vm.state.error)
    }

    @Test
    fun `onOptionChanged updates the correct option within the correct form`() {
        val vm = CreatePollViewModel()
        vm.onOptionChanged(0, 1, "Option B text")
        assertEquals("Option B text", vm.state.forms[0].options[1])
        assertEquals("", vm.state.forms[0].options[0]) // unchanged
    }

    @Test
    fun `addOption appends an empty option to the specified form`() {
        val vm = CreatePollViewModel()
        vm.addOption(0)
        assertEquals(3, vm.state.forms[0].options.size)
        assertEquals("", vm.state.forms[0].options[2])
    }

    @Test
    fun `removeOption removes the option at the given index`() {
        val vm = CreatePollViewModel()
        vm.addOption(0) // now 3 options: ["", "", ""]
        vm.onOptionChanged(0, 0, "A")
        vm.onOptionChanged(0, 1, "B")
        vm.onOptionChanged(0, 2, "C")
        vm.removeOption(0, 1) // removes "B"
        assertEquals(2, vm.state.forms[0].options.size)
        assertEquals("A", vm.state.forms[0].options[0])
        assertEquals("C", vm.state.forms[0].options[1])
    }

    @Test
    fun `removeOption does not remove when only 2 options remain`() {
        val vm = CreatePollViewModel()
        assertEquals(2, vm.state.forms[0].options.size)
        vm.removeOption(0, 0)
        assertEquals(2, vm.state.forms[0].options.size)
    }

    // -----------------------------------------------------------------------
    // Duration picker
    // -----------------------------------------------------------------------

    @Test
    fun `onDurationChanged updates the duration`() {
        val vm = CreatePollViewModel()
        vm.onDurationChanged(72)
        assertEquals(72, vm.state.duration)
    }

    @Test
    fun `duration options contain expected values`() {
        val vm = CreatePollViewModel()
        val hours = vm.durationOptions
        assertTrue(1 in hours)
        assertTrue(24 in hours)
        assertTrue(168 in hours)
    }

    // -----------------------------------------------------------------------
    // Write-in ("Other") toggle
    // -----------------------------------------------------------------------

    @Test
    fun `allowOther defaults to false`() {
        val vm = CreatePollViewModel()
        assertEquals(false, vm.state.allowOther)
    }

    @Test
    fun `onAllowOtherChanged toggles the allowOther flag`() {
        val vm = CreatePollViewModel()
        vm.onAllowOtherChanged(true)
        assertTrue(vm.state.allowOther)
        vm.onAllowOtherChanged(false)
        assertEquals(false, vm.state.allowOther)
    }

    @Test
    fun `otherLabel defaults to empty on a new form`() {
        val vm = CreatePollViewModel()
        assertEquals("", vm.state.forms[0].otherLabel)
    }

    @Test
    fun `onOtherLabelChanged updates only the specified form`() {
        val vm = CreatePollViewModel()
        vm.addLanguage("es")
        vm.onOtherLabelChanged(1, "Otro")
        assertEquals("", vm.state.forms[0].otherLabel)
        assertEquals("Otro", vm.state.forms[1].otherLabel)
    }

    @Test
    fun `buildTranslations includes otherLabel when allowOther is on`() {
        val vm = validFormVm()
        vm.onAllowOtherChanged(true)
        vm.onOtherLabelChanged(0, "Something else")
        assertEquals("Something else", vm.buildTranslations().first().otherLabel)
    }

    @Test
    fun `buildTranslations maps a blank otherLabel to null`() {
        val vm = validFormVm()
        vm.onAllowOtherChanged(true)
        vm.onOtherLabelChanged(0, "   ")
        assertNull(vm.buildTranslations().first().otherLabel)
    }

    @Test
    fun `buildTranslations omits otherLabel when allowOther is off`() {
        val vm = validFormVm()
        vm.onOtherLabelChanged(0, "Something else") // allowOther stays false
        assertNull(vm.buildTranslations().first().otherLabel)
    }

    // -----------------------------------------------------------------------
    // Publish validation (synchronous error path)
    // -----------------------------------------------------------------------

    @Test
    fun `release with completely blank form sets validation error`() {
        val vm = CreatePollViewModel()
        vm.release()
        assertNotNull(vm.state.error)
    }

    @Test
    fun `release with only one non-blank option sets validation error`() {
        val vm = CreatePollViewModel()
        vm.onQuestionChanged(0, "Valid question")
        vm.onOptionChanged(0, 0, "Option A")
        // options[1] is still blank → only 1 valid option
        vm.release()
        assertNotNull(vm.state.error)
    }

    @Test
    fun `release with blank question sets validation error`() {
        val vm = CreatePollViewModel()
        vm.onOptionChanged(0, 0, "Option A")
        vm.onOptionChanged(0, 1, "Option B")
        // question is blank
        vm.release()
        assertNotNull(vm.state.error)
    }

    // -----------------------------------------------------------------------
    // App targeting
    // -----------------------------------------------------------------------

    private fun app(id: String, name: String) =
        AppWithMaskedKey(id = id, name = name, createdAt = 0, maskedKey = "•••")

    /** A VM whose form is valid and whose [listApps] returns [apps]; captures created requests. */
    private fun vmWith(
        vararg apps: AppWithMaskedKey,
        captured: MutableList<CreatePollRequest>,
    ): CreatePollViewModel {
        val vm = CreatePollViewModel(
            createPoll = { captured.add(it) },
            listApps = { apps.toList() },
        )
        vm.onQuestionChanged(0, "Favourite colour?")
        vm.onOptionChanged(0, 0, "Red")
        vm.onOptionChanged(0, 1, "Blue")
        return vm
    }

    @Test
    fun `apps load into state on init`() {
        val vm = CreatePollViewModel(
            createPoll = { },
            listApps = { listOf(app("a", "App A"), app("b", "App B")) },
        )
        assertEquals(listOf("a", "b"), vm.state.apps.map { it.id })
    }

    @Test
    fun `a single available app is auto-selected`() {
        val captured = mutableListOf<CreatePollRequest>()
        val vm = vmWith(app("only", "Only App"), captured = captured)
        assertEquals("only", vm.state.appId)
        vm.release()
        assertEquals("only", captured.single().appId)
    }

    @Test
    fun `release sends the selected appId`() {
        val captured = mutableListOf<CreatePollRequest>()
        val vm = vmWith(app("a", "App A"), app("b", "App B"), captured = captured)
        vm.onAppChanged("b")
        vm.release()
        assertEquals(1, captured.size)
        assertEquals("b", captured.first().appId)
        assertTrue(vm.state.success)
    }

    @Test
    fun `release without a selected app is blocked with SelectApp`() {
        val captured = mutableListOf<CreatePollRequest>()
        val vm = vmWith(app("a", "App A"), app("b", "App B"), captured = captured)
        // Two apps available, none chosen → nothing auto-selected.
        assertNull(vm.state.appId)
        vm.release()
        assertTrue(captured.isEmpty())
        assertEquals(CreatePollError.SelectApp, vm.state.error)
    }

    @Test
    fun `release with no apps available surfaces NoAppsAvailable`() {
        val captured = mutableListOf<CreatePollRequest>()
        val vm = vmWith(captured = captured)
        vm.release()
        assertTrue(captured.isEmpty())
        assertEquals(CreatePollError.NoAppsAvailable, vm.state.error)
    }
}
