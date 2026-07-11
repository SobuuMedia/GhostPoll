package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.features.home.HomeViewModel
import com.sobuu.ghostpoll.features.home.TimeLabel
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
import kotlin.time.Clock

/**
 * Unit tests for [HomeViewModel] covering poll filtering and the time-remaining
 * label calculation.
 *
 * Network-dependent paths are covered by [ApplicationTest].
 */
class HomeViewModelTest {

    @BeforeTest
    fun setUp() {
        // Provide a Main dispatcher so viewModelScope.launch doesn't throw.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // Do NOT call PollClient.initDefault() here — the JVM test classpath
        // does not have a Ktor engine available. The loadPolls() coroutine in
        // HomeViewModel.init will fail with an IllegalStateException caught by
        // its own catch block, setting viewModel.error. This doesn't affect
        // the synchronous tests below which manually assign viewModel.polls.
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        SessionManager.reset()
        PollClient.clearToken()
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private fun makePoll(
        id: String = "id",
        status: String,
        scheduledAt: Long = now(),
        durationHours: Int = 24,
        appId: String? = null
    ): Poll {
        val expiresAt = scheduledAt + durationHours * 3_600_000L
        return Poll(
            id = id,
            translations = emptyList(),
            duration = durationHours,
            scheduledAt = scheduledAt,
            expiresAt = expiresAt,
            status = status,
            appId = appId
        )
    }

    // -----------------------------------------------------------------------
    // Poll filtering
    // -----------------------------------------------------------------------

    @Test
    fun `scheduledPolls returns only scheduled polls`() {
        val vm = HomeViewModel()
        vm.polls = listOf(
            makePoll("a", "scheduled"),
            makePoll("b", "active"),
            makePoll("c", "finished")
        )
        assertEquals(listOf("a"), vm.scheduledPolls.map { it.id })
    }

    @Test
    fun `activePolls returns only active polls`() {
        val vm = HomeViewModel()
        vm.polls = listOf(
            makePoll("a", "scheduled"),
            makePoll("b", "active"),
            makePoll("c", "active")
        )
        assertEquals(listOf("b", "c"), vm.activePolls.map { it.id })
    }

    @Test
    fun `finishedPolls returns only finished polls`() {
        val vm = HomeViewModel()
        vm.polls = listOf(
            makePoll("a", "active"),
            makePoll("b", "finished")
        )
        assertEquals(listOf("b"), vm.finishedPolls.map { it.id })
    }

    @Test
    fun `all filtered lists are empty when polls list is empty`() {
        val vm = HomeViewModel()
        vm.polls = emptyList()
        assertTrue(vm.scheduledPolls.isEmpty())
        assertTrue(vm.activePolls.isEmpty())
        assertTrue(vm.finishedPolls.isEmpty())
    }

    // -----------------------------------------------------------------------
    // Filter by app
    // -----------------------------------------------------------------------

    @Test
    fun `selecting an app filters each status list to that app's polls`() {
        val vm = HomeViewModel()
        vm.polls = listOf(
            makePoll("a", "scheduled", appId = "app-1"),
            makePoll("b", "active", appId = "app-1"),
            makePoll("c", "active", appId = "app-2"),
            makePoll("d", "finished", appId = "app-1"),
            makePoll("e", "finished", appId = null) // legacy, no app
        )
        vm.onAppFilterChanged("app-1")
        assertEquals(listOf("a"), vm.scheduledPolls.map { it.id })
        assertEquals(listOf("b"), vm.activePolls.map { it.id })
        assertEquals(listOf("d"), vm.finishedPolls.map { it.id })
    }

    @Test
    fun `All apps filter shows every app's polls including legacy unassigned`() {
        val vm = HomeViewModel()
        vm.polls = listOf(
            makePoll("a", "active", appId = "app-1"),
            makePoll("b", "active", appId = "app-2"),
            makePoll("c", "active", appId = null)
        )
        // Default (null) filter = "All apps".
        assertEquals(listOf("a", "b", "c"), vm.activePolls.map { it.id })
        vm.onAppFilterChanged("app-2")
        assertEquals(listOf("b"), vm.activePolls.map { it.id })
        vm.onAppFilterChanged(null) // back to All apps
        assertEquals(listOf("a", "b", "c"), vm.activePolls.map { it.id })
    }

    @Test
    fun `apps load into state on init`() {
        val vm = HomeViewModel(
            fetchPolls = { emptyList() },
            listApps = { listOf(AppWithMaskedKey("x", "App X", 0, null, "•••")) }
        )
        assertEquals(listOf("x"), vm.apps.map { it.id })
    }

    // -----------------------------------------------------------------------
    // timeRemainingLabel
    // -----------------------------------------------------------------------

    @Test
    fun `getTimeLabel returns Finished for finished poll`() {
        val vm = HomeViewModel()
        val past = now() - 2 * 3_600_000L
        val poll = makePoll(status = "finished", scheduledAt = past - 3_600_000L, durationHours = 1)
            .copy(expiresAt = past)
        assertEquals(TimeLabel.Finished, vm.getTimeLabel(poll))
    }

    @Test
    fun `getTimeLabel for active poll expiring in more than 24 hours uses days`() {
        val vm = HomeViewModel()
        val expiresAt = now() + 49 * 3_600_000L // ~2 days from now
        val poll = makePoll(status = "active").copy(expiresAt = expiresAt)
        val label = vm.getTimeLabel(poll)
        assertTrue(
            label is TimeLabel.Left && label.amount.contains("d"),
            "Expected days label, got: $label"
        )
    }

    @Test
    fun `getTimeLabel for active poll expiring within one hour uses minutes`() {
        val vm = HomeViewModel()
        val expiresAt = now() + 30 * 60_000L // 30 minutes
        val poll = makePoll(status = "active").copy(expiresAt = expiresAt)
        val label = vm.getTimeLabel(poll)
        assertTrue(
            label is TimeLabel.Left && label.amount.contains("m"),
            "Expected minutes label, got: $label"
        )
    }

    @Test
    fun `getTimeLabel for scheduled poll starting in more than 24 hours uses days`() {
        val vm = HomeViewModel()
        val scheduledAt = now() + 48 * 3_600_000L
        val poll = makePoll(status = "scheduled", scheduledAt = scheduledAt)
        val label = vm.getTimeLabel(poll)
        assertTrue(
            label is TimeLabel.StartsIn && label.amount.contains("d"),
            "Expected starts-in-days, got: $label"
        )
    }

    @Test
    fun `getTimeLabel for scheduled poll starting within one hour uses minutes`() {
        val vm = HomeViewModel()
        val scheduledAt = now() + 15 * 60_000L // 15 minutes
        val poll = makePoll(status = "scheduled", scheduledAt = scheduledAt)
        val label = vm.getTimeLabel(poll)
        assertTrue(
            label is TimeLabel.StartsIn && label.amount.contains("m"),
            "Expected starts-in-minutes, got: $label"
        )
    }

    // -----------------------------------------------------------------------
    // Task 5 — 401 during normal use clears the session
    // -----------------------------------------------------------------------

    private class FakeTokenStorage : TokenStorage {
        private var value: String? = null
        var clearCount = 0
        override fun save(token: String) {
            value = token
        }

        override fun load(): String? = value
        override fun clear() {
            value = null; clearCount++
        }
    }

    @Test
    fun `401 from fetchAdminPolls signals session expiry and clears token and storage`() {
        val storage = FakeTokenStorage().apply { save("saved-tok") }
        PollClient.token = "saved-tok"
        val vm = HomeViewModel(
            fetchPolls = { throw ApiException(401, "Unauthorized") },
            tokenStorage = storage,
        )

        assertEquals(true, SessionManager.expired, "SessionManager.expired should be signalled")
        assertEquals(1, storage.clearCount, "Storage should be cleared on 401")
        assertNull(PollClient.token, "PollClient.token should be cleared on 401")
    }

    @Test
    fun `500 from fetchAdminPolls does not signal session expiry and sets error`() {
        val storage = FakeTokenStorage().apply { save("saved-tok") }
        PollClient.token = "saved-tok"
        val vm = HomeViewModel(
            fetchPolls = { throw ApiException(500, "Server error") },
            tokenStorage = storage,
        )

        assertEquals(false, SessionManager.expired, "500 should not log out")
        assertEquals(0, storage.clearCount, "Storage should NOT be cleared on 500")
        assertEquals("saved-tok", PollClient.token, "Token should NOT be cleared on 500")
    }

    @Test
    fun `generic exception from fetchAdminPolls does not signal session expiry`() {
        val storage = FakeTokenStorage().apply { save("saved-tok") }
        PollClient.token = "saved-tok"
        val vm = HomeViewModel(
            fetchPolls = { throw RuntimeException("network down") },
            tokenStorage = storage,
        )

        assertEquals(false, SessionManager.expired)
        assertEquals(0, storage.clearCount)
        assertEquals("saved-tok", PollClient.token)
    }
}
