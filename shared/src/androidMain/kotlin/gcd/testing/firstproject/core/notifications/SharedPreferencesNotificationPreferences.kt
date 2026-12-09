package gcd.testing.firstproject.core.notifications

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPreferencesNotificationPreferences(
    context: Context,
) : NotificationPreferences {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _notificationsMuted = MutableStateFlow(prefs.getBoolean(KEY_MUTED, false))
    override val notificationsMuted: StateFlow<Boolean> = _notificationsMuted.asStateFlow()

    override fun setMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, muted).apply()
        _notificationsMuted.value = muted
    }

    private companion object {
        const val PREFS_NAME = "plansync_notification_prefs"
        const val KEY_MUTED = "notifications_muted"
    }
}
