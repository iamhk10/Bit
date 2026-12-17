package com.iamhk.bit.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.iamhk.bit.data.TxType
import com.iamhk.bit.util.Tm
import java.time.YearMonth

enum class Tab { Home, Accounts, Settings }

sealed interface Screen {
    data class TxnEdit(val id: String?, val type: TxType = TxType.EXPENSE, val accountId: String? = null) : Screen
    data object Categories : Screen
    data class CategoryTxns(val id: String?) : Screen
    data object Reports : Screen
    data object Budgets : Screen
    data class BudgetEdit(val id: String?) : Screen
    data object Loans : Screen
    data class LoanEdit(val id: String?) : Screen
    data class LoanDetail(val id: String) : Screen
    data object Planned : Screen
    data class PlannedEdit(val id: String?) : Screen
    data object Goals : Screen
    data class GoalEdit(val id: String?) : Screen
    data class TypeBreakdown(val type: TxType) : Screen
    data object Search : Screen
    data object About : Screen
    data class AccountDetail(val id: String) : Screen
}

sealed class PeriodSel {
    data class Month(val ym: YearMonth) : PeriodSel()
    data object Last30 : PeriodSel()
    data object ThisYear : PeriodSel()
    data object All : PeriodSel()
}

class Range(val start: Long, val end: Long, val label: String)

fun PeriodSel.resolve(): Range {
    val today = Tm.today()
    return when (this) {
        is PeriodSel.Month -> {
            val label = if (ym.year == today.year) Tm.monthName(ym.monthValue) else Tm.monthShort(ym.monthValue) + " " + ym.year
            Range(Tm.monthStart(ym), Tm.monthEnd(ym), label)
        }
        PeriodSel.Last30 -> Range(Tm.ms(today.minusDays(29)), Tm.ms(today.plusDays(1)), "Last 30 days")
        PeriodSel.ThisYear -> Range(Tm.ms(java.time.LocalDate.of(today.year, 1, 1)), Tm.ms(java.time.LocalDate.of(today.year + 1, 1, 1)), "Year ${today.year}")
        PeriodSel.All -> Range(0L, Long.MAX_VALUE, "All time")
    }
}

object Nav {
    val stack = mutableStateListOf<Screen>()
    var tab by mutableStateOf(Tab.Home)
    var quickOpen by mutableStateOf(false)
    var menuOpen by mutableStateOf(false)
    var shortcut by mutableStateOf<TxType?>(null)

    fun push(s: Screen) {
        quickOpen = false
        menuOpen = false
        stack.add(s)
    }

    fun pop() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }
}

/** UI state that should survive tab switches. */
object UiState {
    var homePeriod by mutableStateOf<PeriodSel>(PeriodSel.Month(YearMonth.now()))
    var reportPeriod by mutableStateOf<PeriodSel>(PeriodSel.Month(YearMonth.now()))
}
