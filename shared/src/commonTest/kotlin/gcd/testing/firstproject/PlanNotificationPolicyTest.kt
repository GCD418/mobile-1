package gcd.testing.firstproject

import gcd.testing.firstproject.core.notifications.NotificationDecisionPolicy
import gcd.testing.firstproject.core.notifications.ToggleNotificationsMutedUseCase
import gcd.testing.firstproject.fakes.FakeNotificationPreferences
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlanNotificationPolicyTest {

    @Test
    fun suppressesSelfCreatedMutedAndDuplicatePlans() {
        assertTrue(
            NotificationDecisionPolicy.shouldNotify(
                planId = "plan_1",
                createdByUserId = "friend_2",
                currentUserId = "user_1",
                isMuted = false,
                alreadyNotifiedIds = emptySet(),
            ),
        )

        assertFalse(
            NotificationDecisionPolicy.shouldNotify(
                planId = "plan_1",
                createdByUserId = "user_1",
                currentUserId = "user_1",
                isMuted = false,
                alreadyNotifiedIds = emptySet(),
            ),
        )

        assertFalse(
            NotificationDecisionPolicy.shouldNotify(
                planId = "plan_1",
                createdByUserId = "friend_2",
                currentUserId = "user_1",
                isMuted = true,
                alreadyNotifiedIds = emptySet(),
            ),
        )

        assertFalse(
            NotificationDecisionPolicy.shouldNotify(
                planId = "plan_1",
                createdByUserId = "friend_2",
                currentUserId = "user_1",
                isMuted = false,
                alreadyNotifiedIds = setOf("plan_1"),
            ),
        )
    }

    @Test
    fun toggleNotificationsMutedPersistsState() {
        val prefs = FakeNotificationPreferences(initialMuted = false)
        val toggle = ToggleNotificationsMutedUseCase(prefs)

        assertTrue(toggle())
        assertTrue(prefs.notificationsMuted.value)
        assertFalse(toggle())
        assertFalse(prefs.notificationsMuted.value)
    }
}
