package gcd.testing.firstproject.plans.presentation.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.resolve
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerEvents
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerState
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.components.buttons.IconActionButton
import gcd.testing.plansync.designsystem.components.buttons.PrimaryButton
import gcd.testing.plansync.designsystem.components.buttons.SecondaryButton
import gcd.testing.plansync.designsystem.components.cards.AppCard
import gcd.testing.plansync.designsystem.components.inputs.AppTextField
import gcd.testing.plansync.designsystem.components.inputs.SearchField
import gcd.testing.plansync.designsystem.components.labels.AppLabel
import gcd.testing.plansync.designsystem.components.labels.AppLabelVariant
import gcd.testing.plansync.designsystem.components.lists.AppListItem
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme

@Composable
fun LocationPickerScreen(
    state: LocationPickerState,
    onEvent: (LocationPickerEvents) -> Unit,
    canProposeForPlan: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.large, vertical = spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconActionButton(
                icon = PlanSyncIcons.ChevronLeft,
                contentDescription = str(R.string.action_back),
                onClick = { onEvent(LocationPickerEvents.OnNavigateBack) },
            )
            Text(
                text = str(R.string.location_choose_title),
                style = typography.heading.copy(color = colors.onBackground),
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = PlanSyncIcons.MapPin,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.primary,
            )
        }

        // Interactive styled dark map preview inspired by Figma Make
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.large)
                .height(170.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            StyledMapCanvas(
                venues = state.filteredVenues,
                selectedVenueId = state.selectedVenueId,
            )
            val selectedVenue = state.allVenues.firstOrNull { it.id == state.selectedVenueId }
            if (selectedVenue != null && !state.isCustomMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background.copy(alpha = 0.88f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = selectedVenue.name,
                        style = typography.label.copy(color = colors.onSurface),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            item {
                SearchField(
                    query = state.query,
                    onQueryChange = { onEvent(LocationPickerEvents.OnQueryChanged(it)) },
                    placeholder = str(R.string.location_search_placeholder),
                )
            }

            if (state.error != null) {
                item {
                    Text(
                        text = state.error.resolve(),
                        style = typography.bodySmall.copy(color = colors.errorText),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.query.isBlank()) {
                            str(R.string.location_nearby_header)
                        } else {
                            str(R.string.location_results_for, state.query)
                        },
                        style = typography.label.copy(color = colors.onSurfaceSecondary),
                    )
                    Text(
                        text = str(R.string.location_found_count, state.filteredVenues.size),
                        style = typography.labelSmall.copy(color = colors.onSurfaceMuted),
                    )
                }
            }

            if (state.filteredVenues.isEmpty()) {
                item {
                    AppCard {
                        Text(
                            text = str(R.string.location_empty_results),
                            style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                        )
                    }
                }
            } else {
                items(state.filteredVenues, key = { it.id }) { venue ->
                    val isSelected = !state.isCustomMode && state.selectedVenueId == venue.id
                    AppListItem(
                        title = venue.name,
                        subtitle = venue.address,
                        meta = "${venue.category} · ${venue.distanceLabel}",
                        selected = isSelected,
                        onClick = { onEvent(LocationPickerEvents.OnVenueSelected(venue.id)) },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) colors.primary.copy(alpha = 0.14f)
                                        else colors.onSurface.copy(alpha = 0.05f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PlanSyncIcons.MapPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isSelected) colors.primary else colors.onSurfaceMuted,
                                )
                            }
                        },
                        trailingContent = {
                            AppLabel(
                                text = venue.rating.toString(),
                                variant = AppLabelVariant.Warning,
                                leadingIcon = PlanSyncIcons.Star,
                            )
                        },
                    )
                }
            }

            item {
                SecondaryButton(
                    text = str(R.string.location_custom_toggle),
                    onClick = { onEvent(LocationPickerEvents.ToggleCustomMode) },
                    outlined = !state.isCustomMode,
                    leadingIcon = PlanSyncIcons.Plus,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.isCustomMode) {
                item {
                    AppCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                            AppTextField(
                                value = state.customVenueName,
                                onValueChange = { onEvent(LocationPickerEvents.OnCustomNameChanged(it)) },
                                label = str(R.string.location_custom_name_label),
                                placeholder = str(R.string.location_custom_name_placeholder),
                            )
                            AppTextField(
                                value = state.customVenueAddress,
                                onValueChange = { onEvent(LocationPickerEvents.OnCustomAddressChanged(it)) },
                                label = str(R.string.location_custom_addr_label),
                                placeholder = str(R.string.location_custom_addr_placeholder),
                            )
                        }
                    }
                }
            }
        }

        if (canProposeForPlan && state.venueSuggestionsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(spacing.large),
            ) {
                PrimaryButton(
                    text = str(R.string.location_propose_cta),
                    onClick = { onEvent(LocationPickerEvents.OnProposeSelected) },
                    useGradient = true,
                    loading = state.isSubmitting,
                    leadingIcon = PlanSyncIcons.MapPin,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StyledMapCanvas(
    venues: List<Venue>,
    selectedVenueId: String,
) {
    val primary = PlanSyncTheme.colors.primary
    val accent = PlanSyncTheme.colors.accent
    val onPrimary = PlanSyncTheme.colors.onPrimary
    val isDark = PlanSyncTheme.colors.isDark
    val pinInnerInactive = PlanSyncTheme.colors.secondary

    Canvas(modifier = Modifier.fillMaxSize()) {
        val bgColor = if (isDark) Color(0xFF0E1928) else Color(0xFFE6EEF8)
        val roadColor = if (isDark) Color(0xFF192A46) else Color(0xFFFFFFFF)
        val mainRoadColor = if (isDark) Color(0xFF1E3357) else Color(0xFFCBD8EA)
        val blockColor = if (isDark) Color(0xFF0A1320) else Color(0xFFD5E1F0)
        drawRect(color = bgColor)

        // Blocks
        for (row in 0..2) {
            for (col in 0..4) {
                drawRect(
                    color = blockColor,
                    topLeft = Offset(col * (size.width / 5f) + 8f, row * (size.height / 3f) + 8f),
                    size = Size(size.width / 5f - 22f, size.height / 3f - 22f),
                )
            }
        }

        // Roads
        drawRect(roadColor, Offset(0f, size.height * 0.28f), Size(size.width, 12f))
        drawRect(mainRoadColor, Offset(0f, size.height * 0.60f), Size(size.width, 18f))
        drawRect(roadColor, Offset(size.width * 0.25f, 0f), Size(12f, size.height))
        drawRect(mainRoadColor, Offset(size.width * 0.58f, 0f), Size(16f, size.height))

        // Pins
        venues.forEach { venue ->
            val selected = venue.id == selectedVenueId
            val center = Offset(size.width * venue.pinX, size.height * venue.pinY)
            val radius = if (selected) 20f else 14f
            if (selected) {
                drawCircle(
                    color = primary.copy(alpha = 0.25f),
                    radius = 34f,
                    center = center,
                    style = Stroke(width = 3f),
                )
            }
            drawCircle(
                color = if (selected) primary else accent.copy(alpha = 0.78f),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = if (selected) onPrimary else pinInnerInactive,
                radius = radius * 0.42f,
                center = center,
            )
        }
    }
}
