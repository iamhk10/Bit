@file:OptIn(ExperimentalMaterial3Api::class)

package com.iamhk.bit.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.iamhk.bit.ui.common.SegTabs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.MainActivity
import com.iamhk.bit.data.Backup
import com.iamhk.bit.data.Currencies
import com.iamhk.bit.data.ImportResult
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.notify.Reminder
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.BitSheet
import com.iamhk.bit.ui.common.BitSwitch
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.PromptDialog
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.lock.PinSetupDialog
import com.iamhk.bit.ui.lock.PinVerifyDialog
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.update.Updater
import com.iamhk.bit.util.Fmt
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.SystemUpdate
import java.io.File
import java.time.LocalDate

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    SectionLabel(title, Modifier.padding(start = 6.dp, top = 10.dp))
    BitCard(Modifier.fillMaxWidth(), content = content)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Item(
    icon: ImageVector,
    title: String,
    sub: String? = null,
    tint: Color = BitColors.Mint,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.bounceClick(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(icon, tint.copy(alpha = 0.16f), 40.dp, tint = tint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            if (sub != null) Text(sub, color = BitColors.TextDim, fontSize = 13.sp)
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(Icons.Rounded.ChevronRight, null, tint = BitColors.TextDim)
        }
    }
}

@Composable
private fun SwitchItem(icon: ImageVector, title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Item(icon, title, sub, onClick = { onChange(!checked) }, trailing = { BitSwitch(checked, onChange) })
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()

    var namePrompt by remember { mutableStateOf(false) }
    var limitPrompt by remember { mutableStateOf(false) }
    var currencySheet by remember { mutableStateOf(false) }
    var setupPin by remember { mutableStateOf(false) }
    var disableVerify by remember { mutableStateOf(false) }
    var changeVerify by remember { mutableStateOf(false) }
    var changeSetup by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ImportResult?>(null) }
    var backups by remember { mutableStateOf(false) }
    var wipe by remember { mutableStateOf(false) }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val bioAvail = remember { Lock.biometricAvailable(ctx) }

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) toast(ctx, if (Backup.exportJson(ctx, uri)) "Backup saved" else "Could not save the file")
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) {
            val d = Repo.data.value
            toast(ctx, if (Backup.writeText(ctx, uri, Backup.csv(d, d.txns))) "CSV exported" else "Could not save the file")
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val r = Backup.readUri(ctx, uri)
            if (r.ok) pending = r else toast(ctx, r.summary)
        }
    }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            Prefs.reminderOn = true
            Prefs.save()
            Reminder.schedule(ctx)
        } else {
            toast(ctx, "Notification permission denied")
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Text("Settings", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))

        Group("Account") {
            Item(Icons.Rounded.Person, "Your name", Prefs.name.ifBlank { "Tap to set your name" }, onClick = { namePrompt = true })
            Item(Icons.Rounded.CurrencyExchange, "Currency", Prefs.currency + "  ·  " + Currencies.symbol(Prefs.currency), onClick = { currencySheet = true })
            Item(
                Icons.Rounded.Language, "Language", null,
                trailing = { Text("English", color = BitColors.TextDim, fontWeight = FontWeight.Bold) },
            )
        }

        Group("Appearance") {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Theme", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                SegTabs(listOf("AMOLED", "Light", "System"), Prefs.theme, { Prefs.theme = it; Prefs.save() })
                Spacer(Modifier.height(18.dp))
                Text("Accent colour", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BitColors.accents.forEachIndexed { i, (name, col) ->
                        val on = Prefs.accent == i
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(col)
                                .then(if (on) Modifier.border(3.dp, BitColors.Text, CircleShape) else Modifier)
                                .bounceClick { Prefs.accent = i; Prefs.save() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (on) Icon(Icons.Rounded.Check, name, tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        Group("Display") {
            SwitchItem(
                if (Prefs.hideIncExp) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                "Hide income & expense", "Hide the two cards on Home", Prefs.hideIncExp,
            ) { Prefs.hideIncExp = it; Prefs.save() }
            SwitchItem(Icons.Rounded.VisibilityOff, "Hide balance", "Show •••• instead of balances", Prefs.hideBalance) { Prefs.hideBalance = it; Prefs.save() }
            SwitchItem(Icons.Rounded.Numbers, "Indian digit grouping", "12,34,567 instead of 1,234,567", Prefs.indianGrouping) { Prefs.indianGrouping = it; Prefs.save() }
            SwitchItem(
                Icons.Rounded.SwapHoriz, "Transfers as income/expense", "Count account transfers in totals", Prefs.transfersAsIncExp,
            ) { Prefs.transfersAsIncExp = it; Prefs.save() }
        }

        Group("Spending control") {
            Item(
                Icons.Rounded.Savings, "Daily spending limit",
                if (Prefs.dailyLimit > 0) Fmt.money(Prefs.dailyLimit) + " a day" else "Off — tap to set a limit",
                onClick = { limitPrompt = true },
            )
        }

        Group("Security") {
            SwitchItem(Icons.Rounded.Lock, "Lock app", "Ask for a PIN when you open Bit", Prefs.lockEnabled) { on ->
                if (on) setupPin = true else disableVerify = true
            }
            if (Prefs.lockEnabled) {
                Item(Icons.Rounded.Security, "Change PIN", null, onClick = { changeVerify = true })
                if (bioAvail) {
                    SwitchItem(Icons.Rounded.Fingerprint, "Fingerprint / face unlock", null, Prefs.biometric) { Prefs.biometric = it; Prefs.save() }
                }
            }
            SwitchItem(
                Icons.Rounded.Security, "Secure screen", "Hide Bit from screenshots and recent apps", Prefs.secureScreen,
            ) {
                Prefs.secureScreen = it
                Prefs.save()
                (Lock.findActivity(ctx) as? MainActivity)?.applySecure()
            }
        }

        Group("Reminder") {
            SwitchItem(Icons.Rounded.Notifications, "Daily reminder", "A nudge to log your spending", Prefs.reminderOn) { on ->
                if (!on) {
                    Prefs.reminderOn = false
                    Prefs.save()
                    Reminder.cancel(ctx)
                } else if (Build.VERSION.SDK_INT >= 33 &&
                    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    Prefs.reminderOn = true
                    Prefs.save()
                    Reminder.schedule(ctx)
                }
            }
            if (Prefs.reminderOn) {
                Item(
                    Icons.Rounded.Schedule, "Reminder time", String.format(java.util.Locale.US, "%02d:%02d", Prefs.reminderHour, Prefs.reminderMinute),
                    onClick = {
                        TimePickerDialog(ctx, { _, h, m ->
                            Prefs.reminderHour = h
                            Prefs.reminderMinute = m
                            Prefs.save()
                            Reminder.schedule(ctx)
                        }, Prefs.reminderHour, Prefs.reminderMinute, true).show()
                    },
                )
            }
        }

        Group("Backup & data") {
            Item(Icons.Rounded.FileUpload, "Export backup", "Save everything as a .json file", onClick = {
                Lock.bypass = true
                exportJson.launch("bit-backup-" + LocalDate.now() + ".json")
            })
            Item(Icons.Rounded.FileDownload, "Import data", "Bit backup or compatible budget-app backup (.json / .zip)", onClick = {
                Lock.bypass = true
                importer.launch(arrayOf("*/*"))
            })
            Item(Icons.Rounded.TableChart, "Export CSV", "All transactions for spreadsheets", onClick = {
                Lock.bypass = true
                exportCsv.launch("bit-transactions-" + LocalDate.now() + ".csv")
            })
            Item(Icons.Rounded.Restore, "Automatic backups", "Last 7 daily copies kept on this device", onClick = { backups = true })
            Item(Icons.Rounded.DeleteForever, "Delete all data", "Wipe accounts, transactions and everything else", tint = BitColors.Red, onClick = { wipe = true })
        }

        Group("App updates") {
            SwitchItem(Icons.Rounded.SystemUpdate, "Check for updates", "Look for a new version when Bit opens", Prefs.autoUpdate) { Prefs.autoUpdate = it; Prefs.save() }
            Item(
                Icons.Rounded.Restore, "Check now", "Installed: v" + Updater.versionName(ctx),
                onClick = {
                    scope.launch {
                        when (Updater.check(ctx.applicationContext)) {
                            true -> toast(ctx, "New version found")
                            false -> toast(ctx, "You are on the latest version")
                            null -> toast(ctx, "Could not check — are you online?")
                        }
                    }
                },
            )
        }

        Group("About") {
            Item(Icons.Rounded.Info, "About Bit", "Version " + Updater.versionName(ctx) + "  ·  more apps by ΣTΣЯПITY", onClick = { Nav.push(Screen.About) })
        }
        Text(
            data.txns.size.toString() + " transactions  ·  " + data.accounts.size + " accounts",
            color = BitColors.TextDim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 2.dp),
        )
        Spacer(Modifier.height(150.dp))
    }

    // ---------------------------------------------------------------- dialogs
    if (namePrompt) {
        PromptDialog("Your name", Prefs.name, "Name", onDone = { Prefs.name = it; Prefs.save() }, onDismiss = { namePrompt = false })
    }
    if (limitPrompt) {
        PromptDialog(
            "Daily spending limit", if (Prefs.dailyLimit > 0) Fmt.plain(Prefs.dailyLimit) else "", "Amount per day (0 = off)",
            keyboardType = KeyboardType.Decimal,
            onDone = { Prefs.dailyLimit = (it.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0); Prefs.save() },
            onDismiss = { limitPrompt = false },
        )
    }
    if (currencySheet) CurrencySheet { currencySheet = false }

    if (setupPin) {
        PinSetupDialog(
            onSet = {
                Lock.setPin(it)
                Prefs.lockEnabled = true
                Prefs.save()
            },
            onDismiss = { setupPin = false },
        )
    }
    if (disableVerify) {
        PinVerifyDialog(
            "Turn off lock",
            onOk = {
                Prefs.lockEnabled = false
                Prefs.biometric = false
                Prefs.save()
                Lock.clearPin()
            },
            onDismiss = { disableVerify = false },
        )
    }
    if (changeVerify) PinVerifyDialog("Change PIN", onOk = { changeSetup = true }, onDismiss = { changeVerify = false })
    if (changeSetup) {
        PinSetupDialog(
            onSet = {
                Lock.setPin(it)
                toast(ctx, "PIN changed")
            },
            onDismiss = { changeSetup = false },
        )
    }

    pending?.let { r -> ImportSheet(r) { pending = null } }
    if (backups) BackupsSheet { backups = false }
    if (wipe) {
        ConfirmDialog(
            "Delete all data?", "Every account, transaction, budget, loan, planned payment and goal will be erased. Export a backup first if unsure.",
            confirmLabel = "Delete everything",
            onConfirm = {
                Repo.wipe()
                toast(ctx, "All data deleted")
            },
            onDismiss = { wipe = false },
        )
    }
}

@Composable
private fun CurrencySheet(onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = remember(q) {
        val s = q.trim().lowercase()
        Currencies.all.filter { s.isEmpty() || it.code.lowercase().contains(s) || it.name.lowercase().contains(s) }
    }
    BitSheet(onDismiss) { close ->
        Text("Currency", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        BitField(q, { q = it }, "Search currency", leading = Icons.Rounded.Search)
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.height(420.dp)) {
            items(list, key = { it.code }) { c ->
                val on = c.code == Prefs.currency
                Row(
                    Modifier.fillMaxWidth().bounceClick {
                        Prefs.currency = c.code
                        Prefs.save()
                        close()
                    }.padding(vertical = 12.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.symbol, fontSize = 20.sp, color = BitColors.Mint, modifier = Modifier.width(46.dp), fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f)) {
                        Text(c.code, fontWeight = FontWeight.Bold)
                        Text(c.name, color = BitColors.TextDim, fontSize = 13.sp)
                    }
                    if (on) Icon(Icons.Rounded.Check, null, tint = BitColors.Mint)
                }
            }
        }
    }
}

@Composable
private fun ImportSheet(r: ImportResult, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    BitSheet(onDismiss) { close ->
        Text("Import backup", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Text(r.source, color = BitColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(r.summary, color = BitColors.TextDim, fontSize = 15.sp)
        Spacer(Modifier.height(20.dp))
        GradientButton("Merge with current data", {
            r.data?.let { Repo.merge(it) }
            Backup.applyPrefs(r.prefs)
            toast(ctx, "Imported and merged")
            close()
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PillChip("Replace everything", fg = BitColors.Red, borderColor = BitColors.Red, onClick = {
                r.data?.let { Repo.replaceAll(it) }
                Backup.applyPrefs(r.prefs)
                toast(ctx, "Data replaced")
                close()
            })
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BackupsSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val files = remember { Repo.autoBackups() }
    var target by remember { mutableStateOf<File?>(null) }
    BitSheet(onDismiss) { close ->
        Text("Automatic backups", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        if (files.isEmpty()) {
            Text("No backups yet. Bit saves one copy a day when you leave the app.", color = BitColors.TextDim)
        }
        files.forEach { f ->
            Row(
                Modifier.fillMaxWidth().bounceClick { target = f }.padding(vertical = 14.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Backup, null, tint = BitColors.Mint)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name.removePrefix("bit-").removeSuffix(".json"), fontWeight = FontWeight.Bold)
                    Text((f.length() / 1024).toString() + " KB", color = BitColors.TextDim, fontSize = 12.sp)
                }
                Text("Restore", color = BitColors.Mint, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
        val t = target
        if (t != null) {
            ConfirmDialog(
                "Restore this backup?", "Current data will be replaced with the copy from " + t.name.removePrefix("bit-").removeSuffix(".json") + ".",
                confirmLabel = "Restore", danger = false,
                onConfirm = {
                    val r = Backup.parse(t.readBytes())
                    if (r.ok && r.data != null) {
                        Repo.replaceAll(r.data)
                        toast(ctx, "Backup restored")
                        close()
                    } else {
                        toast(ctx, "Could not read this backup")
                    }
                },
                onDismiss = { target = null },
            )
        }
    }
}
