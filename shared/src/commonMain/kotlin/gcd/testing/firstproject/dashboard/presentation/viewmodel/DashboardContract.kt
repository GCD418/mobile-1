package gcd.testing.firstproject.dashboard.presentation.viewmodel

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.locale.AppLanguage
import gcd.testing.firstproject.core.notifications.PlanNotificationEvent
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.plans.domain.model.PlanEvent

data class DashboardState(
    val user: UserProfile? = null,
    val groups: List<PlanGroup> = emptyList(),
    val upcomingPlans: List<PlanEvent> = emptyList(),
    val pendingVotes: List<PlanEvent> = emptyList(),
    val notificationsMuted: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    val remoteConfig: AppRemoteConfig = AppRemoteConfig(),
    val activeBanner: PlanNotificationEvent? = null,
    val isProfileDialogOpen: Boolean = false,
    val draftDisplayName: String = "",
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val notice: UiMessage? = null,
)

sealed interface DashboardEvents {
    data object OnToggleNotificationsMute : DashboardEvents
    data class OnLanguageSelected(val language: AppLanguage) : DashboardEvents
    data object OnOpenProfileEditor : DashboardEvents
    data object OnDismissProfileEditor : DashboardEvents
    data class OnDraftDisplayNameChanged(val value: String) : DashboardEvents
    data object OnSaveProfileName : DashboardEvents
    data object OnRefreshConfig : DashboardEvents
    data object OnDismissBanner : DashboardEvents
    data class OnOpenPlan(val planId: String) : DashboardEvents
    data class OnOpenGroup(val groupId: String) : DashboardEvents
    data object OnCreateGroup : DashboardEvents
    data object OnJoinGroup : DashboardEvents
}

sealed interface DashboardEffects {
    data class NavigateToPlan(val planId: String) : DashboardEffects
    data class NavigateToGroup(val groupId: String) : DashboardEffects
    data object NavigateToCreateGroup : DashboardEffects
    data object NavigateToJoinGroup : DashboardEffects
}
