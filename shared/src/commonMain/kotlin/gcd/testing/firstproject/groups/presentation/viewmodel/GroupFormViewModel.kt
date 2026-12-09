package gcd.testing.firstproject.groups.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.GroupFullException
import gcd.testing.firstproject.core.domain.GroupNotFoundException
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.InviteCodeGenerator
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.groups.domain.usecase.CreateGroupUseCase
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupByCodeUseCase
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupOutcome
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GroupFormViewModel(
    initialMode: GroupFormMode,
    private val ensureSignedIn: EnsureSignedInUseCase,
    private val observeRemoteConfig: ObserveRemoteConfigUseCase,
    private val createGroup: CreateGroupUseCase,
    private val joinGroupByCode: JoinGroupByCodeUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(
        GroupFormState(
            mode = initialMode,
            inviteCodeLength = observeRemoteConfig().value.inviteCodeLength,
            maxGroupMembers = observeRemoteConfig().value.maxGroupMembers,
        ),
    )
    val state = _state.asStateFlow()

    private val _effects = MutableSharedFlow<GroupFormEffects>()
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            observeRemoteConfig().collect { config ->
                _state.update {
                    it.copy(
                        inviteCodeLength = config.inviteCodeLength,
                        maxGroupMembers = config.maxGroupMembers,
                    )
                }
            }
        }
    }

    private fun emitEffect(effect: GroupFormEffects) {
        viewModelScope.launch {
            _effects.emit(effect)
        }
    }

    fun emitEvent(event: GroupFormEvents) {
        when (event) {
            is GroupFormEvents.SetMode -> _state.update {
                it.copy(mode = event.mode, error = null)
            }
            is GroupFormEvents.OnNameChanged -> _state.update {
                it.copy(name = event.value.take(40), error = null)
            }
            is GroupFormEvents.OnDescriptionChanged -> _state.update {
                it.copy(description = event.value.take(100), error = null)
            }
            is GroupFormEvents.OnIconSelected -> _state.update {
                it.copy(icon = event.icon)
            }
            is GroupFormEvents.OnInviteCodeChanged -> _state.update { current ->
                val cleaned = InviteCodeGenerator.normalize(event.value, current.inviteCodeLength)
                current.copy(inviteCode = cleaned, error = null)
            }
            GroupFormEvents.OnSubmit -> submit()
            GroupFormEvents.OnNavigateBack -> emitEffect(GroupFormEffects.NavigateBack)
        }
    }

    private fun submit() {
        val snapshot = _state.value
        if (snapshot.isSubmitting) return

        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            try {
                val user = ensureSignedIn()
                if (snapshot.mode == GroupFormMode.CREATE) {
                    val created = createGroup(
                        rawName = snapshot.name,
                        rawDescription = snapshot.description,
                        icon = snapshot.icon,
                        creator = user,
                    )
                    emitEffect(
                        GroupFormEffects.NavigateToGroup(
                            groupId = created.id,
                            notice = UiMessage.GroupCreatedNotice,
                        ),
                    )
                } else {
                    when (val outcome = joinGroupByCode(snapshot.inviteCode, user)) {
                        is JoinGroupOutcome.Joined -> emitEffect(
                            GroupFormEffects.NavigateToGroup(
                                groupId = outcome.group.id,
                                notice = UiMessage.GroupJoinedNotice,
                            ),
                        )
                        is JoinGroupOutcome.AlreadyMember -> emitEffect(
                            GroupFormEffects.NavigateToGroup(
                                groupId = outcome.group.id,
                                notice = UiMessage.AlreadyInGroupNotice,
                            ),
                        )
                    }
                }
            } catch (exception: InvalidInputException) {
                val message = when (exception.reason) {
                    ValidationReason.EMPTY_GROUP_NAME -> UiMessage.EmptyGroupName
                    ValidationReason.INVALID_INVITE_CODE ->
                        UiMessage.InvalidInviteCode(_state.value.inviteCodeLength)
                    else -> UiMessage.UnexpectedError(exception.message)
                }
                _state.update { it.copy(error = message) }
            } catch (exception: GroupNotFoundException) {
                _state.update { it.copy(error = UiMessage.GroupNotFound(exception.code)) }
            } catch (exception: GroupFullException) {
                _state.update { it.copy(error = UiMessage.GroupFull(exception.maxMembers)) }
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            } finally {
                _state.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
