package gcd.testing.firstproject.core.locale

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPreferencesLocalePreferences(
    context: Context,
) : LocalePreferences {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _selectedLanguage = MutableStateFlow(
        AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE_TAG, null)),
    )
    override val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    override fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE_TAG, language.tag).apply()
        _selectedLanguage.value = language
    }

    private companion object {
        const val PREFS_NAME = "plansync_locale_prefs"
        const val KEY_LANGUAGE_TAG = "language_tag"
    }
}
