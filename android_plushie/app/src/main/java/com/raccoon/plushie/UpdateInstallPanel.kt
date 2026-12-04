package com.raccoon.plushie

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raccoon.plushie.update.AppUpdate
import com.raccoon.plushie.update.UpdateInstaller
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private sealed class UpdStep {
    object Idle : UpdStep()
    class Downloading(val pct: Int) : UpdStep()
    class NeedPermission(val file: File) : UpdStep()
    class Ready(val file: File) : UpdStep()
    class Failed(val message: String) : UpdStep()
}

/** Download inside the app with a progress bar, then one tap to install. */
@Composable
fun UpdateInstallPanel(update: AppUpdate) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember(update.versionCode) { mutableStateOf<UpdStep>(UpdStep.Idle) }

    fun installOrAsk(file: File) {
        if (UpdateInstaller.canInstall(ctx)) {
            step = UpdStep.Ready(file)
            runCatching { UpdateInstaller.install(ctx, file) }
                .onFailure { step = UpdStep.Failed("Couldn't open the installer.") }
        } else {
            step = UpdStep.NeedPermission(file)
        }
    }

    // Back from "Install unknown apps" settings: carry on by itself once it's allowed
    val waiting = step as? UpdStep.NeedPermission
    LaunchedEffect(waiting) {
        if (waiting == null) return@LaunchedEffect
        while (!UpdateInstaller.canInstall(ctx)) delay(800L)
        installOrAsk(waiting.file)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (val s = step) {
            is UpdStep.Idle -> {
                Text("Downloads inside the app, then Android asks \"Update this app?\". Your progress stays.", color = Color(0xFF9BB5A8), fontSize = 11.sp)
                Button(onClick = {
                    step = UpdStep.Downloading(0)
                    scope.launch {
                        try {
                            val file = UpdateInstaller.download(ctx, update.apkUrl, update.versionName) { pct ->
                                step = UpdStep.Downloading(pct)
                            }
                            val problem = UpdateInstaller.verify(ctx, file)
                            if (problem != null) { file.delete(); step = UpdStep.Failed(problem) } else installOrAsk(file)
                        } catch (e: Exception) {
                            step = UpdStep.Failed("Download stopped. Check your internet and try again.")
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Download & install", maxLines = 1) }
            }
            is UpdStep.Downloading -> {
                if (s.pct >= 0) {
                    LinearProgressIndicator(progress = { s.pct / 100f }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF39D98A))
                    Text("Downloading… ${s.pct}%", color = Color(0xFFEAF3EE), fontSize = 12.sp)
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFF39D98A))
                    Text("Downloading…", color = Color(0xFFEAF3EE), fontSize = 12.sp)
                }
            }
            is UpdStep.NeedPermission -> {
                Text("One-time step: let u got this!!! install its own updates. Turn on \"Allow from this source\", then come back.", color = Color(0xFFE5B54B), fontSize = 12.sp)
                Button(onClick = { UpdateInstaller.openInstallPermission(ctx) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Allow installs from this app", maxLines = 1)
                }
            }
            is UpdStep.Ready -> {
                Text("Downloaded. Tap Update on Android's screen.", color = Color(0xFF39D98A), fontSize = 12.sp)
                TextButton(onClick = { installOrAsk(s.file) }, modifier = Modifier.fillMaxWidth()) { Text("Open the installer again", maxLines = 1) }
            }
            is UpdStep.Failed -> {
                Text(s.message, color = Color(0xFFFF8A80), fontSize = 12.sp)
                Button(onClick = { step = UpdStep.Idle }, modifier = Modifier.fillMaxWidth()) { Text("Try again", maxLines = 1) }
            }
        }
        TextButton(onClick = {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("u got this!!! update", update.apkUrl))
            Toast.makeText(ctx, "Link copied. Paste it into Chrome's address bar.", Toast.LENGTH_LONG).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("Trouble? Copy the download link", maxLines = 1, fontSize = 11.sp) }
    }
}
