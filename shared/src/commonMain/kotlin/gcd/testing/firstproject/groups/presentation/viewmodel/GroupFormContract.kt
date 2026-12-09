package gcd.testing.firstproject.groups.presentation.viewmodel

import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.groups.domain.model.GroupIconType

enum class GroupFormMode {
    CREATE,
    JOIN,
}

data class GroupFormState(
    val mode: GroupFormMode = GroupFormMode.CREATE,
    val name: String = "",
    val description: String = "",
    val icon: GroupIconType = GroupIconType.CREW,
    val inviteCode: String = "",
    val inviteCodeLength: Int = AppRemoteConfig.DEFAULT_INVITE_CODE_LENGTH,
    val maxGroupMembers: Int = AppRemoteConfig.DEFAULT_MAX_GROUP_MEMBERS,
    val isSubmitting: Boolean = false,
    val error: UiMessage? = null,
)

sealed interface GroupFormEvents {
    data class SetMode(val mode: GroupFormMode) : GroupFormEvents
    data class OnNameChanged(val value: String) : GroupFormEvents
    data class OnDescriptionChanged(val value: String) : GroupFormEvents
    data class OnIconSelected(val icon: GroupIconType) : GroupFormEvents
    data class OnInviteCodeChanged(val value: String) : GroupFormEvents
    data object OnSubmit : GroupFormEvents
    data object OnNavigateBack : GroupFormEvents
}

sealed interface GroupFormEffects {
    data class NavigateToGroup(val groupId: String, val notice: UiMessage) : GroupFormEffects
    data object NavigateBack : GroupFormEffects
}
