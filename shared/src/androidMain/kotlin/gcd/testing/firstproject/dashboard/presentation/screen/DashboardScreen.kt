package gcd.testing.firstproject.dashboard.presentation.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.AppLanguage
import gcd.testing.firstproject.core.locale.resolve
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.dashboard.presentation.viewmodel.DashboardEvents
import gcd.testing.firstproject.dashboard.presentation.viewmodel.DashboardState
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.components.buttons.IconActionButton
import gcd.testing.plansync.designsystem.components.buttons.IconActionButtonVariant
import gcd.testing.plansync.designsystem.components.buttons.PrimaryButton
import gcd.testing.plansync.designsystem.components.buttons.SecondaryButton
import gcd.testing.plansync.designsystem.components.cards.AppCard
import gcd.testing.plansync.designsystem.components.inputs.AppTextField
import gcd.testing.plansync.designsystem.components.labels.AppLabel
import gcd.testing.plansync.designsystem.components.labels.AppLabelVariant
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme

@Composable
fun DashboardScreen(
    state: DashboardState,
    onEvent: (DashboardEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.large),
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.large, vertical = spacing.medium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = str(R.string.dashboard_greeting),
                        style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                    )
                    Text(
                        text = state.user?.displayName ?: str(R.string.app_display_name),
                        style = typography.headingLarge.copy(color = colors.onBackground),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                ) {
                    val nextLang = when (state.selectedLanguage) {
                        AppLanguage.EN -> AppLanguage.ES
                        AppLanguage.ES -> AppLanguage.EN
                        AppLanguage.SYSTEM -> AppLanguage.ES
                    }
                    AppLabel(
                        text = when (state.selectedLanguage) {
                            AppLanguage.SYSTEM -> str(R.string.language_system)
                            AppLanguage.EN -> str(R.string.language_en)
                            AppLanguage.ES -> str(R.string.language_es)
                        },
                        variant = AppLabelVariant.Secondary,
                        onClick = { onEvent(DashboardEvents.OnLanguageSelected(nextLang)) },
                    )

                    IconActionButton(
                        icon = PlanSyncIcons.Bell,
                        contentDescription = if (state.notificationsMuted) {
                            str(R.string.dashboard_notifications_muted)
                        } else {
                            str(R.string.dashboard_notifications_on)
                        },
                        onClick = { onEvent(DashboardEvents.OnToggleNotificationsMute) },
                        showBadge = !state.notificationsMuted,
                        variant = if (state.notificationsMuted) {
                            IconActionButtonVariant.Subtle
                        } else {
                            IconActionButtonVariant.Tonal
                        },
                    )

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF7C3AED))
                            .clickable { onEvent(DashboardEvents.OnOpenProfileEditor) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.user?.initials ?: "PS",
                            style = typography.label.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        )
                    }
                }
            }
        }

        // Real-time in-app notification banner
        if (state.activeBanner != null) {
            item {
                val banner = state.activeBanner
                AppCard(
                    modifier = Modifier.padding(horizontal = spacing.large),
                    highlighted = true,
                    onClick = { onEvent(DashboardEvents.OnOpenPlan(banner.planId)) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                        ) {
                            Icon(
                                imageVector = PlanSyncIcons.Zap,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.primary,
                            )
                            Text(
                                text = str(
                                    R.string.banner_new_plan,
                                    banner.creatorName,
                                    banner.groupName,
                                    banner.planTitle,
                                ),
                                style = typography.bodySmall.copy(
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                        AppLabel(
                            text = str(R.string.action_dismiss),
                            variant = AppLabelVariant.Neutral,
                            onClick = { onEvent(DashboardEvents.OnDismissBanner) },
                        )
                    }
                }
            }
        }

        // Error or Loading
        if (state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.extraLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.primary)
                }
            }
        } else {
            // Groups Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.large),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = str(R.string.dashboard_your_groups),
                            style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                        )
                        Text(
                            text = str(R.string.dashboard_join_with_code),
                            style = typography.label.copy(color = colors.primary),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEvent(DashboardEvents.OnJoinGroup) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.large),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            NewGroupTile(
                                label = str(R.string.dashboard_new_group),
                                onClick = { onEvent(DashboardEvents.OnCreateGroup) },
                            )
                        }
                        items(state.groups, key = { it.id }) { group ->
                            GroupSummaryTile(
                                group = group,
                                onClick = { onEvent(DashboardEvents.OnOpenGroup(group.id)) },
                            )
                        }
                    }

                    if (state.groups.isEmpty()) {
                        AppCard(
                            modifier = Modifier.padding(horizontal = spacing.large),
                        ) {
                            Text(
                                text = str(R.string.dashboard_empty_groups),
                                style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                            )
                        }
                    }
                }
            }

            // Remote Config summary pill
            item {
                Text(
                    text = str(
                        R.string.dashboard_remote_config_summary,
                        state.remoteConfig.maxGroupMembers,
                        state.remoteConfig.maxActivePlansPerGroup,
                    ),
                    style = typography.labelSmall.copy(color = colors.onSurfaceMuted),
                    modifier = Modifier.padding(horizontal = spacing.large),
                )
            }

            // Upcoming Plans
            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.large),
                    verticalArrangement = Arrangement.spacedBy(spacing.medium),
                ) {
                    Text(
                        text = str(R.string.dashboard_upcoming_plans),
                        style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                    )

                    if (state.upcomingPlans.isEmpty()) {
                        AppCard {
                            Text(
                                text = str(R.string.dashboard_empty_plans),
                                style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                            )
                        }
                    } else {
                        state.upcomingPlans.forEach { plan ->
                            UpcomingPlanCard(
                                plan = plan,
                                onClick = { onEvent(DashboardEvents.OnOpenPlan(plan.id)) },
                            )
                        }
                    }
                }
            }

            // Pending Votes
            if (state.pendingVotes.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = spacing.large),
                        verticalArrangement = Arrangement.spacedBy(spacing.medium),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = str(R.string.dashboard_pending_votes),
                                style = typography.headingSmall.copy(color = colors.onSurfaceSecondary),
                            )
                            AppLabel(
                                text = str(R.string.dashboard_active_badge, state.pendingVotes.size),
                                variant = AppLabelVariant.Primary,
                            )
                        }

                        state.pendingVotes.forEach { plan ->
                            val totalVoters = plan.dateOptions.flatMap { it.voterIds }.distinct().size
                            val groupMembers = state.groups
                                .firstOrNull { it.id == plan.groupId }
                                ?.memberIds?.size?.coerceAtLeast(1) ?: 1
                            val progress = (totalVoters.toFloat() / groupMembers).coerceIn(0f, 1f)

                            AppCard(
                                highlighted = true,
                                onClick = { onEvent(DashboardEvents.OnOpenPlan(plan.id)) },
                            ) {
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
                                            imageVector = PlanSyncIcons.Zap,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = colors.primary,
                                        )
                                        Text(
                                            text = plan.title,
                                            style = typography.headingSmall.copy(color = colors.onSurface),
                                        )
                                    }
                                    Icon(
                                        imageVector = PlanSyncIcons.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.onSurfaceMuted,
                                    )
                                }

                                Text(
                                    text = str(
                                        R.string.dashboard_plan_options_meta,
                                        plan.groupName,
                                        plan.dateOptions.size,
                                    ),
                                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                )

                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = str(R.string.dashboard_voted_progress, totalVoters, groupMembers),
                                        style = typography.labelSmall.copy(color = colors.onSurfaceMuted),
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = typography.labelSmall.copy(color = colors.primary),
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = colors.primary,
                                    trackColor = colors.outline,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isProfileDialogOpen) {
        AlertDialog(
            onDismissRequest = { onEvent(DashboardEvents.OnDismissProfileEditor) },
            containerColor = colors.surface,
            title = {
                Text(
                    text = str(R.string.profile_dialog_title),
                    style = typography.heading.copy(color = colors.onSurface),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                    Text(
                        text = str(R.string.profile_dialog_subtitle),
                        style = typography.bodySmall.copy(color = colors.onSurfaceSecondary),
                    )
                    AppTextField(
                        value = state.draftDisplayName,
                        onValueChange = { onEvent(DashboardEvents.OnDraftDisplayNameChanged(it)) },
                        label = str(R.string.profile_name_label),
                        placeholder = str(R.string.profile_name_placeholder),
                        errorText = state.error?.resolve(),
                    )
                    Text(
                        text = str(R.string.profile_language_label),
                        style = typography.label.copy(color = colors.onSurfaceSecondary),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        AppLanguage.entries.forEach { lang ->
                            val label = when (lang) {
                                AppLanguage.SYSTEM -> str(R.string.language_system)
                                AppLanguage.EN -> str(R.string.language_en)
                                AppLanguage.ES -> str(R.string.language_es)
                            }
                            AppLabel(
                                text = label,
                                variant = AppLabelVariant.Secondary,
                                selected = state.selectedLanguage == lang,
                                onClick = { onEvent(DashboardEvents.OnLanguageSelected(lang)) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = str(R.string.action_save),
                    onClick = { onEvent(DashboardEvents.OnSaveProfileName) },
                )
            },
            dismissButton = {
                SecondaryButton(
                    text = str(R.string.action_cancel),
                    onClick = { onEvent(DashboardEvents.OnDismissProfileEditor) },
                )
            },
        )
    }
}

@Composable
private fun NewGroupTile(
    label: String,
    onClick: () -> Unit,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val dashColor = colors.accent.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .width(124.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.onSurface.copy(alpha = 0.03f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = dashColor,
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                ),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PlanSyncIcons.Plus,
                    contentDescription = label,
                    modifier = Modifier.size(18.dp),
                    tint = colors.primary,
                )
            }
            Text(
                text = label,
                style = typography.label.copy(color = colors.onSurfaceSecondary),
            )
        }
    }
}

@Composable
private fun GroupSummaryTile(
    group: PlanGroup,
    onClick: () -> Unit,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val iconVector = when (group.icon) {
        GroupIconType.CREW -> PlanSyncIcons.Users
        GroupIconType.FOOD -> PlanSyncIcons.Star
        GroupIconType.MOVIES -> PlanSyncIcons.Zap
        GroupIconType.OUTDOORS -> PlanSyncIcons.MapPin
    }
    val memberText = if (group.memberIds.size == 1) {
        str(R.string.dashboard_member_single)
    } else {
        str(R.string.dashboard_members_count, group.memberIds.size)
    }

    Column(
        modifier = Modifier
            .width(134.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4B2A7B), Color(0xFF23163E)),
                ),
            )
            .border(1.dp, Color(0xFF7254AC), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.accent,
                )
            }
            AppLabel(text = group.inviteCode, variant = AppLabelVariant.Secondary)
        }

        Column {
            Text(
                text = group.name,
                style = typography.headingSmall.copy(color = Color.White),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = memberText,
                style = typography.bodySmall.copy(color = Color(0xFFE7DFFE)),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpcomingPlanCard(
    plan: PlanEvent,
    onClick: () -> Unit,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing
    val stripeColor = if (plan.status == PlanStatus.CONFIRMED) colors.info else colors.warning

    AppCard(
        accentStripeColor = stripeColor,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plan.title,
                    style = typography.headingSmall.copy(color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = plan.proposedVenue?.name ?: plan.groupName,
                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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

        val firstOption = plan.dateOptions.firstOrNull {
            it.id == plan.confirmedDateOptionId
        } ?: plan.dateOptions.firstOrNull()

        if (firstOption != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                Icon(
                    imageVector = PlanSyncIcons.Calendar,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = colors.onSurfaceMuted,
                )
                Text(
                    text = "${firstOption.dayLabel}, ${firstOption.dateLabel} · ${firstOption.timeLabel}",
                    style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                )
            }
        }
    }
}
