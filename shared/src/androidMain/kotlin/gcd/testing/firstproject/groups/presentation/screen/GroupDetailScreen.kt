package gcd.testing.firstproject.groups.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.resolve
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupDetailEvents
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupDetailState
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.components.buttons.IconActionButton
import gcd.testing.plansync.designsystem.components.buttons.PrimaryButton
import gcd.testing.plansync.designsystem.components.buttons.SecondaryButton
import gcd.testing.plansync.designsystem.components.cards.AppCard
import gcd.testing.plansync.designsystem.components.inputs.AppTextField
import gcd.testing.plansync.designsystem.components.labels.AppLabel
import gcd.testing.plansync.designsystem.components.labels.AppLabelVariant
import gcd.testing.plansync.designsystem.components.lists.AppListItem
import gcd.testing.plansync.designsystem.components.surfaces.AppSurface
import gcd.testing.plansync.designsystem.components.surfaces.AppSurfaceVariant
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme

@Composable
fun GroupDetailScreen(
    state: GroupDetailState,
    onEvent: (GroupDetailEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing

    var newDay by remember { mutableStateOf("") }
    var newDate by remember { mutableStateOf("") }
    var newTime by remember { mutableStateOf("") }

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
                icon = PlanSyncIcons.ArrowLeft,
                contentDescription = str(R.string.action_back),
                onClick = { onEvent(GroupDetailEvents.OnNavigateBack) },
            )
            Text(
                text = str(R.string.group_detail_title),
                style = typography.heading.copy(color = colors.onBackground),
                modifier = Modifier.weight(1f),
            )
            state.group?.let { group ->
                AppLabel(
                    text = str(
                        R.string.group_detail_capacity,
                        group.memberIds.size,
                        state.maxGroupMembers,
                    ),
                    variant = AppLabelVariant.Secondary,
                )
            }
        }

        if (state.isLoading && state.group == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
        } else {
            val group = state.group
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                            ) {
                                Icon(
                                    imageVector = PlanSyncIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.primary,
                                )
                                Text(
                                    text = state.notice.resolve(),
                                    style = typography.bodySmall.copy(color = colors.primary),
                                )
                            }
                        }
                    }
                }

                if (group != null) {
                    // Group info card
                    item {
                        val iconVector = when (group.icon) {
                            GroupIconType.CREW -> PlanSyncIcons.Users
                            GroupIconType.FOOD -> PlanSyncIcons.Star
                            GroupIconType.MOVIES -> PlanSyncIcons.Zap
                            GroupIconType.OUTDOORS -> PlanSyncIcons.MapPin
                        }
                        AppCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.secondary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = colors.accent,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.name,
                                        style = typography.heading.copy(color = colors.onSurface),
                                    )
                                    val membersSummary = if (group.memberIds.size == 1) {
                                        str(R.string.dashboard_member_single)
                                    } else {
                                        str(R.string.dashboard_members_count, group.memberIds.size)
                                    }
                                    Text(
                                        text = membersSummary,
                                        style = typography.bodySmall.copy(color = colors.onSurfaceSecondary),
                                    )
                                    if (group.description.isNotBlank()) {
                                        Text(
                                            text = group.description,
                                            style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Invite code panel
                    item {
                        AppSurface(variant = AppSurfaceVariant.Hero) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                            ) {
                                Icon(
                                    imageVector = PlanSyncIcons.Hash,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.accent,
                                )
                                Text(
                                    text = str(R.string.group_invite_section_title),
                                    style = typography.headingSmall.copy(color = colors.onSurface),
                                )
                            }
                            Text(
                                text = str(R.string.group_invite_section_desc),
                                style = typography.bodySmall.copy(color = colors.onSurfaceSecondary),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.background)
                                    .border(1.dp, colors.inputBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = group.inviteCode,
                                    style = typography.code.copy(color = colors.primary),
                                )
                                SecondaryButton(
                                    text = str(R.string.action_copy),
                                    onClick = { onEvent(GroupDetailEvents.OnCopyInviteCode) },
                                    leadingIcon = PlanSyncIcons.Copy,
                                )
                            }
                        }
                    }

                    // Plans section
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = str(R.string.group_plans_section_title),
                                style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                            )
                            AppLabel(
                                text = "${state.plans.size}/${state.maxActivePlansPerGroup}",
                                variant = AppLabelVariant.Secondary,
                            )
                        }
                    }

                    if (state.plans.isEmpty()) {
                        item {
                            AppCard {
                                Text(
                                    text = str(R.string.group_plans_empty),
                                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                )
                            }
                        }
                    } else {
                        items(state.plans, key = { it.id }) { plan ->
                            AppListItem(
                                title = plan.title,
                                subtitle = plan.proposedVenue?.name ?: "${plan.dateOptions.size} date options",
                                onClick = { onEvent(GroupDetailEvents.OnPlanClicked(plan.id)) },
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.secondary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = PlanSyncIcons.Calendar,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = colors.primary,
                                        )
                                    }
                                },
                                trailingContent = {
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
                                },
                            )
                        }
                    }

                    // Create plan inline form or CTA
                    item {
                        if (state.isCreatingPlan) {
                            AppCard(highlighted = true) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                    AppTextField(
                                        value = state.planTitle,
                                        onValueChange = { onEvent(GroupDetailEvents.OnPlanTitleChanged(it)) },
                                        label = str(R.string.group_plan_title_label),
                                        placeholder = str(R.string.group_plan_title_placeholder),
                                        errorText = state.error?.resolve(),
                                    )

                                    Text(
                                        text = str(
                                            R.string.group_plan_options_label,
                                            state.draftDateOptions.size,
                                            state.maxDateOptionsPerPlan,
                                        ),
                                        style = typography.label.copy(color = colors.onSurfaceSecondary),
                                    )

                                    state.draftDateOptions.forEach { option ->
                                        AppListItem(
                                            title = "${option.dayLabel}, ${option.dateLabel}",
                                            subtitle = option.timeLabel,
                                            trailingContent = if (state.draftDateOptions.size > 1) {
                                                {
                                                    IconActionButton(
                                                        icon = PlanSyncIcons.Close,
                                                        contentDescription = null,
                                                        onClick = {
                                                            onEvent(GroupDetailEvents.RemoveDraftDateOption(option.id))
                                                        },
                                                        size = 30.dp,
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                        )
                                    }

                                    if (state.draftDateOptions.size < state.maxDateOptionsPerPlan) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                            AppTextField(
                                                value = newDay,
                                                onValueChange = { newDay = it },
                                                placeholder = str(R.string.group_plan_day_placeholder),
                                                modifier = Modifier.weight(1f),
                                            )
                                            AppTextField(
                                                value = newDate,
                                                onValueChange = { newDate = it },
                                                placeholder = str(R.string.group_plan_date_placeholder),
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppTextField(
                                                value = newTime,
                                                onValueChange = { newTime = it },
                                                placeholder = str(R.string.group_plan_time_placeholder),
                                                modifier = Modifier.weight(1f),
                                            )
                                            SecondaryButton(
                                                text = str(R.string.group_plan_add_option),
                                                onClick = {
                                                    onEvent(
                                                        GroupDetailEvents.AddDraftDateOption(
                                                            dayLabel = newDay,
                                                            dateLabel = newDate,
                                                            timeLabel = newTime,
                                                        ),
                                                    )
                                                    newDay = ""
                                                    newDate = ""
                                                    newTime = ""
                                                },
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                        SecondaryButton(
                                            text = str(R.string.action_cancel),
                                            onClick = { onEvent(GroupDetailEvents.ToggleCreatePlan) },
                                            outlined = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        PrimaryButton(
                                            text = str(R.string.group_plan_submit),
                                            onClick = { onEvent(GroupDetailEvents.SubmitCreatePlan) },
                                            loading = state.isSubmittingPlan,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        } else {
                            PrimaryButton(
                                text = str(R.string.group_new_plan_cta),
                                onClick = { onEvent(GroupDetailEvents.ToggleCreatePlan) },
                                leadingIcon = PlanSyncIcons.Plus,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
