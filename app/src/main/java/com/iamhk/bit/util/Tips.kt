package com.iamhk.bit.util

import com.iamhk.bit.data.BitData
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import java.time.YearMonth

/** Rule-based, fully offline money-saving tips built from the user's own numbers. */
object Tips {
    private fun n(v: Double) = Fmt.grouped(v, 0) + " " + Prefs.currency

    private fun generic(catName: String): String {
        val c = catName.lowercase()
        return when {
            "food" in c || "drink" in c || "dining" in c || "restaurant" in c ->
                "Carry food from home a few days a week — eating out less is the quickest way to cut this."
            "grocer" in c -> "Shop with a weekly list and never when hungry — it avoids impulse buys."
            "shop" in c || "cloth" in c -> "Wait 24 hours before buying anything you do not need today."
            "transport" in c || "fuel" in c || "travel" in c -> "Share rides, use passes or walk short trips; book tickets early."
            "entertain" in c || "movie" in c || "game" in c || "cricket" in c ->
                "Share subscriptions and look for free options before paying."
            "bill" in c || "fee" in c || "rent" in c || "recharge" in c ->
                "Review plans and subscriptions you do not use; pay on time to avoid late fees."
            "health" in c || "medic" in c -> "Ask for generic medicines — they cost much less."
            "gift" in c -> "Set a gift budget per occasion and stick to it."
            "educat" in c || "school" in c || "book" in c -> "Look for used books, free courses and student discounts."
            else -> "Ask yourself: is this a need or a want? Skip it if it can wait."
        }
    }

    /** Tips shown while adding a transaction. */
    fun forDraft(d: BitData, type: TxType, catId: String?, amount: Double): List<String> {
        val out = ArrayList<String>()
        val ym = YearMonth.now()
        val start = Tm.monthStart(ym)
        val end = Tm.monthEnd(ym)
        if (type == TxType.INCOME) {
            if (amount > 0) out.add("Pay yourself first: set aside about ${n(amount * 0.2)} (20%) before spending any of this.")
            else out.add("Pay yourself first — move 20% of every income to savings before spending.")
            return out
        }
        if (type != TxType.EXPENSE) return out

        val limit = Prefs.dailyLimit
        if (limit > 0) {
            val todayStart = Tm.dayStart(Tm.now())
            val spentToday = d.txns.filter { it.type == TxType.EXPENSE && it.date >= todayStart }.sumOf { it.amount }
            val after = spentToday + amount
            if (amount > 0 && after > limit) out.add("This puts you ${n(after - limit)} over today's limit of ${n(limit)}.")
            else if (amount > 0) out.add("After this you still have ${n(limit - after)} left for today.")
        }
        val cat = catId?.let { d.categoryMap[it] }
        if (cat != null) {
            val spent = d.txns.filter { it.type == TxType.EXPENSE && it.categoryId == cat.id && it.date in start until end }.sumOf { it.amount }
            val total = Stats.totals(d, start, end).expense
            if (spent > 0 && total > 0) {
                out.add("${cat.name}: ${n(spent)} spent this month (${(spent / total * 100).toInt()}% of all spending).")
            }
            d.budgets.firstOrNull { cat.id in it.categoryIds }?.let { b ->
                val used = Stats.budgetSpent(d, b, start, end)
                val left = b.amount - used - amount
                out.add(
                    if (left >= 0) "Budget \"${b.name}\": ${n(left)} will remain after this."
                    else "This crosses your \"${b.name}\" budget by ${n(-left)}.",
                )
            }
            val past = d.txns.filter { it.type == TxType.EXPENSE && it.categoryId == cat.id }.sortedByDescending { it.date }.take(20)
            if (amount > 0 && past.size >= 3) {
                val avg = past.sumOf { it.amount } / past.size
                if (amount > avg * 1.5) out.add("That is ${String.format(java.util.Locale.US, "%.1f", amount / avg)}× your usual ${cat.name} spend (${n(avg)}).")
            }
            out.add(generic(cat.name))
        } else {
            out.add("Pick a category so Bit can show how this fits your month.")
        }
        return out.take(3)
    }

    /** Tips for the Home screen, based on the current month. */
    fun forMonth(d: BitData): List<String> {
        val out = ArrayList<String>()
        val today = Tm.today()
        val ym = YearMonth.from(today)
        val start = Tm.monthStart(ym)
        val end = Tm.monthEnd(ym)
        val t = Stats.totals(d, start, end)
        val prev = Stats.totals(d, Tm.monthStart(ym.minusMonths(1)), start)
        val day = today.dayOfMonth
        val len = today.lengthOfMonth()
        if (t.expense <= 0) return listOf("No spending logged this month yet. Log every expense — what you track, you control.")

        val cats = Stats.byCategory(d, start, end, TxType.EXPENSE)
        val top = cats.firstOrNull()
        if (t.income > 0 && t.expense > t.income) {
            out.add("You have spent ${n(t.expense - t.income)} more than you earned this month. Cut non-essentials until it balances.")
        }
        if (top != null) {
            val share = top.total / t.expense
            val name = top.categoryId?.let { d.categoryMap[it]?.name } ?: "Uncategorised"
            if (share >= 0.35 && cats.size > 1) {
                out.add("$name is ${(share * 100).toInt()}% of your spending. Trimming it by 10% saves about ${n(top.total * 0.1)} a month.")
            }
        }
        val projected = t.expense / day * len
        if (prev.expense > 0 && day >= 5 && projected > prev.expense * 1.15) {
            out.add("At this pace you will spend ${n(projected)} — ${((projected / prev.expense - 1) * 100).toInt()}% more than last month.")
        }
        val small = d.txns.filter { it.type == TxType.EXPENSE && it.date in start until end && it.title.isNotBlank() }
            .groupBy { it.title.trim().lowercase() }.filter { it.value.size >= 4 }
            .maxByOrNull { it.value.sumOf { x -> x.amount } }
        if (small != null) {
            out.add("\"${small.value.first().title}\" came up ${small.value.size} times (${n(small.value.sumOf { it.amount })}). Small spends add up.")
        }
        d.budgets.forEach { b ->
            val used = Stats.budgetSpent(d, b, start, end)
            if (b.amount > 0 && used >= b.amount * 0.8) {
                out.add(
                    if (used >= b.amount) "Budget \"${b.name}\" is over by ${n(used - b.amount)}."
                    else "Budget \"${b.name}\" is ${(used / b.amount * 100).toInt()}% used.",
                )
            }
        }
        if (t.income > 0) {
            val room = t.income * 0.8 - t.expense
            val left = (len - day).coerceAtLeast(1)
            if (room > 0) out.add("To still save 20% of your income, keep spending under ${n(room / left)} a day for the rest of the month.")
            else if (t.expense <= t.income) out.add("You are saving ${((t.income - t.expense) / t.income * 100).toInt()}% of your income so far. Keep going!")
        }
        if (out.isEmpty()) out.add("Review subscriptions you no longer use and wait 24 hours before non-essential buys.")
        return out.take(4)
    }
}
