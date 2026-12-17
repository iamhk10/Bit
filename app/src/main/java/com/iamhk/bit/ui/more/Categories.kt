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

@Composable
fun CategoryTxnsScreen(s: Screen.CategoryTxns) {
    val data by Repo.data.collectAsState()
    val cat = s.id?.let { data.categoryMap[it] }
    var actionTxn by remember { mutableStateOf<Txn?>(null) }
    val list = remember(data, s.id) {
        data.txns.filter { if (s.id == null) it.categoryId == null && it.type != TxType.TRANSFER else it.categoryId == s.id }
    }
    val rows = remember(list) { groupTxns(list) }
    val exp = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val inc = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }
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
            }
            if (rows.isEmpty()) item { EmptyHint(Icons.Rounded.ReceiptLong, "Nothing here yet.") }
            txnItems(rows, data, { Nav.push(Screen.TxnEdit(it.id, it.type)) }, { actionTxn = it })
        }
    }
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}
