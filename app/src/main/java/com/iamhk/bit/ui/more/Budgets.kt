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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PieChart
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
import com.iamhk.bit.data.Budget
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Stats
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.PeriodSel
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.AddIconBtn
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.EmptyHint
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ProgressBar
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.resolve
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun BudgetsScreen() {
    val data by Repo.data.collectAsState()
    val ym = remember { YearMonth.now() }
    val range = remember { PeriodSel.Month(ym).resolve() }
    val daysLeft = (ChronoUnit.DAYS.between(Tm.today(), ym.atEndOfMonth()) + 1).toInt().coerceAtLeast(1)

    ScreenFrame("Budgets", { Nav.pop() }, actions = { AddIconBtn { Nav.push(Screen.BudgetEdit(null)) } }) {
        if (data.budgets.isEmpty()) {
            EmptyHint(Icons.Rounded.PieChart, "No budgets yet.\nSet a monthly limit for everything or for chosen categories.")
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp + navBarBottom()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (data.budgets.isNotEmpty()) {
                item { Text(Tm.monthName(ym.monthValue) + " " + ym.year, color = BitColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp)) }
            }
            items(data.budgets, key = { it.id }) { b ->
                val spent = remember(data, b) { Stats.budgetSpent(data, b, range.start, range.end) }
                val frac = if (b.amount > 0) (spent / b.amount).toFloat() else 0f
                val col = when {
                    frac >= 1f -> BitColors.Red
                    frac >= 0.75f -> BitColors.Gold
                    else -> BitColors.Mint
                }
                val names = b.categoryIds.mapNotNull { data.categoryMap[it]?.name }
                BitCard(Modifier.fillMaxWidth(), onClick = { Nav.push(Screen.BudgetEdit(b.id)) }) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (names.isEmpty()) "All expenses" else names.joinToString(", "),
                                    color = BitColors.TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                String.format(java.util.Locale.US, "%.0f%%", frac * 100), color = col,
                                fontWeight = FontWeight.Bold, fontSize = 20.sp,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        ProgressBar(frac, col)
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Text(Fmt.grouped(spent, 0) + " of " + Fmt.money(b.amount), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(4.dp))
                        val left = b.amount - spent
                        Text(
                            if (left >= 0) "Left: " + Fmt.money(left) + "  ·  ≈ " + Fmt.grouped(left / daysLeft, 0) + "/day for $daysLeft days"
                            else "Over by " + Fmt.money(-left),
                            color = if (left >= 0) BitColors.TextDim else BitColors.Red, fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetEditScreen(s: Screen.BudgetEdit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    val existing = remember(s.id) { s.id?.let { id -> Repo.data.value.budgets.firstOrNull { it.id == id } } }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var amount by remember { mutableStateOf(existing?.let { Fmt.plain(it.amount) } ?: "") }
    var cats by remember { mutableStateOf(existing?.categoryIds ?: emptyList()) }
    var confirm by remember { mutableStateOf(false) }

    ScreenFrame(
        if (existing == null) "New budget" else "Edit budget", { Nav.pop() },
        actions = { if (existing != null) CircleBtn(Icons.Rounded.Delete, { confirm = true }, tint = BitColors.Red) },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            BitField(name, { name = it }, "Budget name (e.g. Food)")
            Spacer(Modifier.height(12.dp))
            BitField(amount, { amount = it }, "Monthly limit (${Prefs.currency})", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(22.dp))
            SectionLabel("Categories  ·  none selected = all expenses")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.categories.forEach { c ->
                    val on = c.id in cats
                    val cc = Color(c.color)
                    PillChip(
                        c.name, icon = BitIcons.get(c.icon),
                        bg = if (on) cc else Color.Transparent, fg = if (on) onColor(cc) else BitColors.Text,
                        borderColor = if (on) cc else BitColors.Line,
                        onClick = { cats = if (on) cats - c.id else cats + c.id },
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            GradientButton("Save budget", {
                val a = amount.toDoubleOrNull() ?: 0.0
                if (a <= 0.0) {
                    toast(ctx, "Enter a limit above zero")
                } else {
                    val b = (existing ?: Budget(name = name, amount = a)).copy(
                        name = name.trim().ifBlank { "Budget" }, amount = a, categoryIds = cats,
                    )
                    Repo.upsertBudget(b)
                    Nav.pop()
                }
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
            Spacer(Modifier.height(30.dp + navBarBottom()))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete budget?", "\"${existing.name}\" will be removed.",
            onConfirm = {
                Repo.deleteBudget(existing.id)
                Nav.pop()
            },
            onDismiss = { confirm = false },
        )
    }
}
