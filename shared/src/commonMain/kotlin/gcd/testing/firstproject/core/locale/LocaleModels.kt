package gcd.testing.firstproject.core.locale

import kotlinx.coroutines.flow.StateFlow

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    EN("en"),
    ES("es"),
    ;

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}

interface LocalePreferences {
    val selectedLanguage: StateFlow<AppLanguage>
    fun setLanguage(language: AppLanguage)
}

class SetAppLanguageUseCase(
    private val preferences: LocalePreferences,
) {
    operator fun invoke(language: AppLanguage) {
        preferences.setLanguage(language)
    }
}
