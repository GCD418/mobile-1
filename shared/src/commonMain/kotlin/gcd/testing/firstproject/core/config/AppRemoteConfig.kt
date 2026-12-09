package gcd.testing.firstproject.core.config

/**
 * Remote-configurable operational limits and feature flags managed via Firebase Remote Config.
 */
data class AppRemoteConfig(
    val maxGroupMembers: Int = DEFAULT_MAX_GROUP_MEMBERS,
    val maxActivePlansPerGroup: Int = DEFAULT_MAX_ACTIVE_PLANS_PER_GROUP,
    val maxDateOptionsPerPlan: Int = DEFAULT_MAX_DATE_OPTIONS_PER_PLAN,
    val inviteCodeLength: Int = DEFAULT_INVITE_CODE_LENGTH,
    val enableVenueSuggestions: Boolean = DEFAULT_ENABLE_VENUE_SUGGESTIONS,
    val votingWindowHours: Int = DEFAULT_VOTING_WINDOW_HOURS,
) {
    companion object {
        const val KEY_MAX_GROUP_MEMBERS = "max_group_members"
        const val KEY_MAX_ACTIVE_PLANS_PER_GROUP = "max_active_plans_per_group"
        const val KEY_MAX_DATE_OPTIONS_PER_PLAN = "max_date_options_per_plan"
        const val KEY_INVITE_CODE_LENGTH = "invite_code_length"
        const val KEY_ENABLE_VENUE_SUGGESTIONS = "enable_venue_suggestions"
        const val KEY_VOTING_WINDOW_HOURS = "voting_window_hours"

        const val DEFAULT_MAX_GROUP_MEMBERS = 12
        const val DEFAULT_MAX_ACTIVE_PLANS_PER_GROUP = 10
        const val DEFAULT_MAX_DATE_OPTIONS_PER_PLAN = 5
        const val DEFAULT_INVITE_CODE_LENGTH = 6
        const val DEFAULT_ENABLE_VENUE_SUGGESTIONS = true
        const val DEFAULT_VOTING_WINDOW_HOURS = 48
    }
}
