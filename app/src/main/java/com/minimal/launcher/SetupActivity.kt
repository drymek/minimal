package com.minimal.launcher

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * The app-list icon. Asks to become the default home app (system role dialog),
 * falling back to the system "Home app" settings; if already default, just goes home.
 */
class SetupActivity : ComponentActivity() {
    private val roleManager by lazy { getSystemService(RoleManager::class.java) }

    private val requestRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (isDefaultHome()) goHome() else openHomeSettings()
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // result is still pending after a config change
        when {
            isDefaultHome() -> { goHome(); finish() }
            roleManager.isRoleAvailable(RoleManager.ROLE_HOME) ->
                requestRole.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
            else -> { openHomeSettings(); finish() }
        }
    }

    private fun isDefaultHome() = roleManager.isRoleHeld(RoleManager.ROLE_HOME)

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // The system silently denies the role dialog after the user refused it twice; settings always work.
    private fun openHomeSettings() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
