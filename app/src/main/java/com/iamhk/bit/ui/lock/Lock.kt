package com.iamhk.bit.ui.lock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.theme.BitColors
import java.security.MessageDigest
import java.security.SecureRandom

const val PIN_LEN = 4

object Lock {
    var locked by mutableStateOf(false)

    /** Set right before launching a system picker so leaving the app does not lock it. */
    var bypass = false

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun hasPin(): Boolean = Prefs.pinHash.isNotEmpty()

    fun setPin(pin: String) {
        val b = ByteArray(12)
        SecureRandom().nextBytes(b)
        Prefs.pinSalt = b.joinToString("") { "%02x".format(it) }
        Prefs.pinHash = sha(Prefs.pinSalt + pin)
        Prefs.save()
    }

    fun clearPin() {
        Prefs.pinSalt = ""
        Prefs.pinHash = ""
        Prefs.save()
    }

    fun verify(pin: String): Boolean = hasPin() && sha(Prefs.pinSalt + pin) == Prefs.pinHash

    fun biometricAvailable(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        return try {
            val bm = ctx.getSystemService(BiometricManager::class.java)
            bm != null && bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } catch (e: Exception) {
            false
        }
    }

    fun findActivity(ctx: Context): Activity? {
        var c: Context? = ctx
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    fun promptBiometric(ctx: Context, onSuccess: () -> Unit) {
        if (Build.VERSION.SDK_INT < 29) return
        try {
            val exec = ctx.mainExecutor
            val prompt = BiometricPrompt.Builder(ctx)
                .setTitle("Unlock Bit")
                .setNegativeButton("Use PIN", exec) { _, _ -> }
                .build()
            prompt.authenticate(
                CancellationSignal(), exec,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }
                },
            )
        } catch (e: Exception) {
            // fall back to PIN
        }
    }
}

@Composable
private fun PadKey(label: String?, onClick: () -> Unit, content: (@Composable () -> Unit)? = null) {
    Box(
        Modifier.size(78.dp).clip(CircleShape).background(if (label != null || content != null) BitColors.Card else Color.Transparent)
            .then(if (label != null || content != null) Modifier.bounceClick(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) Text(label, fontSize = 28.sp, fontWeight = FontWeight.Medium, color = BitColors.Text)
        content?.invoke()
    }
}

@Composable
fun PinPad(
    title: String,
    subtitle: String,
    onFull: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    bottomLeft: (@Composable () -> Unit)? = null,
) {
    var pin by remember { mutableStateOf("") }
    LaunchedEffect(pin) {
        if (pin.length == PIN_LEN) {
            onFull(pin)
            pin = ""
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = BitColors.Text)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, fontSize = 15.sp, color = if (error) BitColors.Red else BitColors.TextDim)
        Spacer(Modifier.height(30.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(PIN_LEN) { i ->
                Box(
                    Modifier.size(16.dp).clip(CircleShape)
                        .background(if (i < pin.length) (if (error) BitColors.Red else BitColors.Mint) else BitColors.CardHi),
                )
            }
        }
        Spacer(Modifier.height(40.dp))
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                r.forEach { k -> PadKey(k, { if (pin.length < PIN_LEN) pin += k }) }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            if (bottomLeft != null) {
                Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) { bottomLeft() }
            } else {
                PadKey(null, {})
            }
            PadKey("0", { if (pin.length < PIN_LEN) pin += "0" })
            PadKey(null, { if (pin.isNotEmpty()) pin = pin.dropLast(1) }) {
                Icon(Icons.AutoMirrored.Rounded.Backspace, null, tint = BitColors.Text, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
fun LockScreen() {
    val ctx = LocalContext.current
    var error by remember { mutableStateOf(false) }
    val bio = remember { Prefs.biometric && Lock.biometricAvailable(ctx) }
    BackHandler(true) { }
    LaunchedEffect(Unit) {
        if (bio) Lock.promptBiometric(ctx) { Lock.locked = false }
    }
    Box(
        Modifier.fillMaxSize().background(BitColors.Bg).pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        PinPad(
            title = if (Prefs.name.isNotBlank()) "Hi, " + Prefs.name else "Bit",
            subtitle = if (error) "Wrong PIN, try again" else "Enter your PIN",
            error = error,
            onFull = { p ->
                if (Lock.verify(p)) {
                    error = false
                    Lock.locked = false
                } else {
                    error = true
                }
            },
            bottomLeft = if (bio) {
                { Icon(Icons.Rounded.Fingerprint, null, tint = BitColors.Mint, modifier = Modifier.size(40.dp).bounceClick { Lock.promptBiometric(ctx) { Lock.locked = false } }) }
            } else null,
        )
    }
}

/** Two-step PIN creation (enter, then confirm). */
@Composable
fun PinSetupDialog(onSet: (String) -> Unit, onDismiss: () -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(BitColors.Bg).statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            PinPad(
                title = if (first == null) "Set a PIN" else "Confirm PIN",
                subtitle = if (mismatch) "PINs did not match, start again" else if (first == null) "Choose a $PIN_LEN-digit PIN" else "Enter it once more",
                error = mismatch,
                onFull = { p ->
                    val f = first
                    if (f == null) {
                        first = p
                        mismatch = false
                    } else if (f == p) {
                        onSet(p)
                        onDismiss()
                    } else {
                        first = null
                        mismatch = true
                    }
                },
            )
            CircleBtn(Icons.Rounded.Close, onDismiss, Modifier.align(Alignment.TopStart).padding(16.dp))
        }
    }
}

@Composable
fun PinVerifyDialog(title: String, onOk: () -> Unit, onDismiss: () -> Unit) {
    var error by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(BitColors.Bg).statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            PinPad(
                title = title, subtitle = if (error) "Wrong PIN" else "Enter your current PIN", error = error,
                onFull = { p ->
                    if (Lock.verify(p)) {
                        onOk()
                        onDismiss()
                    } else {
                        error = true
                    }
                },
            )
            CircleBtn(Icons.Rounded.Close, onDismiss, Modifier.align(Alignment.TopStart).padding(16.dp))
        }
    }
}
