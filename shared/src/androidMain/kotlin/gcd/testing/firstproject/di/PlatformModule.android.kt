package gcd.testing.firstproject.di

import gcd.testing.firstproject.core.auth.AuthRepository
import gcd.testing.firstproject.core.auth.FirebaseAuthRepository
import gcd.testing.firstproject.core.config.FirebaseRemoteConfigRepository
import gcd.testing.firstproject.core.config.RemoteConfigRepository
import gcd.testing.firstproject.core.locale.LocalePreferences
import gcd.testing.firstproject.core.locale.SharedPreferencesLocalePreferences
import gcd.testing.firstproject.core.notifications.FirebasePlanNotificationService
import gcd.testing.firstproject.core.notifications.NotificationPreferences
import gcd.testing.firstproject.core.notifications.PlanNotificationService
import gcd.testing.firstproject.core.notifications.SharedPreferencesNotificationPreferences
import gcd.testing.firstproject.groups.data.datasource.FirebaseGroupDataSource
import gcd.testing.firstproject.groups.data.datasource.GroupRemoteDataSource
import gcd.testing.firstproject.plans.data.datasource.FirebasePlanDataSource
import gcd.testing.firstproject.plans.data.datasource.PlanRemoteDataSource
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<RemoteConfigRepository> { FirebaseRemoteConfigRepository() }
    single<AuthRepository> { FirebaseAuthRepository(get()) }
    single<LocalePreferences> { SharedPreferencesLocalePreferences(get()) }
    single<NotificationPreferences> { SharedPreferencesNotificationPreferences(get()) }
    single<PlanNotificationService> { FirebasePlanNotificationService(get(), get()) }
    single<GroupRemoteDataSource> { FirebaseGroupDataSource() }
    single<PlanRemoteDataSource> { FirebasePlanDataSource() }
}
