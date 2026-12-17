package com.iamhk.bit.ui.more

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.theme.BitColors
import kotlinx.coroutines.launch

private data class MoreApp(val name: String, val desc: String, val repo: String, val hasRelease: Boolean, val color: Color)

private val apps = listOf(
    MoreApp("Spinn", "A clean, fast music player.", "spinn", true, Color(0xFF7C5CFF)),
    MoreApp("xPlayer", "Offline music player for your own library.", "xPlayer", true, Color(0xFFFF5470)),
    MoreApp("MyView", "Track habits, workouts, steps and runs in one place.", "MyView", true, Color(0xFF2BE0AE)),
    MoreApp("Rush-Gate", "Logic Gate Rush — a fast puzzle game for logic lovers.", "Rush-Gate", true, Color(0xFFFFB02E)),
    MoreApp("MyDairy", "Another project by ΣTΣЯПITY.", "MyDairy", false, Color(0xFF4DA3FF)),
    MoreApp("PayMate", "Another project by ΣTΣЯПITY.", "PayMate", false, Color(0xFF21C38B)),
    MoreApp("VoltKit", "Another project by ΣTΣЯПITY.", "VoltKit", false, Color(0xFFFFD93D)),
    MoreApp("BuildMyCV", "Another project by ΣTΣЯПITY.", "BuildMyCV", false, Color(0xFFE05CFF)),
    MoreApp("CallBreak", "Another project by ΣTΣЯПITY.", "CallBreak.com", false, Color(0xFFFF7A59)),
)

private fun open(ctx: android.content.Context, url: String) {
    Lock.bypass = true
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        toast(ctx, "No app found to open the link")
    }
}

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    ScreenFrame("About", { Nav.pop() }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(104.dp).clip(RoundedCornerShape(30.dp)).background(BitColors.MintBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("B", fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Box(Modifier.align(Alignment.BottomEnd).padding(14.dp).size(14.dp).clip(RoundedCornerShape(4.dp)).background(BitColors.Violet))
                }
                Spacer(Modifier.height(16.dp))
                Text("Bit", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("Every bit counts.", color = BitColors.TextDim, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                PillChip("Version " + com.iamhk.bit.update.Updater.versionName(ctx), borderColor = BitColors.Line, fg = BitColors.TextDim)
            }

            BitCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("About", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Bit is a simple, private budget tracker. Log income and expenses, keep accounts, plan payments, set budgets, track loans and savings goals — all in an AMOLED-black, serif-styled interface.",
                        color = BitColors.TextDim, fontSize = 15.sp, lineHeight = 22.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        "Works fully offline — internet is used only to check for updates",
                        "No ads, no sign-up, no tracking",
                        "Your data stays on this device",
                        "Import & export your data as a backup file",
                    ).forEach {
                        Text("•  $it", color = BitColors.Text, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            BitCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Developer", color = BitColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("ΣTΣЯПITY", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BitColors.Mint)
                    }
                    PillChip("GitHub", icon = Icons.Rounded.Code, borderColor = BitColors.Line, onClick = { open(ctx, "https://github.com/iamhk10") })
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip("Check for updates", icon = Icons.Rounded.SystemUpdate, borderColor = BitColors.Line, onClick = {
                    scope.launch {
                        when (com.iamhk.bit.update.Updater.check(ctx.applicationContext)) {
                            true -> Nav.pop()
                            false -> toast(ctx, "You are on the latest version")
                            null -> toast(ctx, "Could not check — are you online?")
                        }
                    }
                })
                PillChip("Source", icon = Icons.Rounded.Code, borderColor = BitColors.Line, onClick = { open(ctx, "https://github.com/iamhk10/Bit") })
            }
            Spacer(Modifier.height(20.dp))

            SectionLabel("More apps by ΣTΣЯПITY", Modifier.padding(start = 6.dp))
            apps.forEach { a ->
                BitCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(a.color), contentAlignment = Alignment.Center) {
                            Text(a.name.take(1).uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(a.desc, color = BitColors.TextDim, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        if (a.hasRelease) {
                            PillChip("Download", icon = Icons.Rounded.Download, bg = BitColors.Mint, fg = Color.Black, onClick = { open(ctx, "https://github.com/iamhk10/${a.repo}/releases/latest") })
                        } else {
                            PillChip("Open", icon = Icons.Rounded.OpenInNew, borderColor = BitColors.Line, onClick = { open(ctx, "https://github.com/iamhk10/${a.repo}") })
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Made with ♥ in India", color = BitColors.TextDim, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(40.dp + navBarBottom()))
        }
    }
}
