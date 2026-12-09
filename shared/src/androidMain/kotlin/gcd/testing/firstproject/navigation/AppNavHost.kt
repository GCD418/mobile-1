package gcd.testing.firstproject.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.core.locale.LocalLocalizedContext
import gcd.testing.firstproject.core.locale.str
import gcd.testing.firstproject.dashboard.presentation.screen.DashboardScreen
import gcd.testing.firstproject.dashboard.presentation.viewmodel.DashboardEffects
import gcd.testing.firstproject.dashboard.presentation.viewmodel.DashboardViewModel
import gcd.testing.firstproject.groups.presentation.screen.CreateJoinGroupScreen
import gcd.testing.firstproject.groups.presentation.screen.GroupDetailScreen
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupDetailEffects
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupDetailViewModel
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormEffects
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormMode
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormViewModel
import gcd.testing.firstproject.plans.presentation.screen.LocationPickerScreen
import gcd.testing.firstproject.plans.presentation.screen.PlanDetailScreen
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerEffects
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerViewModel
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailEffects
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailViewModel
import gcd.testing.firstproject.shared.R
import gcd.testing.plansync.designsystem.icons.PlanSyncIcons
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavHost(
    initialPlanId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val localizedContext = LocalLocalizedContext.current
    val appContext = LocalContext.current
    val colors = PlanSyncTheme.colors
    val typography = PlanSyncTheme.typography

    LaunchedEffect(initialPlanId) {
        if (!initialPlanId.isNullOrBlank()) {
            navController.navigate(NavRoute.PlanDetail(initialPlanId)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val showBottomBar = currentDest?.hasRoute<NavRoute.Dashboard>() == true ||
        (currentDest?.hasRoute<NavRoute.LocationPicker>() == true &&
            backStackEntry?.toRoute<NavRoute.LocationPicker>()?.planId == null)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = colors.surface,
                    contentColor = colors.onSurface,
                    tonalElevation = 0.dp,
                ) {
                    val onDashboard = currentDest?.hasRoute<NavRoute.Dashboard>() == true
                    val onExplore = currentDest?.hasRoute<NavRoute.LocationPicker>() == true

                    NavigationBarItem(
                        selected = onDashboard,
                        onClick = {
                            navController.navigate(NavRoute.Dashboard) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = PlanSyncIcons.Home,
                                contentDescription = str(R.string.nav_home),
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = { Text(str(R.string.nav_home), style = typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.primary,
                            selectedTextColor = colors.primary,
                            indicatorColor = colors.primary.copy(alpha = 0.14f),
                            unselectedIconColor = colors.onSurfaceMuted,
                            unselectedTextColor = colors.onSurfaceMuted,
                        ),
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = { navController.navigate(NavRoute.CreateGroup) },
                        icon = {
                            Icon(
                                imageVector = PlanSyncIcons.Plus,
                                contentDescription = str(R.string.dashboard_new_group),
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = { Text(str(R.string.dashboard_new_group), style = typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.primary,
                            selectedTextColor = colors.primary,
                            indicatorColor = colors.primary.copy(alpha = 0.14f),
                            unselectedIconColor = colors.onSurfaceMuted,
                            unselectedTextColor = colors.onSurfaceMuted,
                        ),
                    )

                    NavigationBarItem(
                        selected = onExplore,
                        onClick = {
                            navController.navigate(NavRoute.LocationPicker(planId = null)) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = PlanSyncIcons.Map,
                                contentDescription = str(R.string.nav_explore),
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = { Text(str(R.string.nav_explore), style = typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.primary,
                            selectedTextColor = colors.primary,
                            indicatorColor = colors.primary.copy(alpha = 0.14f),
                            unselectedIconColor = colors.onSurfaceMuted,
                            unselectedTextColor = colors.onSurfaceMuted,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoute.Dashboard,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable<NavRoute.Dashboard> {
                val viewModel: DashboardViewModel = koinViewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is DashboardEffects.NavigateToPlan ->
                                navController.navigate(NavRoute.PlanDetail(effect.planId))
                            is DashboardEffects.NavigateToGroup ->
                                navController.navigate(NavRoute.GroupDetail(effect.groupId))
                            DashboardEffects.NavigateToCreateGroup ->
                                navController.navigate(NavRoute.CreateGroup)
                            DashboardEffects.NavigateToJoinGroup ->
                                navController.navigate(NavRoute.JoinGroup)
                        }
                    }
                }

                DashboardScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                )
            }

            composable<NavRoute.CreateGroup> {
                val viewModel: GroupFormViewModel = koinViewModel(
                    key = "group_form_create",
                    parameters = { parametersOf(GroupFormMode.CREATE) },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is GroupFormEffects.NavigateToGroup -> {
                                navController.navigate(
                                    NavRoute.GroupDetail(
                                        groupId = effect.groupId,
                                        justCreated = effect.notice == UiMessage.GroupCreatedNotice,
                                        justJoined = effect.notice == UiMessage.GroupJoinedNotice,
                                    ),
                                ) {
                                    popUpTo<NavRoute.CreateGroup> { inclusive = true }
                                }
                            }
                            GroupFormEffects.NavigateBack -> navController.popBackStack()
                        }
                    }
                }

                CreateJoinGroupScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                )
            }

            composable<NavRoute.JoinGroup> {
                val viewModel: GroupFormViewModel = koinViewModel(
                    key = "group_form_join",
                    parameters = { parametersOf(GroupFormMode.JOIN) },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is GroupFormEffects.NavigateToGroup -> {
                                navController.navigate(
                                    NavRoute.GroupDetail(
                                        groupId = effect.groupId,
                                        justCreated = effect.notice == UiMessage.GroupCreatedNotice,
                                        justJoined = effect.notice == UiMessage.GroupJoinedNotice,
                                    ),
                                ) {
                                    popUpTo<NavRoute.JoinGroup> { inclusive = true }
                                }
                            }
                            GroupFormEffects.NavigateBack -> navController.popBackStack()
                        }
                    }
                }

                CreateJoinGroupScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                )
            }

            composable<NavRoute.GroupDetail> { entry ->
                val route = entry.toRoute<NavRoute.GroupDetail>()
                val initialNotice = when {
                    route.justCreated -> UiMessage.GroupCreatedNotice
                    route.justJoined -> UiMessage.GroupJoinedNotice
                    else -> null
                }
                val viewModel: GroupDetailViewModel = koinViewModel(
                    key = "group_detail_${route.groupId}",
                    parameters = { parametersOf(route.groupId, initialNotice) },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is GroupDetailEffects.CopyInviteCode -> {
                                val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Invite Code", effect.code))
                                snackbarHostState.showSnackbar(localizedContext.getString(R.string.msg_invite_copied))
                            }
                            is GroupDetailEffects.ShowMessage -> {
                                snackbarHostState.showSnackbar(effect.message.toString())
                            }
                            is GroupDetailEffects.NavigateToPlan ->
                                navController.navigate(NavRoute.PlanDetail(effect.planId))
                            GroupDetailEffects.NavigateToJoin ->
                                navController.navigate(NavRoute.JoinGroup)
                            GroupDetailEffects.NavigateBack -> navController.popBackStack()
                        }
                    }
                }

                GroupDetailScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                )
            }

            composable<NavRoute.PlanDetail> { entry ->
                val route = entry.toRoute<NavRoute.PlanDetail>()
                val viewModel: PlanDetailViewModel = koinViewModel(
                    key = "plan_detail_${route.planId}",
                    parameters = { parametersOf(route.planId) },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is PlanDetailEffects.NavigateToLocationPicker ->
                                navController.navigate(NavRoute.LocationPicker(effect.planId))
                            is PlanDetailEffects.ShowMessage ->
                                snackbarHostState.showSnackbar(localizedContext.getString(R.string.msg_venue_suggestions_disabled))
                            PlanDetailEffects.NavigateBack -> navController.popBackStack()
                        }
                    }
                }

                PlanDetailScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                )
            }

            composable<NavRoute.LocationPicker> { entry ->
                val route = entry.toRoute<NavRoute.LocationPicker>()
                val viewModel: LocationPickerViewModel = koinViewModel(
                    key = "location_${route.planId ?: "explore"}",
                    parameters = { parametersOf(route.planId) },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is LocationPickerEffects.VenueProposed -> {
                                navController.popBackStack()
                            }
                            LocationPickerEffects.NavigateBack -> navController.popBackStack()
                        }
                    }
                }

                LocationPickerScreen(
                    state = state,
                    onEvent = viewModel::emitEvent,
                    canProposeForPlan = !route.planId.isNullOrBlank(),
                )
            }
        }
    }
}
