package com.iamhk.bit.ui.accounts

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Account
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.MenuGlyphButton
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.AccountEditorSheet
import com.iamhk.bit.ui.txn.TxnActionSheet
import com.iamhk.bit.ui.txn.groupTxns
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.ui.txn.txnItems
import com.iamhk.bit.util.Fmt

@Composable
private fun AccountCard(a: Account, balance: Double, onClick: () -> Unit) {
    val bg = Color(a.color)
    val fg = onColor(bg)
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)).background(bg)
            .border(2.dp, Color(0x40000000), RoundedCornerShape(28.dp))
            .bounceClick(onClick = onClick).padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(BitIcons.get(a.icon), null, tint = fg, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Text(a.name, color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (!a.includeInBalance) {
                Spacer(Modifier.width(10.dp))
                Text("excluded", color = fg.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (Prefs.hideBalance) "**** " + Prefs.currency else Fmt.money(balance),
            color = fg, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            maxLines = 1, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AccountsScreen() {
    val data by Repo.data.collectAsState()
    val balances = remember(data) { data.balances() }
    var showNew by remember { mutableStateOf(false) }
    val total = remember(data) { data.totalBalance() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp + navBarBottom())) {
        item {
            Row(
                Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Accounts", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Total  " + (if (Prefs.hideBalance) "****" else Fmt.money(total)),
                        color = BitColors.TextDim, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    )
                }
                MenuGlyphButton()
            }
        }
        items(data.accounts, key = { it.id }) { a ->
            AccountCard(a, balances[a.id] ?: 0.0) { Nav.push(Screen.AccountDetail(a.id)) }
        }
        item {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp)).border(2.dp, BitColors.Line, RoundedCornerShape(28.dp))
                    .bounceClick { showNew = true }.padding(vertical = 22.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = BitColors.Mint, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text("Add account", color = BitColors.Mint, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
    if (showNew) AccountEditorSheet(null, onDismiss = { showNew = false })
}

@Composable
fun AccountDetailScreen(s: Screen.AccountDetail) {
    val data by Repo.data.collectAsState()
    val acc = data.accountMap[s.id]
    if (acc == null) {
        LaunchedEffect(Unit) { Nav.pop() }
        return
    }
    var edit by remember { mutableStateOf(false) }
    var actionTxn by remember { mutableStateOf<Txn?>(null) }
    val balance = remember(data) { data.balances()[acc.id] ?: 0.0 }
    val rows = remember(data, s.id) { groupTxns(data.txns.filter { it.accountId == s.id || it.toAccountId == s.id }) }
    val bg = Color(acc.color)
    val fg = onColor(bg)

    ScreenFrame(acc.name, { Nav.pop() }, actions = { CircleBtn(Icons.Rounded.Edit, { edit = true }) }) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp + navBarBottom())) {
            item {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp)).background(bg).padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Balance", color = fg.copy(alpha = 0.75f), fontSize = 14.sp)
                    Text(
                        if (Prefs.hideBalance) "**** " + Prefs.currency else Fmt.money(balance),
                        color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    PillChip("Income", icon = Icons.Rounded.FileDownload, borderColor = BitColors.Mint, fg = BitColors.Mint,
                        onClick = { Nav.push(Screen.TxnEdit(null, TxType.INCOME, acc.id)) })
                    PillChip("Expense", icon = Icons.Rounded.FileUpload, borderColor = BitColors.Line,
                        onClick = { Nav.push(Screen.TxnEdit(null, TxType.EXPENSE, acc.id)) })
                    PillChip("Transfer", icon = Icons.Rounded.Shuffle, borderColor = BitColors.Violet, fg = BitColors.Violet,
                        onClick = { Nav.push(Screen.TxnEdit(null, TxType.TRANSFER, acc.id)) })
                }
            }
            if (rows.isEmpty()) item { EmptyHint(Icons.Rounded.ReceiptLong, "No transactions in this account yet.") }
            txnItems(rows, data, { Nav.push(Screen.TxnEdit(it.id, it.type)) }, { actionTxn = it })
        }
    }
    if (edit) AccountEditorSheet(acc, onDismiss = { edit = false })
    actionTxn?.let { TxnActionSheet(it) { actionTxn = null } }
}
