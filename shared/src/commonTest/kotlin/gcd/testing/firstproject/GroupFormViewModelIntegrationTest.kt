package gcd.testing.firstproject

import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.fakes.FakeAuthRepository
import gcd.testing.firstproject.fakes.FakeGroupRepository
import gcd.testing.firstproject.fakes.FakeRemoteConfigRepository
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.groups.domain.usecase.CreateGroupUseCase
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupByCodeUseCase
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormEffects
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormEvents
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormMode
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormViewModel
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
class GroupFormViewModelIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(
        mode: GroupFormMode,
        groupRepo: FakeGroupRepository = FakeGroupRepository(),
        configRepo: FakeRemoteConfigRepository = FakeRemoteConfigRepository(),
        authRepo: FakeAuthRepository = FakeAuthRepository(),
    ) = GroupFormViewModel(
        initialMode = mode,
        ensureSignedIn = EnsureSignedInUseCase(authRepo),
        observeRemoteConfig = ObserveRemoteConfigUseCase(configRepo),
        createGroup = CreateGroupUseCase(groupRepo, configRepo),
        joinGroupByCode = JoinGroupByCodeUseCase(groupRepo, configRepo),
    )

    @Test
    fun creatingValidGroupEmitsNavigateToGroupEffect() = runTest(testDispatcher) {
        val viewModel = buildViewModel(GroupFormMode.CREATE)
        val effectDeferred = async { viewModel.effects.first() }

        viewModel.emitEvent(GroupFormEvents.OnNameChanged("Weekend Warriors"))
        viewModel.emitEvent(GroupFormEvents.OnIconSelected(GroupIconType.OUTDOORS))
        viewModel.emitEvent(GroupFormEvents.OnSubmit)
        advanceUntilIdle()

        val effect = effectDeferred.await()
        assertIs<GroupFormEffects.NavigateToGroup>(effect)
        assertEquals(UiMessage.GroupCreatedNotice, effect.notice)
    }

    @Test
    fun joiningFullGroupSurfacesRemoteConfigLimitErrorInState() = runTest(testDispatcher) {
        val fullGroup = PlanGroup(
            id = "grp_full",
            name = "Full Crew",
            description = "",
            icon = GroupIconType.CREW,
            inviteCode = "FULL24",
            createdBy = "u_owner",
            memberIds = listOf("u_owner", "u_friend"),
            memberNames = mapOf("u_owner" to "Owner", "u_friend" to "Friend"),
            createdAt = 1L,
        )
        val groupRepo = FakeGroupRepository(listOf(fullGroup))
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxGroupMembers = 2))
        val authRepo = FakeAuthRepository(UserProfile("u_new", "New User"))
        val viewModel = buildViewModel(
            mode = GroupFormMode.JOIN,
            groupRepo = groupRepo,
            configRepo = configRepo,
            authRepo = authRepo,
        )

        viewModel.emitEvent(GroupFormEvents.OnInviteCodeChanged("full24"))
        viewModel.emitEvent(GroupFormEvents.OnSubmit)
        advanceUntilIdle()

        assertEquals(UiMessage.GroupFull(2), viewModel.state.value.error)
    }
}
