package gcd.testing.firstproject.groups.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import gcd.testing.firstproject.core.locale.resolve
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormEvents
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormMode
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormState
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.components.buttons.IconActionButton
import gcd.testing.plansync.designsystem.components.buttons.PrimaryButton
import gcd.testing.plansync.designsystem.components.buttons.SecondaryButton
import gcd.testing.plansync.designsystem.components.cards.AppCard
import gcd.testing.plansync.designsystem.components.inputs.AppTextField
import gcd.testing.plansync.designsystem.components.labels.AppLabel
import gcd.testing.plansync.designsystem.components.labels.AppLabelVariant
import gcd.testing.plansync.designsystem.components.surfaces.AppSurface
import gcd.testing.plansync.designsystem.components.surfaces.AppSurfaceVariant
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme

@Composable
fun CreateJoinGroupScreen(
    state: GroupFormState,
    onEvent: (GroupFormEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography
    val spacing = PlanSyncTheme.spacing
    val isJoin = state.mode == GroupFormMode.JOIN

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Top Bar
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
                onClick = { onEvent(GroupFormEvents.OnNavigateBack) },
            )
            Text(
                text = if (isJoin) str(R.string.group_join_title) else str(R.string.group_create_title),
                style = typography.heading.copy(color = colors.onBackground),
                modifier = Modifier.weight(1f),
            )
            AppLabel(
                text = str(R.string.badge_live),
                variant = AppLabelVariant.Secondary,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.large),
        ) {
            item {
                AppSurface(
                    variant = AppSurfaceVariant.Hero,
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.medium),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.secondary)
                                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isJoin) PlanSyncIcons.Hash else PlanSyncIcons.Users,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = colors.primary,
                            )
                        }
                        Text(
                            text = if (isJoin) {
                                str(R.string.group_join_hero_title)
                            } else {
                                str(R.string.group_create_hero_title)
                            },
                            style = typography.heading.copy(color = colors.onSurface),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (isJoin) {
                                str(
                                    R.string.group_join_hero_subtitle,
                                    state.inviteCodeLength,
                                    state.maxGroupMembers,
                                )
                            } else {
                                str(R.string.group_create_hero_subtitle)
                            },
                            style = typography.bodySmall.copy(color = colors.onSurfaceSecondary),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            item {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.large)) {
                        if (isJoin) {
                            AppTextField(
                                value = state.inviteCode,
                                onValueChange = { onEvent(GroupFormEvents.OnInviteCodeChanged(it)) },
                                label = str(R.string.group_invite_code_label),
                                placeholder = str(R.string.group_invite_code_placeholder),
                                isCodeField = true,
                                errorText = state.error?.resolve(),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                ),
                            )
                        } else {
                            AppTextField(
                                value = state.name,
                                onValueChange = { onEvent(GroupFormEvents.OnNameChanged(it)) },
                                label = str(R.string.group_name_label),
                                placeholder = str(R.string.group_name_placeholder),
                                errorText = state.error?.resolve(),
                            )

                            AppTextField(
                                value = state.description,
                                onValueChange = { onEvent(GroupFormEvents.OnDescriptionChanged(it)) },
                                label = str(R.string.group_desc_label),
                                placeholder = str(R.string.group_desc_placeholder),
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                Text(
                                    text = str(R.string.group_icon_label),
                                    style = typography.label.copy(color = colors.onSurface),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                                ) {
                                    GroupIconType.entries.forEach { option ->
                                        val selected = state.icon == option
                                        val icon = when (option) {
                                            GroupIconType.CREW -> PlanSyncIcons.Users
                                            GroupIconType.FOOD -> PlanSyncIcons.Star
                                            GroupIconType.MOVIES -> PlanSyncIcons.Zap
                                            GroupIconType.OUTDOORS -> PlanSyncIcons.MapPin
                                        }
                                        val desc = when (option) {
                                            GroupIconType.CREW -> str(R.string.group_icon_crew)
                                            GroupIconType.FOOD -> str(R.string.group_icon_food)
                                            GroupIconType.MOVIES -> str(R.string.group_icon_movies)
                                            GroupIconType.OUTDOORS -> str(R.string.group_icon_outdoors)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (selected) colors.successContainer
                                                    else colors.secondary,
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) colors.primary else colors.inputBorder,
                                                    shape = RoundedCornerShape(12.dp),
                                                )
                                                .clickable { onEvent(GroupFormEvents.OnIconSelected(option)) }
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = desc,
                                                modifier = Modifier.size(20.dp),
                                                tint = if (selected) colors.primary else colors.accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PrimaryButton(
                            text = if (isJoin) {
                                str(R.string.group_join_cta)
                            } else {
                                str(R.string.group_create_cta)
                            },
                            onClick = { onEvent(GroupFormEvents.OnSubmit) },
                            loading = state.isSubmitting,
                            leadingIcon = if (isJoin) PlanSyncIcons.UserPlus else PlanSyncIcons.Plus,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                SecondaryButton(
                    text = if (isJoin) {
                        str(R.string.group_switch_to_create)
                    } else {
                        str(R.string.group_switch_to_join)
                    },
                    onClick = {
                        onEvent(
                            GroupFormEvents.SetMode(
                                if (isJoin) GroupFormMode.CREATE else GroupFormMode.JOIN,
                            ),
                        )
                    },
                    outlined = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
