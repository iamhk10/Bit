@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.txn

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Account
import com.iamhk.bit.data.BitData
import com.iamhk.bit.data.Category
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.Seed
import com.iamhk.bit.data.Txn
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitField
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.BitSheet
import com.iamhk.bit.ui.common.BitSwitch
import com.iamhk.bit.ui.common.ColorGrid
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.IconBubble
import com.iamhk.bit.ui.common.IconGrid
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.SectionLabel
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.LocalDate
import java.util.Locale

fun onColor(c: Color): Color = if (c.luminance() > 0.6f) Color.Black else Color.White

// ============================================================ grouped list
sealed interface TxItem {
    data class Header(val date: LocalDate, val net: Double) : TxItem
    data class Row(val t: Txn) : TxItem
}

fun groupTxns(list: List<Txn>): List<TxItem> {
    val out = ArrayList<TxItem>()
    val byDay = list.sortedByDescending { it.date }.groupBy { Tm.date(it.date) }
    for ((day, items) in byDay) {
        val net = items.sumOf {
            when (it.type) {
                TxType.INCOME -> it.amount
                TxType.EXPENSE -> -it.amount
                TxType.TRANSFER -> 0.0
            }
        }
        out.add(TxItem.Header(day, net))
        items.forEach { out.add(TxItem.Row(it)) }
    }
    return out
}

fun LazyListScope.txnItems(items: List<TxItem>, d: BitData, onClick: (Txn) -> Unit, onLong: (Txn) -> Unit) {
    items(items, key = {
        when (it) {
            is TxItem.Header -> "h" + it.date.toString()
            is TxItem.Row -> it.t.id
        }
    }) { item ->
        when (item) {
            is TxItem.Header -> DayHeader(item)
            is TxItem.Row -> TxnRow(
                item.t, d, { onClick(item.t) }, { onLong(item.t) },
                Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun DayHeader(h: TxItem.Header) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(Tm.dayTitle(h.date), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BitColors.Text)
            Text(Tm.daySub(h.date), fontSize = 13.sp, color = BitColors.TextDim)
        }
        Text(
            if (Prefs.hideIncExp) "****" else Fmt.money(h.net),
            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BitColors.TextDim,
        )
    }
}

@Composable
fun MiniChip(text: String, icon: ImageVector, color: Color) {
    val fg = onColor(color)
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TxnRow(t: Txn, d: BitData, onClick: () -> Unit, onLong: () -> Unit, modifier: Modifier = Modifier) {
    val cat = t.categoryId?.let { d.categoryMap[it] }
    val acc = d.accountMap[t.accountId]
    val to = t.toAccountId?.let { d.accountMap[it] }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(BitColors.Card)
            .combinedClickable(onClick = onClick, onLongClick = onLong).padding(16.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cat != null) MiniChip(cat.name, BitIcons.get(cat.icon), Color(cat.color))
            if (t.type == TxType.TRANSFER) {
                MiniChip("${acc?.name ?: "?"} → ${to?.name ?: "?"}", Icons.Rounded.Shuffle, BitColors.Violet)
            } else if (acc != null) {
                MiniChip(acc.name, BitIcons.get(acc.icon), Color(acc.color))
            }
        }
        val title = t.title.ifBlank {
            cat?.name ?: when (t.type) {
                TxType.INCOME -> "Income"
                TxType.EXPENSE -> "Expense"
                TxType.TRANSFER -> "Transfer"
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BitColors.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (t.description.isNotBlank()) {
            Text(t.description, fontSize = 13.sp, color = BitColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (t.tags.isNotEmpty()) {
            Text(t.tags.joinToString("  ") { "#$it" }, fontSize = 12.sp, color = BitColors.Mint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val bubble = when (t.type) {
                TxType.INCOME -> Triple(Icons.Rounded.FileDownload, BitColors.Mint, Color.Black)
                TxType.EXPENSE -> Triple(Icons.Rounded.FileUpload, Color(0xFFD9D9DE), Color.Black)
                TxType.TRANSFER -> Triple(Icons.Rounded.Shuffle, BitColors.Violet, Color.White)
            }
            IconBubble(bubble.first, bubble.second, 38.dp, tint = bubble.third)
            Spacer(Modifier.width(12.dp))
            Text(
                if (Prefs.hideIncExp) "****" else Fmt.money(t.amount),
                fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (t.type == TxType.INCOME) BitColors.Income else BitColors.Text,
            )
            Spacer(Modifier.weight(1f))
            val ld = Tm.ldt(t.date)
            Text(String.format(Locale.US, "%02d:%02d", ld.hour, ld.minute), fontSize = 12.sp, color = BitColors.TextDim)
        }
    }
}

// ============================================================ action sheet
@Composable
fun SheetAction(icon: ImageVector, label: String, color: Color = BitColors.Text, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).bounceClick(onClick = onClick).padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TxnActionSheet(t: Txn, onDismiss: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    BitSheet(onDismiss) { close ->
        Text(
            t.title.ifBlank { "Transaction" }, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        SheetAction(Icons.Rounded.Edit, "Edit") {
            close()
            Nav.push(Screen.TxnEdit(t.id, t.type))
        }
        SheetAction(Icons.Rounded.ContentCopy, "Duplicate (today)") {
            Repo.duplicateTxn(t)
            close()
        }
        SheetAction(Icons.Rounded.Delete, "Delete", BitColors.Red) { confirm = true }
    }
    if (confirm) {
        ConfirmDialog(
            "Delete transaction?", "This cannot be undone.",
            onConfirm = { Repo.deleteTxn(t.id) },
            onDismiss = {
                confirm = false
                onDismiss()
            },
        )
    }
}

// ============================================================ chips & editors
@Composable
fun AccountChips(accounts: List<Account>, selectedId: String?, onSelect: (String) -> Unit, onAdd: (() -> Unit)? = null) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(accounts, key = { it.id }) { a ->
            val sel = a.id == selectedId
            PillChip(
                a.name, icon = BitIcons.get(a.icon),
                bg = if (sel) Color(a.color) else Color.Transparent,
                fg = if (sel) onColor(Color(a.color)) else BitColors.Text,
                borderColor = if (sel) Color(a.color) else BitColors.Line,
                onClick = { onSelect(a.id) },
            )
        }
        if (onAdd != null) {
            item {
                PillChip("Add account", icon = Icons.Rounded.Add, borderColor = BitColors.Line, onClick = onAdd)
            }
        }
    }
}

@Composable
fun CategoryEditorSheet(existing: Category?, onDismiss: () -> Unit, onSaved: (Category) -> Unit = {}, onDeleted: () -> Unit = {}) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: Seed.palette[8]) }
    var icon by remember { mutableStateOf(existing?.icon ?: "category") }
    var confirm by remember { mutableStateOf(false) }
    BitSheet(onDismiss) { close ->
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(if (existing == null) "New category" else "Edit category", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            BitField(name, { name = it }, "Category name")
            Spacer(Modifier.height(16.dp))
            SectionLabel("Colour")
            ColorGrid(color, { color = it })
            Spacer(Modifier.height(16.dp))
            SectionLabel("Icon")
            IconGrid(icon, Color(color), { icon = it })
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (existing != null) {
                    PillChip("Delete", icon = Icons.Rounded.Delete, fg = BitColors.Red, borderColor = BitColors.Red) { confirm = true }
                    Spacer(Modifier.width(12.dp))
                }
                Spacer(Modifier.weight(1f))
                GradientButton("Save", {
                    if (name.isBlank()) {
                        toast(ctx, "Give the category a name")
                    } else {
                        val c = (existing ?: Category(name = name, color = color, icon = icon)).copy(name = name.trim(), color = color, icon = icon)
                        Repo.upsertCategory(c)
                        onSaved(c)
                        close()
                    }
                }, icon = Icons.Rounded.Check)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete \"${existing.name}\"?", "Transactions in it stay, but become uncategorised.",
            onConfirm = {
                Repo.deleteCategory(existing.id)
                onDeleted()
                onDismiss()
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
fun AccountEditorSheet(existing: Account?, onDismiss: () -> Unit, onSaved: (Account) -> Unit = {}, onDeleted: () -> Unit = {}) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: Seed.palette[9]) }
    var icon by remember { mutableStateOf(existing?.icon ?: "wallet") }
    var include by remember { mutableStateOf(existing?.includeInBalance ?: true) }
    var opening by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    BitSheet(onDismiss) { close ->
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(if (existing == null) "New account" else "Edit account", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            BitField(name, { name = it }, "Account name")
            if (existing == null) {
                Spacer(Modifier.height(10.dp))
                BitField(opening, { opening = it }, "Starting balance (optional)", keyboardType = KeyboardType.Decimal)
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel("Colour")
            ColorGrid(color, { color = it })
            Spacer(Modifier.height(16.dp))
            SectionLabel("Icon")
            IconGrid(icon, Color(color), { icon = it })
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Include in total balance", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Off = hidden from Home totals", fontSize = 12.sp, color = BitColors.TextDim)
                }
                BitSwitch(include) { include = it }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (existing != null) {
                    PillChip("Delete", icon = Icons.Rounded.Delete, fg = BitColors.Red, borderColor = BitColors.Red) { confirm = true }
                }
                Spacer(Modifier.weight(1f))
                GradientButton("Save", {
                    if (name.isBlank()) {
                        toast(ctx, "Give the account a name")
                    } else {
                        val a = (existing ?: Account(name = name, color = color, icon = icon))
                            .copy(name = name.trim(), color = color, icon = icon, includeInBalance = include)
                        Repo.upsertAccount(a)
                        val ob = opening.toDoubleOrNull() ?: 0.0
                        if (existing == null && ob != 0.0) {
                            Repo.addTxn(
                                Txn(
                                    type = if (ob > 0) TxType.INCOME else TxType.EXPENSE, accountId = a.id,
                                    amount = kotlin.math.abs(ob), title = "Starting balance", date = Tm.now(),
                                )
                            )
                        }
                        onSaved(a)
                        close()
                    }
                }, icon = Icons.Rounded.Check)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog(
            "Delete \"${existing.name}\"?", "All its transactions will be deleted too.",
            onConfirm = {
                Repo.deleteAccount(existing.id)
                onDeleted()
                onDismiss()
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
fun CategorySheet(cats: List<Category>, selected: String?, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    BitSheet(onDismiss) { close ->
        Text("Choose category", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                cats.forEach { c ->
                    val sel = c.id == selected
                    Row(
                        Modifier.clip(RoundedCornerShape(50))
                            .border(2.dp, if (sel) BitColors.Mint else BitColors.Line, RoundedCornerShape(50))
                            .bounceClick {
                                onPick(c.id)
                                close()
                            }
                            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(BitIcons.get(c.icon), Color(c.color), 34.dp, tint = onColor(Color(c.color)))
                        Spacer(Modifier.width(10.dp))
                        Text(c.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BitColors.Text)
                    }
                }
                PillChip("Add new", icon = Icons.Rounded.Add, borderColor = BitColors.Text, onClick = { adding = true })
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            PillChip("Skip", borderColor = BitColors.Text, onClick = {
                onPick(null)
                close()
            })
        }
    }
    if (adding) {
        CategoryEditorSheet(null, onDismiss = { adding = false }, onSaved = {
            onPick(it.id)
            onDismiss()
        })
    }
}

@Composable
fun TagsSheet(current: List<String>, all: List<String>, onDone: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var sel by remember { mutableStateOf(current) }
    var input by remember { mutableStateOf("") }
    fun addTag() {
        val t = input.trim().removePrefix("#").replace(' ', '_')
        if (t.isNotEmpty() && t !in sel) sel = sel + t
        input = ""
    }
    BitSheet(onDismiss) { close ->
        Text("Tags", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BitField(input, { input = it }, "New tag", Modifier.weight(1f), leading = Icons.Rounded.Label)
            Spacer(Modifier.width(10.dp))
            com.iamhk.bit.ui.common.CircleBtn(Icons.Rounded.Add, { addTag() }, bg = BitColors.Mint, tint = Color.Black, bordered = false)
        }
        Spacer(Modifier.height(14.dp))
        val pool = (sel + all).distinct()
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pool.forEach { tag ->
                    val on = tag in sel
                    PillChip(
                        "#$tag", bg = if (on) BitColors.Mint else Color.Transparent,
                        fg = if (on) Color.Black else BitColors.Text,
                        borderColor = if (on) BitColors.Mint else BitColors.Line,
                        onClick = { sel = if (on) sel - tag else sel + tag },
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            GradientButton("Done", {
                addTag()
                onDone(sel)
                close()
            }, icon = Icons.Rounded.Check)
        }
    }
}

/** Compact "Hi/Today" style label used in a few places. */
@Composable
fun CardSection(title: String, content: @Composable () -> Unit) {
    SectionLabel(title)
    BitCard(Modifier.fillMaxWidth()) { Box(Modifier.padding(16.dp)) { content() } }
}
