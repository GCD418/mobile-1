package gcd.testing.firstproject.core.config

import kotlinx.coroutines.flow.StateFlow

class ObserveRemoteConfigUseCase(
    private val repository: RemoteConfigRepository,
) {
    operator fun invoke(): StateFlow<AppRemoteConfig> = repository.config
}

class RefreshRemoteConfigUseCase(
    private val repository: RemoteConfigRepository,
) {
    suspend operator fun invoke(): AppRemoteConfig = repository.refresh()
}
