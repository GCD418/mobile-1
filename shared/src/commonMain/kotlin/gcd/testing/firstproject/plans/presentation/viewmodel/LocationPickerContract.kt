package gcd.testing.firstproject.plans.presentation.viewmodel

import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.domain.model.VenueCatalog

data class LocationPickerState(
    val query: String = "",
    val allVenues: List<Venue> = VenueCatalog.curatedVenues,
    val filteredVenues: List<Venue> = VenueCatalog.curatedVenues,
    val selectedVenueId: String = VenueCatalog.curatedVenues.first().id,
    val customVenueName: String = "",
    val customVenueAddress: String = "",
    val isCustomMode: Boolean = false,
    val venueSuggestionsEnabled: Boolean = true,
    val isSubmitting: Boolean = false,
    val error: UiMessage? = null,
)

sealed interface LocationPickerEvents {
    data class OnQueryChanged(val value: String) : LocationPickerEvents
    data class OnVenueSelected(val venueId: String) : LocationPickerEvents
    data object ToggleCustomMode : LocationPickerEvents
    data class OnCustomNameChanged(val value: String) : LocationPickerEvents
    data class OnCustomAddressChanged(val value: String) : LocationPickerEvents
    data object OnProposeSelected : LocationPickerEvents
    data object OnNavigateBack : LocationPickerEvents
}

sealed interface LocationPickerEffects {
    data class VenueProposed(val message: UiMessage) : LocationPickerEffects
    data object NavigateBack : LocationPickerEffects
}
