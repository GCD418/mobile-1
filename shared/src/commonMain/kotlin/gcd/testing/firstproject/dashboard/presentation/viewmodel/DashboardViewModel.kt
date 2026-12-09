package gcd.testing.firstproject.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.auth.UpdateDisplayNameUseCase
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.config.RefreshRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.locale.LocalePreferences
import gcd.testing.firstproject.core.locale.SetAppLanguageUseCase
import gcd.testing.firstproject.core.notifications.NotificationPreferences
import gcd.testing.firstproject.core.notifications.PlanNotificationService
import gcd.testing.firstproject.core.notifications.ToggleNotificationsMutedUseCase
import gcd.testing.firstproject.groups.domain.usecase.ObserveUserGroupsUseCase
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.repository.PlanRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val ensureSignedIn: EnsureSignedInUseCase,
    private val updateDisplayName: UpdateDisplayNameUseCase,
    private val observeRemoteConfig: ObserveRemoteConfigUseCase,
    private val refreshRemoteConfig: RefreshRemoteConfigUseCase,
    private val observeUserGroups: ObserveUserGroupsUseCase,
    private val planRepository: PlanRepository,
    private val notificationPreferences: NotificationPreferences,
    private val toggleNotificationsMuted: ToggleNotificationsMutedUseCase,
    private val notificationService: PlanNotificationService,
    private val localePreferences: LocalePreferences,
    private val setAppLanguage: SetAppLanguageUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(
        DashboardState(
            notificationsMuted = notificationPreferences.notificationsMuted.value,
            selectedLanguage = localePreferences.selectedLanguage.value,
            remoteConfig = observeRemoteConfig().value,
        ),
    )
    val state = _state.asStateFlow()

    private val _effects = MutableSharedFlow<DashboardEffects>()
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching { refreshRemoteConfig() }
        }

        viewModelScope.launch {
            val user = try {
                ensureSignedIn()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = UiMessage.UnexpectedError(exception.message),
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    user = user,
                    draftDisplayName = user.displayName,
                )
            }

            observeUserGroups(user.uid)
                .flatMapLatest { groups ->
                    notificationService.start(user.uid, groups.map { it.id }.toSet())
                    if (groups.isEmpty()) {
                        flowOf(groups to emptyList())
                    } else {
                        planRepository.observePlansForGroups(groups.map { it.id })
                            .combine(flowOf(groups)) { plans, grpList -> grpList to plans }
                    }
                }
                .catch { exception ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = UiMessage.UnexpectedError(exception.message),
                        )
                    }
                }
                .collect { (groups, plans) ->
                    _state.update {
                        it.copy(
                            groups = groups,
                            upcomingPlans = plans,
                            pendingVotes = plans.filter { plan -> plan.status == PlanStatus.VOTING },
                            isLoading = false,
                            error = null,
                        )
                    }
                }
        }

        viewModelScope.launch {
            combine(
                notificationPreferences.notificationsMuted,
                localePreferences.selectedLanguage,
                observeRemoteConfig(),
            ) { muted, lang, config ->
                Triple(muted, lang, config)
            }.collect { (muted, lang, config) ->
                _state.update {
                    it.copy(
                        notificationsMuted = muted,
                        selectedLanguage = lang,
                        remoteConfig = config,
                    )
                }
            }
        }

        viewModelScope.launch {
            notificationService.inAppNotifications.collect { event ->
                _state.update { it.copy(activeBanner = event) }
            }
        }
    }

    private fun emitEffect(effect: DashboardEffects) {
        viewModelScope.launch {
            _effects.emit(effect)
        }
    }

    fun emitEvent(event: DashboardEvents) {
        when (event) {
            DashboardEvents.OnToggleNotificationsMute -> {
                toggleNotificationsMuted()
            }
            is DashboardEvents.OnLanguageSelected -> {
                setAppLanguage(event.language)
            }
            DashboardEvents.OnOpenProfileEditor -> _state.update {
                it.copy(
                    isProfileDialogOpen = true,
                    draftDisplayName = it.user?.displayName.orEmpty(),
                    error = null,
                )
            }
            DashboardEvents.OnDismissProfileEditor -> _state.update {
                it.copy(isProfileDialogOpen = false, error = null)
            }
            is DashboardEvents.OnDraftDisplayNameChanged -> _state.update {
                it.copy(draftDisplayName = event.value.take(36), error = null)
            }
            DashboardEvents.OnSaveProfileName -> saveProfileName()
            DashboardEvents.OnRefreshConfig -> viewModelScope.launch {
                runCatching { refreshRemoteConfig() }
            }
            DashboardEvents.OnDismissBanner -> _state.update { it.copy(activeBanner = null) }
            is DashboardEvents.OnOpenPlan -> {
                _state.update { it.copy(activeBanner = null) }
                emitEffect(DashboardEffects.NavigateToPlan(event.planId))
            }
            is DashboardEvents.OnOpenGroup -> emitEffect(DashboardEffects.NavigateToGroup(event.groupId))
            DashboardEvents.OnCreateGroup -> emitEffect(DashboardEffects.NavigateToCreateGroup)
            DashboardEvents.OnJoinGroup -> emitEffect(DashboardEffects.NavigateToJoinGroup)
        }
    }

    private fun saveProfileName() {
        val draft = _state.value.draftDisplayName
        viewModelScope.launch {
            try {
                val updated = updateDisplayName(draft)
                _state.update {
                    it.copy(
                        user = updated,
                        isProfileDialogOpen = false,
                        notice = UiMessage.ProfileUpdatedNotice,
                    )
                }
            } catch (_: InvalidInputException) {
                _state.update { it.copy(error = UiMessage.EmptyDisplayName) }
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            }
        }
    }

    override fun onCleared() {
        notificationService.stop()
        super.onCleared()
    }
}
