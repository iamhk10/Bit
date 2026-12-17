package com.iamhk.bit.ui.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.UiState
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.PeriodSheet
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.resolve
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.util.Fmt
import java.util.Locale

private val UncatColor = Color(0xFF7C8AA0)

/** Opened by tapping the Income / Expenses card on Home: donut + category cards for that type. */
@Composable
fun TypeBreakdownScreen(s: Screen.TypeBreakdown) {
    val data by Repo.data.collectAsState()
    val period = UiState.homePeriod
    val range = remember(period) { period.resolve() }
    var showPeriod by remember { mutableStateOf(false) }
    val income = s.type == TxType.INCOME
    val cats = remember(data, range, s.type) { Stats.byCategory(data, range.start, range.end, s.type) }
    val total = cats.sumOf { it.total }
    val hide = Prefs.hideIncExp

    Column(Modifier.fillMaxSize().background(BitColors.Bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).border(1.5.dp, BitColors.Line, CircleShape).bounceClick { Nav.pop() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Close, null, tint = BitColors.Text) }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(50)).border(1.5.dp, BitColors.Line, RoundedCornerShape(50))
                    .bounceClick { showPeriod = true }.padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = BitColors.Text, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(range.label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(46.dp).clip(CircleShape)
                    .background(if (income) BitColors.MintBrush else BitColors.SilverBrush)
                    .bounceClick { Nav.push(Screen.TxnEdit(null, s.type)) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, null, tint = Color.Black) }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp + navBarBottom())) {
            item {
                Column(Modifier.padding(top = 8.dp)) {
                    Text(if (income) "Income" else "Expenses", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (hide) "****" else Fmt.grouped(total) + " " + Prefs.currency,
                        fontSize = 38.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
                Spacer(Modifier.height(18.dp))
                BreakdownDonut(
                    cats.map { c ->
                        c.total.toFloat() to (c.categoryId?.let { id -> data.categoryMap[id]?.let { Color(it.color) } } ?: UncatColor)
                    },
                    income,
                )
                Spacer(Modifier.height(24.dp))
                if (cats.isEmpty()) {
                    Text(
                        "Nothing here for ${range.label}.", color = BitColors.TextDim, fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            items(cats, key = { it.categoryId ?: "none" }) { c ->
                val cat = c.categoryId?.let { data.categoryMap[it] }
                val col = cat?.let { Color(it.color) } ?: UncatColor
                val pct = if (total > 0) c.total / total * 100.0 else 0.0
                Row(
                    Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BitColors.Card)
                        .bounceClick { Nav.push(Screen.CategoryTxns(c.categoryId)) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBubble(if (cat != null) BitIcons.get(cat.icon) else Icons.Rounded.Category, col, 54.dp, tint = onColor(col))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cat?.name ?: "Uncategorised", fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(if (hide) "****" else Fmt.grouped(c.total), fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1)
                            Spacer(Modifier.width(5.dp))
                            Text(Prefs.currency, color = BitColors.TextDim, fontSize = 14.sp, modifier = Modifier.padding(bottom = 1.dp))
                        }
                    }
                    Text(String.format(Locale.US, "%.2f%%", pct), color = BitColors.TextDim, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    if (showPeriod) PeriodSheet(period, { UiState.homePeriod = it }, { showPeriod = false })
}

@Composable
private fun BreakdownDonut(slices: List<Pair<Float, Color>>, income: Boolean) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val prog by animateFloatAsState(if (go) 1f else 0f, tween(800), label = "pie")
    val ring = BitColors.CardHi
    val hole = BitColors.CardHi
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth(0.84f).aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val d = size.minDimension
                drawCircle(ring, d / 2f)
                val pad = d * 0.04f
                val pd = d - pad * 2
                val tl = Offset(pad, pad)
                val total = slices.sumOf { it.first.toDouble() }.toFloat()
                if (total > 0f) {
                    var start = -90f
                    slices.forEach { (v, c) ->
                        val sweep = v / total * 360f * prog
                        drawArc(c, start, sweep, true, topLeft = tl, size = Size(pd, pd))
                        start += sweep
                    }
                }
                drawCircle(hole, d * 0.2f)
            }
            Icon(
                if (income) Icons.Rounded.FileDownload else Icons.Rounded.FileUpload, null,
                tint = BitColors.TextDim, modifier = Modifier.size(40.dp),
            )
        }
    }
}
