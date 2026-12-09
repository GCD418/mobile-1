package gcd.testing.firstproject.plans.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.core.domain.VenueSuggestionsDisabledException
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.domain.usecase.ProposeVenueUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocationPickerViewModel(
    private val planId: String?,
    private val observeRemoteConfig: ObserveRemoteConfigUseCase,
    private val proposeVenue: ProposeVenueUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(
        LocationPickerState(
            venueSuggestionsEnabled = observeRemoteConfig().value.enableVenueSuggestions,
        ),
    )
    val state = _state.asStateFlow()

    private val _effects = MutableSharedFlow<LocationPickerEffects>()
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            observeRemoteConfig().collect { config ->
                _state.update { it.copy(venueSuggestionsEnabled = config.enableVenueSuggestions) }
            }
        }
    }

    private fun emitEffect(effect: LocationPickerEffects) {
        viewModelScope.launch {
            _effects.emit(effect)
        }
    }

    fun emitEvent(event: LocationPickerEvents) {
        when (event) {
            is LocationPickerEvents.OnQueryChanged -> _state.update { current ->
                val q = event.value
                val filtered = if (q.isBlank()) {
                    current.allVenues
                } else {
                    current.allVenues.filter {
                        it.name.contains(q, ignoreCase = true) ||
                            it.category.contains(q, ignoreCase = true) ||
                            it.address.contains(q, ignoreCase = true)
                    }
                }
                current.copy(query = q, filteredVenues = filtered, error = null)
            }
            is LocationPickerEvents.OnVenueSelected -> _state.update {
                it.copy(selectedVenueId = event.venueId, isCustomMode = false, error = null)
            }
            LocationPickerEvents.ToggleCustomMode -> _state.update {
                it.copy(isCustomMode = !it.isCustomMode, error = null)
            }
            is LocationPickerEvents.OnCustomNameChanged -> _state.update {
                it.copy(customVenueName = event.value.take(60), error = null)
            }
            is LocationPickerEvents.OnCustomAddressChanged -> _state.update {
                it.copy(customVenueAddress = event.value.take(100), error = null)
            }
            LocationPickerEvents.OnProposeSelected -> submitProposal()
            LocationPickerEvents.OnNavigateBack -> emitEffect(LocationPickerEffects.NavigateBack)
        }
    }

    private fun submitProposal() {
        val snapshot = _state.value
        val targetPlanId = planId
        if (targetPlanId.isNullOrBlank()) {
            emitEffect(LocationPickerEffects.NavigateBack)
            return
        }
        if (snapshot.isSubmitting) return

        val venueToPropose = if (snapshot.isCustomMode) {
            Venue(
                id = "custom_${snapshot.customVenueName.trim().lowercase().replace(" ", "_")}",
                name = snapshot.customVenueName,
                address = snapshot.customVenueAddress.trim().ifEmpty { "Custom Location" },
                category = "Custom Spot",
                rating = 5.0,
                distanceLabel = "Custom",
            )
        } else {
            snapshot.allVenues.firstOrNull { it.id == snapshot.selectedVenueId }
                ?: snapshot.allVenues.first()
        }

        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            try {
                proposeVenue(targetPlanId, venueToPropose)
                emitEffect(LocationPickerEffects.VenueProposed(UiMessage.VenueProposedNotice))
            } catch (_: VenueSuggestionsDisabledException) {
                _state.update { it.copy(error = UiMessage.VenueSuggestionsDisabled) }
            } catch (exception: InvalidInputException) {
                val msg = if (exception.reason == ValidationReason.EMPTY_VENUE_NAME) {
                    UiMessage.EmptyVenueName
                } else {
                    UiMessage.UnexpectedError(exception.message)
                }
                _state.update { it.copy(error = msg) }
            } catch (exception: Exception) {
                _state.update { it.copy(error = UiMessage.UnexpectedError(exception.message)) }
            } finally {
                _state.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
