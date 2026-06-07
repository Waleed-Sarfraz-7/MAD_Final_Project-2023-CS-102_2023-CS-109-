// app/src/main/java/com/smartkhaata/utils/SharedPrefHelper.kt
package com.smartkhaata.utils

import android.content.Context

/**
 * After Room migration, SharedPrefHelper is ONLY responsible for user preferences
 * that don't belong in a database:
 *   - Business name (display only)
 *   - Currency symbol (display only)
 *
 * All data CRUD (customers, suppliers, products, ledger, sales, transactions)
 * is now handled by Room DAOs via their respective ViewModels.
 *
 * The old recalculateBalances(), addLedgerEntry(), addSale(), etc. are gone.
 * Replace any call sites with the relevant ViewModel method.
 */
object SharedPrefHelper {
    private const val PREFS_NAME = "smart_khaata_prefs"

    private fun getPrefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBusinessName(c: Context): String =
        getPrefs(c).getString("business_name", "Smart Khaata") ?: "Smart Khaata"

    fun setBusinessName(c: Context, name: String) =
        getPrefs(c).edit().putString("business_name", name).apply()

    fun getCurrencySymbol(c: Context): String =
        getPrefs(c).getString("currency_symbol", "Rs") ?: "Rs"

    fun setCurrencySymbol(c: Context, sym: String) =
        getPrefs(c).edit().putString("currency_symbol", sym).apply()

    /**
     * Clears only settings preferences.
     * For clearing all app data (Room DB + prefs), call from SettingsFragment:
     *
     *   clearAllSettings(context)
     *   context.deleteDatabase("smart_khaata_db")
     *   // then restart the app
     */
    fun clearAllSettings(c: Context) =
        getPrefs(c).edit().clear().apply()

    fun getLowStockThreshold(c: Context): Int =
        getPrefs(c).getInt("low_stock_threshold", 5)

    fun setLowStockThreshold(c: Context, threshold: Int) =
        getPrefs(c).edit().putInt("low_stock_threshold", threshold).apply()

    fun isNotificationsEnabled(c: Context): Boolean =
        getPrefs(c).getBoolean("notifications_enabled", true)

    fun setNotificationsEnabled(c: Context, enabled: Boolean) =
        getPrefs(c).edit().putBoolean("notifications_enabled", enabled).apply()

    fun getUserRole(c: Context): String =
        getPrefs(c).getString("user_role", "owner") ?: "owner"

    fun setUserRole(c: Context, role: String) =
        getPrefs(c).edit().putString("user_role", role).apply()

    fun getLoggedInWorkerId(c: Context): String? =
        getPrefs(c).getString("logged_in_worker_id", null)

    fun setLoggedInWorkerId(c: Context, id: String?) =
        getPrefs(c).edit().putString("logged_in_worker_id", id).apply()

    fun getLoggedInWorkerName(c: Context): String? =
        getPrefs(c).getString("logged_in_worker_name", null)

    fun setLoggedInWorkerName(c: Context, name: String?) =
        getPrefs(c).edit().putString("logged_in_worker_name", name).apply()

    fun getLoggedInWorkerUsername(c: Context): String? =
        getPrefs(c).getString("logged_in_worker_username", null)

    fun setLoggedInWorkerUsername(c: Context, username: String?) =
        getPrefs(c).edit().putString("logged_in_worker_username", username).apply()

    fun clearWorkerSession(c: Context) {
        getPrefs(c).edit()
            .remove("logged_in_worker_id")
            .remove("logged_in_worker_name")
            .remove("logged_in_worker_username")
            .apply()
    }

    fun clearAllData(c: Context) {
        clearAllSettings(c)
        c.deleteDatabase("smart_khaata_db")
    }
}