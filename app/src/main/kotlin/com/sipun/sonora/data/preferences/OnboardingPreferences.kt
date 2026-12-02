package com.sipun.sonora.data.preferences

import android.content.Context
import androidx.core.content.edit

class OnboardingPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        FILE_NAME,
        Context.MODE_PRIVATE,
    )

    fun isWelcomeComplete(): Boolean =
        preferences.getBoolean(WELCOME_COMPLETE, false)

    fun setWelcomeComplete() {
        preferences.edit {
            putBoolean(WELCOME_COMPLETE, true)
        }
    }

    fun hasPromptedBatteryOptimization(): Boolean =
        preferences.getBoolean(BATTERY_OPT_PROMPTED, false)

    fun setBatteryOptimizationPrompted() {
        preferences.edit {
            putBoolean(BATTERY_OPT_PROMPTED, true)
        }
    }

    private companion object {
        const val FILE_NAME = "sonora_onboarding"
        const val WELCOME_COMPLETE = "welcome_complete"
        const val BATTERY_OPT_PROMPTED = "battery_opt_prompted"
    }
}
