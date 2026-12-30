package com.ingatden.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ingatden.app.data.Jenis
import com.ingatden.app.reminder.Reminders
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.Spacing
import com.ingatden.app.update.Updater

// Kalender dan Statistik menyusul di tahap 3.
private enum class Tab(val label: String, val icon: AppIcon) { TODAY("Hari Ini", AppIcon.Today), TASKS("Task", AppIcon.List) }

@Composable
fun App(vm: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val cards by vm.cards.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<Long?>(null) }
    var canNotify by remember { mutableStateOf(true) }
    var exact by remember { mutableStateOf(true) }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = Reminders.notificationsAllowed(context)
    }
    LifecycleResumeEffect(Unit) {
        vm.onVisible()
        Updater.onAppVisible(context.applicationContext)
        canNotify = Reminders.notificationsAllowed(context)
        exact = Reminders.exactAllowed(context)
        onPauseOrDispose { }
    }
    val list = cards
    Box(Modifier.fillMaxSize().background(AppTheme.colors.body)) {
        if (list != null) {
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                when (tab) {
                    Tab.TODAY -> TodayScreen(vm, list, canNotify, exact, onSettings = { settings = true }, onOpen = { detail = it.item.id })
                    Tab.TASKS -> TaskScreen(vm, list, onOpen = { detail = it.item.id })
                }
            }
            BottomBar(tab, { tab = it }, { vm.newDraft(if (tab == Tab.TASKS) Jenis.TASK else Jenis.HABIT) }, Modifier.align(Alignment.BottomCenter))
        }
    }
    if (list == null) return
    if (settings) SettingsSheet(vm, list, canNotify, exact, onDismiss = { settings = false })
    list.firstOrNull { it.item.id == detail }?.let { card ->
        DetailSheet(vm, card, onDismiss = { detail = null })
    }
    vm.draft?.let { draft ->
        ItemForm(vm, draft, list, onSave = {
            if (draft.times.isNotEmpty() && Build.VERSION.SDK_INT >= 33 && !Reminders.notificationsAllowed(context)) {
                askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            vm.save()
        })
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.navigationBarsPadding().padding(horizontal = Spacing.s4, vertical = Spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).shadow(10.dp, shape).background(colors.surface).padding(6.dp).selectableGroup()) {
            for (item in Tab.entries) {
                val active = item == tab
                Column(
                    Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(19.dp))
                        .background(if (active) colors.greenPale else Color.Transparent)
                        .selectable(active, role = Role.Tab) { onTab(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    val color = if (active) colors.ink else colors.text2
                    Icon(item.icon.path, size = 21.dp, color = color)
                    Text(item.label, style = AppTheme.typography.foot, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = color, maxLines = 1)
                }
            }
        }
        Box(
            Modifier.width(64.dp).height(68.dp).shadow(10.dp, shape).background(colors.green)
                .clickable(role = Role.Button, onClick = onAdd).semantics { contentDescription = "Tambah habit atau task" },
            contentAlignment = Alignment.Center,
        ) { Icon(AppIcon.Plus.path, size = 26.dp, color = colors.actionInk, stroke = 2.6f) }
    }
}

/** Room below a page so its last row can scroll clear of [BottomBar]. */
val BottomRoom = 120.dp

@Composable
fun PageHeader(title: String, subtitle: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.typography.title.copy(fontSize = AppTheme.typography.title.fontSize * 1.18f, lineHeight = AppTheme.typography.title.lineHeight * 1.18f), fontWeight = FontWeight.ExtraBold, color = AppTheme.colors.ink)
            Text(subtitle, style = AppTheme.typography.sub, color = AppTheme.colors.text2)
        }
        action()
    }
}
