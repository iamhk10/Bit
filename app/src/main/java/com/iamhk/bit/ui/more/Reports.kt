package com.iamhk.bit.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Backup
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.PeriodSel
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.UiState
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.PeriodSheet
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.resolve
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.TxnActionSheet
import com.iamhk.bit.ui.txn.TxnRow
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.YearMonth

private val Others = Color(0xFF5B5E69)
private val Uncat = Color(0xFF7C8AA0)

@Composable
private fun Donut(slices: List<Pair<Float, Color>>, modifier: Modifier = Modifier, center: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val prog by animateFloatAsState(if (go) 1f else 0f, tween(900), label = "donut")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val stroke = size.minDimension * 0.16f
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val total = slices.sumOf { it.first.toDouble() }.toFloat()
            if (total <= 0f) {
                drawArc(BitColors.Line, 0f, 360f, false, topLeft = tl, size = Size(d, d), style = Stroke(stroke))
                return@Canvas
            }
            val gap = if (slices.size > 1) 2.5f else 0f
            var start = -90f
            slices.forEach { (v, c) ->
                val sweep = v / total * 360f * prog
                drawArc(c, start, (sweep - gap).coerceAtLeast(0.4f), false, topLeft = tl, size = Size(d, d), style = Stroke(stroke))
                start += sweep
            }
        }
        center()
    }
}

@Composable
private fun MonthBar(label: String, income: Double, expense: Double, max: Double, chartH: Dp, modifier: Modifier) {
    val hi by animateDpAsState(if (max <= 0) 0.dp else chartH * (income / max).toFloat(), tween(700), label = "bi")
    val he by animateDpAsState(if (max <= 0) 0.dp else chartH * (expense / max).toFloat(), tween(700), label = "be")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.height(chartH), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.width(11.dp).height(hi.coerceAtLeast(3.dp)).clip(RoundedCornerShape(5.dp)).background(BitColors.Mint))
            Box(Modifier.width(11.dp).height(he.coerceAtLeast(3.dp)).clip(RoundedCornerShape(5.dp)).background(BitColors.Expense))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = BitColors.TextDim)
    }
}

@Composable
private fun LineChart(values: DoubleArray, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val n = values.size
        if (n < 2) return@Canvas
        val max = values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val stepX = size.width / (n - 1)
        val line = Path()
        val fill = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v / max) * size.height * 0.88).toFloat() - 4f
            if (i == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        drawPath(fill, Brush.verticalGradient(listOf(BitColors.Mint.copy(alpha = 0.32f), Color.Transparent)))
        drawPath(line, BitColors.Mint, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = BitColors.TextDim, fontSize = 12.sp)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun ReportsScreen() {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    val period = UiState.reportPeriod
    val range = remember(period) { period.resolve() }
    var mode by remember { mutableStateOf(0) }
    var showPeriod by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var actionTxn by remember { mutableStateOf<Txn?>(null) }
    val type = if (mode == 0) TxType.EXPENSE else TxType.INCOME

    val totals = remember(data, range, Prefs.transfersAsIncExp) { Stats.totals(data, range.start, range.end) }
    val cats = remember(data, range, mode) { Stats.byCategory(data, range.start, range.end, type) }
    val sum = cats.sumOf { it.total }
    val endYm = (period as? PeriodSel.Month)?.ym ?: YearMonth.now()
    val bars = remember(data, endYm) { Stats.monthly(data, endYm, 6) }
    val barMax = bars.maxOf { maxOf(it.income, it.expense) }
    val daily = remember(data, range, period) {
        if (period is PeriodSel.Month || period is PeriodSel.Last30) Stats.dailyExpense(data, range.start, range.end) else null
    }
    val inRange = remember(data, range) { data.txns.filter { it.date >= range.start && it.date < range.end } }
    val top = remember(inRange, mode) { inRange.filter { it.type == type }.sortedByDescending { it.amount }.take(5) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val ok = Backup.writeText(ctx, uri, Backup.csv(data, inRange))
            toast(ctx, if (ok) "CSV saved" else "Could not save the file")
        }
    }

    val slices = remember(cats) {
        val top6 = cats.take(6)
        val rest = cats.drop(6).sumOf { it.total }
        val list = top6.map { c ->
            c.total.toFloat() to (c.categoryId?.let { id -> data.categoryMap[id]?.let { Color(it.color) } } ?: Uncat)
        }.toMutableList()
        if (rest > 0) list.add(rest.toFloat() to Others)
        list
    }

    ScreenFrame(
        "Reports", { Nav.pop() },
        actions = { com.iamhk.bit.ui.common.CircleBtn(Icons.Rounded.Share, { showShare = true }) },
    ) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp + navBarBottom())) {
            item {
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
                Spacer(Modifier.height(16.dp))
                BitCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp)) {
                        MiniStat("Income", Fmt.grouped(totals.income, 0), BitColors.Income, Modifier.weight(1f))
                        MiniStat("Expenses", Fmt.grouped(totals.expense, 0), BitColors.Expense, Modifier.weight(1f))
                        MiniStat("Net", Fmt.grouped(totals.net, 0), if (totals.net >= 0) BitColors.Mint else BitColors.Red, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(18.dp))
                SegTabs(listOf("Expenses", "Income"), mode, { mode = it })
                Spacer(Modifier.height(18.dp))
            }

            item {
                if (cats.isEmpty()) {
                    Text(
                        "No ${if (mode == 0) "expenses" else "income"} in this period.", color = BitColors.TextDim,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Donut(slices, Modifier.fillMaxWidth(0.62f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (mode == 0) "Spent" else "Earned", color = BitColors.TextDim, fontSize = 12.sp)
                            Text(Fmt.compact(sum), fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    cats.forEach { c ->
                        val cat = c.categoryId?.let { data.categoryMap[it] }
                        val col = cat?.let { Color(it.color) } ?: Uncat
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).bounceClick { Nav.push(Screen.CategoryTxns(c.categoryId)) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBubble(BitIcons.get(cat?.icon), col, 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(cat?.name ?: "Uncategorised", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                String.format(java.util.Locale.US, "%.0f%%", if (sum > 0) c.total / sum * 100 else 0.0),
                                color = BitColors.TextDim, fontSize = 13.sp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(Fmt.money(c.total), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(22.dp))
                SectionLabel("Last 6 months")
                BitCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            bars.forEach { b ->
                                MonthBar(Tm.monthShort(b.ym.monthValue), b.income, b.expense, barMax, 120.dp, Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(BitColors.Mint))
                            Text("  Income      ", fontSize = 12.sp, color = BitColors.TextDim)
                            Box(Modifier.size(9.dp).clip(CircleShape).background(BitColors.Expense))
                            Text("  Expenses", fontSize = 12.sp, color = BitColors.TextDim)
                        }
                    }
                }
            }

            if (daily != null && daily.size >= 2) {
                item {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel("Daily spending")
                    BitCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            LineChart(daily, Modifier.fillMaxWidth().height(110.dp))
                            Spacer(Modifier.height(10.dp))
                            val peak = daily.maxOrNull() ?: 0.0
                            val peakDay = daily.indexOfFirst { it == peak } + 1
                            Text(
                                "Highest: " + Fmt.money(peak) + " (day $peakDay)", color = BitColors.TextDim, fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            if (top.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel(if (mode == 0) "Biggest expenses" else "Biggest income")
                }
                top.forEach { t ->
                    item(key = "top" + t.id) {
                        TxnRow(t, data, { Nav.push(Screen.TxnEdit(t.id, t.type)) }, { actionTxn = t }, Modifier.padding(vertical = 6.dp))
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                GradientButton(
                    "Export this period (CSV)",
                    {
                        Lock.bypass = true
                        export.launch("Bit-" + range.label.replace(' ', '-') + ".csv")
                    },
                    Modifier.fillMaxWidth(), icon = Icons.Rounded.Download,
                )
            }
        }
    }
    if (showPeriod) PeriodSheet(period, { UiState.reportPeriod = it }, { showPeriod = false })
    if (showShare) ReportShareSheet(endYm) { showShare = false }
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}
