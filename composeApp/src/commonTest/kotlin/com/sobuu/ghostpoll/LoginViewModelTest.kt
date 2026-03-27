package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.features.login.LoginErrors
import com.sobuu.ghostpoll.features.login.LoginUIEvents
import com.sobuu.ghostpoll.features.login.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Unit tests for [LoginViewModel] covering all synchronous state transitions.
 *
 * Network-dependent paths (actual login success/failure from the server) are
 * covered by the server-side integration tests in [ApplicationTest].
 */
class LoginViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -----------------------------------------------------------------------
    // Empty field validation
    // -----------------------------------------------------------------------

    @Test
    fun `submitting login with blank username and password sets EmptyDataError`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.Login)
        assertEquals(LoginErrors.EmptyDataError, vm.state.error)
    }

    @Test
    fun `submitting login with username but blank password sets EmptyDataError`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.Login)
        assertEquals(LoginErrors.EmptyDataError, vm.state.error)
    }

    @Test
    fun `submitting login with password but blank username sets EmptyDataError`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.onEvent(LoginUIEvents.Login)
        assertEquals(LoginErrors.EmptyDataError, vm.state.error)
    }

    @Test
    fun `empty validation error does not trigger network loading state`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.Login)
        assertEquals(false, vm.state.isLoading)
    }

    // -----------------------------------------------------------------------
    // State mutations — UsernameChanged
    // -----------------------------------------------------------------------

    @Test
    fun `UsernameChanged updates username in state`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        assertEquals("admin", vm.state.username)
    }

    @Test
    fun `UsernameChanged clears existing error`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.Login) // triggers EmptyDataError
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        assertNull(vm.state.error)
    }

    @Test
    fun `UsernameChanged to empty string updates username correctly`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.UsernameChanged(""))
        assertEquals("", vm.state.username)
    }

    // -----------------------------------------------------------------------
    // State mutations — PasswordChanged
    // -----------------------------------------------------------------------

    @Test
    fun `PasswordChanged updates password in state`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        assertEquals("secret", vm.state.password)
    }

    @Test
    fun `PasswordChanged clears existing error`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.Login) // triggers EmptyDataError
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        assertNull(vm.state.error)
    }

    // -----------------------------------------------------------------------
    // Logout
    // -----------------------------------------------------------------------

    @Test
    fun `logout resets state to initial values`() {
        val vm = LoginViewModel()
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.logout()
        assertEquals("", vm.state.username)
        assertEquals("", vm.state.password)
        assertEquals(false, vm.state.loggedIn)
        assertNull(vm.state.error)
    }

    @Test
    fun `logout clears PollClient token`() {
        PollClient.token = "some-token"
        val vm = LoginViewModel()
        vm.logout()
        assertNull(PollClient.token)
    }

    // -----------------------------------------------------------------------
    // Initial state
    // -----------------------------------------------------------------------

    @Test
    fun `initial state has blank credentials and no error`() {
        val vm = LoginViewModel()
        assertEquals("", vm.state.username)
        assertEquals("", vm.state.password)
        assertEquals(false, vm.state.isLoading)
        assertEquals(false, vm.state.loggedIn)
        assertNull(vm.state.error)
    }
}
