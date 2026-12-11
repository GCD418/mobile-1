package gcd.testing.firstproject.groups.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.DateOptionsLimitException
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.PlanLimitReachedException
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.groups.domain.usecase.ObserveGroupDetailUseCase
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.usecase.CreatePlanUseCase
import gcd.testing.firstproject.plans.domain.usecase.ObserveGroupPlansUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GroupDetailViewModel(
    private val groupId: String,
    initialNotice: UiMessage?,
    private val ensureSignedIn: EnsureSignedInUseCase,
    private val observeRemoteConfig: ObserveRemoteConfigUseCase,
    private val observeGroupDetail: ObserveGroupDetailUseCase,
    private val observeGroupPlans: ObserveGroupPlansUseCase,
    private val createPlan: CreatePlanUseCase,
    private val currentTimeMillis: () -> Long = { 0L },
) : ViewModel() {

    private val _state = MutableStateFlow(
        GroupDetailState(
            notice = initialNotice,
            maxGroupMembers = observeRemoteConfig().value.maxGroupMembers,
            maxActivePlansPerGroup = observeRemoteConfig().value.maxActivePlansPerGroup,
            maxDateOptionsPerPlan = observeRemoteConfig().value.maxDateOptionsPerPlan,
        ),
    )
    val state = _state.asStateFlow()

    private val _effects = MutableSharedFlow<GroupDetailEffects>()
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                observeGroupDetail(groupId),
                observeGroupPlans(groupId),
                observeRemoteConfig(),
            ) { group, plans, config ->
                Triple(group, plans, config)
            }
                .catch { exception ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = UiMessage.UnexpectedError(exception.message),
                        )
                    }
                }
                .collect { (group, plans, config) ->
                    _state.update {
                        it.copy(
                            group = group,
                            plans = plans,
                            isLoading = false,
                            maxGroupMembers = config.maxGroupMembers,
                            maxActivePlansPerGroup = config.maxActivePlansPerGroup,
                            maxDateOptionsPerPlan = config.maxDateOptionsPerPlan,
                        )
                    }
                }
        }
    }

    private fun emitEffect(effect: GroupDetailEffects) {
        viewModelScope.launch {
            _effects.emit(effect)
        }
    }

    fun emitEvent(event: GroupDetailEvents) {
        when (event) {
            GroupDetailEvents.ToggleCreatePlan -> _state.update {
                it.copy(isCreatingPlan = !it.isCreatingPlan, error = null)
            }
            is GroupDetailEvents.OnPlanTitleChanged -> _state.update {
                it.copy(planTitle = event.value.take(80), error = null)
            }
            is GroupDetailEvents.AddDraftDateOption -> addDraftDateOption(event)
            is GroupDetailEvents.RemoveDraftDateOption -> _state.update { current ->
                current.copy(
                    draftDateOptions = current.draftDateOptions.filterNot { it.id == event.optionId },
                    error = null,
                )
            }
            GroupDetailEvents.SubmitCreatePlan -> submitPlan()
            GroupDetailEvents.OnCopyInviteCode -> {
                val code = _state.value.group?.inviteCode ?: return
                emitEffect(GroupDetailEffects.CopyInviteCode(code))
                _state.update { it.copy(notice = UiMessage.InviteCodeCopied) }
            }
            is GroupDetailEvents.OnPlanClicked -> emitEffect(GroupDetailEffects.NavigateToPlan(event.planId))
            GroupDetailEvents.OnJoinAnotherGroup -> emitEffect(GroupDetailEffects.NavigateToJoin)
            GroupDetailEvents.OnNavigateBack -> emitEffect(GroupDetailEffects.NavigateBack)
        }
    }

    private fun addDraftDateOption(event: GroupDetailEvents.AddDraftDateOption) {
        val current = _state.value
        if (current.draftDateOptions.size >= current.maxDateOptionsPerPlan) {
            _state.update {
                it.copy(error = UiMessage.DateOptionsLimitReached(current.maxDateOptionsPerPlan))
            }
            return
        }
        val now = currentTimeMillis()
        if (event.scheduledAtMillis != null && now > 0L && event.scheduledAtMillis <= now) {
            _state.update { it.copy(error = UiMessage.PastDateTimeNotAllowed) }
            return
        }
        val day = event.dayLabel.trim().ifEmpty { "Option ${current.draftDateOptions.size + 1}" }
        val date = event.dateLabel.trim().ifEmpty { "TBD" }
        val time = event.timeLabel.trim().ifEmpty { "8:00 PM" }
        val newOption = DraftDateOption(
            id = "opt_${current.draftDateOptions.size + 1}_${day.hashCode()}_${event.scheduledAtMillis ?: 0L}",
            dayLabel = day,
            dateLabel = date,
            timeLabel = time,
            scheduledAtMillis = event.scheduledAtMillis,
        )
        _state.update {
            it.copy(draftDateOptions = it.draftDateOptions + newOption, error = null)
        }
    }

    private fun submitPlan() {
        val snapshot = _state.value
        val group = snapshot.group ?: return
        if (snapshot.isSubmittingPlan) return

        _state.update { it.copy(isSubmittingPlan = true, error = null) }
        viewModelScope.launch {
            try {
                val user = ensureSignedIn()
                val activePlansCount = snapshot.plans.count { it.status == PlanStatus.VOTING }
                val options = snapshot.draftDateOptions.map { draft ->
                    DateOption(
                        id = draft.id,
                        dayLabel = draft.dayLabel,
                        dateLabel = draft.dateLabel,
                        timeLabel = draft.timeLabel,
                        scheduledAtMillis = draft.scheduledAtMillis,
                    )
                }
                val created = createPlan(
                    groupId = group.id,
                    groupName = group.name,
                    rawTitle = snapshot.planTitle,
                    creator = user,
                    dateOptions = options,
                    activePlansCount = activePlansCount,
                )
                _state.update {
                    it.copy(
                        isCreatingPlan = false,
                        planTitle = "",
                        draftDateOptions = GroupDetailState.defaultDraftOptions(),
                    )
                }
                emitEffect(GroupDetailEffects.NavigateToPlan(created.id))
            } catch (exception: InvalidInputException) {
                val msg = when (exception.reason) {
                    ValidationReason.EMPTY_PLAN_TITLE -> UiMessage.EmptyPlanTitle
                    ValidationReason.EMPTY_DATE_OPTIONS -> UiMessage.EmptyDateOptions
                    ValidationReason.PAST_DATE_TIME -> UiMessage.PastDateTimeNotAllowed
                    else -> UiMessage.UnexpectedError(exception.message)
                }
                _state.update { it.copy(error = msg) }
            } catch (exception: PlanLimitReachedException) {
                _state.update { it.copy(error = UiMessage.PlanLimitReached(exception.maxPlans)) }
            } catch (exception: DateOptionsLimitException) {
                _state.update { it.copy(error = UiMessage.DateOptionsLimitReached(exception.maxOptions)) }
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            } finally {
                _state.update { it.copy(isSubmittingPlan = false) }
            }
        }
    }
}
