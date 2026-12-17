@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.iamhk.bit.ui.common

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.theme.BitSerif
import com.iamhk.bit.util.Tm
import kotlinx.coroutines.launch

fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

// =============================================================== icons
object BitIcons {
    val map: LinkedHashMap<String, ImageVector> = linkedMapOf(
        "cash" to Icons.Rounded.Payments,
        "wallet" to Icons.Rounded.AccountBalanceWallet,
        "bank" to Icons.Rounded.AccountBalance,
        "card" to Icons.Rounded.CreditCard,
        "savings" to Icons.Rounded.Savings,
        "coin" to Icons.Rounded.MonetizationOn,
        "dollar" to Icons.Rounded.AttachMoney,
        "trend" to Icons.Rounded.TrendingUp,
        "work" to Icons.Rounded.Work,
        "food" to Icons.Rounded.Restaurant,
        "cafe" to Icons.Rounded.LocalCafe,
        "fastfood" to Icons.Rounded.Fastfood,
        "drink" to Icons.Rounded.LocalBar,
        "grocery" to Icons.Rounded.LocalGroceryStore,
        "shopping" to Icons.Rounded.ShoppingCart,
        "bag" to Icons.Rounded.ShoppingBag,
        "clothes" to Icons.Rounded.Checkroom,
        "transport" to Icons.Rounded.DirectionsBus,
        "car" to Icons.Rounded.DirectionsCar,
        "bike" to Icons.Rounded.TwoWheeler,
        "fuel" to Icons.Rounded.LocalGasStation,
        "taxi" to Icons.Rounded.LocalTaxi,
        "train" to Icons.Rounded.Train,
        "flight" to Icons.Rounded.Flight,
        "hotel" to Icons.Rounded.Hotel,
        "home" to Icons.Rounded.Home,
        "bills" to Icons.Rounded.Receipt,
        "bolt" to Icons.Rounded.Bolt,
        "water" to Icons.Rounded.WaterDrop,
        "wifi" to Icons.Rounded.Wifi,
        "phone" to Icons.Rounded.PhoneAndroid,
        "tv" to Icons.Rounded.Tv,
        "headphones" to Icons.Rounded.Headphones,
        "computer" to Icons.Rounded.Computer,
        "build" to Icons.Rounded.Build,
        "game" to Icons.Rounded.SportsEsports,
        "cricket" to Icons.Rounded.SportsCricket,
        "movie" to Icons.Rounded.Movie,
        "music" to Icons.Rounded.MusicNote,
        "book" to Icons.Rounded.MenuBook,
        "school" to Icons.Rounded.School,
        "health" to Icons.Rounded.LocalHospital,
        "fitness" to Icons.Rounded.FitnessCenter,
        "spa" to Icons.Rounded.Spa,
        "haircut" to Icons.Rounded.ContentCut,
        "pets" to Icons.Rounded.Pets,
        "child" to Icons.Rounded.ChildCare,
        "gift" to Icons.Rounded.CardGiftcard,
        "celebration" to Icons.Rounded.Celebration,
        "heart" to Icons.Rounded.Favorite,
        "donate" to Icons.Rounded.VolunteerActivism,
        "brush" to Icons.Rounded.Brush,
        "trophy" to Icons.Rounded.EmojiEvents,
        "star" to Icons.Rounded.Star,
        "public" to Icons.Rounded.Public,
        "category" to Icons.Rounded.Category,
        "label" to Icons.Rounded.Label,
    )

    fun get(key: String?): ImageVector = map[key] ?: Icons.Rounded.Category
}

// =============================================================== small helpers
@Composable
fun navBarBottom(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

fun amountColor(t: TxType): Color = when (t) {
    TxType.INCOME -> BitColors.Income
    TxType.EXPENSE -> BitColors.Expense
    TxType.TRANSFER -> BitColors.Violet
}

// =============================================================== basic blocks
@Composable
fun IconBubble(icon: ImageVector, color: Color, size: Dp = 42.dp, tint: Color = Color.White, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.54f))
    }
}

@Composable
fun CircleBtn(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    bg: Color = BitColors.Card,
    tint: Color = BitColors.Text,
    bordered: Boolean = true,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(if (bordered) Modifier.border(1.5.dp, BitColors.Line, CircleShape) else Modifier)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun BitCard(
    modifier: Modifier = Modifier,
    color: Color = BitColors.Card,
    radius: Dp = 22.dp,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    var m = modifier.clip(shape).background(color)
    if (borderColor != null) m = m.border(1.5.dp, borderColor, shape)
    if (onClick != null) m = m.bounceClick(onClick = onClick)
    Column(m, content = content)
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    brush: Brush = BitColors.MintBrush,
    textColor: Color = Color.Black,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) brush else SolidColor(BitColors.CardHi))
            .bounceClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) textColor else BitColors.TextDim, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text, color = if (enabled) textColor else BitColors.TextDim, fontWeight = FontWeight.Bold,
            fontSize = 16.sp, maxLines = 1,
        )
    }
}

@Composable
fun PillChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    bg: Color = Color.Transparent,
    fg: Color = BitColors.Text,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    var m = modifier.clip(shape).background(bg)
    if (borderColor != null) m = m.border(BorderStroke(2.dp, borderColor), shape)
    if (onClick != null) m = m.bounceClick(onClick = onClick)
    Row(
        m.padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), color = BitColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp, modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    )
}

@Composable
fun EmptyHint(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = BitColors.Line, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, color = BitColors.TextDim, textAlign = TextAlign.Center, fontSize = 15.sp)
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(BitColors.CardHi)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun BitSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.Black, checkedTrackColor = BitColors.Mint, checkedBorderColor = BitColors.Mint,
            uncheckedThumbColor = BitColors.TextDim, uncheckedTrackColor = BitColors.Card,
            uncheckedBorderColor = BitColors.Line,
        ),
    )
}

@Composable
fun SegTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(BitColors.Card).padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50))
                    .background(if (sel) BitColors.CardHi else Color.Transparent)
                    .bounceClick { onSelect(i) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, color = if (sel) BitColors.Mint else BitColors.TextDim, fontWeight = FontWeight.Bold,
                    fontSize = 14.sp, maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun BitField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    leading: ImageVector? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = TextStyle(
            color = BitColors.Text, fontFamily = BitSerif, fontSize = 16.sp, fontWeight = FontWeight.Medium,
        ),
        cursorBrush = SolidColor(BitColors.Mint),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(BitColors.Card)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    Icon(leading, null, tint = BitColors.TextDim, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint, color = BitColors.TextDim, fontSize = 16.sp)
                    inner()
                }
            }
        },
    )
}

// =============================================================== screens / sheets / dialogs
@Composable
fun ScreenFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(BitColors.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleBtn(Icons.AutoMirrored.Rounded.ArrowBack, onBack)
            Spacer(Modifier.width(14.dp))
            Text(
                title, style = MaterialTheme.typography.headlineSmall, color = BitColors.Text,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            actions()
        }
        content()
    }
}

@Composable
fun BitSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = BitColors.Sheet,
        contentColor = BitColors.Text,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = BitColors.Line) },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 14.dp)) {
            content(close)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Delete",
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BitColors.CardHi,
        titleContentColor = BitColors.Text,
        textContentColor = BitColors.TextDim,
        shape = RoundedCornerShape(26.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(confirmLabel, color = if (danger) BitColors.Red else BitColors.Mint, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = BitColors.TextDim) } },
    )
}

@Composable
fun PromptDialog(
    title: String,
    initial: String,
    hint: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    confirmLabel: String = "Save",
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BitColors.CardHi,
        titleContentColor = BitColors.Text,
        shape = RoundedCornerShape(26.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { BitField(v, { v = it }, hint, keyboardType = keyboardType) },
        confirmButton = {
            TextButton(onClick = {
                onDone(v.trim())
                onDismiss()
            }) { Text(confirmLabel, color = BitColors.Mint, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = BitColors.TextDim) } },
    )
}

// =============================================================== pickers
@Composable
fun ColorGrid(selected: Int, onPick: (Int) -> Unit, colors: List<Int> = com.iamhk.bit.data.Seed.palette) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        colors.forEach { c ->
            val sel = c == selected
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color(c))
                    .then(if (sel) Modifier.border(3.dp, BitColors.Text, CircleShape) else Modifier)
                    .bounceClick { onPick(c) },
                contentAlignment = Alignment.Center,
            ) {
                if (sel) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun IconGrid(selected: String, color: Color, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BitIcons.map.forEach { (key, vec) ->
            val sel = key == selected
            Box(
                Modifier.size(46.dp).clip(CircleShape)
                    .background(if (sel) color else BitColors.Card)
                    .bounceClick { onPick(key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(vec, null, tint = if (sel) Color.White else BitColors.TextDim, modifier = Modifier.size(24.dp))
            }
        }
    }
}

fun pickDate(ctx: Context, initial: Long, onPicked: (Long) -> Unit) {
    val d = Tm.ldt(initial)
    DatePickerDialog(ctx, { _, y, m, day ->
        val picked = java.time.LocalDateTime.of(y, m + 1, day, d.hour, d.minute)
        onPicked(Tm.ms(picked))
    }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

fun pickDateTime(ctx: Context, initial: Long, onPicked: (Long) -> Unit) {
    val d = Tm.ldt(initial)
    DatePickerDialog(ctx, { _, y, m, day ->
        TimePickerDialog(ctx, { _, h, min ->
            onPicked(Tm.ms(java.time.LocalDateTime.of(y, m + 1, day, h, min)))
        }, d.hour, d.minute, true).show()
    }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

@Composable
fun rememberCtx(): Context = LocalContext.current

@Composable
fun UiSmallLabel(text: String, modifier: Modifier = Modifier, color: Color = BitColors.TextDim) {
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = modifier)
}

@Composable
fun SmallCloseIcon(onClick: () -> Unit) {
    CircleBtn(Icons.Rounded.Close, onClick, size = 40.dp)
}

@Composable
fun AddIconBtn(onClick: () -> Unit) {
    CircleBtn(Icons.Rounded.Add, onClick, bg = BitColors.Mint, tint = Color.Black, bordered = false)
}
