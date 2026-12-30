package com.ingatden.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Kartu
import com.ingatden.app.ui.theme.AppTheme

@Composable
fun SettingsSheet(vm: AppViewModel, cards: List<Kartu>, canNotify: Boolean, exact: Boolean, onDismiss: () -> Unit) {
    Sheet("Pengaturan", onDismiss) {
        SectionTitle("Pengingat")
        if (canNotify && exact) Note("Notifikasi menyala dan alarm presisi diizinkan.") else PermissionNotice(canNotify, exact)
        UpdateSection()
        SectionTitle("Arsip")
        val archived = cards.filter { it.item.arsip }
        if (archived.isEmpty()) Note("Belum ada yang diarsipkan.")
        for (card in archived) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(card.item.nama, Modifier.weight(1f), style = AppTheme.typography.sub, color = AppTheme.colors.ink)
                Button("Pulihkan", { vm.archive(card, false) })
            }
        }
    }
}

fun openNotificationSettings(context: Context) =
    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))

/** Only reached on Android 12, the one version where the user decides. */
fun openExactAlarmSettings(context: Context) =
    context.startActivity(Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:${context.packageName}")))
