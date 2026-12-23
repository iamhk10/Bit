package com.iamhk.bit.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Category
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.PeriodSel
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.AddIconBtn
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.resolve
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.CategoryEditorSheet
import com.iamhk.bit.ui.txn.TxnActionSheet
import com.iamhk.bit.ui.txn.groupTxns
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.ui.txn.txnItems
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Delete
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.txn.TxnRow
import com.iamhk.bit.util.Tm
import androidx.compose.foundation.layout.height
import com.iamhk.bit.util.Fmt
import java.time.YearMonth

@Composable
fun CategoriesScreen() {
    val data by Repo.data.collectAsState()
    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }
    var cleanup by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val range = remember { PeriodSel.Month(YearMonth.now()).resolve() }
    val spent = remember(data) {
        Stats.byCategory(data, range.start, range.end, TxType.EXPENSE).associate { it.categoryId to it.total }
    }
    ScreenFrame("Categories", { Nav.pop() }, actions = { AddIconBtn { adding = true } }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 40.dp + navBarBottom()),
        ) {
            items(data.categories, key = { it.id }) { c ->
                Row(
                    Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(BitColors.Card).bounceClick { Nav.push(Screen.CategoryTxns(c.id)) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBubble(BitIcons.get(c.icon), Color(c.color), 46.dp, tint = onColor(Color(c.color)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("This month: " + Fmt.money(spent[c.id] ?: 0.0), fontSize = 12.sp, color = BitColors.TextDim)
                    }
                    CircleBtn(Icons.Rounded.Edit, { editing = c }, size = 40.dp)
                }
            }
            item {
                Row(
                    Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(BitColors.Card).bounceClick { Nav.push(Screen.CategoryTxns(null)) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBubble(Icons.Rounded.Category, BitColors.CardHi, 46.dp, tint = BitColors.TextDim)
                    Spacer(Modifier.width(14.dp))
                    Text("Uncategorised", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BitColors.TextDim)
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                    PillChip(
                        "Remove unused categories", icon = Icons.Rounded.Delete, fg = BitColors.TextDim,
                        borderColor = BitColors.Line, onClick = { cleanup = true },
                    )
                }
            }
        }
    }
    if (cleanup) {
        com.iamhk.bit.ui.common.ConfirmDialog(
            "Remove unused categories?", "Categories that no transaction, budget or planned payment uses will be deleted. Nothing else changes.",
            confirmLabel = "Remove",
            onConfirm = {
                val n = Repo.removeUnusedCategories()
                com.iamhk.bit.ui.common.toast(ctx, if (n == 0) "Nothing to remove" else "$n categories removed")
            },
            onDismiss = { cleanup = false },
        )
    }
    if (adding) CategoryEditorSheet(null, onDismiss = { adding = false })
    editing?.let { CategoryEditorSheet(it, onDismiss = { editing = null }) }
}

private class TxGroup(val key: String, val label: String, val txns: List<Txn>) {
    val spent = txns.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val received = txns.filter { it.type == TxType.INCOME }.sumOf { it.amount }
}

@Composable
fun CategoryTxnsScreen(s: Screen.CategoryTxns) {
    val data by Repo.data.collectAsState()
    val cat = s.id?.let { data.categoryMap[it] }
    var actionTxn by remember { mutableStateOf<Txn?>(null) }
    var mode by remember { mutableStateOf(0) } // 0 date wise, 1 monthly, 2 yearly
    var open by remember { mutableStateOf(setOf<String>()) }
    val list = remember(data, s.id) {
        data.txns.filter { if (s.id == null) it.categoryId == null && it.type != TxType.TRANSFER else it.categoryId == s.id }
    }
    val rows = remember(list) { groupTxns(list) }
    val groups = remember(list, mode) {
        if (mode == 0) emptyList() else {
            list.groupBy { t ->
                val d = Tm.date(t.date)
                if (mode == 1) d.year * 100 + d.monthValue else d.year
            }.toSortedMap(compareByDescending<Int> { it }).map { (k, v) ->
                val label = if (mode == 1) Tm.monthName(k % 100) + " " + (k / 100) else k.toString()
                TxGroup(k.toString(), label, v.sortedByDescending { it.date })
            }
        }
    }
    val exp = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val inc = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val maxSpent = groups.maxOfOrNull { it.spent }?.coerceAtLeast(1.0) ?: 1.0

    ScreenFrame(cat?.name ?: "Uncategorised", { Nav.pop() }) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp + navBarBottom())) {
            item {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Total spent", color = BitColors.TextDim, fontSize = 12.sp)
                        Text(Fmt.money(exp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Total received", color = BitColors.TextDim, fontSize = 12.sp)
                        Text(Fmt.money(inc), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BitColors.Income)
                    }
                }
                Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    SegTabs(listOf("Date wise", "Monthly", "Yearly"), mode, { mode = it; open = emptySet() })
                }
                if (mode != 0 && groups.isNotEmpty()) {
                    Text(
                        (if (mode == 1) "Average per month: " else "Average per year: ") + Fmt.money(exp / groups.size),
                        color = BitColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
            }
            if (list.isEmpty()) item { EmptyHint(Icons.Rounded.ReceiptLong, "Nothing here yet.") }
            if (mode == 0) {
                txnItems(rows, data, { Nav.push(Screen.TxnEdit(it.id, it.type)) }, { actionTxn = it })
            } else {
                groups.forEach { g ->
                    val isOpen = g.key in open
                    item(key = "g" + g.key) {
                        Column(
                            Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp)).background(BitColors.Card)
                                .bounceClick { open = if (isOpen) open - g.key else open + g.key }.padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(g.label, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(g.txns.size.toString() + " txns", color = BitColors.TextDim, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text("Spent", color = BitColors.TextDim, fontSize = 12.sp)
                                    Text(Fmt.money(g.spent), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BitColors.Expense)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("Received", color = BitColors.TextDim, fontSize = 12.sp)
                                    Text(Fmt.money(g.received), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BitColors.Income)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            com.iamhk.bit.ui.common.ProgressBar((g.spent / maxSpent).toFloat(), BitColors.Expense)
                        }
                    }
                    if (isOpen) {
                        items(g.txns, key = { "t" + g.key + it.id }) { t ->
                            TxnRow(
                                t, data, { Nav.push(Screen.TxnEdit(t.id, t.type)) }, { actionTxn = t },
                                Modifier.padding(horizontal = 28.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}
