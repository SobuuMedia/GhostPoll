package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.features.home.HomeViewModel
import com.sobuu.ghostpoll.features.home.TimeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private fun makePoll(
        id: String = "id",
        status: String,
        scheduledAt: Long = now(),
        durationHours: Int = 24
    ): Poll {
        val expiresAt = scheduledAt + durationHours * 3_600_000L
        return Poll(
            id = id,
            translations = emptyList(),
            duration = durationHours,
            scheduledAt = scheduledAt,
            expiresAt = expiresAt,
            status = status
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
}
