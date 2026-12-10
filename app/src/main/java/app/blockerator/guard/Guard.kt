package app.blockerator.guard

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import app.blockerator.data.Prefs

/** Starts or stops the guard so it matches the settings and permissions. */
object Guard {
    fun shouldRun(context: Context): Boolean =
        Prefs.get(context).enabled && Permissions.allGranted(context)

    fun sync(context: Context) {
        val intent = Intent(context, GuardService::class.java)
        if (shouldRun(context)) {
            runCatching { ContextCompat.startForegroundService(context, intent) }
        } else {
            context.stopService(intent)
        }
    }
}
