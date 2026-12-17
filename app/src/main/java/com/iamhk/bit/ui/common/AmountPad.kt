@file:OptIn(ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.Account
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.util.Calc
import com.iamhk.bit.util.Fmt

@Composable
private fun Key(
    label: String?,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = BitColors.Text,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Box(
        modifier.size(size).clip(CircleShape).border(1.5.dp, BitColors.Line, CircleShape).bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.38f))
        else Text(label ?: "", color = color, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

/** Number pad with a switchable calculator, shown in a bottom sheet. */
@Composable
fun AmountSheet(
    initial: Double,
    accounts: List<Account>?,
    selectedAccountId: String?,
    onAccount: (String) -> Unit,
    onDone: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var calc by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(if (initial > 0) Fmt.plain(initial) else "") }
    var expr by remember { mutableStateOf("") }

    BitSheet(onDismiss = onDismiss) { close ->
        Text(
            if (calc) "Calculator" else "Amount", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BitColors.Text,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
        )
        if (!calc && accounts != null && accounts.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(accounts, key = { it.id }) { a ->
                    val sel = a.id == selectedAccountId
                    PillChip(
                        a.name, icon = BitIcons.get(a.icon),
                        bg = if (sel) Color(a.color) else Color.Transparent,
                        fg = if (sel) com.iamhk.bit.ui.txn.onColor(Color(a.color)) else BitColors.Text,
                        borderColor = if (sel) Color(a.color) else BitColors.Line,
                        onClick = { onAccount(a.id) },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (!calc) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(if (text.isEmpty()) "0" else text, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = BitColors.Text)
                Spacer(Modifier.width(8.dp))
                Text(Prefs.currency, fontSize = 22.sp, color = BitColors.TextDim, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.height(8.dp))
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(".", "0", "<"))
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    r.forEach { k ->
                        if (k == "<") {
                            Key(null, { text = text.dropLast(1) }, 66.dp, color = BitColors.Red, icon = Icons.AutoMirrored.Rounded.Backspace)
                        } else {
                            Key(k, {
                                if (k == ".") {
                                    if (!text.contains('.')) text = if (text.isEmpty()) "0." else "$text."
                                } else {
                                    val dec = text.substringAfter('.', "")
                                    if (text.length < 12 && !(text.contains('.') && dec.length >= 2)) {
                                        text = if (text == "0") k else text + k
                                    }
                                }
                            }, 66.dp)
                        }
                    }
                }
            }
        } else {
            val shown = if (expr.isEmpty()) "Calculation (+−÷×=)" else expr
            Text(
                shown, fontSize = if (expr.isEmpty()) 22.sp else 30.sp, fontWeight = FontWeight.Bold,
                color = if (expr.isEmpty()) BitColors.TextDim else BitColors.Text,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            )
            val preview = Calc.eval(expr)
            Text(
                if (preview != null && expr.any { it in "+−-×÷" }) "= " + Fmt.plain(preview) else " ",
                fontSize = 16.sp, color = BitColors.Mint, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
            val rows = listOf(
                listOf("C", "(", ")", "÷"), listOf("1", "2", "3", "×"), listOf("4", "5", "6", "−"),
                listOf("7", "8", "9", "+"), listOf(".", "0", "<", "="),
            )
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    r.forEach { k ->
                        when (k) {
                            "<" -> Key(null, { expr = expr.dropLast(1) }, 60.dp, color = BitColors.Red, icon = Icons.AutoMirrored.Rounded.Backspace)
                            "C" -> Key("C", { expr = "" }, 60.dp, color = BitColors.Red)
                            "=" -> Key("=", {
                                val v = Calc.eval(expr)
                                if (v != null) expr = Fmt.plain(v)
                            }, 60.dp)
                            else -> Key(k, { if (expr.length < 40) expr += k }, 60.dp,
                                color = if (k in "÷×−+()") BitColors.Mint else BitColors.Text)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CircleBtn(Icons.Rounded.Close, close, size = 50.dp)
            Spacer(Modifier.weight(1f))
            CircleBtn(
                if (calc) Icons.Rounded.Dialpad else Icons.Rounded.Calculate,
                {
                    if (!calc) {
                        expr = text
                        calc = true
                    } else {
                        val v = Calc.eval(expr)
                        if (v != null && v >= 0) text = if (v == 0.0) "" else Fmt.plain(v)
                        calc = false
                    }
                },
                size = 50.dp,
            )
            Spacer(Modifier.weight(1f))
            GradientButton(
                if (calc) "Set" else "Enter",
                {
                    val v = if (calc) Calc.eval(expr) else (text.toDoubleOrNull() ?: 0.0)
                    if (v == null || v <= 0.0) {
                        toast(ctx, "Enter an amount above zero")
                    } else {
                        onDone(Math.round(v * 100.0) / 100.0)
                        close()
                    }
                },
                icon = Icons.Rounded.Check,
            )
        }
    }
}
