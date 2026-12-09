package gcd.testing.firstproject.plans.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gcd.testing.firstproject.core.auth.AuthRepository
import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.plans.domain.usecase.CalculateVoteStatsUseCase
import gcd.testing.firstproject.plans.domain.usecase.ConfirmPlanDateUseCase
import gcd.testing.firstproject.plans.domain.usecase.ObservePlanDetailUseCase
import gcd.testing.firstproject.plans.domain.usecase.PlanVoteSummary
import gcd.testing.firstproject.plans.domain.usecase.VoteDateOptionUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlanDetailViewModel(
    private val planId: String,
    private val authRepository: AuthRepository,
    private val ensureSignedIn: EnsureSignedInUseCase,
    private val observeRemoteConfig: ObserveRemoteConfigUseCase,
    private val observePlanDetail: ObservePlanDetailUseCase,
    private val calculateVoteStats: CalculateVoteStatsUseCase,
    private val voteDateOption: VoteDateOptionUseCase,
    private val confirmPlanDate: ConfirmPlanDateUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(
        PlanDetailState(
            currentUserId = authRepository.currentUser.value?.uid.orEmpty(),
            venueSuggestionsEnabled = observeRemoteConfig().value.enableVenueSuggestions,
        ),
    )
    val state = _state.asStateFlow()

    private val _effects = MutableSharedFlow<PlanDetailEffects>()
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching { ensureSignedIn() }
        }
        viewModelScope.launch {
            combine(
                observePlanDetail(planId),
                authRepository.currentUser,
                observeRemoteConfig(),
            ) { plan, user, config ->
                Triple(plan, user, config)
            }
                .catch { exception ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = UiMessage.UnexpectedError(exception.message),
                        )
                    }
                }
                .collect { (plan, user, config) ->
                    val summary = plan?.let { calculateVoteStats(it.dateOptions) }
                        ?: PlanVoteSummary(0, emptyMap())
                    _state.update {
                        it.copy(
                            plan = plan,
                            currentUserId = user?.uid.orEmpty(),
                            voteSummary = summary,
                            venueSuggestionsEnabled = config.enableVenueSuggestions,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    private fun emitEffect(effect: PlanDetailEffects) {
        viewModelScope.launch {
            _effects.emit(effect)
        }
    }

    fun emitEvent(event: PlanDetailEvents) {
        when (event) {
            is PlanDetailEvents.OnVoteOption -> vote(event.dateOptionId)
            is PlanDetailEvents.OnConfirmOption -> confirm(event.dateOptionId)
            PlanDetailEvents.OnOpenLocationPicker -> {
                if (!_state.value.venueSuggestionsEnabled) {
                    emitEffect(PlanDetailEffects.ShowMessage(UiMessage.VenueSuggestionsDisabled))
                } else {
                    emitEffect(PlanDetailEffects.NavigateToLocationPicker(planId))
                }
            }
            PlanDetailEvents.OnNavigateBack -> emitEffect(PlanDetailEffects.NavigateBack)
        }
    }

    private fun vote(dateOptionId: String) {
        if (_state.value.isUpdating) return
        _state.update { it.copy(isUpdating = true, error = null) }
        viewModelScope.launch {
            try {
                val user = ensureSignedIn()
                voteDateOption(planId, dateOptionId, user)
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            } finally {
                _state.update { it.copy(isUpdating = false) }
            }
        }
    }

    private fun confirm(dateOptionId: String) {
        if (_state.value.isUpdating) return
        _state.update { it.copy(isUpdating = true, error = null) }
        viewModelScope.launch {
            try {
                confirmPlanDate(planId, dateOptionId)
                _state.update { it.copy(notice = UiMessage.DateConfirmedNotice) }
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            } finally {
                _state.update { it.copy(isUpdating = false) }
            }
        }
    }
}
