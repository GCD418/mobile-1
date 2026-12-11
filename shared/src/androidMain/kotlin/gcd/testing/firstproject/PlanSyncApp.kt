package gcd.testing.firstproject

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gcd.testing.firstproject.core.locale.LocalePreferences
import gcd.testing.firstproject.core.locale.ProvideAppLocale
import gcd.testing.firstproject.navigation.AppNavHost
import gcd.testing.plansync.designsystem.theme.PlanSyncTheme
import org.koin.compose.koinInject

@Composable
fun PlanSyncApp(
    initialPlanId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val localePreferences: LocalePreferences = koinInject()
    val selectedLanguage by localePreferences.selectedLanguage.collectAsStateWithLifecycle()

    ProvideAppLocale(language = selectedLanguage) {
        PlanSyncTheme(darkTheme = isSystemInDarkTheme()) {
            AppNavHost(
                initialPlanId = initialPlanId,
                onDeepLinkConsumed = onDeepLinkConsumed,
            )
        }
    }
}
