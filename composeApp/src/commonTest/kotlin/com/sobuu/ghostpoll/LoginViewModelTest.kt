package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.features.login.LoginErrors
import com.sobuu.ghostpoll.features.login.LoginGateway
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
import kotlin.test.assertTrue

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
        PollClient.clearToken()
    }

    // -----------------------------------------------------------------------
    // Test doubles
    // -----------------------------------------------------------------------

    private class FakeTokenStorage : TokenStorage {
        private var value: String? = null
        var saveCount = 0
        var clearCount = 0

        override fun save(token: String) {
            value = token
            saveCount++
        }

        override fun load(): String? = value

        override fun clear() {
            value = null
            clearCount++
        }
    }

    private class FakeLoginGateway(
        private val response: LoginResponse = LoginResponse("tok", "admin"),
        private val error: Throwable? = null,
    ) : LoginGateway {
        var callCount = 0
        override suspend fun login(username: String, password: String): LoginResponse {
            callCount++
            error?.let { throw it }
            return response
        }
    }

    private class FakeSessionValidator(
        private val result: Boolean = true,
    ) : SessionValidator {
        var callCount = 0
        var lastTokenSeen: String? = null
        override suspend fun validate(token: String): Boolean {
            callCount++
            lastTokenSeen = token
            return result
        }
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

    // -----------------------------------------------------------------------
    // Task 3 — token persistence on login / logout
    // -----------------------------------------------------------------------

    @Test
    fun `successful login persists the token to TokenStorage`() {
        val storage = FakeTokenStorage()
        val gw = FakeLoginGateway(response = LoginResponse("server-token", "admin"))
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = gw,
            sessionValidator = FakeSessionValidator(),
        )
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.onEvent(LoginUIEvents.Login)

        assertEquals("server-token", storage.load())
        assertEquals(1, storage.saveCount)
        assertEquals("server-token", PollClient.token)
        assertTrue(vm.state.loggedIn)
        assertEquals("admin", vm.state.role)
    }

    @Test
    fun `successful login does not call the session validator`() {
        // Validate is only for restore-on-startup, never on a fresh login.
        val validator = FakeSessionValidator()
        val vm = LoginViewModel(
            tokenStorage = FakeTokenStorage(),
            loginGateway = FakeLoginGateway(),
            sessionValidator = validator,
        )
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.onEvent(LoginUIEvents.Login)

        assertEquals(0, validator.callCount)
    }

    @Test
    fun `failed login with invalid credentials does not persist a token`() {
        val storage = FakeTokenStorage()
        val gw = FakeLoginGateway(error = InvalidCredentialsException())
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = gw,
            sessionValidator = FakeSessionValidator(),
        )
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.onEvent(LoginUIEvents.Login)

        assertNull(storage.load())
        assertEquals(0, storage.saveCount)
        assertNull(PollClient.token)
        assertEquals(LoginErrors.InvalidCredentials, vm.state.error)
    }

    @Test
    fun `failed login with network error does not persist a token`() {
        val storage = FakeTokenStorage()
        val gw = FakeLoginGateway(error = RuntimeException("network down"))
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = gw,
            sessionValidator = FakeSessionValidator(),
        )
        vm.onEvent(LoginUIEvents.UsernameChanged("admin"))
        vm.onEvent(LoginUIEvents.PasswordChanged("secret"))
        vm.onEvent(LoginUIEvents.Login)

        assertNull(storage.load())
        assertEquals(0, storage.saveCount)
        assertEquals(LoginErrors.NetworkError, vm.state.error)
    }

    @Test
    fun `logout clears the persisted token`() {
        val storage = FakeTokenStorage()
        storage.save("previously-saved")
        PollClient.token = "previously-saved"
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = FakeLoginGateway(),
            sessionValidator = FakeSessionValidator(),
        )
        vm.logout()

        assertNull(storage.load())
        assertEquals(1, storage.clearCount)
        assertNull(PollClient.token)
    }

    // -----------------------------------------------------------------------
    // Task 4 — eager session restore on startup
    // -----------------------------------------------------------------------

    @Test
    fun `restoreSession with a valid stored token marks the user logged in`() {
        val storage = FakeTokenStorage().apply { save("saved-token") }
        val validator = FakeSessionValidator(result = true)
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = FakeLoginGateway(),
            sessionValidator = validator,
        )
        vm.restoreSession()

        assertEquals(true, vm.state.loggedIn)
        assertEquals(1, validator.callCount)
        assertEquals("saved-token", validator.lastTokenSeen)
        assertEquals("saved-token", PollClient.token)
    }

    @Test
    fun `restoreSession with an invalid stored token clears storage and logs out`() {
        val storage = FakeTokenStorage().apply { save("expired-token") }
        val validator = FakeSessionValidator(result = false)
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = FakeLoginGateway(),
            sessionValidator = validator,
        )
        vm.restoreSession()

        assertEquals(false, vm.state.loggedIn)
        assertEquals(1, validator.callCount)
        assertNull(storage.load(), "Storage should be cleared when the token is invalid")
        assertNull(PollClient.token)
    }

    @Test
    fun `restoreSession with no stored token stays logged out and does not call the validator`() {
        val storage = FakeTokenStorage()
        val validator = FakeSessionValidator()
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = FakeLoginGateway(),
            sessionValidator = validator,
        )
        vm.restoreSession()

        assertEquals(false, vm.state.loggedIn)
        assertEquals(0, validator.callCount)
        assertNull(PollClient.token)
    }

    @Test
    fun `restoreSession with a blank stored token stays logged out`() {
        val storage = FakeTokenStorage() // load() returns null
        val validator = FakeSessionValidator()
        val vm = LoginViewModel(
            tokenStorage = storage,
            loginGateway = FakeLoginGateway(),
            sessionValidator = validator,
        )
        vm.restoreSession()

        assertEquals(false, vm.state.loggedIn)
        assertEquals(0, validator.callCount)
    }
}
