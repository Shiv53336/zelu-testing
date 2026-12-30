package com.koolicream.zelu

import android.content.Context
import java.util.Calendar
import java.util.Locale

/**
 * "Zelu Test", the version to try on a phone (the trial build in app/build.gradle.kts). Phones refuse it when it asks to
 * read SMS, so it doesn't: it opens straight on Home with made-up bank messages, read by the normal parser. Restoring a
 * Zelu backup replaces them with your own payments. Nothing here runs in any other build.
 */
object TestBuild {
    private const val PREFS = "zelu_testbuild"

    fun on(context: Context): Boolean = context.packageName?.endsWith(".trial") == true

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Whether the payments shown are the made-up ones: until a backup is restored. */
    fun samples(context: Context): Boolean = on(context) && !prefs(context).getBoolean("own", false)

    /** A backup was restored: the made-up messages are never read again, so they can't mix with your payments. */
    fun ownData(context: Context) { if (on(context)) prefs(context).edit().putBoolean("own", true).commit() }

    /** Stands in for the phone's inbox: the made-up messages, or none once a backup is in. */
    fun inbox(context: Context): List<RawSms> = if (samples(context)) TestSample.messages() else emptyList()

    /** Once, before the first screen: the answers first launch would ask for, a budget and the sample loan's details. */
    fun prepare(context: Context) {
        if (!samples(context) || prefs(context).getBoolean("ready", false)) return
        Storage.setAccountsConfirmed(context)
        Profile.markAsked(context)
        SetupAsk.close(context, "month"); SetupAsk.close(context, "backup")
        Storage.saveMonthlyBudget(context, 85_000.0)
        for ((c, v) in listOf("Food" to 8_000.0, "Groceries" to 9_000.0, "Shopping" to 7_000.0, "Travel" to 4_000.0)) Storage.setBudget(context, c, v)
        LoanBook.put(context, TestSample.LOAN, LoanBook.Terms("HDFC", "7782", "Car", TestSample.EMI,
            Dates.shiftMonth(Dates.todayMonth(), -14), 686_000.0, 9.1, 60))
        context.getSharedPreferences("zelu_ui", Context.MODE_PRIVATE).edit().putBoolean("onboarded", true).apply()
        prefs(context).edit().putBoolean("ready", true).apply()
    }
}

/** Seven months of made-up bank messages. Each day is worked out from its own date, so a day reads the same whenever it is read. */
object TestSample {
    const val EMI = 14_250.0
    const val LOAN = "Loan 7782"
    const val DAYS = 214

    private class Shop(val name: String, val min: Int, val max: Int, val by: Char, val often: Int)

    // A = HDFC savings UPI, C = ICICI savings UPI, B = ICICI card, X = Axis card.
    private val shops = listOf(
        Shop("SWIGGY", 160, 520, 'A', 5), Shop("ZOMATO", 190, 610, 'C', 4), Shop("UBER INDIA", 90, 340, 'C', 4),
        Shop("ZEPTO", 120, 560, 'C', 5), Shop("BIGBASKET", 480, 1650, 'A', 2), Shop("AMAZON PAY IN", 250, 1900, 'B', 2),
        Shop("FLIPKART", 350, 2100, 'X', 1), Shop("APOLLO PHARMACY", 140, 720, 'A', 1), Shop("MYNTRA", 600, 2200, 'B', 1),
        Shop("DMART", 700, 2300, 'B', 1), Shop("BOOKMYSHOW", 300, 840, 'B', 1), Shop("RAPIDO", 60, 190, 'A', 3),
        Shop("STARBUCKS", 260, 590, 'X', 1), Shop("DECATHLON", 500, 1900, 'X', 1),
    )
    private val deck = shops.flatMap { s -> List(s.often) { s } }

    private fun two(v: Double) = String.format(Locale.US, "%,.2f", v)

    /** The bill of card [n] (0 ICICI, 1 Axis, 2 SBI) whose statement comes in the month numbered [m]. */
    private fun cardBill(n: Int, m: Int): Double = listOf(11_840, 6_320, 4_150)[n] + java.util.Random(m * 31L + n).nextInt(5200) + 0.0

    fun messages(now: Long = System.currentTimeMillis()): List<RawSms> {
        val out = ArrayList<RawSms>()
        for (back in 0 until DAYS) day(now, back, out)
        return out.sortedByDescending { it.date }
    }

    private fun day(now: Long, back: Int, out: MutableList<RawSms>) {
        val cal = Calendar.getInstance(Dates.IST).apply { timeInMillis = now; add(Calendar.DAY_OF_MONTH, -back) }
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        val rnd = java.util.Random((month * 100L + dom) * 7919L)
        fun ref() = (629_000_000_000L + (rnd.nextDouble() * 999_999_999L).toLong()).toString()
        fun at(hour: Int, min: Int): Long = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, min); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        fun f(p: String, t: Long) = java.text.SimpleDateFormat(p, Locale.US).apply { timeZone = Dates.IST }.format(t)
        /** Day [d] of this month, or of a later one ([plus] months on). */
        fun on(d: Int, plus: Int = 1): Long = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, plus); set(Calendar.DAY_OF_MONTH, d); set(Calendar.HOUR_OF_DAY, 12) }.timeInMillis
        fun add(sender: String, body: String, t: Long) { if (t <= now) out.add(RawSms(sender, body, t)) }

        fun hdfc(to: String, v: Double, t: Long) = add("AX-HDFCBK-S", "Sent Rs.${two(v)}\nFrom HDFC Bank A/C *5997\nTo $to\nOn ${f("dd/MM/yy", t)}\nRef ${ref()}\nNot You?\nCall 18002586161/SMS BLOCK UPI to 7308080808", t)
        fun icici(to: String, v: Double, t: Long) = add("JD-ICICIT-S", "ICICI Bank Acct XX345 debited for Rs ${two(v)} on ${f("dd-MMM-yy", t)}; $to credited. UPI:${ref()}. Call 18002662 for dispute. SMS BLOCK 345 to 9215676766.", t)
        fun iciciCard(at: String, v: Double, t: Long) = add("JD-ICICIT-S", "INR ${two(v)} spent using ICICI Bank Card XX1291 on ${f("dd-MMM-yy", t)} on $at. Avl Limit: INR ${two(162_000.0 - v * 7)}. If not you, call 1800 2662/SMS BLOCK 1291 to 9215676766.", t)
        fun axisCard(at: String, v: Double, t: Long) = add("BP-AXISBK-S", "Spent INR ${two(v)} Axis Bank Card no. XX8823 ${f("dd-MM-yy HH:mm:ss", t)} IST $at Avl Lmt INR ${two(104_000.0 - v * 5)} Not you? SMS BLOCK 8823 to 919951860002", t)

        // One to three everyday spends, more at the weekend.
        val weekend = cal.get(Calendar.DAY_OF_WEEK).let { it == Calendar.SATURDAY || it == Calendar.SUNDAY }
        repeat((if (weekend) 2 else 1) + rnd.nextInt(2)) {
            val s = deck[rnd.nextInt(deck.size)]
            val v = (s.min + rnd.nextInt(s.max - s.min)).toDouble()
            val t = at(9 + rnd.nextInt(13), rnd.nextInt(60))
            when (s.by) { 'A' -> hdfc(s.name, v, t); 'C' -> icici(s.name, v, t); 'X' -> axisCard(s.name, v, t); else -> iciciCard(s.name, v, t) }
        }
        val fuel = 900.0 + rnd.nextInt(700)
        if (dom in listOf(6, 17, 28)) { val t = at(8, 40); add("AD-SBICRD-S", "Rs.${two(fuel)} spent on your SBI Credit Card ending 4417 at HPCL SAI BALAJI FUEL STN on ${f("dd/MM/yy", t)}. Trxn. not done by you? Report at https://sbicard.com/Dispute", t) }

        fun paidCard(n: Int, t: Long) { val v = two(cardBill(n, month - 1)); when (n) {
            0 -> add("JD-ICICIT-S", "Payment of INR $v received on your ICICI Bank Credit Card no. XX1291 on ${f("dd-MM-yy", t)}. Thank you.", t)
            1 -> add("BP-AXISBK-S", "Payment of INR $v received on your Axis Bank Credit Card no. XX8823 on ${f("dd-MM-yy", t)}. Thank you.", t)
            else -> add("AD-SBICRD-S", "We have received payment of Rs.$v towards your SBI Credit Card ending 4417 on ${f("dd-MM-yy", t)}. Thank you.", t) } }
        fun statement(bank: String, sender: String, no: String, n: Int, due: Int, t: Long) { val v = cardBill(n, month)
            add(sender, "Dear Customer, your $bank Credit Card XX$no statement is generated. Total Amt Due Rs ${two(v)}, Min Amt Due Rs ${two(Math.ceil(v / 20))}. Due Date ${f("dd-MMM-yy", on(due))}.", t) }
        /** The notice of the next debit, sent the day after the last one, so the coming month's subscriptions are always listed. */
        fun next(name: String, v: Int, d: Int, t: Long) = add("AX-HDFCBK-S", "UPI Mandate: Rs.$v.00 will be debited from HDFC Bank A/c XX5997 on ${f("dd-MM-yy", on(d))} towards $name. Manage it in your UPI app", t)
        val power = 1_180.0 + java.util.Random(month * 17L).nextInt(900)
        val powerBefore = 1_180.0 + java.util.Random((month - 1) * 17L).nextInt(900)

        when (dom) {
            1 -> { val t = at(9, 5); add("AX-HDFCBK-S", "Update! INR 1,12,500.00 deposited in HDFC Bank A/c XX5997 on ${f("dd-MMM-yy", t).uppercase()} for NEFT Cr-CITI0000002-ACME TECHNOLOGIES PVT LTD-SALARY-CITIN26274512398.Avl bal INR 1,68,210.40", t); paidCard(0, at(20, 10)) }
            2 -> { val t = at(9, 30); add("VM-SBIUPI-T", "Dear UPI user A/C X4821 debited by 24000.0 on date ${f("ddMMMyy", t)} trf to SURESH PATIL Refno ${ref()}. Remarks: House rent. If not u? call 1800111109. -SBI", t) }
            3 -> hdfc("ACT FIBERNET", 825.0, at(10, 20))
            4 -> hdfc("MSEDCL", powerBefore, at(11, 12))
            5 -> { val t = at(7, 45); add("AX-HDFCBK-S", "Rs.${two(EMI)} debited from HDFC Bank A/c XX5997 on ${f("dd-MM-yy", t)} towards EMI for Loan A/c XX7782. Next EMI of Rs.${two(EMI)} will be debited on ${f("dd-MM-yy", on(5))}.", t) }
            6 -> paidCard(1, at(19, 20))
            7 -> icici("Airtel Postpaid", 599.0, at(19, 2))
            8 -> { hdfc("GROWW MUTUAL FUND SIP", 5_000.0, at(8, 15)); next("GROWW SIP", 5000, 8, at(20, 0)) }
            9 -> hdfc("CULTFIT", 1_249.0, at(18, 30))
            10 -> { hdfc("NETFLIX", 649.0, at(7, 1)); next("NETFLIX", 649, 10, at(20, 0)); paidCard(2, at(21, 5)) }
            12 -> { hdfc("SPOTIFY", 119.0, at(7, 4)); next("SPOTIFY", 119, 12, at(20, 0)) }
            13 -> { val t = at(17, 45); add("VK-KOTAKB-T", "Rs 3000.00 withdrawn from Kotak Bank a/c XX3381 using Debit Card XX7710 at ATM S1BW000123 PUNE on ${f("dd-MM-yyyy", t)}. Avl bal Rs 23,418.77. Not you? Call 18602662666 - Kotak Bank", t) }
            14 -> statement("ICICI Bank", "JD-ICICIT-S", "1291", 0, 2, at(10, 0))
            15 -> { hdfc("ROHAN KULKARNI", 450.0 + rnd.nextInt(900), at(21, 40)) }
            16 -> { val t = at(20, 30); add("BP-AXISBK-S", "INR 349.00 refund credited to your Axis Bank Credit Card XX8823 on ${f("dd-MM-yy", t)} from SWIGGY.", t) }
            18 -> { hdfc("YOUTUBE PREMIUM", 149.0, at(7, 6)); next("YOUTUBE PREMIUM", 149, 18, at(20, 0)) }
            20 -> statement("Axis Bank", "BP-AXISBK-S", "8823", 1, 8, at(10, 0))
            21 -> { val t = at(13, 15); add("JD-ICICIT-S", "Dear Customer, Acct XX345 is credited with Rs ${two(300.0 + rnd.nextInt(600))} on ${f("dd-MMM-yy", t)} from PRIYA NAIR. UPI:${ref()}-ICICI Bank.", t) }
            22 -> { val t = at(9, 0); add("VM-MSEDCL-S", "Your MSEDCL electricity bill of Rs.${two(power)} is due on ${f("dd-MM-yyyy", on(6))}. Pay on time to avoid late fee.", t) }
            24 -> { val t = at(9, 30); add("VM-ACTFBR-S", "Your ACT Fibernet bill of Rs.825.00 is due on ${f("dd-MM-yyyy", on(5))}. Pay on time for uninterrupted service.", t) }
            25 -> statement("SBI", "AD-SBICRD-S", "4417", 2, 14, at(10, 0))
        }
        if (dom == 26) { val t = at(9, 0); add("AX-HDFCBK-S", "Available balance in HDFC Bank A/c XX5997 as on ${f("dd-MMM-yy", t).uppercase()} is INR ${two(41_000.0 + rnd.nextInt(9000))}", t)
            add("JD-ICICIT-S", "Dear Customer, available balance in your ICICI Bank Account XX345 on ${f("dd-MMM-yy", t)} is INR ${two(17_000.0 + rnd.nextInt(6000))}.", t + 60_000) }
    }
}
