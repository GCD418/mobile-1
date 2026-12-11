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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.LocalLocalizedContext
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    state: GroupDetailState,
    onEvent: (GroupDetailEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing
    val localizedContext = LocalLocalizedContext.current

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingPickedDateUtcMillis by remember { mutableStateOf<Long?>(null) }
    var timePickerError by remember { mutableStateOf<String?>(null) }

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
                                subtitle = plan.proposedVenue?.name
                                    ?: str(R.string.group_plan_options_count, plan.dateOptions.size),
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

                                    if (state.draftDateOptions.isEmpty()) {
                                        Text(
                                            text = str(R.string.group_plan_no_options_hint),
                                            style = typography.bodySmall.copy(color = colors.onSurfaceMuted),
                                        )
                                    } else {
                                        state.draftDateOptions.forEach { option ->
                                            AppListItem(
                                                title = "${option.dayLabel}, ${option.dateLabel}",
                                                subtitle = option.timeLabel,
                                                trailingContent = {
                                                    IconActionButton(
                                                        icon = PlanSyncIcons.Close,
                                                        contentDescription = null,
                                                        onClick = {
                                                            onEvent(GroupDetailEvents.RemoveDraftDateOption(option.id))
                                                        },
                                                        size = 30.dp,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    if (state.draftDateOptions.size < state.maxDateOptionsPerPlan) {
                                        SecondaryButton(
                                            text = str(R.string.group_plan_pick_datetime),
                                            onClick = { showDatePicker = true },
                                            leadingIcon = PlanSyncIcons.Calendar,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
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

    if (showDatePicker) {
        val localNow = remember { Calendar.getInstance() }
        val currentYear = localNow.get(Calendar.YEAR)
        val todayStartUtcMillis = remember {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localNow.get(Calendar.YEAR),
                    localNow.get(Calendar.MONTH),
                    localNow.get(Calendar.DAY_OF_MONTH),
                    0,
                    0,
                    0,
                )
            }.timeInMillis
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayStartUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis >= todayStartUtcMillis

                override fun isSelectableYear(year: Int): Boolean =
                    year >= currentYear
            },
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                PrimaryButton(
                    text = str(R.string.picker_next),
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        if (selected != null && selected >= todayStartUtcMillis) {
                            pendingPickedDateUtcMillis = selected
                            timePickerError = null
                            showDatePicker = false
                        }
                    },
                )
            },
            dismissButton = {
                SecondaryButton(
                    text = str(R.string.action_cancel),
                    onClick = { showDatePicker = false },
                    outlined = true,
                )
            },
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = str(R.string.picker_select_date_title),
                        style = typography.headingSmall,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                    )
                },
            )
        }
    }

    val pickedDateUtc = pendingPickedDateUtcMillis
    if (pickedDateUtc != null) {
        val utcCal = remember(pickedDateUtc) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = pickedDateUtc
            }
        }
        val localNow = Calendar.getInstance()
        val isToday = utcCal.get(Calendar.YEAR) == localNow.get(Calendar.YEAR) &&
            utcCal.get(Calendar.MONTH) == localNow.get(Calendar.MONTH) &&
            utcCal.get(Calendar.DAY_OF_MONTH) == localNow.get(Calendar.DAY_OF_MONTH)

        val defaultHour = if (isToday) (localNow.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23) else 19
        val defaultMinute = if (isToday && defaultHour == 23 && localNow.get(Calendar.HOUR_OF_DAY) == 23) 59 else 0

        val timePickerState = rememberTimePickerState(
            initialHour = defaultHour,
            initialMinute = defaultMinute,
        )

        AlertDialog(
            onDismissRequest = {
                pendingPickedDateUtcMillis = null
                timePickerError = null
            },
            containerColor = colors.surface,
            title = {
                Text(
                    text = str(R.string.picker_select_time_title),
                    style = typography.heading.copy(color = colors.onSurface),
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.medium),
                ) {
                    TimePicker(state = timePickerState)
                    if (timePickerError != null) {
                        Text(
                            text = timePickerError.orEmpty(),
                            style = typography.bodySmall.copy(color = colors.errorText),
                        )
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = str(R.string.picker_confirm),
                    onClick = {
                        val combinedLocal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val epochMillis = combinedLocal.timeInMillis
                        if (epochMillis <= System.currentTimeMillis()) {
                            timePickerError = localizedContext.getString(R.string.msg_past_date_time)
                        } else {
                            val appLocale = localizedContext.resources.configuration.locales.get(0) ?: Locale.getDefault()
                            val dateObj = Date(epochMillis)
                            val dayRaw = SimpleDateFormat("EEEE", appLocale).format(dateObj)
                            val dayLabel = dayRaw.replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase(appLocale) else it.toString()
                            }
                            val dateLabel = SimpleDateFormat("MMM d", appLocale).format(dateObj)
                            val timeLabel = SimpleDateFormat("h:mm a", appLocale).format(dateObj)

                            onEvent(
                                GroupDetailEvents.AddDraftDateOption(
                                    dayLabel = dayLabel,
                                    dateLabel = dateLabel,
                                    timeLabel = timeLabel,
                                    scheduledAtMillis = epochMillis,
                                ),
                            )
                            pendingPickedDateUtcMillis = null
                            timePickerError = null
                        }
                    },
                )
            },
            dismissButton = {
                SecondaryButton(
                    text = str(R.string.action_cancel),
                    onClick = {
                        pendingPickedDateUtcMillis = null
                        timePickerError = null
                    },
                    outlined = true,
                )
            },
        )
    }
}
