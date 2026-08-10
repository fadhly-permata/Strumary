package fp.strumary.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Service to manage app-wide string resources and provide a repository
 * for the 10 most spoken languages.
 */
object LocaleManager {

    private val _currentLanguage = MutableStateFlow(AppLanguage.INDONESIAN)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    /**
     * Repository containing the 10 most spoken languages.
     */
    val supportedLanguages: List<AppLanguage> = listOf(
        AppLanguage.INDONESIAN,
        AppLanguage.ENGLISH,
        AppLanguage.SPANISH,
        AppLanguage.CHINESE,
        AppLanguage.HINDI,
        AppLanguage.FRENCH,
        AppLanguage.ARABIC,
        AppLanguage.BENGALI,
        AppLanguage.PORTUGUESE,
        AppLanguage.JAPANESE
    )

    /**
     * Get repository of top 10 spoken languages.
     */
    fun getLanguageRepository(): List<AppLanguage> {
        return supportedLanguages
    }

    /**
     * Update active app locale.
     */
    fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
        AppLogger.i("LocaleManager", "Locale changed to: ${language.displayName} (${language.code})")
    }

    /**
     * Look up string resource by StringKey for the specified or current language.
     */
    fun getString(key: StringKey, lang: AppLanguage = _currentLanguage.value): String {
        return Localization.getString(key, lang)
    }

    /**
     * Look up string resource by key name dynamically.
     */
    fun getStringByName(keyName: String, lang: AppLanguage = _currentLanguage.value): String {
        return try {
            val key = StringKey.valueOf(keyName.trim().uppercase())
            getString(key, lang)
        } catch (e: Exception) {
            keyName
        }
    }
}
