package gcd.testing.firstproject.core.domain

/**
 * Strongly typed UI message keys emitted by ViewModels in `commonMain`
 * so `androidMain` UI resolves localized copy without hardcoded strings in ViewModels.
 */
sealed interface UiMessage {
    data object EmptyGroupName : UiMessage
    data class InvalidInviteCode(val length: Int) : UiMessage
    data class GroupNotFound(val code: String) : UiMessage
    data class GroupFull(val maxMembers: Int) : UiMessage
    data object GroupCreatedNotice : UiMessage
    data object GroupJoinedNotice : UiMessage
    data object AlreadyInGroupNotice : UiMessage
    data object InviteCodeCopied : UiMessage
    data object EmptyPlanTitle : UiMessage
    data object EmptyDateOptions : UiMessage
    data object PastDateTimeNotAllowed : UiMessage
    data class PlanLimitReached(val maxPlans: Int) : UiMessage
    data class DateOptionsLimitReached(val maxOptions: Int) : UiMessage
    data object VenueSuggestionsDisabled : UiMessage
    data object EmptyVenueName : UiMessage
    data object VenueProposedNotice : UiMessage
    data object DateConfirmedNotice : UiMessage
    data object EmptyDisplayName : UiMessage
    data object ProfileUpdatedNotice : UiMessage
    data class UnexpectedError(val detail: String?) : UiMessage
}
