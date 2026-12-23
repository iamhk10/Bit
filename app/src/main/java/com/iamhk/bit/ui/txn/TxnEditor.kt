@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.txn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.delay
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Planned
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.data.Txn
import com.iamhk.bit.data.newId
import com.iamhk.bit.ui.Nav
import com.iamhk.bit.ui.Screen
import com.iamhk.bit.ui.common.AmountSheet
import com.iamhk.bit.ui.common.BitCard
import com.iamhk.bit.ui.common.BitIcons
import com.iamhk.bit.ui.common.CircleBtn
import com.iamhk.bit.ui.common.ConfirmDialog
import com.iamhk.bit.ui.common.GradientButton
import com.iamhk.bit.ui.common.PillChip
import com.iamhk.bit.ui.common.SegTabs
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.common.pickDate
import com.iamhk.bit.ui.common.pickDateTime
import com.iamhk.bit.ui.common.toast
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.theme.BitSerif
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String?, onClick: () -> Unit, onClear: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BitColors.Card)
            .bounceClick(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = BitColors.Text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(
            label, color = if (value == null) BitColors.Text else BitColors.TextDim, fontSize = 16.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1,
        )
        if (value != null) {
            Text(value, color = BitColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onClear != null) {
            Spacer(Modifier.width(10.dp))
            Icon(Icons.Rounded.Close, null, tint = BitColors.TextDim, modifier = Modifier.size(20.dp).bounceClick(onClick = onClear))
        }
    }
}

@Composable
fun TxnEditor(s: Screen.TxnEdit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val data by Repo.data.collectAsState()
    val existing = remember(s.id) { s.id?.let { id -> Repo.data.value.txns.firstOrNull { it.id == id } } }

    var type by remember { mutableStateOf(existing?.type ?: s.type) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var catId by remember { mutableStateOf(existing?.categoryId) }
    var tags by remember { mutableStateOf(existing?.tags ?: emptyList()) }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var descOpen by remember { mutableStateOf((existing?.description ?: "").isNotEmpty()) }
    var date by remember { mutableStateOf(existing?.date ?: Tm.now()) }
    var plannedAt by remember { mutableStateOf<Long?>(null) }
    var accId by remember { mutableStateOf(existing?.accountId ?: s.accountId ?: Repo.data.value.accounts.firstOrNull()?.id) }
    var toAccId by remember { mutableStateOf(existing?.toAccountId) }
    var amount by remember { mutableStateOf(existing?.amount ?: 0.0) }
    var showAmount by remember { mutableStateOf(existing == null) }
    var showCat by remember { mutableStateOf(false) }
    var showTags by remember { mutableStateOf(false) }
    var showNewAcc by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Guided add: amount -> category -> title (keyboard opens by itself).
    var guide by remember { mutableStateOf(existing == null) }
    var afterAmount by remember { mutableStateOf(0) }
    var focusTitle by remember { mutableStateOf(0) }
    val titleFr = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(afterAmount) {
        if (afterAmount > 0 && guide) {
            delay(250)
            if (type == TxType.TRANSFER || catId != null) {
                guide = false
                focusTitle++
            } else {
                showCat = true
            }
        }
    }
    LaunchedEffect(focusTitle) {
        if (focusTitle > 0) {
            delay(300)
            try {
                titleFr.requestFocus()
                keyboard?.show()
            } catch (e: Exception) {
            }
        }
    }

    LaunchedEffect(type, accId) {
        if (type == TxType.TRANSFER && (toAccId == null || toAccId == accId)) {
            toAccId = data.accounts.firstOrNull { it.id != accId }?.id
        }
    }

    val cat = catId?.let { data.categoryMap[it] }
    val accent = when (type) {
        TxType.INCOME -> BitColors.Income
        TxType.EXPENSE -> BitColors.Expense
        TxType.TRANSFER -> BitColors.Violet
    }

    fun save() {
        val acc = accId
        if (acc == null) {
            toast(ctx, "Add an account first")
            return
        }
        if (amount <= 0.0) {
            toast(ctx, "Enter an amount")
            showAmount = true
            return
        }
        if (type == TxType.TRANSFER && (toAccId == null || toAccId == acc)) {
            toast(ctx, "Choose a different destination account")
            return
        }
        val isTr = type == TxType.TRANSFER
        val tx = Txn(
            id = existing?.id ?: newId(), type = type, accountId = acc,
            toAccountId = if (isTr) toAccId else null, amount = amount, toAmount = if (isTr) amount else null,
            title = title.trim(), description = desc.trim(), categoryId = if (isTr) null else catId,
            date = date, tags = tags,
        )
        val p = plannedAt
        if (existing == null && p != null) {
            Repo.upsertPlanned(
                Planned(
                    title = tx.title.ifBlank { cat?.name ?: "Planned payment" }, description = tx.description, type = type,
                    accountId = acc, toAccountId = tx.toAccountId, amount = amount, categoryId = tx.categoryId,
                    oneTime = true, nextDue = p,
                )
            )
            toast(ctx, "Saved as planned payment")
        } else if (existing == null) {
            Repo.addTxn(tx)
        } else {
            Repo.updateTxn(tx)
        }
        Nav.pop()
    }

    Box(Modifier.fillMaxSize().background(BitColors.Bg).statusBarsPadding().imePadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleBtn(Icons.Rounded.Close, { Nav.pop() }, size = 46.dp)
                Spacer(Modifier.weight(1f))
                if (existing != null) CircleBtn(Icons.Rounded.Delete, { confirmDelete = true }, size = 46.dp, tint = BitColors.Red)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                SegTabs(
                    listOf("Expense", "Income", "Transfer"),
                    when (type) {
                        TxType.EXPENSE -> 0
                        TxType.INCOME -> 1
                        TxType.TRANSFER -> 2
                    },
                    { type = listOf(TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER)[it] },
                )
                Spacer(Modifier.height(18.dp))
                BasicTextField(
                    value = title, onValueChange = { title = it }, singleLine = true,
                    textStyle = TextStyle(color = BitColors.Text, fontFamily = BitSerif, fontSize = 32.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(titleFr),
                    decorationBox = { inner ->
                        Column {
                            Box {
                                if (title.isEmpty()) {
                                    Text(
                                        when (type) {
                                            TxType.EXPENSE -> "Expense title"
                                            TxType.INCOME -> "Income title"
                                            TxType.TRANSFER -> "Transfer title"
                                        },
                                        color = BitColors.TextDim, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                                    )
                                }
                                inner()
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.fillMaxWidth().height(2.dp).background(BitColors.Line))
                        }
                    },
                )

                // title suggestions: earlier titles, filtered as you type (same category first)
                if (existing == null) {
                    val q = title.trim().lowercase()
                    val suggestions = remember(data.txns.size, type, catId, q) {
                        data.txns.asSequence().filter { it.type == type && it.title.isNotBlank() }
                            .groupBy { it.title.trim().lowercase() }
                            .filter { q.isEmpty() || (it.key.contains(q) && it.key != q) }
                            .map { (_, v) ->
                                val last = v.maxByOrNull { it.date }!!
                                val score = (if (catId != null && v.any { it.categoryId == catId }) 1000 else 0) +
                                    (if (q.isNotEmpty() && v.first().title.trim().lowercase().startsWith(q)) 500 else 0) + v.size
                                score to last
                            }
                            .sortedByDescending { it.first }.take(10).map { it.second }.toList()
                    }
                    if (suggestions.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestions, key = { it.id }) { r ->
                                PillChip(
                                    r.title, icon = Icons.Rounded.Bolt, fg = BitColors.TextDim, borderColor = BitColors.Line,
                                    onClick = {
                                        title = r.title
                                        if (catId == null) catId = r.categoryId
                                        if (tags.isEmpty()) tags = r.tags
                                        if (amount <= 0.0) amount = r.amount
                                        if (r.type == TxType.TRANSFER) toAccId = r.toAccountId
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                if (type != TxType.TRANSFER) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (cat == null) {
                            PillChip("Add category", icon = Icons.Rounded.Add, borderColor = BitColors.Text, onClick = { showCat = true })
                        } else {
                            val cc = Color(cat.color)
                            PillChip(
                                cat.name, icon = BitIcons.get(cat.icon), bg = cc, fg = onColor(cc), borderColor = cc,
                                onClick = { showCat = true },
                            )
                        }
                        if (tags.isEmpty()) {
                            PillChip("Add Tags", icon = Icons.Rounded.Add, borderColor = BitColors.Text, onClick = { showTags = true })
                        } else {
                            PillChip(
                                tags.joinToString(" ") { "#$it" }, icon = Icons.Rounded.Label, fg = BitColors.Mint,
                                borderColor = BitColors.Mint, onClick = { showTags = true },
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }

                if (type != TxType.TRANSFER) {
                    val tips = remember(data, type, catId, amount) { com.iamhk.bit.util.Tips.forDraft(data, type, catId, amount) }
                    if (tips.isNotEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BitColors.Card).padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lightbulb, null, tint = BitColors.Gold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (type == TxType.EXPENSE) "Spend smart" else "Save smart", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                            tips.forEach {
                                Spacer(Modifier.height(8.dp))
                                Text(it, color = BitColors.TextDim, fontSize = 13.sp, lineHeight = 19.sp)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                if (descOpen) {
                    val fr = remember { FocusRequester() }
                    LaunchedEffect(Unit) { if (desc.isEmpty()) fr.requestFocus() }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BitColors.Card).padding(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.Notes, null, tint = BitColors.Text, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        BasicTextField(
                            value = desc, onValueChange = { desc = it },
                            textStyle = TextStyle(color = BitColors.Text, fontFamily = BitSerif, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.weight(1f).focusRequester(fr),
                            decorationBox = { inner ->
                                Box {
                                    if (desc.isEmpty()) Text("Description", color = BitColors.TextDim, fontSize = 16.sp)
                                    inner()
                                }
                            },
                        )
                    }
                } else {
                    InfoRow(Icons.Rounded.Notes, "Add description", null, { descOpen = true })
                }
                Spacer(Modifier.height(14.dp))
                InfoRow(Icons.Rounded.CalendarMonth, "Created on", Tm.full(date), { pickDateTime(ctx, date) { date = it } })
                if (existing == null) {
                    Spacer(Modifier.height(14.dp))
                    val p = plannedAt
                    InfoRow(
                        Icons.Rounded.Bolt, if (p == null) "Add planned date of payment" else "Planned for",
                        p?.let { Tm.dateOnly(it) },
                        { pickDate(ctx, p ?: Tm.now()) { plannedAt = it } },
                        onClear = if (p != null) ({ plannedAt = null }) else null,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            // bottom "pay with" panel
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(BitColors.Sheet)
                    .border(1.5.dp, BitColors.Line, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .padding(start = 18.dp, end = 18.dp, top = 22.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    when (type) {
                        TxType.EXPENSE -> "Pay with"
                        TxType.INCOME -> "Deposit to"
                        TxType.TRANSFER -> "From"
                    },
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                )
                com.iamhk.bit.ui.txn.AccountChips(data.accounts, accId, { accId = it }, onAdd = { showNewAcc = true })
                if (type == TxType.TRANSFER) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.padding(start = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwapVert, null, tint = BitColors.Violet, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("To", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    AccountChips(data.accounts.filter { it.id != accId }, toAccId, { toAccId = it })
                }
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 18.dp).bounceClick { showAmount = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Fmt.grouped(amount), fontSize = 44.sp, fontWeight = FontWeight.Bold,
                            color = if (amount > 0) BitColors.Text else BitColors.TextDim,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(Prefs.currency, fontSize = 22.sp, color = BitColors.TextDim, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleBtn(Icons.Rounded.KeyboardArrowDown, { focus.clearFocus() }, size = 50.dp)
                    Spacer(Modifier.weight(1f))
                    GradientButton(
                        if (existing == null) (if (plannedAt != null) "Plan" else "Add") else "Save",
                        { save() }, icon = Icons.Rounded.Check,
                    )
                }
            }
        }
    }

    if (showAmount) {
        AmountSheet(
            initial = amount, accounts = data.accounts, selectedAccountId = accId, onAccount = { accId = it },
            onDone = { amount = it; if (it > 0) afterAmount++ }, onDismiss = { showAmount = false },
        )
    }
    if (showCat) {
        CategorySheet(data.categories, catId, { catId = it }, {
            showCat = false
            if (guide) {
                guide = false
                focusTitle++
            }
        })
    }
    if (showTags) {
        val all = remember(data.txns.size) {
            data.txns.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(30)
        }
        TagsSheet(tags, all, { tags = it }, { showTags = false })
    }
    if (showNewAcc) {
        AccountEditorSheet(null, onDismiss = { showNewAcc = false }, onSaved = { accId = it.id })
    }
    if (confirmDelete && existing != null) {
        ConfirmDialog(
            "Delete transaction?", "This cannot be undone.",
            onConfirm = {
                Repo.deleteTxn(existing.id)
                Nav.pop()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
