package com.iamhk.bit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.BitData
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.Totals
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.MenuGlyphButton
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.PeriodSel
import com.iamhk.bit.ui.Range
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.UiState
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.PeriodSheet
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.dueText
import com.iamhk.bit.ui.common.isOverdue
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.resolve
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.TxnActionSheet
import com.iamhk.bit.ui.txn.groupTxns
import com.iamhk.bit.ui.txn.txnItems
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.YearMonth

private fun hidden(v: Double, hide: Boolean): String = if (hide) "****" else Fmt.grouped(v)

@Composable
fun HomeScreen() {
    val data by Repo.data.collectAsState()
    val period = UiState.homePeriod
    val range = remember(period) { period.resolve() }
    var showPeriod by remember { mutableStateOf(false) }
    var actionTxn by remember { mutableStateOf<Txn?>(null) }

    val totals = remember(data, range, Prefs.transfersAsIncExp) { Stats.totals(data, range.start, range.end) }
    val rows = remember(data, range) { groupTxns(data.txns.filter { it.date >= range.start && it.date < range.end }) }
    val balance = remember(data) { data.totalBalance() }
    val hideIE = Prefs.hideIncExp

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp + navBarBottom())) {
        item {
            Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Hi " + Prefs.name.ifBlank { "there" }, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        color = BitColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    CircleBtn(Icons.Rounded.Search, { Nav.push(Screen.Search) }, size = 46.dp)
                    Spacer(Modifier.width(10.dp))
                    MenuGlyphButton()
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val ym = (period as? PeriodSel.Month)?.ym
                    if (ym != null) {
                        CircleBtn(Icons.Rounded.ChevronLeft, { UiState.homePeriod = PeriodSel.Month(ym.minusMonths(1)) }, size = 40.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).border(2.dp, BitColors.Text, RoundedCornerShape(50))
                            .bounceClick { showPeriod = true }.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = BitColors.Text, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(range.label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BitColors.TextDim, modifier = Modifier.size(20.dp))
                    }
                    if (ym != null) {
                        Spacer(Modifier.width(8.dp))
                        CircleBtn(Icons.Rounded.ChevronRight, { UiState.homePeriod = PeriodSel.Month(ym.plusMonths(1)) }, size = 40.dp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("Total balance", color = BitColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    Prefs.currency + " " + (if (Prefs.hideBalance) "****" else Fmt.compact(balance)),
                    fontSize = 44.sp, fontWeight = FontWeight.Bold, color = BitColors.Text, maxLines = 1,
                    modifier = Modifier.bounceClick {
                        Prefs.hideBalance = !Prefs.hideBalance
                        Prefs.save()
                    },
                )
                Spacer(Modifier.height(18.dp))
                Row {
                    SummaryCard(
                        "Income", Icons.Rounded.FileDownload, hidden(totals.income, hideIE),
                        BitColors.MintBrush, Modifier.weight(1f),
                    ) { Nav.push(Screen.TypeBreakdown(com.iamhk.bit.data.TxType.INCOME)) }
                    Spacer(Modifier.width(14.dp))
                    SummaryCard(
                        "Expenses", Icons.Rounded.FileUpload, hidden(totals.expense, hideIE),
                        BitColors.SilverBrush, Modifier.weight(1f),
                    ) { Nav.push(Screen.TypeBreakdown(com.iamhk.bit.data.TxType.EXPENSE)) }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Cashflow: " + (if (hideIE) "****" else Fmt.money(totals.net)),
                    color = BitColors.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        val ym = (period as? PeriodSel.Month)?.ym
        if (ym != null && ym == YearMonth.now() && totals.expense > 0 && !hideIE) {
            item { InsightsCard(data, range, totals) }
            item { TipsCard(data) }
        }
        item { UpcomingCard(data) }
        item {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 14.dp).fillMaxWidth().height(2.dp).background(BitColors.Line))
        }
        if (rows.isEmpty()) {
            item { EmptyHint(Icons.Rounded.ReceiptLong, "No transactions in ${range.label}.\nTap + to add your first one.") }
        }
        txnItems(rows, data, { Nav.push(Screen.TxnEdit(it.id, it.type)) }, { actionTxn = it })
    }

    if (showPeriod) PeriodSheet(period, { UiState.homePeriod = it }, { showPeriod = false })
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}

@Composable
private fun SummaryCard(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, amount: String, brush: Brush, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(brush).bounceClick(onClick = onClick).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color.Black, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(amount, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(5.dp))
            Text(Prefs.currency, color = Color(0xCC000000), fontSize = 13.sp, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = BitColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(value, color = BitColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun InsightsCard(data: BitData, range: Range, totals: Totals) {
    val today = Tm.today()
    val day = today.dayOfMonth
    val len = today.lengthOfMonth()
    val daily = remember(data, range) { Stats.dailyExpense(data, range.start, range.end) }
    val spentToday = daily.getOrElse(day - 1) { 0.0 }
    val avg = totals.expense / day
    val projected = avg * len
    val noSpend = (0 until day).count { daily.getOrElse(it) { 0.0 } == 0.0 }
    BitCard(Modifier.padding(horizontal = 20.dp, vertical = 14.dp).fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text("This month at a glance", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(14.dp))
            Row {
                Stat("Spent today", Fmt.grouped(spentToday, 0), Modifier.weight(1f))
                Stat("Avg / day", Fmt.grouped(avg, 0), Modifier.weight(1f))
                Stat("Projected", Fmt.grouped(projected, 0), Modifier.weight(1f))
            }
            if (Prefs.dailyLimit > 0) {
                Spacer(Modifier.height(12.dp))
                val left = Prefs.dailyLimit - spentToday
                Text(
                    if (left >= 0) "Left for today: " + Fmt.grouped(left, 0) + " " + Prefs.currency
                    else "Over today's limit by " + Fmt.grouped(-left, 0) + " " + Prefs.currency,
                    color = if (left >= 0) BitColors.Text else BitColors.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "$noSpend no-spend ${if (noSpend == 1) "day" else "days"} so far",
                color = BitColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun UpcomingCard(data: BitData) {
    val limit = Tm.now() + 7L * 24 * 3600 * 1000
    val due = remember(data.planned) { data.planned.filter { it.nextDue <= limit }.sortedBy { it.nextDue }.take(3) }
    if (due.isEmpty()) return
    BitCard(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(), onClick = { Nav.push(Screen.Planned) }) {
        Column(Modifier.padding(18.dp)) {
            Text("Upcoming payments", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            due.forEach { p ->
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.title.ifBlank { "Payment" }, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            dueText(p.nextDue), fontSize = 12.sp,
                            color = if (isOverdue(p.nextDue)) BitColors.Red else BitColors.TextDim,
                        )
                    }
                    Text(
                        if (Prefs.hideIncExp) "****" else Fmt.money(p.amount),
                        fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    PillChip("Pay", bg = BitColors.Mint, fg = Color.Black, onClick = { Repo.payPlanned(p.id) })
                }
            }
        }
    }
}

@Composable
fun TipsCard(data: BitData) {
    val tips = remember(data) { com.iamhk.bit.util.Tips.forMonth(data) }
    BitCard(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lightbulb, null, tint = BitColors.Gold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Saving tips", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            tips.forEach {
                Spacer(Modifier.height(10.dp))
                Text(it, color = BitColors.TextDim, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}
