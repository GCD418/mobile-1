package gcd.testing.firstproject.plans.presentation.viewmodel

import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.usecase.PlanVoteSummary

data class PlanDetailState(
    val plan: PlanEvent? = null,
    val currentUserId: String = "",
    val voteSummary: PlanVoteSummary = PlanVoteSummary(totalVotes = 0, optionStats = emptyMap()),
    val venueSuggestionsEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val notice: UiMessage? = null,
    val error: UiMessage? = null,
)

sealed interface PlanDetailEvents {
    data class OnVoteOption(val dateOptionId: String) : PlanDetailEvents
    data class OnConfirmOption(val dateOptionId: String) : PlanDetailEvents
    data object OnOpenLocationPicker : PlanDetailEvents
    data object OnNavigateBack : PlanDetailEvents
}

sealed interface PlanDetailEffects {
    data class NavigateToLocationPicker(val planId: String) : PlanDetailEffects
    data class ShowMessage(val message: UiMessage) : PlanDetailEffects
    data object NavigateBack : PlanDetailEffects
}
