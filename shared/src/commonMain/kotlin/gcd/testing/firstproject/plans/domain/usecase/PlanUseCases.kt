package gcd.testing.firstproject.plans.domain.usecase

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.RemoteConfigRepository
import gcd.testing.firstproject.core.domain.DateOptionsLimitException
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.PlanLimitReachedException
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.core.domain.VenueSuggestionsDisabledException
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.domain.repository.PlanRepository
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

data class VoteOptionStats(
    val count: Int,
    val percentage: Int,
    val isLeading: Boolean,
)

data class PlanVoteSummary(
    val totalVotes: Int,
    val optionStats: Map<String, VoteOptionStats>,
)

class CalculateVoteStatsUseCase {
    operator fun invoke(options: List<DateOption>): PlanVoteSummary {
        val total = options.sumOf { it.voterIds.size }
        val maxVotes = options.maxOfOrNull { it.voterIds.size } ?: 0
        val stats = options.associate { option ->
            val count = option.voterIds.size
            val pct = if (total == 0) 0 else ((count * 100.0) / total).roundToInt()
            option.id to VoteOptionStats(
                count = count,
                percentage = pct,
                isLeading = maxVotes > 0 && count == maxVotes,
            )
        }
        return PlanVoteSummary(totalVotes = total, optionStats = stats)
    }
}

class ObserveGroupPlansUseCase(
    private val repository: PlanRepository,
) {
    operator fun invoke(groupId: String): Flow<List<PlanEvent>> =
        repository.observeGroupPlans(groupId)
}

class ObservePlanDetailUseCase(
    private val repository: PlanRepository,
) {
    operator fun invoke(planId: String): Flow<PlanEvent?> =
        repository.observePlan(planId)
}

class CreatePlanUseCase(
    private val repository: PlanRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
    private val currentTimeMillis: () -> Long = { 0L },
) {
    suspend operator fun invoke(
        groupId: String,
        groupName: String,
        rawTitle: String,
        creator: UserProfile,
        dateOptions: List<DateOption>,
        activePlansCount: Int,
        proposedVenue: Venue? = null,
    ): PlanEvent {
        val title = rawTitle.trim()
        if (title.isEmpty()) {
            throw InvalidInputException(ValidationReason.EMPTY_PLAN_TITLE)
        }
        if (dateOptions.isEmpty()) {
            throw InvalidInputException(ValidationReason.EMPTY_DATE_OPTIONS)
        }

        val config = remoteConfigRepository.config.value
        if (activePlansCount >= config.maxActivePlansPerGroup) {
            throw PlanLimitReachedException(config.maxActivePlansPerGroup)
        }
        if (dateOptions.size > config.maxDateOptionsPerPlan) {
            throw DateOptionsLimitException(config.maxDateOptionsPerPlan)
        }

        val now = currentTimeMillis()
        if (now > 0L && dateOptions.any { it.scheduledAtMillis != null && it.scheduledAtMillis <= now }) {
            throw InvalidInputException(ValidationReason.PAST_DATE_TIME)
        }
        val expiresAt = if (now > 0L) {
            now + config.votingWindowHours * 3_600_000L
        } else {
            config.votingWindowHours * 3_600_000L
        }

        return repository.createPlan(
            groupId = groupId,
            groupName = groupName,
            title = title,
            creator = creator,
            dateOptions = dateOptions,
            proposedVenue = proposedVenue,
            expiresAt = expiresAt,
        )
    }
}

class VoteDateOptionUseCase(
    private val repository: PlanRepository,
) {
    suspend operator fun invoke(planId: String, dateOptionId: String, user: UserProfile) {
        repository.toggleDateVote(planId, dateOptionId, user)
    }
}

class ConfirmPlanDateUseCase(
    private val repository: PlanRepository,
) {
    suspend operator fun invoke(planId: String, dateOptionId: String) {
        repository.confirmDateOption(planId, dateOptionId)
    }
}

class ProposeVenueUseCase(
    private val repository: PlanRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    suspend operator fun invoke(planId: String, venue: Venue) {
        if (!remoteConfigRepository.config.value.enableVenueSuggestions) {
            throw VenueSuggestionsDisabledException()
        }
        if (venue.name.trim().isEmpty()) {
            throw InvalidInputException(ValidationReason.EMPTY_VENUE_NAME)
        }
        repository.proposeVenue(planId, venue.copy(name = venue.name.trim()))
    }
}
