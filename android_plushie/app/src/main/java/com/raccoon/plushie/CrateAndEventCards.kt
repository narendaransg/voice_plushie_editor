package com.raccoon.plushie

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raccoon.plushie.crate.Loot
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.event.OutbreakOps
import com.raccoon.plushie.focus.Countdown
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun resId(context: Context, name: String): Int =
    context.resources.getIdentifier(name, "drawable", context.packageName)

/** The images one crate uses, in animation order. Missing images fall back to [fallback]. */
class CrateFrames(
    val idle: List<String>,
    val shake: List<String>,
    val unlock: String,
    val open: List<String>,
    val empty: String,
    val fallback: String = "prop_mystery_box"
)

val DAILY_CRATE = CrateFrames(
    idle = listOf("crate_idle_01", "crate_idle_02"),
    shake = listOf("crate_shake_01", "crate_shake_02"),
    unlock = "crate_unlock_01",
    open = listOf("crate_open_01", "crate_open_02"),
    empty = "crate_open_empty"
)

val EVENT_CRATE = CrateFrames(
    idle = listOf("event_crate_idle"),
    shake = listOf("event_crate_idle"),
    unlock = "event_crate_idle",
    open = listOf("event_crate_open"),
    empty = "event_crate_open",
    fallback = "event_crate_idle"
)

private enum class CratePhase { IDLE, OPENING, OPENED }

/**
 * A crate that opens with an animation: idle glow, shakes, latches, lid bursts, then the reward
 * is revealed over its rarity glow. [onOpen] rolls and applies the reward (null = nothing to open).
 */
@Composable
fun AnimatedCrateCard(
    title: String,
    readyLine: String,
    waitLine: String,
    ready: Boolean,
    frames: CrateFrames,
    accent: Color,
    onOpen: () -> Loot?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phase by remember(ready) { mutableStateOf(if (ready) CratePhase.IDLE else CratePhase.OPENED) }
    var frame by remember { mutableStateOf(if (ready) frames.idle.first() else frames.empty) }
    var tilt by remember { mutableStateOf(0f) }
    var lift by remember { mutableStateOf(0f) }
    var revealed by remember { mutableStateOf<Loot?>(null) }
    var idleTick by remember { mutableIntStateOf(0) }

    // Idle breathing glow while it waits to be opened
    LaunchedEffect(phase) {
        while (phase == CratePhase.IDLE) {
            frame = frames.idle[idleTick % frames.idle.size]
            idleTick++
            delay(800L)
        }
        if (phase == CratePhase.OPENED && revealed == null) frame = frames.empty
    }

    fun startOpening() {
        if (phase != CratePhase.IDLE) return
        phase = CratePhase.OPENING
        scope.launch {
            repeat(3) { i ->
                frame = frames.shake[i % frames.shake.size]; tilt = -6f; lift = 0f; delay(110L)
                frame = frames.shake[(i + 1) % frames.shake.size]; tilt = 6f; lift = -6f; delay(110L)
            }
            tilt = 0f; lift = 0f
            frame = frames.unlock; delay(320L)
            frames.open.forEach { frame = it; delay(260L) }
            val loot = onOpen()
            revealed = loot
            phase = CratePhase.OPENED
            if (loot == null) frame = frames.empty
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val id = resId(context, frame).takeIf { it != 0 } ?: resId(context, frames.fallback)
            if (id != 0) {
                Image(
                    painter = painterResource(id),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(76.dp)
                        .graphicsLayer { rotationZ = tilt; translationY = lift }
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = accent, fontSize = 13.sp, maxLines = 1)
                Text(
                    text = when (phase) {
                        CratePhase.IDLE -> readyLine
                        CratePhase.OPENING -> "Unsealing…"
                        CratePhase.OPENED -> waitLine
                    },
                    color = Color(0xFFB5C7BE),
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
            Button(onClick = { startOpening() }, enabled = phase == CratePhase.IDLE) {
                Text(if (phase == CratePhase.OPENED) "Opened" else "Open", maxLines = 1)
            }
        }
    }

    revealed?.let { loot -> RewardRevealDialog(loot) { revealed = null; frame = frames.empty } }
}

/** The reward rising over its rarity glow. */
@Composable
fun RewardRevealDialog(loot: Loot, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val spin = rememberInfiniteTransition(label = "glow")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "angle")
    val pulse by spin.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    val rarityColor = Color(loot.rarity.color)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF101814),
        title = {
            Text(
                loot.rarity.label.uppercase(),
                color = rarityColor,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
                    val glow = resId(context, loot.rarity.glow)
                    if (glow != 0) {
                        Image(
                            painter = painterResource(glow),
                            contentDescription = null,
                            modifier = Modifier.size(200.dp).graphicsLayer { rotationZ = angle; scaleX = pulse; scaleY = pulse }
                        )
                    }
                    val icon = resId(context, loot.icon)
                    if (icon != 0) {
                        Image(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(96.dp))
                    }
                }
                Text(loot.title, color = Color(0xFFEAF3EE), fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Collect") } }
    )
}

/**
 * Home banner for the weekly Outbreak Ops day: live = banner art, buffs, progress and the supply
 * drop; otherwise a one-line teaser with a hint of when the next op comes.
 */
@Composable
fun OutbreakOpsCard(state: PlushieState, salt: Long, nowMs: Long, onOpenDrop: () -> Loot?) {
    val context = LocalContext.current
    val live = OutbreakOps.isLive(nowMs, salt)
    if (!live) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A1E))) {
            Text(
                text = "OUTBREAK OPS · " + if (OutbreakOps.doneThisWeek(nowMs, salt)) "this week's op is over. Next one comes next week." else "a surprise op is coming this week. Stay ready.",
                color = Color(0xFF7FB9B0),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            )
        }
        return
    }
    val blocks = OutbreakOps.blocksToday(state).coerceAtMost(OutbreakOps.BADGE_BLOCKS)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1418))) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val banner = resId(context, "bg_event_banner")
                if (banner != 0) {
                    Image(
                        painter = painterResource(banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(OutbreakOps.NAME, color = Color(0xFFFFB547), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("LIVE · ends in ${Countdown.label(OutbreakOps.msLeft(nowMs, salt))}", color = Color(0xFF7FE0D0), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Blocks today: $blocks / ${OutbreakOps.BADGE_BLOCKS} for the badge" +
                            if (state.eventBadges > 0) " · badges: ${state.eventBadges}" else "",
                        color = Color(0xFFEAF3EE),
                        fontSize = 11.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("buff_fp_boost" to "1.5× FP", "buff_herb_rush" to "+1 herb / block", "buff_shield_ops" to "Beacon in drop").forEach { (icon, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        val r = resId(context, icon)
                        if (r != 0) Image(painter = painterResource(r), contentDescription = null, modifier = Modifier.size(26.dp))
                        Text(" $label", color = Color(0xFFB5C7BE), fontSize = 10.sp, maxLines = 2)
                    }
                }
            }
        }
        val dropReady = state.eventDropDayKey != OutbreakOps.todayKey()
        AnimatedCrateCard(
            title = "Supply drop",
            readyLine = "Better odds than the daily crate, plus a Scout Beacon.",
            waitLine = "Claimed. The next drop lands with the next op.",
            ready = dropReady,
            frames = EVENT_CRATE,
            accent = Color(0xFFFFB547),
            onOpen = onOpenDrop
        )
    }
}

/** "Next crate in 5h 12m". */
fun crateWaitLine(lastTitle: String, nowMs: Long): String {
    val next = "Next crate in " + Countdown.label(Countdown.msUntilMidnight(nowMs))
    return if (lastTitle.isNotBlank()) "Got: $lastTitle · $next" else next
}
