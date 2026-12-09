package gcd.testing.firstproject.core.config

import kotlinx.coroutines.flow.StateFlow

interface RemoteConfigRepository {
    val config: StateFlow<AppRemoteConfig>
    suspend fun refresh(): AppRemoteConfig
}
