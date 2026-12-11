package gcd.testing.firstproject.core.domain

enum class ValidationReason {
    EMPTY_GROUP_NAME,
    INVALID_INVITE_CODE,
    EMPTY_PLAN_TITLE,
    EMPTY_DATE_OPTIONS,
    PAST_DATE_TIME,
    EMPTY_DISPLAY_NAME,
    EMPTY_VENUE_NAME,
}

sealed class PlanSyncException(message: String) : Exception(message)

class GroupFullException(val maxMembers: Int) :
    PlanSyncException("Group reached max capacity of $maxMembers members")

class GroupNotFoundException(val code: String) :
    PlanSyncException("No group found for invite code $code")

class PlanLimitReachedException(val maxPlans: Int) :
    PlanSyncException("Group reached max active plans limit of $maxPlans")

class DateOptionsLimitException(val maxOptions: Int) :
    PlanSyncException("Plan exceeded max date options limit of $maxOptions")

class VenueSuggestionsDisabledException :
    PlanSyncException("Venue suggestions are currently disabled by Remote Config")

class InvalidInputException(val reason: ValidationReason) :
    PlanSyncException("Invalid input: $reason")
