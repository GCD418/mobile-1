package gcd.testing.firstproject

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.domain.DateOptionsLimitException
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.PlanLimitReachedException
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.fakes.FakePlanRepository
import gcd.testing.firstproject.fakes.FakeRemoteConfigRepository
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.usecase.CreatePlanUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CreatePlanUseCaseTest {

    private val creator = UserProfile("u1", "Alex Rivera")

    private fun options(count: Int) = (1..count).map { idx ->
        DateOption("opt_$idx", "Day $idx", "Aug ${10 + idx}", "7:00 PM")
    }

    @Test
    fun createsPlanWithVotingWindowFromRemoteConfig() = runTest {
        val repo = FakePlanRepository()
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(votingWindowHours = 24))
        val useCase = CreatePlanUseCase(repo, configRepo) { 1_000_000L }

        val plan = useCase(
            groupId = "grp_1",
            groupName = "Foodies",
            rawTitle = "  Friday Dinner  ",
            creator = creator,
            dateOptions = options(2),
            activePlansCount = 0,
        )

        assertEquals("Friday Dinner", plan.title)
        assertEquals(1_000_000L + 24L * 3_600_000L, plan.expiresAt)
    }

    @Test
    fun enforcesMaxActivePlansPerGroupFromRemoteConfig() = runTest {
        val repo = FakePlanRepository()
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxActivePlansPerGroup = 3))
        val useCase = CreatePlanUseCase(repo, configRepo)

        val exception = assertFailsWith<PlanLimitReachedException> {
            useCase(
                groupId = "grp_1",
                groupName = "Foodies",
                rawTitle = "Brunch",
                creator = creator,
                dateOptions = options(1),
                activePlansCount = 3,
            )
        }
        assertEquals(3, exception.maxPlans)
    }

    @Test
    fun enforcesMaxDateOptionsPerPlanFromRemoteConfig() = runTest {
        val repo = FakePlanRepository()
        val configRepo = FakeRemoteConfigRepository(AppRemoteConfig(maxDateOptionsPerPlan = 2))
        val useCase = CreatePlanUseCase(repo, configRepo)

        val exception = assertFailsWith<DateOptionsLimitException> {
            useCase(
                groupId = "grp_1",
                groupName = "Foodies",
                rawTitle = "Movie Night",
                creator = creator,
                dateOptions = options(3),
                activePlansCount = 0,
            )
        }
        assertEquals(2, exception.maxOptions)
    }

    @Test
    fun rejectsDateOptionsInThePast() = runTest {
        val repo = FakePlanRepository()
        val configRepo = FakeRemoteConfigRepository()
        val now = 5_000_000L
        val useCase = CreatePlanUseCase(repo, configRepo) { now }

        val exception = assertFailsWith<InvalidInputException> {
            useCase(
                groupId = "grp_1",
                groupName = "Foodies",
                rawTitle = "Late Lunch",
                creator = creator,
                dateOptions = listOf(
                    DateOption("opt_past", "Monday", "Aug 10", "1:00 PM", scheduledAtMillis = now - 60_000L),
                ),
                activePlansCount = 0,
            )
        }
        assertEquals(ValidationReason.PAST_DATE_TIME, exception.reason)
    }

    @Test
    fun acceptsDateOptionsInTheFuture() = runTest {
        val repo = FakePlanRepository()
        val configRepo = FakeRemoteConfigRepository()
        val now = 5_000_000L
        val useCase = CreatePlanUseCase(repo, configRepo) { now }

        val plan = useCase(
            groupId = "grp_1",
            groupName = "Foodies",
            rawTitle = "Future Dinner",
            creator = creator,
            dateOptions = listOf(
                DateOption("opt_future", "Tuesday", "Aug 11", "7:00 PM", scheduledAtMillis = now + 3_600_000L),
            ),
            activePlansCount = 0,
        )
        assertEquals(1, plan.dateOptions.size)
        assertEquals(now + 3_600_000L, plan.dateOptions.first().scheduledAtMillis)
    }
}
