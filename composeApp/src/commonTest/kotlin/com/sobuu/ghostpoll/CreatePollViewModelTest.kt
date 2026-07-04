package com.sobuu.ghostpoll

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
    fun `addLanguage appends a form with the next available language`() {
        val vm = CreatePollViewModel()
        vm.addLanguage()
        assertEquals(2, vm.state.forms.size)
        assertEquals("es", vm.state.forms[1].language)
    }

    @Test
    fun `addLanguage fills all supported languages without duplicates`() {
        val vm = CreatePollViewModel()
        repeat(vm.supportedLanguages.size - 1) { vm.addLanguage() }
        assertEquals(vm.supportedLanguages.size, vm.state.forms.size)
        val langs = vm.state.forms.map { it.language }
        assertEquals(langs.size, langs.toSet().size) // no duplicates
    }

    @Test
    fun `addLanguage does nothing when all languages are already in use`() {
        val vm = CreatePollViewModel()
        repeat(vm.supportedLanguages.size) { vm.addLanguage() }
        val countBefore = vm.state.forms.size
        vm.addLanguage()
        assertEquals(countBefore, vm.state.forms.size)
    }

    @Test
    fun `removeLanguage removes the form at the given index`() {
        val vm = CreatePollViewModel()
        vm.addLanguage() // adds "es" at index 1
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
        vm.addLanguage()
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
}
