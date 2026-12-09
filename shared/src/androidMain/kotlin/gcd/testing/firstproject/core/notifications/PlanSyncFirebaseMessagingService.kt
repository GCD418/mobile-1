package gcd.testing.firstproject.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import gcd.testing.firstproject.shared.R
import org.koin.core.context.GlobalContext

/**
 * Handles incoming external FCM push messages (e.g. from Firebase Console).
 */
class PlanSyncFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val prefs = GlobalContext.getOrNull()?.getOrNull<NotificationPreferences>()
        if (prefs?.notificationsMuted?.value == true) return

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: getString(R.string.app_display_name)
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: getString(R.string.notification_push_fallback_body)
        val planId = remoteMessage.data["planId"]

        FirebasePlanNotificationService.postSystemNotification(
            context = applicationContext,
            planId = planId,
            title = title,
            body = body,
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }
}
