package gcd.testing.firstproject.core.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import gcd.testing.firstproject.shared.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class FirebasePlanNotificationService(
    context: Context,
    private val preferences: NotificationPreferences,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : PlanNotificationService {

    private val appContext = context.applicationContext
    private val registrations = mutableListOf<ListenerRegistration>()
    private val notifiedPlanIds = mutableSetOf<String>()
    private var activeUserId: String = ""
    private var activeGroupIds: Set<String> = emptySet()

    private val _inAppNotifications = MutableSharedFlow<PlanNotificationEvent>(extraBufferCapacity = 16)
    override val inAppNotifications: Flow<PlanNotificationEvent> = _inAppNotifications.asSharedFlow()

    override fun start(currentUserId: String, groupIds: Set<String>) {
        if (currentUserId.isBlank()) return
        if (activeUserId == currentUserId && activeGroupIds == groupIds && registrations.isNotEmpty()) {
            return
        }

        stop()
        activeUserId = currentUserId
        activeGroupIds = groupIds
        if (groupIds.isEmpty()) return

        createNotificationChannel(appContext)

        groupIds.chunked(MAX_WHERE_IN_SIZE).forEach { chunk ->
            var hasServerBaseline = false
            val registration = firestore.collection(PLANS_COLLECTION)
                .whereIn("groupId", chunk)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        Log.e(TAG, "Plan notification listener failed", error)
                        return@addSnapshotListener
                    }
                    if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener

                    if (!hasServerBaseline) {
                        hasServerBaseline = true
                        snapshot.documents.forEach { notifiedPlanIds.add(it.id) }
                        return@addSnapshotListener
                    }

                    snapshot.documentChanges
                        .filter { it.type == DocumentChange.Type.ADDED }
                        .forEach { change ->
                            val doc = change.document
                            val planId = doc.id
                            val creatorId = doc.getString("createdByUserId").orEmpty()
                            val shouldNotify = NotificationDecisionPolicy.shouldNotify(
                                planId = planId,
                                createdByUserId = creatorId,
                                currentUserId = currentUserId,
                                isMuted = preferences.notificationsMuted.value,
                                alreadyNotifiedIds = notifiedPlanIds,
                            )
                            if (shouldNotify) {
                                notifiedPlanIds.add(planId)
                                val title = doc.getString("title") ?: "New Plan"
                                val groupName = doc.getString("groupName") ?: "PlanSync"
                                val creatorName = doc.getString("createdByName") ?: "A friend"
                                val groupId = doc.getString("groupId").orEmpty()

                                val event = PlanNotificationEvent(
                                    planId = planId,
                                    groupId = groupId,
                                    groupName = groupName,
                                    planTitle = title,
                                    creatorName = creatorName,
                                )
                                _inAppNotifications.tryEmit(event)
                                postSystemNotification(
                                    context = appContext,
                                    planId = planId,
                                    title = appContext.getString(
                                        R.string.notification_new_plan_title,
                                        groupName,
                                    ),
                                    body = appContext.getString(
                                        R.string.notification_new_plan_body,
                                        creatorName,
                                        title,
                                    ),
                                )
                            }
                        }
                }
            registrations.add(registration)
        }
    }

    override fun stop() {
        registrations.forEach { it.remove() }
        registrations.clear()
        activeGroupIds = emptySet()
    }

    internal companion object {
        private const val TAG = "PlanNotifications"
        private const val PLANS_COLLECTION = "plans"
        private const val MAX_WHERE_IN_SIZE = 30

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                PlanNotificationContract.CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager.createNotificationChannel(channel)
        }

        fun postSystemNotification(
            context: Context,
            planId: String?,
            title: String,
            body: String,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (!manager.areNotificationsEnabled()) return

            createNotificationChannel(context)

            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
            if (!planId.isNullOrBlank()) {
                launchIntent.putExtra(PlanNotificationContract.OPEN_PLAN_ID_EXTRA, planId)
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

            val notificationId = ((planId ?: title).hashCode()) and Int.MAX_VALUE
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, PlanNotificationContract.CHANNEL_ID)
            } else {
                Notification.Builder(context)
            }

            val notification = builder
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            try {
                manager.notify(notificationId, notification)
            } catch (exception: SecurityException) {
                Log.e(TAG, "Missing notification permission", exception)
            }
        }
    }
}
