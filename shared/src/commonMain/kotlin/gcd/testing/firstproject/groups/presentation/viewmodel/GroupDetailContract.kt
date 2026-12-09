package gcd.testing.firstproject.groups.presentation.viewmodel

import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.plans.domain.model.PlanEvent

data class DraftDateOption(
    val id: String,
    val dayLabel: String,
    val dateLabel: String,
    val timeLabel: String,
)

data class GroupDetailState(
    val group: PlanGroup? = null,
    val plans: List<PlanEvent> = emptyList(),
    val isLoading: Boolean = true,
    val notice: UiMessage? = null,
    val error: UiMessage? = null,
    val isCreatingPlan: Boolean = false,
    val planTitle: String = "",
    val draftDateOptions: List<DraftDateOption> = defaultDraftOptions(),
    val isSubmittingPlan: Boolean = false,
    val maxGroupMembers: Int = AppRemoteConfig.DEFAULT_MAX_GROUP_MEMBERS,
    val maxActivePlansPerGroup: Int = AppRemoteConfig.DEFAULT_MAX_ACTIVE_PLANS_PER_GROUP,
    val maxDateOptionsPerPlan: Int = AppRemoteConfig.DEFAULT_MAX_DATE_OPTIONS_PER_PLAN,
) {
    companion object {
        fun defaultDraftOptions(): List<DraftDateOption> = listOf(
            DraftDateOption(id = "opt_1", dayLabel = "Friday", dateLabel = "Aug 14", timeLabel = "7:00 PM"),
            DraftDateOption(id = "opt_2", dayLabel = "Saturday", dateLabel = "Aug 15", timeLabel = "7:30 PM"),
        )
    }
}

sealed interface GroupDetailEvents {
    data object ToggleCreatePlan : GroupDetailEvents
    data class OnPlanTitleChanged(val value: String) : GroupDetailEvents
    data class AddDraftDateOption(val dayLabel: String, val dateLabel: String, val timeLabel: String) : GroupDetailEvents
    data class RemoveDraftDateOption(val optionId: String) : GroupDetailEvents
    data object SubmitCreatePlan : GroupDetailEvents
    data object OnCopyInviteCode : GroupDetailEvents
    data class OnPlanClicked(val planId: String) : GroupDetailEvents
    data object OnJoinAnotherGroup : GroupDetailEvents
    data object OnNavigateBack : GroupDetailEvents
}

sealed interface GroupDetailEffects {
    data class CopyInviteCode(val code: String) : GroupDetailEffects
    data class ShowMessage(val message: UiMessage) : GroupDetailEffects
    data class NavigateToPlan(val planId: String) : GroupDetailEffects
    data object NavigateToJoin : GroupDetailEffects
    data object NavigateBack : GroupDetailEffects
}
