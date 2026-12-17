package com.iamhk.bit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.accounts.AccountDetailScreen
import com.iamhk.bit.ui.accounts.AccountsScreen
import com.iamhk.bit.ui.common.bounceClick
import com.iamhk.bit.ui.home.HomeScreen
import com.iamhk.bit.ui.lock.Lock
import com.iamhk.bit.ui.lock.LockScreen
import com.iamhk.bit.ui.more.AboutScreen
import com.iamhk.bit.ui.more.BudgetEditScreen
import com.iamhk.bit.ui.more.BudgetsScreen
import com.iamhk.bit.ui.more.CategoriesScreen
import com.iamhk.bit.ui.more.CategoryTxnsScreen
import com.iamhk.bit.ui.more.GoalEditScreen
import com.iamhk.bit.ui.more.GoalsScreen
import com.iamhk.bit.ui.more.LoanDetailScreen
import com.iamhk.bit.ui.more.LoanEditScreen
import com.iamhk.bit.ui.more.LoansScreen
import com.iamhk.bit.ui.more.PlannedEditScreen
import com.iamhk.bit.ui.more.PlannedScreen
import com.iamhk.bit.ui.more.ReportsScreen
import com.iamhk.bit.ui.more.SearchScreen
import com.iamhk.bit.ui.settings.SettingsScreen
import com.iamhk.bit.ui.theme.BitColors
import com.iamhk.bit.ui.txn.TxnEditor

@Composable
fun BitRoot() {
    val stack = Nav.stack

    BackHandler(enabled = stack.isNotEmpty()) { Nav.pop() }
    BackHandler(enabled = stack.isEmpty() && Nav.menuOpen) { Nav.menuOpen = false }
    BackHandler(enabled = stack.isEmpty() && !Nav.menuOpen && Nav.quickOpen) { Nav.quickOpen = false }
    BackHandler(enabled = stack.isEmpty() && !Nav.menuOpen && !Nav.quickOpen && Nav.tab != Tab.Home) { Nav.tab = Tab.Home }

    val sc = Nav.shortcut
    LaunchedEffect(sc) {
        if (sc != null) {
            Nav.shortcut = null
            Nav.push(Screen.TxnEdit(null, sc))
        }
    }

    Box(Modifier.fillMaxSize().background(BitColors.Bg)) {
        Crossfade(Nav.tab, label = "tab") { tab ->
            when (tab) {
                Tab.Home -> HomeScreen()
                Tab.Accounts -> AccountsScreen()
                Tab.Settings -> SettingsScreen()
            }
        }
        FloatingBar(Modifier.align(Alignment.BottomCenter))
        QuickDial(Nav.quickOpen)
        Fab(Modifier.align(Alignment.BottomEnd))
        if (Nav.menuOpen) MenuPopup()

        stack.forEachIndexed { i, s ->
            key(i) { OverlayEntry { ScreenHost(s) } }
        }

        if (Lock.locked) LockScreen()
        com.iamhk.bit.ui.update.UpdateHost()
    }
}

@Composable
private fun OverlayEntry(content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220)),
        exit = ExitTransition.None,
    ) {
        Box(
            Modifier.fillMaxSize().background(BitColors.Bg).pointerInput(Unit) { detectTapGestures { } },
        ) { content() }
    }
}

@Composable
private fun ScreenHost(s: Screen) {
    when (s) {
        is Screen.TxnEdit -> TxnEditor(s)
        Screen.Categories -> CategoriesScreen()
        is Screen.CategoryTxns -> CategoryTxnsScreen(s)
        Screen.Reports -> ReportsScreen()
        Screen.Budgets -> BudgetsScreen()
        is Screen.BudgetEdit -> BudgetEditScreen(s)
        Screen.Loans -> LoansScreen()
        is Screen.LoanEdit -> LoanEditScreen(s)
        is Screen.LoanDetail -> LoanDetailScreen(s)
        Screen.Planned -> PlannedScreen()
        is Screen.PlannedEdit -> PlannedEditScreen(s)
        Screen.Goals -> GoalsScreen()
        is Screen.GoalEdit -> GoalEditScreen(s)
        Screen.Search -> SearchScreen()
        is Screen.TypeBreakdown -> com.iamhk.bit.ui.home.TypeBreakdownScreen(s)
        Screen.About -> AboutScreen()
        is Screen.AccountDetail -> AccountDetailScreen(s)
    }
}

// ------------------------------------------------------------------ bottom bar
@Composable
private fun TabItem(tab: Tab, icon: ImageVector, label: String) {
    val sel = Nav.tab == tab
    Row(
        Modifier.clip(RoundedCornerShape(26.dp))
            .background(if (sel) BitColors.CardHi else Color.Transparent)
            .bounceClick { Nav.tab = tab }
            .padding(horizontal = if (sel) 14.dp else 12.dp, vertical = 12.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (sel) BitColors.Mint else BitColors.TextDim, modifier = Modifier.size(24.dp))
        if (sel) {
            Spacer(Modifier.width(6.dp))
            Text(label, color = BitColors.Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FloatingBar(modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).height(68.dp).clip(RoundedCornerShape(34.dp))
                .background(BitColors.Sheet).border(1.5.dp, BitColors.Line, RoundedCornerShape(34.dp)).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(Tab.Home, Icons.Rounded.Home, "Home")
            TabItem(Tab.Accounts, Icons.Rounded.AccountBalanceWallet, "Accounts")
            TabItem(Tab.Settings, Icons.Rounded.Settings, "Settings")
        }
        Spacer(Modifier.width(14.dp))
        Spacer(Modifier.size(68.dp))
    }
}

@Composable
private fun Fab(modifier: Modifier) {
    val rot by animateFloatAsState(if (Nav.quickOpen) 135f else 0f, tween(240), label = "fab")
    Box(
        modifier.navigationBarsPadding().padding(end = 16.dp, bottom = 12.dp).size(68.dp)
            .shadow(14.dp, CircleShape, ambientColor = BitColors.Mint, spotColor = BitColors.Mint)
            .clip(CircleShape).background(BitColors.MintBrush)
            .bounceClick { Nav.quickOpen = !Nav.quickOpen },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Add, null, tint = Color.Black,
            modifier = Modifier.size(34.dp).graphicsLayer { rotationZ = rot },
        )
    }
}

// ------------------------------------------------------------------ quick add dial
@Composable
private fun DialItem(open: Boolean, index: Int, label: String, icon: ImageVector, brush: Brush, tint: Color, onClick: () -> Unit) {
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(160, delayMillis = index * 45)) +
            slideInVertically(tween(240, delayMillis = index * 45)) { it / 2 } + scaleIn(tween(240, delayMillis = index * 45)),
        exit = fadeOut(tween(90)),
    ) {
        Row(
            Modifier.bounceClick {
                Nav.quickOpen = false
                onClick()
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label, color = BitColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(BitColors.CardHi)
                    .border(1.dp, BitColors.Line, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(56.dp).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun QuickDial(open: Boolean) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(open, enter = fadeIn(tween(180)), exit = fadeOut(tween(140))) {
            Box(
                Modifier.fillMaxSize().background(if (BitColors.isDark) Color(0xD9000000) else Color(0xE6F4F5F8))
                    .pointerInput(Unit) { detectTapGestures { Nav.quickOpen = false } },
            )
        }
        Column(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 24.dp, bottom = 12.dp + 68.dp + 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DialItem(open, 3, "Planned payment", Icons.Rounded.Bolt, Brush.linearGradient(listOf(BitColors.CardHi, BitColors.CardHi)), BitColors.Gold) {
                Nav.push(Screen.PlannedEdit(null))
            }
            DialItem(open, 2, "Account transfer", Icons.Rounded.Shuffle, BitColors.VioletBrush, Color.White) {
                Nav.push(Screen.TxnEdit(null, TxType.TRANSFER))
            }
            DialItem(open, 1, "Add income", Icons.Rounded.FileDownload, BitColors.MintBrush, Color.Black) {
                Nav.push(Screen.TxnEdit(null, TxType.INCOME))
            }
            DialItem(open, 0, "Add expense", Icons.Rounded.FileUpload, BitColors.SilverBrush, Color.Black) {
                Nav.push(Screen.TxnEdit(null, TxType.EXPENSE))
            }
        }
    }
}

// ------------------------------------------------------------------ stylish top-right menu
@Composable
fun MenuGlyphButton(modifier: Modifier = Modifier) {
    Box(
        modifier.size(46.dp).clip(CircleShape)
            .background(Brush.linearGradient(if (BitColors.isDark) listOf(Color(0xFF2B2C31), Color(0xFF141517)) else listOf(Color(0xFFFFFFFF), Color(0xFFE4E6EC))))
            .border(1.5.dp, BitColors.Line, CircleShape)
            .bounceClick { Nav.menuOpen = !Nav.menuOpen },
        contentAlignment = Alignment.Center,
    ) {
        val glyph = BitColors.Text.copy(alpha = 0.9f)
        Canvas(Modifier.size(22.dp)) {
            val s = size.width
            val g = s * 0.14f
            val c = (s - g) / 2f
            val r = CornerRadius(c * 0.38f)
            val sq = Size(c, c)
            drawRoundRect(BitColors.Mint, Offset(0f, 0f), sq, r)
            drawRoundRect(glyph, Offset(c + g, 0f), sq, r)
            drawRoundRect(glyph, Offset(0f, c + g), sq, r)
            drawRoundRect(BitColors.Violet, Offset(c + g, c + g), sq, r)
        }
    }
}

private class MenuEntry(val icon: ImageVector, val label: String, val tint: Color, val screen: Screen)

@Composable
private fun MenuPopup() {
    val density = LocalDensity.current
    val top = with(density) { WindowInsets.statusBars.getTop(density) + 66.dp.roundToPx() }
    val end = with(density) { 16.dp.roundToPx() }
    val entries = remember {
        listOf(
            MenuEntry(Icons.Rounded.Category, "Categories", Color(0xFFFFD93D), Screen.Categories),
            MenuEntry(Icons.Rounded.BarChart, "Reports", Color(0xFF3B9EFF), Screen.Reports),
            MenuEntry(Icons.Rounded.PieChart, "Budgets", Color(0xFFFF9F43), Screen.Budgets),
            MenuEntry(Icons.Rounded.SwapVert, "Loans", Color(0xFFA66CFF), Screen.Loans),
            MenuEntry(Icons.Rounded.Bolt, "Planned payments", Color(0xFFFF5C8A), Screen.Planned),
            MenuEntry(Icons.Rounded.Savings, "Savings goals", Color(0xFF2BE0AE), Screen.Goals),
        )
    }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(-end, top),
        onDismissRequest = { Nav.menuOpen = false },
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier.width(250.dp).shadow(24.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp)).background(BitColors.Sheet)
                .border(1.5.dp, BitColors.Line, RoundedCornerShape(28.dp)).padding(10.dp),
        ) {
            entries.forEach { e ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .bounceClick { Nav.push(e.screen) }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(e.tint.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(e.icon, null, tint = e.tint, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Text(e.label, color = BitColors.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
