package com.iamhk.bit.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** App settings. Compose-observable, persisted in SharedPreferences. Call [save] after changing. */
object Prefs {
    private lateinit var sp: SharedPreferences

    var name by mutableStateOf("")
    var currency by mutableStateOf("INR")
    var hideBalance by mutableStateOf(false)
    var hideIncExp by mutableStateOf(false)
    var indianGrouping by mutableStateOf(true)
    var transfersAsIncExp by mutableStateOf(false)

    var lockEnabled by mutableStateOf(false)
    var biometric by mutableStateOf(false)
    var secureScreen by mutableStateOf(false)
    var pinSalt by mutableStateOf("")
    var pinHash by mutableStateOf("")

    var reminderOn by mutableStateOf(false)
    var reminderHour by mutableStateOf(21)
    var reminderMinute by mutableStateOf(0)

    var autoUpdate by mutableStateOf(true)
    var lastUpdateCheck by mutableStateOf(0L)
    var dailyLimit by mutableStateOf(0.0)
    var theme by mutableStateOf(0) // 0 AMOLED, 1 Light, 2 System
    var accent by mutableStateOf(0)
    var seeded by mutableStateOf(false)
    var lastAutoBackup by mutableStateOf("")

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("bit_prefs", Context.MODE_PRIVATE)
        name = sp.getString("name", "") ?: ""
        currency = sp.getString("currency", "INR") ?: "INR"
        hideBalance = sp.getBoolean("hideBalance", false)
        hideIncExp = sp.getBoolean("hideIncExp", false)
        indianGrouping = sp.getBoolean("indianGrouping", true)
        transfersAsIncExp = sp.getBoolean("transfersAsIncExp", false)
        lockEnabled = sp.getBoolean("lockEnabled", false)
        biometric = sp.getBoolean("biometric", false)
        secureScreen = sp.getBoolean("secureScreen", false)
        pinSalt = sp.getString("pinSalt", "") ?: ""
        pinHash = sp.getString("pinHash", "") ?: ""
        reminderOn = sp.getBoolean("reminderOn", false)
        reminderHour = sp.getInt("reminderHour", 21)
        reminderMinute = sp.getInt("reminderMinute", 0)
        autoUpdate = sp.getBoolean("autoUpdate", true)
        lastUpdateCheck = sp.getLong("lastUpdateCheck", 0L)
        dailyLimit = sp.getFloat("dailyLimit", 0f).toDouble()
        theme = sp.getInt("theme", 0)
        accent = sp.getInt("accent", 0)
        seeded = sp.getBoolean("seeded", false)
        lastAutoBackup = sp.getString("lastAutoBackup", "") ?: ""
    }

    fun save() {
        sp.edit()
            .putString("name", name)
            .putString("currency", currency)
            .putBoolean("hideBalance", hideBalance)
            .putBoolean("hideIncExp", hideIncExp)
            .putBoolean("indianGrouping", indianGrouping)
            .putBoolean("transfersAsIncExp", transfersAsIncExp)
            .putBoolean("lockEnabled", lockEnabled)
            .putBoolean("biometric", biometric)
            .putBoolean("secureScreen", secureScreen)
            .putString("pinSalt", pinSalt)
            .putString("pinHash", pinHash)
            .putBoolean("reminderOn", reminderOn)
            .putInt("reminderHour", reminderHour)
            .putInt("reminderMinute", reminderMinute)
            .putBoolean("autoUpdate", autoUpdate)
            .putLong("lastUpdateCheck", lastUpdateCheck)
            .putFloat("dailyLimit", dailyLimit.toFloat())
            .putInt("theme", theme)
            .putInt("accent", accent)
            .putBoolean("seeded", seeded)
            .putString("lastAutoBackup", lastAutoBackup)
            .apply()
    }
}
