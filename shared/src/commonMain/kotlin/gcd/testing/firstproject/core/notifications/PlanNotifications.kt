package gcd.testing.firstproject.core.notifications

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

object PlanNotificationContract {
    const val OPEN_PLAN_ID_EXTRA = "open_plan_id"
    const val CHANNEL_ID = "plansync_events"
}

data class PlanNotificationEvent(
    val planId: String,
    val groupId: String,
    val groupName: String,
    val planTitle: String,
    val creatorName: String,
)

/**
 * Pure domain decision policy determining whether a newly added plan should trigger a notification.
 */
object NotificationDecisionPolicy {
    fun shouldNotify(
        planId: String,
        createdByUserId: String,
        currentUserId: String,
        isMuted: Boolean,
        alreadyNotifiedIds: Set<String>,
    ): Boolean {
        if (isMuted) return false
        if (planId.isBlank()) return false
        if (createdByUserId.isNotBlank() && createdByUserId == currentUserId) return false
        if (planId in alreadyNotifiedIds) return false
        return true
    }
}

interface NotificationPreferences {
    val notificationsMuted: StateFlow<Boolean>
    fun setMuted(muted: Boolean)
}

interface PlanNotificationService {
    val inAppNotifications: Flow<PlanNotificationEvent>
    fun start(currentUserId: String, groupIds: Set<String>)
    fun stop()
}

class ToggleNotificationsMutedUseCase(
    private val preferences: NotificationPreferences,
) {
    operator fun invoke(): Boolean {
        val next = !preferences.notificationsMuted.value
        preferences.setMuted(next)
        return next
    }
}
