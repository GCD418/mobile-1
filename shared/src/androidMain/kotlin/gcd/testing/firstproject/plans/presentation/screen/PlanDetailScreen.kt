package gcd.testing.firstproject.plans.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.resolve
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailEvents
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailState
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.components.buttons.IconActionButton
import gcd.testing.plansync.designsystem.components.buttons.PrimaryButton
import gcd.testing.plansync.designsystem.components.buttons.SecondaryButton
import gcd.testing.plansync.designsystem.components.cards.AppCard
import gcd.testing.plansync.designsystem.components.cards.VoteOptionCard
import gcd.testing.plansync.designsystem.components.labels.AppLabel
import gcd.testing.plansync.designsystem.components.labels.AppLabelVariant
import gcd.testing.plansync.designsystem.components.surfaces.AppSurface
import gcd.testing.plansync.designsystem.components.surfaces.AppSurfaceVariant
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme

@Composable
fun PlanDetailScreen(
    state: PlanDetailState,
    onEvent: (PlanDetailEvents) -> Unit,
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
                onClick = { onEvent(PlanDetailEvents.OnNavigateBack) },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.plan?.title ?: str(R.string.plan_detail_title),
                    style = typography.headingSmall.copy(color = colors.onBackground),
                )
                state.plan?.let { plan ->
                    Text(
                        text = plan.groupName,
                        style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                    )
                }
            }
            state.plan?.let { plan ->
                AppLabel(
                    text = if (plan.status == PlanStatus.CONFIRMED) {
                        str(R.string.status_confirmed)
                    } else {
                        str(R.string.status_voting)
                    },
                    variant = if (plan.status == PlanStatus.CONFIRMED) {
                        AppLabelVariant.Info
                    } else {
                        AppLabelVariant.Primary
                    },
                )
            }
        }

        if (state.isLoading && state.plan == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
        } else if (state.plan != null) {
            val plan = state.plan
            val leadingOption = plan.dateOptions.maxByOrNull { it.voterIds.size }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(spacing.large),
                verticalArrangement = Arrangement.spacedBy(spacing.large),
            ) {
                if (state.notice != null) {
                    item {
                        AppSurface(
                            variant = AppSurfaceVariant.Secondary,
                            borderColor = colors.primary.copy(alpha = 0.4f),
                        ) {
                            Text(
                                text = state.notice.resolve(),
                                style = typography.bodySmall.copy(color = colors.primary),
                            )
                        }
                    }
                }

                // Hero card
                item {
                    AppSurface(variant = AppSurfaceVariant.Hero) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.warning.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PlanSyncIcons.Calendar,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.warning,
                                )
                            }
                            Text(
                                text = plan.groupName,
                                style = typography.label.copy(color = colors.onSurfaceSecondary),
                            )
                        }
                        Text(
                            text = plan.title,
                            style = typography.headingLarge.copy(color = colors.onSurface),
                        )
                        Text(
                            text = str(R.string.plan_created_by, plan.createdByName),
                            style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                        )
                    }
                }

                // Vote header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                        ) {
                            Icon(
                                imageVector = PlanSyncIcons.Calendar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.primary,
                            )
                            Text(
                                text = str(R.string.plan_vote_section_title),
                                style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                            )
                        }
                        AppLabel(
                            text = str(R.string.plan_votes_cast, state.voteSummary.totalVotes),
                            variant = AppLabelVariant.Primary,
                        )
                    }
                }

                // Vote option cards
                items(plan.dateOptions, key = { it.id }) { option ->
                    val stats = state.voteSummary.optionStats[option.id]
                    val isSelected = state.currentUserId in option.voterIds ||
                        plan.confirmedDateOptionId == option.id
                    VoteOptionCard(
                        title = option.dayLabel,
                        subtitle = option.dateLabel,
                        timeLabel = option.timeLabel,
                        voteCount = stats?.count ?: option.voterIds.size,
                        percentage = stats?.percentage ?: 0,
                        selected = isSelected,
                        isLeading = stats?.isLeading == true,
                        leadingLabel = str(R.string.badge_leading),
                        enabled = !state.isUpdating,
                        onClick = { onEvent(PlanDetailEvents.OnVoteOption(option.id)) },
                    )
                }

                if (plan.status == PlanStatus.VOTING && leadingOption != null) {
                    item {
                        PrimaryButton(
                            text = str(R.string.plan_confirm_leading_cta),
                            onClick = { onEvent(PlanDetailEvents.OnConfirmOption(leadingOption.id)) },
                            leadingIcon = PlanSyncIcons.Check,
                            loading = state.isUpdating,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (plan.status == PlanStatus.CONFIRMED) {
                    item {
                        AppLabel(
                            text = str(R.string.plan_confirmed_label),
                            variant = AppLabelVariant.Info,
                            leadingIcon = PlanSyncIcons.Check,
                        )
                    }
                }

                // Proposed location section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                            ) {
                                Icon(
                                    imageVector = PlanSyncIcons.MapPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.primary,
                                )
                                Text(
                                    text = str(R.string.plan_proposed_location),
                                    style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                                )
                            }
                            if (state.venueSuggestionsEnabled) {
                                SecondaryButton(
                                    text = str(R.string.plan_suggest_location),
                                    onClick = { onEvent(PlanDetailEvents.OnOpenLocationPicker) },
                                    leadingIcon = PlanSyncIcons.Plus,
                                )
                            }
                        }

                        if (!state.venueSuggestionsEnabled) {
                            AppCard {
                                Text(
                                    text = str(R.string.plan_venue_disabled_note),
                                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                )
                            }
                        }

                        val venue = plan.proposedVenue
                        if (venue != null) {
                            AppCard(
                                modifier = Modifier.clickable(enabled = state.venueSuggestionsEnabled) {
                                    onEvent(PlanDetailEvents.OnOpenLocationPicker)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = venue.name,
                                            style = typography.headingSmall.copy(color = colors.onSurface),
                                        )
                                        Text(
                                            text = venue.address,
                                            style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                            AppLabel(text = venue.category, variant = AppLabelVariant.Secondary)
                                            AppLabel(text = venue.distanceLabel, variant = AppLabelVariant.Neutral)
                                        }
                                    }
                                    AppLabel(
                                        text = venue.rating.toString(),
                                        variant = AppLabelVariant.Warning,
                                        leadingIcon = PlanSyncIcons.Star,
                                    )
                                }
                            }
                        } else if (state.venueSuggestionsEnabled) {
                            AppCard(
                                onClick = { onEvent(PlanDetailEvents.OnOpenLocationPicker) },
                            ) {
                                Text(
                                    text = str(R.string.plan_no_venue_yet),
                                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
