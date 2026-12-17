package com.iamhk.bit.data

object Seed {
    fun c(hex: Long): Int = (0xFF000000L or hex).toInt()

    val palette: List<Int> = listOf(
        c(0x1FCFA2), c(0x4ADE80), c(0x9BE15D), c(0xFFD93D), c(0xFF9F43), c(0xFF4D5E),
        c(0xFF5C8A), c(0xFF7EB6), c(0xA66CFF), c(0x7C5CFF), c(0x5B6CFF), c(0x3B9EFF),
        c(0x2EC4F1), c(0x14B8A6), c(0xA9714B), c(0x7C8AA0), c(0x8A9A2A), c(0x9F2D4D),
    )

    fun default(): BitData {
        val accounts = listOf(
            Account(name = "Cash", color = c(0x1FCFA2), icon = "cash", order = 0.0),
            Account(name = "Bank", color = c(0x4E3FC2), icon = "card", order = 1.0),
        )
        val cats = listOf(
            Category(name = "Food & Drinks", color = c(0xFFD93D), icon = "food", order = 0.0),
            Category(name = "Groceries", color = c(0x9BE15D), icon = "grocery", order = 1.0),
            Category(name = "Shopping", color = c(0x2EC4F1), icon = "shopping", order = 2.0),
            Category(name = "Transport", color = c(0x3B9EFF), icon = "transport", order = 3.0),
            Category(name = "Bills & Fees", color = c(0xFF4D5E), icon = "bills", order = 4.0),
            Category(name = "Rent", color = c(0xA9714B), icon = "home", order = 5.0),
            Category(name = "Health", color = c(0x4ADE80), icon = "health", order = 6.0),
            Category(name = "Education", color = c(0x5B6CFF), icon = "school", order = 7.0),
            Category(name = "Entertainment", color = c(0xA66CFF), icon = "movie", order = 8.0),
            Category(name = "Travel", color = c(0x14B8A6), icon = "flight", order = 9.0),
            Category(name = "Gifts", color = c(0xFF7EB6), icon = "gift", order = 10.0),
            Category(name = "Salary", color = c(0x1FCFA2), icon = "work", order = 11.0),
            Category(name = "Other", color = c(0x7C8AA0), icon = "category", order = 12.0),
        )
        return BitData(accounts = accounts, categories = cats)
    }
}
