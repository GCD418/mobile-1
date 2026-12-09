package gcd.testing.firstproject.plans.data.datasource

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.Venue
import kotlinx.coroutines.flow.Flow

interface PlanRemoteDataSource {
    fun observePlansForGroups(groupIds: List<String>): Flow<List<PlanEvent>>
    fun observeGroupPlans(groupId: String): Flow<List<PlanEvent>>
    fun observePlan(planId: String): Flow<PlanEvent?>
    suspend fun createPlan(
        groupId: String,
        groupName: String,
        title: String,
        creator: UserProfile,
        dateOptions: List<DateOption>,
        proposedVenue: Venue?,
        expiresAt: Long,
    ): PlanEvent

    suspend fun toggleDateVote(planId: String, dateOptionId: String, user: UserProfile)
    suspend fun confirmDateOption(planId: String, dateOptionId: String)
    suspend fun proposeVenue(planId: String, venue: Venue)
}
