package com.example.blocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Optional Device Administrator receiver so Android prevents accidental uninstall
 * of FocusTree when the user enables Uninstall Protection.
 */
class FocusDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        Toast.makeText(context, "FocusTree Uninstall Protection enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val config = BlockerStateStore.readConfig(context)
        return if (config.isFocusSessionActive && config.isStrictSession) {
            "Strict Focus Mode is currently running. Stay locked in until your timer finishes!"
        } else {
            "Disabling this turns off FocusTree Uninstall Protection."
        }
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Toast.makeText(context, "FocusTree Uninstall Protection disabled", Toast.LENGTH_SHORT).show()
    }
}
