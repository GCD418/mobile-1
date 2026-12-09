package gcd.testing.firstproject.plans.data.repository

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.plans.data.datasource.PlanRemoteDataSource
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.domain.repository.PlanRepository
import kotlinx.coroutines.flow.Flow

class PlanRepositoryImpl(
    private val dataSource: PlanRemoteDataSource,
) : PlanRepository {

    override fun observePlansForGroups(groupIds: List<String>): Flow<List<PlanEvent>> =
        dataSource.observePlansForGroups(groupIds)

    override fun observeGroupPlans(groupId: String): Flow<List<PlanEvent>> =
        dataSource.observeGroupPlans(groupId)

    override fun observePlan(planId: String): Flow<PlanEvent?> =
        dataSource.observePlan(planId)

    override suspend fun createPlan(
        groupId: String,
        groupName: String,
        title: String,
        creator: UserProfile,
        dateOptions: List<DateOption>,
        proposedVenue: Venue?,
        expiresAt: Long,
    ): PlanEvent = dataSource.createPlan(
        groupId = groupId,
        groupName = groupName,
        title = title,
        creator = creator,
        dateOptions = dateOptions,
        proposedVenue = proposedVenue,
        expiresAt = expiresAt,
    )

    override suspend fun toggleDateVote(planId: String, dateOptionId: String, user: UserProfile) {
        dataSource.toggleDateVote(planId, dateOptionId, user)
    }

    override suspend fun confirmDateOption(planId: String, dateOptionId: String) {
        dataSource.confirmDateOption(planId, dateOptionId)
    }

    override suspend fun proposeVenue(planId: String, venue: Venue) {
        dataSource.proposeVenue(planId, venue)
    }
}
