@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.more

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Interval
import com.iamhk.bit.data.Planned
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.AddIconBtn
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.dueText
import com.iamhk.bit.ui.common.isOverdue
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.pickDate
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.txn.AccountChips
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm

private fun scheduleText(p: Planned): String {
    if (p.oneTime) return "One time"
    val u = p.interval.name.lowercase()
    return if (p.intervalN <= 1) "Every $u" else "Every ${p.intervalN} ${u}s"
}

@Composable
fun PlannedScreen() {
    val data by Repo.data.collectAsState()
    val list = remember(data.planned) { data.planned.sortedBy { it.nextDue } }
    ScreenFrame("Planned payments", { Nav.pop() }, actions = { AddIconBtn { Nav.push(Screen.PlannedEdit(null)) } }) {
        if (list.isEmpty()) {
            EmptyHint(Icons.Rounded.Bolt, "No planned payments.\nAdd rent, salary, subscriptions — and pay them in one tap when due.")
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp + navBarBottom()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(list, key = { it.id }) { p ->
                val cat = p.categoryId?.let { data.categoryMap[it] }
                val acc = data.accountMap[p.accountId]
                val col = cat?.let { Color(it.color) } ?: BitColors.Violet
                val overdue = isOverdue(p.nextDue)
                BitCard(Modifier.fillMaxWidth(), onClick = { Nav.push(Screen.PlannedEdit(p.id)) }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBubble(if (cat != null) BitIcons.get(cat.icon) else Icons.Rounded.Bolt, col, 46.dp, tint = onColor(col))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.title.ifBlank { cat?.name ?: "Payment" }, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(dueText(p.nextDue), color = if (overdue) BitColors.Red else BitColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(scheduleText(p) + (if (acc != null) "  ·  " + acc.name else ""), color = BitColors.TextDim, fontSize = 12.sp, maxLines = 1)
                            }
                            Text(
                                (if (p.type == TxType.INCOME) "+" else "") + Fmt.money(p.amount), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                color = if (p.type == TxType.INCOME) BitColors.Income else BitColors.Text,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillChip(if (p.type == TxType.INCOME) "Received" else "Pay now", bg = BitColors.Mint, fg = Color.Black, onClick = { Repo.payPlanned(p.id) })
                            if (!p.oneTime) PillChip("Skip", borderColor = BitColors.Line, fg = BitColors.TextDim, onClick = { Repo.payPlanned(p.id, skipOnly = true) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlannedEditScreen(s: Screen.PlannedEdit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    val existing = remember(s.id) { s.id?.let { id -> Repo.data.value.planned.firstOrNull { it.id == id } } }
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amount by remember { mutableStateOf(existing?.let { Fmt.plain(it.amount) } ?: "") }
    var accId by remember { mutableStateOf(existing?.accountId ?: Repo.data.value.accounts.firstOrNull()?.id) }
    var catId by remember { mutableStateOf(existing?.categoryId) }
    var due by remember { mutableStateOf(existing?.nextDue ?: Tm.now()) }
    var repeat by remember { mutableStateOf(existing?.oneTime == false) }
    var nText by remember { mutableStateOf((existing?.intervalN ?: 1).toString()) }
    var interval by remember { mutableStateOf(existing?.interval ?: Interval.MONTH) }
    var confirm by remember { mutableStateOf(false) }

    ScreenFrame(
        if (existing == null) "New planned payment" else "Edit planned payment", { Nav.pop() },
        actions = { if (existing != null) CircleBtn(Icons.Rounded.Delete, { confirm = true }, tint = BitColors.Red) },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            SegTabs(listOf("Expense", "Income"), if (type == TxType.EXPENSE) 0 else 1, { type = if (it == 0) TxType.EXPENSE else TxType.INCOME })
            Spacer(Modifier.height(16.dp))
            BitField(title, { title = it }, "Title (e.g. Rent, Netflix, Salary)")
            Spacer(Modifier.height(12.dp))
            BitField(amount, { amount = it }, "Amount (${Prefs.currency})", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(20.dp))
            SectionLabel(if (type == TxType.EXPENSE) "Pay with" else "Deposit to")
            AccountChips(data.accounts, accId, { accId = it })
            Spacer(Modifier.height(20.dp))
            SectionLabel("Category")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip("None", bg = if (catId == null) BitColors.CardHi else Color.Transparent, borderColor = BitColors.Line, onClick = { catId = null })
                data.categories.forEach { c ->
                    val on = catId == c.id
                    val cc = Color(c.color)
                    PillChip(
                        c.name, icon = BitIcons.get(c.icon), bg = if (on) cc else Color.Transparent,
                        fg = if (on) onColor(cc) else BitColors.Text, borderColor = if (on) cc else BitColors.Line,
                        onClick = { catId = c.id },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            SectionLabel("Schedule")
            Row(
                Modifier.fillMaxWidth().bounceClick { pickDate(ctx, due) { due = it } }
                    .let { it }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = BitColors.Text)
                Spacer(Modifier.width(14.dp))
                Text(if (existing == null) "First payment" else "Next payment", color = BitColors.TextDim, modifier = Modifier.weight(1f))
                Text(Tm.dateOnly(due), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            SegTabs(listOf("One time", "Repeat"), if (repeat) 1 else 0, { repeat = it == 1 })
            if (repeat) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Every", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    BitField(nText, { nText = it.filter { c -> c.isDigit() }.take(3) }, "1", Modifier.width(90.dp), keyboardType = KeyboardType.Number)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Interval.values().forEach { iv ->
                        val on = iv == interval
                        PillChip(
                            iv.name.lowercase().replaceFirstChar { it.uppercase() },
                            bg = if (on) BitColors.Violet else Color.Transparent, borderColor = if (on) BitColors.Violet else BitColors.Line,
                            onClick = { interval = iv },
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            GradientButton("Save", {
                val a = amount.toDoubleOrNull() ?: 0.0
                val acc = accId
                if (a <= 0.0) {
                    toast(ctx, "Enter an amount")
                } else if (acc == null) {
                    toast(ctx, "Add an account first")
                } else {
                    val p = Planned(
                        id = existing?.id ?: com.iamhk.bit.data.newId(), title = title.trim(), type = type, accountId = acc,
                        amount = a, categoryId = catId, oneTime = !repeat, intervalN = (nText.toIntOrNull() ?: 1).coerceAtLeast(1),
                        interval = interval, nextDue = due,
                    )
                    Repo.upsertPlanned(p)
                    Nav.pop()
                }
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
            Spacer(Modifier.height(30.dp + navBarBottom()))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete planned payment?", "Past transactions stay untouched.",
            onConfirm = {
                Repo.deletePlanned(existing.id)
                Nav.pop()
            },
            onDismiss = { confirm = false },
        )
    }
}
