@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Loan
import com.iamhk.bit.data.LoanRecord
import com.iamhk.bit.data.LoanType
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Seed
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.AddIconBtn
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.BitSheet
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.ColorGrid
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ProgressBar
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm

@Composable
fun LoansScreen() {
    val data by Repo.data.collectAsState()
    val owe = data.loans.filter { it.type == LoanType.BORROW }.sumOf { Stats.loanRemaining(it, data.loanRecords.filter { r -> r.loanId == it.id }) }
    val owed = data.loans.filter { it.type == LoanType.LEND }.sumOf { Stats.loanRemaining(it, data.loanRecords.filter { r -> r.loanId == it.id }) }

    ScreenFrame("Loans", { Nav.pop() }, actions = { AddIconBtn { Nav.push(Screen.LoanEdit(null)) } }) {
        if (data.loans.isEmpty()) {
            EmptyHint(Icons.Rounded.SwapVert, "No loans yet.\nTrack money you borrowed or lent and its repayments.")
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp + navBarBottom()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (data.loans.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BitCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("You owe", color = BitColors.TextDim, fontSize = 12.sp)
                                Text(Fmt.money(owe), color = BitColors.Red, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                            }
                        }
                        BitCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Owed to you", color = BitColors.TextDim, fontSize = 12.sp)
                                Text(Fmt.money(owed), color = BitColors.Mint, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            items(data.loans, key = { it.id }) { l ->
                val recs = data.loanRecords.filter { it.loanId == l.id }
                val remaining = Stats.loanRemaining(l, recs)
                val total = l.amount + Stats.loanInterest(recs)
                val frac = if (total > 0) ((total - remaining) / total).toFloat() else 0f
                val col = Color(l.color)
                BitCard(Modifier.fillMaxWidth(), onClick = { Nav.push(Screen.LoanDetail(l.id)) }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBubble(BitIcons.get(l.icon), col, 46.dp, tint = onColor(col))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (l.type == LoanType.BORROW) "Borrowed" else "Lent",
                                    color = if (l.type == LoanType.BORROW) BitColors.Red else BitColors.Mint, fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Fmt.money(remaining), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("remaining", color = BitColors.TextDim, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        ProgressBar(frac, col, height = 8.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun LoanEditScreen(s: Screen.LoanEdit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    val existing = remember(s.id) { s.id?.let { id -> Repo.data.value.loans.firstOrNull { it.id == id } } }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: LoanType.BORROW) }
    var amount by remember { mutableStateOf(existing?.let { Fmt.plain(it.amount) } ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: Seed.palette[9]) }
    var recAcc by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }

    ScreenFrame(
        if (existing == null) "New loan" else "Edit loan", { Nav.pop() },
        actions = { if (existing != null) CircleBtn(Icons.Rounded.Delete, { confirm = true }, tint = BitColors.Red) },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            SegTabs(listOf("I borrowed", "I lent"), if (type == LoanType.BORROW) 0 else 1, { type = if (it == 0) LoanType.BORROW else LoanType.LEND })
            Spacer(Modifier.height(16.dp))
            BitField(name, { name = it }, "Who / what is it for?")
            Spacer(Modifier.height(12.dp))
            BitField(amount, { amount = it }, "Amount", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(20.dp))
            SectionLabel("Colour")
            ColorGrid(color, { color = it })
            if (existing == null && data.accounts.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel(if (type == LoanType.BORROW) "Money received into" else "Money given from")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillChip(
                        "Don't record", bg = if (recAcc == null) BitColors.CardHi else Color.Transparent,
                        borderColor = BitColors.Line, onClick = { recAcc = null },
                    )
                    data.accounts.forEach { a ->
                        val on = recAcc == a.id
                        val ac = Color(a.color)
                        PillChip(
                            a.name, icon = BitIcons.get(a.icon), bg = if (on) ac else Color.Transparent,
                            fg = if (on) onColor(ac) else BitColors.Text, borderColor = if (on) ac else BitColors.Line,
                            onClick = { recAcc = a.id },
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            GradientButton("Save loan", {
                val a = amount.toDoubleOrNull() ?: 0.0
                if (a <= 0.0) {
                    toast(ctx, "Enter the loan amount")
                } else {
                    val l = (existing ?: Loan(name = name, type = type, amount = a, color = color)).copy(
                        name = name.trim().ifBlank { "Loan" }, type = type, amount = a, color = color,
                    )
                    Repo.upsertLoan(l)
                    val acc = recAcc
                    if (existing == null && acc != null) {
                        Repo.addTxn(
                            Txn(
                                type = if (type == LoanType.BORROW) TxType.INCOME else TxType.EXPENSE, accountId = acc,
                                amount = a, title = (if (type == LoanType.BORROW) "Loan from " else "Loan to ") + l.name,
                                date = Tm.now(),
                            )
                        )
                    }
                    Nav.pop()
                }
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
            Spacer(Modifier.height(30.dp + navBarBottom()))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete loan?", "Its repayment records will be deleted too. Account transactions stay.",
            onConfirm = {
                Repo.deleteLoan(existing.id)
                Nav.pop()
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun RecordSheet(loan: Loan, interest: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf<String?>(null) }
    BitSheet(onDismiss) { close ->
        Text(if (interest) "Add interest" else "Add payment", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        BitField(amount, { amount = it }, "Amount", keyboardType = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        BitField(note, { note = it }, "Note (optional)")
        if (!interest && data.accounts.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionLabel("Also record in account")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip("No", bg = if (acc == null) BitColors.CardHi else Color.Transparent, borderColor = BitColors.Line, onClick = { acc = null })
                data.accounts.forEach { a ->
                    val on = acc == a.id
                    val ac = Color(a.color)
                    PillChip(
                        a.name, bg = if (on) ac else Color.Transparent, fg = if (on) onColor(ac) else BitColors.Text,
                        borderColor = if (on) ac else BitColors.Line, onClick = { acc = a.id },
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            GradientButton("Save", {
                val a = amount.toDoubleOrNull() ?: 0.0
                if (a <= 0.0) {
                    toast(ctx, "Enter an amount")
                } else {
                    Repo.addLoanRecord(LoanRecord(loanId = loan.id, amount = a, note = note.trim(), date = Tm.now(), interest = interest, accountId = acc))
                    val ac = acc
                    if (ac != null && !interest) {
                        Repo.addTxn(
                            Txn(
                                type = if (loan.type == LoanType.BORROW) TxType.EXPENSE else TxType.INCOME, accountId = ac, amount = a,
                                title = (if (loan.type == LoanType.BORROW) "Loan payment: " else "Loan received: ") + loan.name,
                                date = Tm.now(),
                            )
                        )
                    }
                    close()
                }
            }, icon = Icons.Rounded.Check)
        }
    }
}

@Composable
fun LoanDetailScreen(s: Screen.LoanDetail) {
    val data by Repo.data.collectAsState()
    val loan = data.loans.firstOrNull { it.id == s.id }
    if (loan == null) {
        LaunchedEffect(Unit) { Nav.pop() }
        return
    }
    var sheet by remember { mutableStateOf<Boolean?>(null) } // null none, false payment, true interest
    val recs = data.loanRecords.filter { it.loanId == loan.id }.sortedByDescending { it.date }
    val remaining = Stats.loanRemaining(loan, recs)
    val total = loan.amount + Stats.loanInterest(recs)
    val frac = if (total > 0) ((total - remaining) / total).toFloat() else 0f
    val col = Color(loan.color)

    ScreenFrame(loan.name, { Nav.pop() }, actions = { CircleBtn(Icons.Rounded.Edit, { Nav.push(Screen.LoanEdit(loan.id)) }) }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp + navBarBottom()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(col).padding(22.dp)) {
                    val fg = onColor(col)
                    Text(if (loan.type == LoanType.BORROW) "You owe" else "Owed to you", color = fg.copy(alpha = 0.75f), fontSize = 14.sp)
                    Text(Fmt.money(remaining), color = fg, fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(frac, fg, height = 8.dp)
                    Spacer(Modifier.height(8.dp))
                    Text("Original ${Fmt.money(loan.amount)}  ·  repaid ${Fmt.money(Stats.loanPaid(recs))}", color = fg.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    PillChip("Add payment", icon = Icons.Rounded.Add, bg = BitColors.Mint, fg = Color.Black, onClick = { sheet = false })
                    PillChip("Add interest", icon = Icons.Rounded.Add, borderColor = BitColors.Line, onClick = { sheet = true })
                }
            }
            if (recs.isEmpty()) {
                item { Text("No payments recorded yet.", color = BitColors.TextDim, modifier = Modifier.padding(8.dp)) }
            }
            items(recs, key = { it.id }) { r ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BitColors.Card).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (r.interest) "Interest added" else "Payment", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(Tm.full(r.date) + (if (r.note.isNotBlank()) "  ·  " + r.note else ""), color = BitColors.TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        (if (r.interest) "+" else "−") + Fmt.money(r.amount), fontWeight = FontWeight.Bold,
                        color = if (r.interest) BitColors.Red else BitColors.Mint,
                    )
                    Spacer(Modifier.width(10.dp))
                    CircleBtn(Icons.Rounded.Delete, { Repo.deleteLoanRecord(r.id) }, size = 36.dp, tint = BitColors.TextDim)
                }
            }
        }
    }
    sheet?.let { RecordSheet(loan, it) { sheet = null } }
}
