package com.koolicream.zelu

// Home shares its month, and its last 3 or 6 months, with the other tabs. The periods only Home has are kept beside them
// and hold only while the shared month is this one: picking a month on another tab lets go of them.

internal val AppState.homePeriod: HomePeriod get() {
    val now = Dates.todayMonth()
    if (period == "month" && month == now) HomePeriod.decode(homeExtra)?.let { return it }
    return when (period) {
        "3m" -> HomePeriod("3"); "6m" -> HomePeriod("6"); "year" -> HomePeriod("year"); "all" -> HomePeriod("all")
        "custom" -> HomePeriod("cus", 0, customFrom, customTo)
        else -> HomePeriod("m", ((now.take(4).toInt() - month.take(4).toInt()) * 12 + now.substring(5, 7).toInt() - month.substring(5, 7).toInt()).coerceAtLeast(0))
    }
}

internal fun AppState.showOnHome(p: HomePeriod) {
    val now = Dates.todayMonth()
    val shared = p.off == 0 && (p.kind == "3" || p.kind == "6")
    homeExtra = if (p.kind == "m" || shared) "" else p.encode()
    period = if (shared) p.kind + "m" else "month"
    month = if (p.kind == "m") Dates.shiftMonth(now, -p.off) else now
    daySel = 0
}
