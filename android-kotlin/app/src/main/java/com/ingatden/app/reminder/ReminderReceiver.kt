package com.ingatden.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ingatden.app.data.Db
import com.ingatden.app.domain.REPEAT_MINUTES
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(context.applicationContext, intent)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, intent: Intent) {
        if (intent.action != DONE && intent.action != SNOOZE) return Reminders.sync(context)
        val (item, reminder, day) = intent.data?.pathSegments ?: return
        val itemId = item.toLong()
        val now = LocalDateTime.now()
        if (intent.action == DONE) Db.dao(context).finish(itemId, LocalDate.parse(day), now)
        else Db.dao(context).snooze(reminder.toLong(), now.plusMinutes(REPEAT_MINUTES))
        Reminders.cancel(context, itemId)
        Reminders.sync(context, quiet = itemId)
    }

    companion object {
        const val RING = "com.ingatden.app.RING"
        const val DONE = "com.ingatden.app.DONE"
        const val SNOOZE = "com.ingatden.app.SNOOZE"
    }
}
