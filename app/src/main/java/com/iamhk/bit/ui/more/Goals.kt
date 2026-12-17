@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.more

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Goal
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Seed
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
import com.iamhk.bit.ui.common.IconGrid
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.ScreenFrame
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.navBarBottom
import com.iamhk.bit.ui.common.pickDate
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.onColor
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.temporal.ChronoUnit

@Composable
private fun GoalRing(frac: Float, color: Color, size: Dp, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(frac) { go = true }
    val p by animateFloatAsState(if (go) frac.coerceIn(0f, 1f) else 0f, tween(900), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.11f
            val d = this.size.minDimension - stroke
            val tl = Offset(stroke / 2f, stroke / 2f)
            drawArc(BitColors.CardHi, 0f, 360f, false, topLeft = tl, size = Size(d, d), style = Stroke(stroke))
            if (p > 0f) {
                drawArc(color, -90f, 360f * p, false, topLeft = tl, size = Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.34f))
    }
}

@Composable
private fun MoneySheet(goal: Goal, add: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val data by Repo.data.collectAsState()
    var amount by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf<String?>(null) }
    BitSheet(onDismiss) { close ->
        Text(if (add) "Add to ${goal.name}" else "Withdraw from ${goal.name}", fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        BitField(amount, { amount = it }, "Amount", keyboardType = KeyboardType.Decimal)
        if (data.accounts.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionLabel(if (add) "Take it from account" else "Put it back into account")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip("Just track", bg = if (acc == null) BitColors.CardHi else Color.Transparent, borderColor = BitColors.Line, onClick = { acc = null })
                data.accounts.forEach { a ->
                    val on = acc == a.id
                    val ac = Color(a.color)
                    PillChip(
                        a.name, icon = BitIcons.get(a.icon), bg = if (on) ac else Color.Transparent,
                        fg = if (on) onColor(ac) else BitColors.Text, borderColor = if (on) ac else BitColors.Line,
                        onClick = { acc = a.id },
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            GradientButton("Confirm", {
                val a = amount.toDoubleOrNull() ?: 0.0
                if (a <= 0.0) {
                    toast(ctx, "Enter an amount")
                } else {
                    Repo.moveGoalMoney(goal.id, if (add) a else -minOf(a, goal.saved), acc)
                    close()
                }
            }, icon = Icons.Rounded.Check)
        }
    }
}

@Composable
private fun GoalSheet(goal: Goal, onDismiss: () -> Unit) {
    var money by remember { mutableStateOf<Boolean?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val frac = if (goal.target > 0) (goal.saved / goal.target).toFloat() else 0f
    val col = Color(goal.color)
    BitSheet(onDismiss) { close ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            GoalRing(frac, col, 130.dp, BitIcons.get(goal.icon))
            Spacer(Modifier.height(12.dp))
            Text(goal.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                Fmt.money(goal.saved) + " of " + Fmt.money(goal.target), color = BitColors.TextDim, fontSize = 14.sp,
            )
            val left = goal.target - goal.saved
            Text(
                if (left > 0) "Still needed: " + Fmt.money(left) else "Goal reached!",
                color = if (left > 0) BitColors.Text else BitColors.Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            val dl = goal.deadline
            if (dl != null && left > 0) {
                val days = ChronoUnit.DAYS.between(Tm.today(), Tm.date(dl))
                if (days > 0) {
                    Text(
                        "$days days left  ·  save " + Fmt.money(left / days) + " a day",
                        color = BitColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    Text("Deadline passed", color = BitColors.Red, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            GradientButton("Add money", { money = true }, Modifier.weight(1f), icon = Icons.Rounded.Add)
            PillChip("Withdraw", icon = Icons.Rounded.Remove, borderColor = BitColors.Line, onClick = { money = false })
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillChip("Edit", icon = Icons.Rounded.Edit, borderColor = BitColors.Line, onClick = {
                close()
                Nav.push(Screen.GoalEdit(goal.id))
            })
            PillChip("Delete", icon = Icons.Rounded.Delete, fg = BitColors.Red, borderColor = BitColors.Red, onClick = { confirm = true })
        }
    }
    money?.let { MoneySheet(goal, it) { money = null; onDismiss() } }
    if (confirm) {
        ConfirmDialog(
            "Delete goal?", "\"${goal.name}\" will be removed. Account transactions stay.",
            onConfirm = { Repo.deleteGoal(goal.id) },
            onDismiss = {
                confirm = false
                onDismiss()
            },
        )
    }
}

@Composable
fun GoalsScreen() {
    val data by Repo.data.collectAsState()
    var open by remember { mutableStateOf<String?>(null) }
    val total = data.goals.sumOf { it.saved }
    ScreenFrame("Savings goals", { Nav.pop() }, actions = { AddIconBtn { Nav.push(Screen.GoalEdit(null)) } }) {
        if (data.goals.isEmpty()) {
            EmptyHint(Icons.Rounded.Savings, "No savings goals yet.\nSet a target — a phone, a trip, an emergency fund — and watch it fill up.")
        } else {
            Text(
                "Saved across goals: " + Fmt.money(total), color = BitColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 24.dp, bottom = 8.dp),
            )
        }
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp + navBarBottom()),
            verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(data.goals, key = { it.id }) { g ->
                val frac = if (g.target > 0) (g.saved / g.target).toFloat() else 0f
                val col = Color(g.color)
                BitCard(Modifier.fillMaxWidth(), onClick = { open = g.id }) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        GoalRing(frac, col, 104.dp, BitIcons.get(g.icon))
                        Spacer(Modifier.height(10.dp))
                        Text(g.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(String.format(java.util.Locale.US, "%.0f%%", frac * 100), color = col, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(Fmt.grouped(g.saved, 0) + " / " + Fmt.grouped(g.target, 0), color = BitColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    val g = open?.let { id -> data.goals.firstOrNull { it.id == id } }
    if (g != null) GoalSheet(g) { open = null }
}

@Composable
fun GoalEditScreen(s: Screen.GoalEdit) {
    val ctx = LocalContext.current
    val existing = remember(s.id) { s.id?.let { id -> Repo.data.value.goals.firstOrNull { it.id == id } } }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var target by remember { mutableStateOf(existing?.let { Fmt.plain(it.target) } ?: "") }
    var saved by remember { mutableStateOf(existing?.let { Fmt.plain(it.saved) } ?: "") }
    var deadline by remember { mutableStateOf(existing?.deadline) }
    var color by remember { mutableStateOf(existing?.color ?: Seed.palette[0]) }
    var icon by remember { mutableStateOf(existing?.icon ?: "savings") }
    var confirm by remember { mutableStateOf(false) }

    ScreenFrame(
        if (existing == null) "New goal" else "Edit goal", { Nav.pop() },
        actions = { if (existing != null) CircleBtn(Icons.Rounded.Delete, { confirm = true }, tint = BitColors.Red) },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            BitField(name, { name = it }, "Goal name (e.g. New phone)")
            Spacer(Modifier.height(12.dp))
            BitField(target, { target = it }, "Target amount", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(12.dp))
            BitField(saved, { saved = it }, "Already saved", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(18.dp))
            val dl = deadline
            Row(
                Modifier.fillMaxWidth().bounceClick { pickDate(ctx, dl ?: Tm.now()) { deadline = it } }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = BitColors.Text)
                Spacer(Modifier.width(14.dp))
                Text("Deadline (optional)", color = BitColors.TextDim, modifier = Modifier.weight(1f))
                Text(if (dl == null) "None" else Tm.dateOnly(dl), fontWeight = FontWeight.Bold)
                if (dl != null) {
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Rounded.Close, null, tint = BitColors.TextDim, modifier = Modifier.size(20.dp).bounceClick { deadline = null })
                }
            }
            Spacer(Modifier.height(18.dp))
            SectionLabel("Colour")
            ColorGrid(color, { color = it })
            Spacer(Modifier.height(18.dp))
            SectionLabel("Icon")
            IconGrid(icon, Color(color), { icon = it })
            Spacer(Modifier.height(26.dp))
            GradientButton("Save goal", {
                val t = target.toDoubleOrNull() ?: 0.0
                if (t <= 0.0) {
                    toast(ctx, "Enter a target above zero")
                } else {
                    val g = (existing ?: Goal(name = name, target = t, color = color)).copy(
                        name = name.trim().ifBlank { "Goal" }, target = t, saved = (saved.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        color = color, icon = icon, deadline = deadline,
                    )
                    Repo.upsertGoal(g)
                    Nav.pop()
                }
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
            Spacer(Modifier.height(30.dp + navBarBottom()))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete goal?", "\"${existing.name}\" will be removed.",
            onConfirm = {
                Repo.deleteGoal(existing.id)
                Nav.pop()
            },
            onDismiss = { confirm = false },
        )
    }
}
