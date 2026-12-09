package gcd.testing.firstproject

import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.fakes.FakeAuthRepository
import gcd.testing.firstproject.fakes.FakePlanRepository
import gcd.testing.firstproject.fakes.FakeRemoteConfigRepository
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.usecase.CalculateVoteStatsUseCase
import gcd.testing.firstproject.plans.domain.usecase.ConfirmPlanDateUseCase
import gcd.testing.firstproject.plans.domain.usecase.ObservePlanDetailUseCase
import gcd.testing.firstproject.plans.domain.usecase.ProposeVenueUseCase
import gcd.testing.firstproject.plans.domain.usecase.VoteDateOptionUseCase
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerEffects
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerEvents
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerViewModel
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailEvents
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class PlanDetailAndLocationViewModelIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun samplePlan() = PlanEvent(
        id = "plan_1",
        groupId = "grp_1",
        groupName = "Foodies Unite",
        title = "Friday Dinner",
        createdByUserId = "u_other",
        createdByName = "Jordan",
        status = PlanStatus.VOTING,
        dateOptions = listOf(
            DateOption("opt_1", "Friday", "Aug 14", "7:00 PM", voterIds = listOf("u_other")),
            DateOption("opt_2", "Saturday", "Aug 15", "7:30 PM", voterIds = emptyList()),
        ),
    )

    @Test
    fun votingAndConfirmingUpdatesVoteStatsAndPlanStatus() = runTest(testDispatcher) {
        val planRepo = FakePlanRepository(listOf(samplePlan()))
        val authRepo = FakeAuthRepository(UserProfile("u_me", "Alex"))
        val configRepo = FakeRemoteConfigRepository()
        val viewModel = PlanDetailViewModel(
            planId = "plan_1",
            authRepository = authRepo,
            ensureSignedIn = EnsureSignedInUseCase(authRepo),
            observeRemoteConfig = ObserveRemoteConfigUseCase(configRepo),
            observePlanDetail = ObservePlanDetailUseCase(planRepo),
            calculateVoteStats = CalculateVoteStatsUseCase(),
            voteDateOption = VoteDateOptionUseCase(planRepo),
            confirmPlanDate = ConfirmPlanDateUseCase(planRepo),
        )

        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.voteSummary.totalVotes)

        viewModel.emitEvent(PlanDetailEvents.OnVoteOption("opt_1"))
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.voteSummary.totalVotes)

        viewModel.emitEvent(PlanDetailEvents.OnConfirmOption("opt_1"))
        advanceUntilIdle()
        assertEquals(PlanStatus.CONFIRMED, viewModel.state.value.plan?.status)
    }

    @Test
    fun locationPickerProposesVenueAndRespectsRemoteConfigToggle() = runTest(testDispatcher) {
        val planRepo = FakePlanRepository(listOf(samplePlan()))
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(enableVenueSuggestions = true))
        val viewModel = LocationPickerViewModel(
            planId = "plan_1",
            observeRemoteConfig = ObserveRemoteConfigUseCase(configRepo),
            proposeVenue = ProposeVenueUseCase(planRepo, configRepo),
        )

        val effectDeferred = async { viewModel.effects.first() }
        viewModel.emitEvent(LocationPickerEvents.OnQueryChanged("Catch"))
        assertEquals(1, viewModel.state.value.filteredVenues.size)

        viewModel.emitEvent(LocationPickerEvents.OnVenueSelected("catch_la"))
        viewModel.emitEvent(LocationPickerEvents.OnProposeSelected)
        advanceUntilIdle()

        val effect = effectDeferred.await()
        assertIs<LocationPickerEffects.VenueProposed>(effect)
        assertEquals("Catch LA", planRepo.observePlan("plan_1").first()?.proposedVenue?.name)

        // Now disable via Remote Config
        configRepo.setConfig(AppRemoteConfig(enableVenueSuggestions = false))
        advanceUntilIdle()
        viewModel.emitEvent(LocationPickerEvents.OnProposeSelected)
        advanceUntilIdle()
        assertEquals(UiMessage.VenueSuggestionsDisabled, viewModel.state.value.error)
    }
}
