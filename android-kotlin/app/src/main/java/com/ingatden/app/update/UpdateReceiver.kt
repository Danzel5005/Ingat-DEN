package com.ingatden.app.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.ingatden.app.BuildConfig
import com.ingatden.app.R
import com.ingatden.app.reminder.Reminders

/** The installer's answers, and the first moment of the new version. */
class UpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            if (installedByItself(context)) announce(context)
            return
        }
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val dialog = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                Updater.onWaiting()
                if (dialog != null) runCatching { context.startActivity(dialog.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            // The new version replaces this process; nothing here is left to update.
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> Updater.onWaiting()
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                Updater.fail("Ruang penyimpanan tidak cukup untuk memasang pembaruan.")
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                Updater.fail("Pemasangan diblokir oleh Android atau Play Protect.")
            else -> Updater.fail("Android menolak pembaruan ini. Catatanmu tidak berubah.")
        }
    }

    /** False after an install from a browser or the file manager, which has its own "Buka". */
    private fun installedByItself(context: Context): Boolean {
        val manager = context.packageManager
        @Suppress("DEPRECATION")
        val installer = if (Build.VERSION.SDK_INT >= 30) manager.getInstallSourceInfo(context.packageName).installingPackageName
        else manager.getInstallerPackageName(context.packageName)
        return installer == context.packageName
    }

    /** Android 17 reopens the app by itself; where it stays closed, this is the way back. */
    private fun announce(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!Reminders.notificationsAllowed(context)) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pembaruan aplikasi", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            NOTIFICATION,
            context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            NOTIFICATION,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Ingat DEN sudah versi ${versionLabel(BuildConfig.VERSION_NAME)}")
                .setContentText("Ketuk untuk membuka.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL = "pembaruan"

        private const val NOTIFICATION = 40

        fun clearAnnouncement(context: Context) {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION)
        }
    }
}
