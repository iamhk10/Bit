package com.iamhk.bit.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Repo
import com.iamhk.bit.ui.common.BitSheet
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.util.ReportImage
import com.iamhk.bit.util.Tm
import java.time.YearMonth

/** Preview a month / year report as a picture, save it as JPG or send it straight to WhatsApp. */
@Composable
fun ReportShareSheet(ym: YearMonth, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    var tab by remember { mutableStateOf(0) }
    val bmp = remember(tab, data, ym) { if (tab == 0) ReportImage.month(data, ym) else ReportImage.year(data, ym.year) }
    val name = if (tab == 0) "Bit-report-" + ym else "Bit-report-" + ym.year
    val caption = if (tab == 0) "Bit report — " + Tm.monthName(ym.monthValue) + " " + ym.year else "Bit yearly report — " + ym.year

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        if (uri != null) toast(ctx, if (ReportImage.writeJpg(ctx, uri, bmp)) "Report saved" else "Could not save the file")
    }
    fun save() {
        when (ReportImage.saveToGallery(ctx, bmp, name)) {
            true -> toast(ctx, "Saved to Pictures/Bit")
            false -> toast(ctx, "Could not save the picture")
            null -> {
                Lock.bypass = true
                saver.launch("$name.jpg")
            }
        }
    }

    BitSheet(onDismiss) { _ ->
        Text("Share report", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        SegTabs(listOf(Tm.monthName(ym.monthValue) + " " + ym.year, "Year " + ym.year), tab, { tab = it })
        Spacer(Modifier.height(14.dp))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Image(
                bmp.asImageBitmap(), null, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height).clip(RoundedCornerShape(18.dp)),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            GradientButton("Save JPG", { save() }, Modifier.weight(1f), icon = Icons.Rounded.Download)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillChip("WhatsApp", icon = Icons.Rounded.Share, bg = BitColors.Mint, fg = androidx.compose.ui.graphics.Color.Black, onClick = {
                ReportImage.share(ctx, bmp, name, caption, true)
            })
            PillChip("Share…", icon = Icons.Rounded.Share, borderColor = BitColors.Line, onClick = {
                ReportImage.share(ctx, bmp, name, caption, false)
            })
        }
        Spacer(Modifier.height(12.dp))
    }
}
