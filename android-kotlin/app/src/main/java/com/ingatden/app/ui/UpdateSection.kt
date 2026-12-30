package com.ingatden.app.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ingatden.app.BuildConfig
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.Spacing
import com.ingatden.app.update.UpdateState
import com.ingatden.app.update.UpdateStatus
import com.ingatden.app.update.Updater
import com.ingatden.app.update.isBetaVersion
import com.ingatden.app.update.versionLabel
import java.util.Date

private fun statusText(state: UpdateState): String = when (state.status) {
    UpdateStatus.Idle -> "Pembaruan diperiksa otomatis saat aplikasi dibuka."
    UpdateStatus.Disabled -> "Pembaruan otomatis hanya aktif di APK rilis."
    UpdateStatus.Checking -> "Memeriksa pembaruan…"
    UpdateStatus.Downloading -> "Mengunduh versi ${versionLabel(state.version)}: ${state.percent}%"
    UpdateStatus.Ready -> "Versi ${versionLabel(state.version)} siap dipasang."
    UpdateStatus.Installing -> "Memasang versi ${versionLabel(state.version)}. Aplikasi akan tertutup."
    UpdateStatus.UpToDate ->
        if (isBetaVersion(BuildConfig.VERSION_NAME) && !state.beta) "Versi beta tetap terpasang sampai versi stabil yang lebih baru terbit."
        else "Aplikasi sudah versi terbaru."
    UpdateStatus.NotPublished -> "Belum ada pembaruan otomatis di GitHub."
    UpdateStatus.Error -> state.error.orEmpty()
}

@Composable
private fun DownloadBar(percent: Int) = LinearProgressIndicator(
    progress = { percent / 100f },
    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Kemajuan unduhan" },
    color = AppTheme.colors.green,
    trackColor = AppTheme.colors.surface3,
)

@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle("Pembaruan aplikasi")
        Note("Versi ${versionLabel(BuildConfig.VERSION_NAME)}")
        Note(
            statusText(state),
            // Not while downloading: a screen reader would read out every percent.
            if (state.status == UpdateStatus.Downloading) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (state.status == UpdateStatus.Error) AppTheme.colors.red else AppTheme.colors.text2,
        )
        if (state.status == UpdateStatus.Downloading) DownloadBar(state.percent)
        if (state.status == UpdateStatus.Ready) Button("Pasang pembaruan", { Updater.install(context) }, Modifier.fillMaxWidth(), primary = true)
        else Button("Cek pembaruan", { Updater.check(context.applicationContext) }, Modifier.fillMaxWidth(), enabled = !state.busy && state.status != UpdateStatus.Disabled)
        if (state.checkedAt != 0L) Note("Terakhir diperiksa ${DateFormat.getTimeFormat(context).format(Date(state.checkedAt))}.")
        SwitchRow(
            "Ikut versi beta", "Fitur baru datang lebih dulu, tetapi bisa bermasalah.", state.beta,
            { Updater.setBeta(context.applicationContext, it) }, enabled = state.status != UpdateStatus.Installing,
        )
    }
}

/** On Hari Ini while an update downloads and once it is ready; "Nanti" hides the ready one for that version. */
@Composable
fun UpdateBanner() {
    val context = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    var dismissed by rememberSaveable { mutableStateOf<String?>(null) }
    val ready = state.status == UpdateStatus.Ready && dismissed != state.version
    if (!ready && state.status != UpdateStatus.Downloading) return
    Panel {
        Column(Modifier.padding(vertical = Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            SectionTitle(statusText(state))
            if (!ready) DownloadBar(state.percent)
            else {
                Note("Aplikasi tertutup sebentar saat dipasang. Catatanmu tidak berubah.")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    Button("Nanti", { dismissed = state.version }, Modifier.weight(1f))
                    Button("Pasang", { Updater.install(context) }, Modifier.weight(1f), primary = true)
                }
            }
        }
    }
}
