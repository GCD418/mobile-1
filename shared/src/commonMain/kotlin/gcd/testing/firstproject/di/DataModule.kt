package gcd.testing.firstproject.di

import gcd.testing.firstproject.groups.data.repository.GroupRepositoryImpl
import gcd.testing.firstproject.groups.domain.repository.GroupRepository
import gcd.testing.firstproject.plans.data.repository.PlanRepositoryImpl
import gcd.testing.firstproject.plans.domain.repository.PlanRepository
import org.koin.dsl.module

val dataModule = module {
    single<GroupRepository> { GroupRepositoryImpl(get()) }
    single<PlanRepository> { PlanRepositoryImpl(get()) }
}
