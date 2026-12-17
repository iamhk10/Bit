package com.iamhk.bit

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.BitRoot
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.theme.BitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BitColors.systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (savedInstanceState == null) Lock.locked = Prefs.lockEnabled && Lock.hasPin()
        applySecure()
        handle(intent)
        setContent {
            val dark = BitColors.isDark
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            BitTheme { BitRoot() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        when (i?.action) {
            "com.iamhk.bit.ADD_EXPENSE" -> Nav.shortcut = TxType.EXPENSE
            "com.iamhk.bit.ADD_INCOME" -> Nav.shortcut = TxType.INCOME
            "com.iamhk.bit.ADD_TRANSFER" -> Nav.shortcut = TxType.TRANSFER
        }
        i?.action = null
    }

    fun applySecure() {
        if (Prefs.secureScreen) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    override fun onStart() {
        super.onStart()
        Lock.bypass = false
        applySecure()
    }

    override fun onStop() {
        super.onStop()
        Repo.flush()
        Repo.autoBackupIfNeeded()
        if (Prefs.lockEnabled && Lock.hasPin() && !Lock.bypass && !isChangingConfigurations) Lock.locked = true
    }
}
