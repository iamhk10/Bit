package com.iamhk.bit.ui.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.iamhk.bit.ui.common.ProgressBar
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.update.Updater
import kotlinx.coroutines.launch
import java.util.Locale

/** Checks for updates when the app opens and shows the "Update available" pop-up. */
@Composable
fun UpdateHost() {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { Updater.autoCheck(ctx) }

    val info = Updater.available ?: return
    if (Updater.dismissed || Lock.locked) return
    val busy = Updater.state == Updater.State.Downloading

    AlertDialog(
        onDismissRequest = { if (!busy) Updater.dismissed = true },
        containerColor = BitColors.CardHi,
        titleContentColor = BitColors.Text,
        textContentColor = BitColors.TextDim,
        shape = RoundedCornerShape(26.dp),
        title = { Text("Update available", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                val mb = if (info.size > 0) String.format(Locale.US, "  ·  %.1f MB", info.size / 1048576.0) else ""
                Text("Bit v" + info.name + mb, color = BitColors.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (info.notes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("What's new", color = BitColors.Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(info.notes, fontSize = 14.sp)
                }
                Spacer(Modifier.height(14.dp))
                when (Updater.state) {
                    Updater.State.Downloading -> {
                        ProgressBar(Updater.progress, BitColors.Mint)
                        Spacer(Modifier.height(6.dp))
                        Text("Downloading… " + (Updater.progress * 100).toInt() + "%", fontSize = 13.sp)
                    }
                    Updater.State.NeedPermission ->
                        Text("Allow Bit to install apps in the settings screen that just opened, come back, then tap Install.", fontSize = 13.sp)
                    Updater.State.Error ->
                        Text("Could not update: " + Updater.error, color = BitColors.Red, fontSize = 13.sp)
                    Updater.State.Ready ->
                        Text("Downloaded. Tap Install to finish — your data stays as it is.", fontSize = 13.sp)
                    else ->
                        Text("The new version installs on top of this one. Your data stays.", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            if (!busy) {
                val label = when (Updater.state) {
                    Updater.State.Ready, Updater.State.NeedPermission -> "Install"
                    Updater.State.Error -> "Retry"
                    else -> "Update now"
                }
                TextButton(onClick = {
                    when (Updater.state) {
                        Updater.State.Ready, Updater.State.NeedPermission -> Updater.install(ctx)
                        else -> scope.launch { Updater.download(ctx) }
                    }
                }) { Text(label, color = BitColors.Mint, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (!busy) TextButton(onClick = { Updater.dismissed = true }) { Text("Later", color = BitColors.TextDim) }
        },
    )
}
