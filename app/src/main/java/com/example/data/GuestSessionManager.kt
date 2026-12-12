package com.example.data

import android.content.Context

/**
 * Persists local Guest Sign-In session state and coordinates safe transitions
 * between Guest mode and authenticated Google accounts without invoking anonymous auth.
 */
object GuestSessionManager {
    private const val PREFS_NAME = "whack_a_peak_prefs"
    private const val KEY_IS_GUEST_SESSION = "is_guest_session"
    private const val KEY_UPGRADED_FROM_GUEST = "upgraded_from_guest_pending_merge"
    private const val KEY_PENDING_ACCOUNT_RESET = "pending_account_reset_on_guest_entry"
    const val GUEST_DISPLAY_NAME = "Guest Whacker"

    private fun prefs(context: Context) =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isGuestSession(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_GUEST_SESSION, false)

    fun setGuestSession(context: Context, isGuest: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_IS_GUEST_SESSION, isGuest)
            .apply()
    }

    fun enterGuestSession(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_GUEST_SESSION, true)
            .putBoolean(KEY_UPGRADED_FROM_GUEST, false)
            .apply()
    }

    fun exitGuestSession(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_GUEST_SESSION, false)
            .apply()
    }

    fun markSignedOutFromGoogle(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_GUEST_SESSION, false)
            .putBoolean(KEY_UPGRADED_FROM_GUEST, false)
            .putBoolean(KEY_PENDING_ACCOUNT_RESET, true)
            .apply()
    }

    fun markUpgradedFromGuest(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_GUEST_SESSION, false)
            .putBoolean(KEY_UPGRADED_FROM_GUEST, true)
            .putBoolean(KEY_PENDING_ACCOUNT_RESET, false)
            .apply()
    }

    fun consumeUpgradedFromGuest(context: Context): Boolean {
        val p = prefs(context)
        val pending = p.getBoolean(KEY_UPGRADED_FROM_GUEST, false)
        if (pending) {
            p.edit().putBoolean(KEY_UPGRADED_FROM_GUEST, false).apply()
        }
        return pending
    }

    fun consumePendingAccountReset(context: Context): Boolean {
        val p = prefs(context)
        val pending = p.getBoolean(KEY_PENDING_ACCOUNT_RESET, false)
        if (pending) {
            p.edit().putBoolean(KEY_PENDING_ACCOUNT_RESET, false).apply()
        }
        return pending
    }

    fun clearPendingAccountReset(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_PENDING_ACCOUNT_RESET, false)
            .apply()
    }
}
