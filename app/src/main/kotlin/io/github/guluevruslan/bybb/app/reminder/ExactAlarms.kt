package io.github.guluevruslan.bybb.app.reminder

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

/** Reads whether the phone allows the app to schedule exact alarms. */
object ExactAlarms {
    fun allowed(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            allowedFromS(context)
        } else {
            true
        }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun allowedFromS(context: Context): Boolean {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }
}
