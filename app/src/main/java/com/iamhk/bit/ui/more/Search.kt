package com.iamhk.bit.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.TxnActionSheet
import com.iamhk.bit.ui.txn.groupTxns
import com.iamhk.bit.ui.txn.txnItems
import com.iamhk.bit.util.Fmt

@Composable
fun SearchScreen() {
    val data by Repo.data.collectAsState()
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) } // 0 all, 1 expense, 2 income, 3 transfer
    var actionTxn by remember { mutableStateOf<Txn?>(null) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { fr.requestFocus() }

    val results = remember(data, q, filter) {
        val s = q.trim().lowercase()
        data.txns.asSequence()
            .filter {
                when (filter) {
                    1 -> it.type == TxType.EXPENSE
                    2 -> it.type == TxType.INCOME
                    3 -> it.type == TxType.TRANSFER
                    else -> true
                }
            }
            .filter { t ->
                s.isEmpty() ||
                    t.title.lowercase().contains(s) || t.description.lowercase().contains(s) ||
                    (t.categoryId?.let { data.categoryMap[it]?.name?.lowercase()?.contains(s) } ?: false) ||
                    (data.accountMap[t.accountId]?.name?.lowercase()?.contains(s) ?: false) ||
                    t.tags.any { it.lowercase().contains(s.removePrefix("#")) } ||
                    Fmt.plain(t.amount).contains(s)
            }
            .sortedByDescending { it.date }.take(300).toList()
    }
    val rows = remember(results) { groupTxns(results) }
    val spent = results.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val earned = results.filter { it.type == TxType.INCOME }.sumOf { it.amount }

    ScreenFrame("Search", { Nav.pop() }) {
        BitField(q, { q = it }, "Title, category, account, #tag or amount", Modifier.padding(horizontal = 20.dp).focusRequester(fr), leading = Icons.Rounded.Search)
        LazyRow(
            Modifier.padding(top = 12.dp), contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val labels = listOf("All", "Expenses", "Income", "Transfers")
            itemsIndexed(labels) { i, label ->
                val on = filter == i
                PillChip(
                    label, bg = if (on) BitColors.Mint else Color.Transparent, fg = if (on) Color.Black else BitColors.Text,
                    borderColor = if (on) BitColors.Mint else BitColors.Line, onClick = { filter = i },
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp)) {
            Text("${results.size} results", color = BitColors.TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
            if (spent > 0) Text("Spent " + Fmt.grouped(spent, 0), color = BitColors.Expense, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (earned > 0) Text("   Earned " + Fmt.grouped(earned, 0), color = BitColors.Income, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp + navBarBottom())) {
            if (rows.isEmpty()) item { EmptyHint(Icons.Rounded.Search, "Nothing matches your search.") }
            txnItems(rows, data, { Nav.push(Screen.TxnEdit(it.id, it.type)) }, { actionTxn = it })
        }
    }
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}
