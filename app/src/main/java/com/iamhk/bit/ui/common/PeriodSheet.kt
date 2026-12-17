@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.ui.PeriodSel
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.util.Tm
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** "Overdue · Dec 10", "Due today", "Due in 3 days · Dec 20" */
fun dueText(ms: Long): String {
    val d = Tm.date(ms)
    val days = ChronoUnit.DAYS.between(Tm.today(), d)
    val short = Tm.monthShort(d.monthValue) + " " + d.dayOfMonth
    return when {
        days < 0 -> "Overdue · $short"
        days == 0L -> "Due today"
        days == 1L -> "Due tomorrow · $short"
        else -> "Due in $days days · $short"
    }
}

fun isOverdue(ms: Long): Boolean = Tm.date(ms).isBefore(Tm.today())

@Composable
fun PeriodSheet(current: PeriodSel, onSelect: (PeriodSel) -> Unit, onDismiss: () -> Unit) {
    var year by remember { mutableStateOf((current as? PeriodSel.Month)?.ym?.year ?: Tm.today().year) }
    BitSheet(onDismiss) { close ->
        Text("Choose period", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleBtn(Icons.Rounded.ChevronLeft, { year -= 1 }, size = 42.dp)
            Text(
                year.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            CircleBtn(Icons.Rounded.ChevronRight, { year += 1 }, size = 42.dp)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (m in 1..12) {
                val ym = YearMonth.of(year, m)
                val sel = (current as? PeriodSel.Month)?.ym == ym
                PillChip(
                    Tm.monthShort(m), bg = if (sel) BitColors.Mint else Color.Transparent,
                    fg = if (sel) Color.Black else BitColors.Text,
                    borderColor = if (sel) BitColors.Mint else BitColors.Line,
                    onClick = {
                        onSelect(PeriodSel.Month(ym))
                        close()
                    },
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val items = listOf<Pair<String, PeriodSel>>(
                "Last 30 days" to PeriodSel.Last30,
                "This year" to PeriodSel.ThisYear,
                "All time" to PeriodSel.All,
            )
            items.forEach { (label, sel) ->
                val on = current == sel
                PillChip(
                    label, bg = if (on) BitColors.Violet else Color.Transparent,
                    fg = BitColors.Text, borderColor = if (on) BitColors.Violet else BitColors.Line,
                    onClick = {
                        onSelect(sel)
                        close()
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
