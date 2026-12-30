package com.koolicream.zelu

import android.content.Context
import android.provider.Telephony

object SmsReader {

    // Reads the most recent messages from the SMS inbox.
    // Every message received between two moments (milliseconds), newest first.
    fun readInboxBetween(context: Context, fromMs: Long, toMs: Long): List<RawSms> {
        if (context is DemoContext) return Demo.messages().filter { it.date in fromMs..toMs }
        if (TestBuild.on(context)) return TestBuild.inbox(context).filter { it.date in fromMs..toMs }
        val out = ArrayList<RawSms>()
        val cols = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI, cols, "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.DATE} <= ?",
            arrayOf(fromMs.toString(), toMs.toString()), "${Telephony.Sms.DATE} DESC",
        )?.use { c ->
            val ai = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bi = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val di = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (c.moveToNext()) out.add(RawSms(address = c.getString(ai) ?: "", body = c.getString(bi) ?: "", date = c.getLong(di)))
        }
        return out
    }

    /** Auto-pay (NACH mandate) set-up messages: from which bank, to whom, when. Never money in or out. */
    data class Mandate(val key: String, val from: String, val to: String, val date: Long)

    fun readMandates(context: Context): List<Mandate> {
        if (context is DemoContext || TestBuild.on(context)) return emptyList()
        val out = ArrayList<Mandate>()
        runCatching {
            context.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                "${Telephony.Sms.BODY} LIKE ?", arrayOf("%mandate%"), "${Telephony.Sms.DATE} DESC LIMIT 50")?.use { c ->
                while (c.moveToNext()) {
                    val body = c.getString(1) ?: continue
                    if (!Regex("(?i)received today for processing|registered successfully|has been registered|is registered").containsMatchIn(body)) continue
                    val to = Regex("(?i)\\bto\\s*:?\\s*([A-Za-z][A-Za-z .&]{2,40}?)(?:\\s+(?:freq|for|on|ltd|limited)\\b|[.,]|$)").find(body)?.groupValues?.get(1)?.trim() ?: continue
                    val from = Regex("(?i)\\b(hdfc|icici|sbi|axis|kotak|yes|idfc|indusind|pnb|canara|union|bob|baroda)\\b").find(body)?.value?.uppercase()
                        ?: (c.getString(0) ?: "").takeLast(6).uppercase()
                    out.add(Mandate(c.getLong(2).toString() + "|" + to.lowercase(), from, to, c.getLong(2)))
                }
            }
        }
        return out.distinctBy { it.to.lowercase() }
    }

    fun readInbox(context: Context, limit: Int = 2000): List<RawSms> {
        // Sample data mode reads made-up bank messages, never the real inbox.
        if (context is DemoContext) return Demo.messages().take(limit)
        if (TestBuild.on(context)) return TestBuild.inbox(context).take(limit)
        val out = ArrayList<RawSms>()
        val cols = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val sort = "${Telephony.Sms.DATE} DESC LIMIT $limit"
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI, cols, null, null, sort,
        )?.use { c ->
            val ai = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bi = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val di = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (c.moveToNext()) {
                out.add(
                    RawSms(
                        address = c.getString(ai) ?: "",
                        body = c.getString(bi) ?: "",
                        date = c.getLong(di),
                    ),
                )
            }
        }
        return out
    }
}
