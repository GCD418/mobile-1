package gcd.testing.firstproject.core.config

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import gcd.testing.firstproject.core.util.awaitResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FirebaseRemoteConfigRepository(
    private val remoteConfig: FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance(),
) : RemoteConfigRepository {

    private val _config = MutableStateFlow(AppRemoteConfig())
    override val config: StateFlow<AppRemoteConfig> = _config.asStateFlow()

    init {
        remoteConfig.setConfigSettingsAsync(
            remoteConfigSettings {
                minimumFetchIntervalInSeconds = 60L
            },
        )
        remoteConfig.setDefaultsAsync(
            mapOf(
                AppRemoteConfig.KEY_MAX_GROUP_MEMBERS to AppRemoteConfig.DEFAULT_MAX_GROUP_MEMBERS,
                AppRemoteConfig.KEY_MAX_ACTIVE_PLANS_PER_GROUP to AppRemoteConfig.DEFAULT_MAX_ACTIVE_PLANS_PER_GROUP,
                AppRemoteConfig.KEY_MAX_DATE_OPTIONS_PER_PLAN to AppRemoteConfig.DEFAULT_MAX_DATE_OPTIONS_PER_PLAN,
                AppRemoteConfig.KEY_INVITE_CODE_LENGTH to AppRemoteConfig.DEFAULT_INVITE_CODE_LENGTH,
                AppRemoteConfig.KEY_ENABLE_VENUE_SUGGESTIONS to AppRemoteConfig.DEFAULT_ENABLE_VENUE_SUGGESTIONS,
                AppRemoteConfig.KEY_VOTING_WINDOW_HOURS to AppRemoteConfig.DEFAULT_VOTING_WINDOW_HOURS,
            ),
        )
        _config.value = readSnapshot()
    }

    override suspend fun refresh(): AppRemoteConfig {
        runCatching {
            remoteConfig.fetchAndActivate().awaitResult()
        }
        val latest = readSnapshot()
        _config.value = latest
        return latest
    }

    private fun readSnapshot(): AppRemoteConfig = AppRemoteConfig(
        maxGroupMembers = remoteConfig.getLong(AppRemoteConfig.KEY_MAX_GROUP_MEMBERS).toInt().coerceAtLeast(2),
        maxActivePlansPerGroup = remoteConfig.getLong(AppRemoteConfig.KEY_MAX_ACTIVE_PLANS_PER_GROUP).toInt().coerceAtLeast(1),
        maxDateOptionsPerPlan = remoteConfig.getLong(AppRemoteConfig.KEY_MAX_DATE_OPTIONS_PER_PLAN).toInt().coerceAtLeast(1),
        inviteCodeLength = remoteConfig.getLong(AppRemoteConfig.KEY_INVITE_CODE_LENGTH).toInt().coerceIn(4, 10),
        enableVenueSuggestions = remoteConfig.getBoolean(AppRemoteConfig.KEY_ENABLE_VENUE_SUGGESTIONS),
        votingWindowHours = remoteConfig.getLong(AppRemoteConfig.KEY_VOTING_WINDOW_HOURS).toInt().coerceAtLeast(1),
    )
}
