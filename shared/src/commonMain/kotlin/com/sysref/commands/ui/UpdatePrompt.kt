package com.sysref.commands.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.update_available
import com.sysref.commands.resources.update_close
import com.sysref.commands.resources.update_downloading
import com.sysref.commands.resources.update_failed
import com.sysref.commands.resources.update_installed_version
import com.sysref.commands.resources.update_later
import com.sysref.commands.resources.update_no_notes
import com.sysref.commands.resources.update_now
import com.sysref.commands.resources.update_open_page
import com.sysref.commands.resources.update_permission
import com.sysref.commands.resources.update_started
import com.sysref.commands.resources.update_cancel
import com.sysref.commands.resources.update_check
import com.sysref.commands.resources.update_check_failed
import com.sysref.commands.resources.update_checking
import com.sysref.commands.resources.update_latest
import com.sysref.commands.resources.update_latest_unknown
import com.sysref.commands.update.AppUpdater
import com.sysref.commands.update.InstallResult
import com.sysref.commands.update.ReleaseInfo
import com.sysref.commands.update.UpdateLogic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private sealed interface UpdatePhase {
    data object Offer : UpdatePhase
    data class Downloading(val done: Long, val total: Long) : UpdatePhase
    data class Message(val text: String, val failed: Boolean) : UpdatePhase
}

/** On start: asks GitHub for a newer release and offers to download and install it. */
@Composable
fun UpdatePrompt(updater: AppUpdater?) {
    if (updater == null) return
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    LaunchedEffect(updater) {
        release = runCatching { UpdateLogic.check(updater) }.getOrNull()
    }
    release?.let { UpdateDialog(updater, it, onClose = { release = null }) }
}

@Composable
internal fun UpdateDialog(updater: AppUpdater, release: ReleaseInfo, onClose: () -> Unit, initial: Any? = null) {
    var phase by remember { mutableStateOf((initial as? UpdatePhase) ?: UpdatePhase.Offer) }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val permissionText = stringResource(Res.string.update_permission)
    val startedText = stringResource(Res.string.update_started)
    val failedText = stringResource(Res.string.update_failed)

    fun start() {
        val asset = UpdateLogic.pickAsset(release.assets, updater.target)
        if (asset == null) {
            updater.openUrl(release.pageUrl.ifBlank { com.sysref.commands.update.RELEASES_PAGE })
            onClose()
            return
        }
        phase = UpdatePhase.Downloading(0, asset.size)
        job = scope.launch {
            phase = try {
                val path = updater.download(asset) { done, total -> phase = UpdatePhase.Downloading(done, total) }
                when (val r = updater.install(path)) {
                    InstallResult.Started -> UpdatePhase.Message(startedText, failed = false)
                    InstallResult.NeedsPermission -> UpdatePhase.Message(permissionText, failed = false)
                    is InstallResult.Failed -> UpdatePhase.Message("$failedText: ${r.message}", failed = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UpdatePhase.Message("$failedText: ${e.message ?: e::class.simpleName}", failed = true)
            }
        }
    }

    val dismiss = {
        if (phase !is UpdatePhase.Downloading) onClose()
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(TermPanel)
                .border(1.dp, Amber)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(Res.string.update_available, release.version), color = Amber, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            when (val p = phase) {
                UpdatePhase.Offer -> {
                    Text(stringResource(Res.string.update_installed_version, updater.currentVersion.orEmpty()), color = PhosphorDim, fontFamily = Mono, fontSize = 12.sp)
                    Text(
                        text = UpdateLogic.notesText(release.notes).ifBlank { stringResource(Res.string.update_no_notes) },
                        color = PhosphorSoft,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .background(TermBg)
                            .border(1.dp, Line)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UpdateKey(stringResource(Res.string.update_now), primary = true) { start() }
                        UpdateKey(stringResource(Res.string.update_later), primary = false, onClick = onClose)
                    }
                }
                is UpdatePhase.Downloading -> {
                    val kb = p.done / 1024
                    val totalKb = p.total / 1024
                    Text(
                        stringResource(Res.string.update_downloading) + if (p.total > 0) " $kb / $totalKb KB" else " $kb KB",
                        color = Phosphor, fontFamily = Mono, fontSize = 13.sp,
                    )
                    if (p.total > 0) {
                        LinearProgressIndicator(progress = { (p.done.toFloat() / p.total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Amber, trackColor = Line)
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Amber, trackColor = Line)
                    }
                    UpdateKey(stringResource(Res.string.update_cancel), primary = false) { job?.cancel(); onClose() }
                }
                is UpdatePhase.Message -> {
                    Text(p.text, color = if (p.failed) Danger else Phosphor, fontFamily = Mono, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (p.failed) {
                            UpdateKey(stringResource(Res.string.update_open_page), primary = true) {
                                updater.openUrl(release.pageUrl.ifBlank { com.sysref.commands.update.RELEASES_PAGE }); onClose()
                            }
                        }
                        UpdateKey(stringResource(Res.string.update_close), primary = !p.failed, onClick = onClose)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateKey(label: String, primary: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (primary) Color.Black else Phosphor,
        fontFamily = Mono,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .background(if (primary) Amber else Color.Transparent)
            .border(1.dp, if (primary) Amber else PhosphorDim)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

private sealed interface ManualState {
    data object Idle : ManualState
    data object Checking : ManualState
    data class Latest(val version: String) : ManualState
    data class Failed(val message: String) : ManualState
}

/**
 * Entry "> Проверить обновления" with the installed version, for the bottom of the platform list.
 * Only built when an updater exists (GitHub builds and desktop); the F-Droid build passes null.
 */
@Composable
internal fun UpdateCheckEntry(updater: AppUpdater) {
    var state by remember { mutableStateOf<ManualState>(ManualState.Idle) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    val scope = rememberCoroutineScope()
    val installed = updater.currentVersion

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = state != ManualState.Checking) {
                state = ManualState.Checking
                scope.launch {
                    try {
                        val found = UpdateLogic.check(updater, force = true)
                        if (found != null) {
                            release = found
                            state = ManualState.Idle
                        } else {
                            state = ManualState.Latest(updater.currentVersion.orEmpty())
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        state = ManualState.Failed(e.message ?: e::class.simpleName.orEmpty())
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .heightIn(min = 48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "> ${stringResource(Res.string.update_check)}",
                color = Phosphor,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            if (installed != null) {
                Text("v$installed", color = Amber, fontFamily = Mono, fontSize = 13.sp)
            }
        }
        val (status, color) = when (val s = state) {
            ManualState.Idle -> null to PhosphorMuted
            ManualState.Checking -> stringResource(Res.string.update_checking) to PhosphorMuted
            is ManualState.Latest ->
                (if (s.version.isBlank()) stringResource(Res.string.update_latest_unknown)
                else stringResource(Res.string.update_latest, s.version)) to Phosphor
            is ManualState.Failed -> stringResource(Res.string.update_check_failed, s.message) to Danger
        }
        if (status != null) {
            Text(status, color = color, fontFamily = Mono, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, top = 2.dp))
        }
    }
    Rule()

    release?.let { UpdateDialog(updater, it, onClose = { release = null }) }
}
