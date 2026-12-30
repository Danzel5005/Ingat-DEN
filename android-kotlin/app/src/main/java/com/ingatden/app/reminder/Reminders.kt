package com.ingatden.app.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.ingatden.app.R
import com.ingatden.app.data.Db
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.Pengingat
import com.ingatden.app.domain.amountLabel
import com.ingatden.app.domain.dayAt
import com.ingatden.app.domain.doneOn
import com.ingatden.app.domain.dueLabel
import com.ingatden.app.domain.isDue
import com.ingatden.app.domain.isTask
import com.ingatden.app.domain.nextRing
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Android holds one alarm, for the earliest ring of all cards. Whatever wakes the
 * app (that alarm, a restart, a saved form) runs [sync], which rings what is due
 * and sets the next alarm, so nothing depends on an earlier alarm having arrived.
 */
object Reminders {
    private const val CHANNEL = "pengingat"
    private val lock = Mutex()

    /** [quiet] is the card just changed by hand: a time it already passed is skipped, not rung. */
    suspend fun sync(context: Context, quiet: Long? = null) = lock.withLock {
        val dao = Db.dao(context)
        val now = LocalDateTime.now()
        val rings = dao.all().flatMap { card ->
            if (card.item.arsip || card.doneOn(now.toLocalDate())) cancel(context, card.item.id)
            card.pengingat.mapNotNull { saved ->
                val due = card.isDue(saved, now)
                if (due && card.item.id != quiet) show(context, card, saved, now)
                // The clock was set back: without this nothing rings until the old time returns.
                val reminder = if (due || saved.terakhir > now) saved.copy(terakhir = now, tunda = if (due) null else saved.tunda) else saved
                if (reminder != saved) dao.update(reminder)
                card.nextRing(reminder, now)
            }
        }
        setAlarm(context, rings.minOrNull())
    }

    private fun setAlarm(context: Context, at: LocalDateTime?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val ring = intent(context, ReminderReceiver.RING)
        if (at == null) return manager.cancel(ring)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (exactAllowed(context)) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, ring)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, ring)
    }

    /** Only Android 12 can say no: 13 and newer grant USE_EXACT_ALARM by themselves. */
    fun exactAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun notificationsAllowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun cancel(context: Context, itemId: Long) =
        context.getSystemService(NotificationManager::class.java).cancel(CHANNEL, itemId.toInt())

    private fun show(context: Context, card: Kartu, reminder: Pengingat, now: LocalDateTime) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Pengingat", NotificationManager.IMPORTANCE_HIGH))
        val day = reminder.dayAt(now)
        val open = PendingIntent.getActivity(
            context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE,
        )
        fun action(title: String, name: String) =
            Notification.Action.Builder(null, title, intent(context, name, card.item.id, reminder.id, day)).build()
        manager.notify(
            CHANNEL,
            card.item.id.toInt(),
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(card.item.warna.argb.toInt())
                .setContentTitle(card.item.nama)
                .setContentText(if (card.isTask) "Tenggat: ${card.dueLabel(now.toLocalDate()).lowercase()}" else "${card.item.waktu.label} · ${card.amountLabel(day).lowercase()}")
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(action("Selesai", ReminderReceiver.DONE))
                .addAction(action("Tunda 10 menit", ReminderReceiver.SNOOZE))
                .build(),
        )
    }

    /** The address makes every button its own PendingIntent; extras alone would be shared. */
    private fun intent(context: Context, action: String, itemId: Long = 0, reminderId: Long = 0, day: LocalDate? = null): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(action).setData(Uri.parse("ingatden:/$itemId/$reminderId/$day")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
