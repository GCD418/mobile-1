package gcd.testing.firstproject.di

import gcd.testing.firstproject.core.auth.EnsureSignedInUseCase
import gcd.testing.firstproject.core.auth.UpdateDisplayNameUseCase
import gcd.testing.firstproject.core.config.ObserveRemoteConfigUseCase
import gcd.testing.firstproject.core.config.RefreshRemoteConfigUseCase
import gcd.testing.firstproject.core.locale.SetAppLanguageUseCase
import gcd.testing.firstproject.core.notifications.ToggleNotificationsMutedUseCase
import gcd.testing.firstproject.groups.domain.usecase.CreateGroupUseCase
import gcd.testing.firstproject.groups.domain.usecase.JoinGroupByCodeUseCase
import gcd.testing.firstproject.groups.domain.usecase.ObserveGroupDetailUseCase
import gcd.testing.firstproject.groups.domain.usecase.ObserveUserGroupsUseCase
import gcd.testing.firstproject.currentEpochMillis
import gcd.testing.firstproject.plans.domain.usecase.CalculateVoteStatsUseCase
import gcd.testing.firstproject.plans.domain.usecase.ConfirmPlanDateUseCase
import gcd.testing.firstproject.plans.domain.usecase.CreatePlanUseCase
import gcd.testing.firstproject.plans.domain.usecase.ObserveGroupPlansUseCase
import gcd.testing.firstproject.plans.domain.usecase.ObservePlanDetailUseCase
import gcd.testing.firstproject.plans.domain.usecase.ProposeVenueUseCase
import gcd.testing.firstproject.plans.domain.usecase.VoteDateOptionUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val domainModule = module {
    singleOf(::EnsureSignedInUseCase)
    singleOf(::UpdateDisplayNameUseCase)
    singleOf(::ObserveRemoteConfigUseCase)
    singleOf(::RefreshRemoteConfigUseCase)
    singleOf(::SetAppLanguageUseCase)
    singleOf(::ToggleNotificationsMutedUseCase)

    singleOf(::ObserveUserGroupsUseCase)
    singleOf(::ObserveGroupDetailUseCase)
    singleOf(::CreateGroupUseCase)
    singleOf(::JoinGroupByCodeUseCase)

    singleOf(::CalculateVoteStatsUseCase)
    single { CreatePlanUseCase(get(), get(), ::currentEpochMillis) }
    singleOf(::ObserveGroupPlansUseCase)
    singleOf(::ObservePlanDetailUseCase)
    singleOf(::VoteDateOptionUseCase)
    singleOf(::ConfirmPlanDateUseCase)
    singleOf(::ProposeVenueUseCase)
}
