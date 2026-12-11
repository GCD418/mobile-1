package gcd.testing.firstproject.di

import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.currentEpochMillis
import gcd.testing.firstproject.dashboard.presentation.viewmodel.DashboardViewModel
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupDetailViewModel
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormMode
import gcd.testing.firstproject.groups.presentation.viewmodel.GroupFormViewModel
import gcd.testing.firstproject.plans.presentation.viewmodel.LocationPickerViewModel
import gcd.testing.firstproject.plans.presentation.viewmodel.PlanDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule = module {
    viewModelOf(::DashboardViewModel)
    viewModel { (mode: GroupFormMode) ->
        GroupFormViewModel(
            initialMode = mode,
            ensureSignedIn = get(),
            observeRemoteConfig = get(),
            createGroup = get(),
            joinGroupByCode = get(),
        )
    }
    viewModel { (groupId: String, initialNotice: UiMessage?) ->
        GroupDetailViewModel(
            groupId = groupId,
            initialNotice = initialNotice,
            ensureSignedIn = get(),
            observeRemoteConfig = get(),
            observeGroupDetail = get(),
            observeGroupPlans = get(),
            createPlan = get(),
            currentTimeMillis = ::currentEpochMillis,
        )
    }
    viewModel { (planId: String) ->
        PlanDetailViewModel(
            planId = planId,
            authRepository = get(),
            ensureSignedIn = get(),
            observeRemoteConfig = get(),
            observePlanDetail = get(),
            calculateVoteStats = get(),
            voteDateOption = get(),
            confirmPlanDate = get(),
        )
    }
    viewModel { (planId: String?) ->
        LocationPickerViewModel(
            planId = planId,
            observeRemoteConfig = get(),
            proposeVenue = get(),
        )
    }
}
