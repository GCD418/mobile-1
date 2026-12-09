package gcd.testing.firstproject

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.domain.GroupFullException
import gcd.testing.firstproject.core.domain.GroupNotFoundException
import gcd.testing.firstproject.fakes.FakeGroupRepository
import gcd.testing.firstproject.fakes.FakeRemoteConfigRepository
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupByCodeUseCase
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupOutcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class JoinGroupByCodeUseCaseTest {

    private fun sampleGroup(members: List<String>) = PlanGroup(
        id = "grp_1",
        name = "Sunday Crew",
        description = "Weekend outings",
        icon = GroupIconType.CREW,
        inviteCode = "CREW24",
        createdBy = "u1",
        memberIds = members,
        memberNames = members.associateWith { "User $it" },
        createdAt = 1L,
    )

    @Test
    fun joinsGroupWhenWithinRemoteConfigMemberLimit() = runTest {
        val repo = FakeGroupRepository(listOf(sampleGroup(listOf("u1", "u2"))))
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxGroupMembers = 3))
        val useCase = JoinGroupByCodeUseCase(repo, configRepo)

        val outcome = useCase("crew24", UserProfile("u3", "Sam"))

        assertIs<JoinGroupOutcome.Joined>(outcome)
        assertEquals(3, outcome.group.memberIds.size)
    }

    @Test
    fun throwsGroupFullExceptionWhenRemoteConfigLimitReached() = runTest {
        val repo = FakeGroupRepository(listOf(sampleGroup(listOf("u1", "u2"))))
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxGroupMembers = 2))
        val useCase = JoinGroupByCodeUseCase(repo, configRepo)

        val exception = assertFailsWith<GroupFullException> {
            useCase("CREW24", UserProfile("u3", "Sam"))
        }
        assertEquals(2, exception.maxMembers)
    }

    @Test
    fun returnsAlreadyMemberIdempotentlyAndRejectsUnknownCode() = runTest {
        val repo = FakeGroupRepository(listOf(sampleGroup(listOf("u1"))))
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxGroupMembers = 1))
        val useCase = JoinGroupByCodeUseCase(repo, configRepo)

        val already = useCase("CREW24", UserProfile("u1", "Alex"))
        assertIs<JoinGroupOutcome.AlreadyMember>(already)

        assertFailsWith<GroupNotFoundException> {
            useCase("ZZZZ99", UserProfile("u2", "Bob"))
        }
    }
}
