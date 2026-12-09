package gcd.testing.firstproject

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gcd.testing.firstproject.core.notifications.PlanNotificationContract

class MainActivity : ComponentActivity() {
    private val notificationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private var deepLinkPlanId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        deepLinkPlanId = extractPlanId(intent)
        setContent {
            PlanSyncApp(
                initialPlanId = deepLinkPlanId,
                onDeepLinkConsumed = { deepLinkPlanId = null },
            )
        }
        requestNotificationPermissionIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPlanId(intent)?.let { planId ->
            deepLinkPlanId = planId
        }
    }

    private fun extractPlanId(intent: Intent?): String? =
        intent?.getStringExtra(PlanNotificationContract.OPEN_PLAN_ID_EXTRA)
            ?.takeIf { it.isNotBlank() }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
