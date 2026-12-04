package com.raccoon.plushie

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.focus.FocusLog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val FOCUS = Color(0xFF39D98A)
private val SCROLL = Color(0xFFFF8A65)
private val MUTED = Color(0xFF9BB5A8)

/** Bars for focus minutes, with an optional line for restricted-app minutes on the same scale. */
@Composable
fun FocusBarChart(focus: List<Int>, labels: List<String>, scroll: List<Int>? = null) {
    val maxVal = ((focus + (scroll ?: emptyList())).maxOrNull() ?: 0).coerceAtLeast(10).toFloat()
    Column {
        Canvas(
            modifier = Modifier.fillMaxWidth().height(130.dp)
                .background(Color(0xFF0E1613), RoundedCornerShape(10.dp)).padding(10.dp)
        ) {
            if (focus.isEmpty()) return@Canvas
            val slot = size.width / focus.size
            val barW = slot * 0.56f
            focus.forEachIndexed { i, v ->
                val h = size.height * (v / maxVal)
                drawRoundRect(
                    color = if (i == focus.lastIndex) FOCUS else FOCUS.copy(alpha = 0.55f),
                    topLeft = Offset(i * slot + (slot - barW) / 2, size.height - h),
                    size = Size(barW, h.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            if (scroll != null && scroll.size == focus.size && scroll.size > 1) {
                val path = Path()
                scroll.forEachIndexed { i, v ->
                    val x = i * slot + slot / 2
                    val y = size.height - size.height * (v / maxVal)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(SCROLL, radius = 4f, center = Offset(x, y))
                }
                drawPath(path, SCROLL, style = Stroke(width = 3f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            labels.forEach { l ->
                Text(l, color = MUTED, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color(0xFFEAF3EE), fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
        Text(label, color = MUTED, fontSize = 9.sp, maxLines = 1)
    }
}

/** Focus time: totals, and a Day / Week / Month / Year chart (Day also shows app time for comparison). */
@Composable
fun FocusStatsCard(state: PlushieState) {
    var period by remember { mutableStateOf("Day") }
    val t = FocusLog.totals(state)
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Focus time", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), fontSize = 15.sp)
            Row(modifier = Modifier.fillMaxWidth()) {
                Stat("Today", FocusLog.label(t.today), Modifier.weight(1f))
                Stat("This week", FocusLog.label(t.week), Modifier.weight(1f))
                Stat("Avg / day", FocusLog.label(t.avg7), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                val best = t.bestDayKey?.let {
                    runCatching {
                        val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(it)
                        SimpleDateFormat("d MMM", Locale.getDefault()).format(d!!)
                    }.getOrNull()
                }
                Stat("Best day" + (best?.let { " ($it)" } ?: ""), FocusLog.label(t.bestDay), Modifier.weight(1f))
                Stat("All time", FocusLog.label(t.totalMinutes), Modifier.weight(1f))
                Stat("Blocks", "${t.blocksTotal}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Day", "Week", "Month", "Year").forEach { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p, maxLines = 1) })
                }
            }
            when (period) {
                "Week" -> FocusBarChart(FocusLog.lastWeeks(state, 8), List(8) { if (it == 7) "now" else "-${7 - it}w" })
                "Month" -> FocusBarChart(FocusLog.lastMonths(state, 12), FocusLog.lastMonthLabels(12))
                "Year" -> {
                    val (yearLabels, yearMinutes) = FocusLog.years(state).unzip()
                    FocusBarChart(yearMinutes, yearLabels)
                }
                else -> {
                    val scroll = state.reelsDaySeries.takeLast(7).let { if (it.size == 7) it else List(7 - it.size) { 0 } + it }
                    FocusBarChart(FocusLog.lastDays(state, 7), FocusLog.lastDayLabels(7), scroll)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(10.dp).height(10.dp).background(FOCUS, RoundedCornerShape(2.dp)))
                        Text(" focus   ", color = MUTED, fontSize = 10.sp)
                        Box(Modifier.width(10.dp).height(3.dp).background(SCROLL))
                        Text(" Instagram + YouTube (minutes)", color = MUTED, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

/** This month's calendar: each day shaded by focus minutes; tap a day for its blocks, minutes and FP. */
@Composable
fun FocusCalendarCard(state: PlushieState) {
    val cal = Calendar.getInstance()
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
    val maxDay = (1..daysInMonth).maxOfOrNull { state.focusByDay["$monthPrefix-${"%02d".format(it)}"] ?: 0 }?.coerceAtLeast(30) ?: 30
    var picked by remember { mutableStateOf<Int?>(null) }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (state.focusStreakDays > 0) "Focus streak • ${state.focusStreakDays} day${if (state.focusStreakDays == 1) "" else "s"}" else "Focus streak • start today",
                    color = Color(0xFFE5B54B), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1
                )
                Text(SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time), color = FOCUS, fontSize = 12.sp, maxLines = 1)
            }
            for (week in 0 until (daysInMonth + 6) / 7) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (d in 1..7) {
                        val dayNum = week * 7 + d
                        if (dayNum > daysInMonth) {
                            Spacer(Modifier.weight(1f))
                            continue
                        }
                        val mins = state.focusByDay["$monthPrefix-${"%02d".format(dayNum)}"] ?: 0
                        val active = mins > 0 || dayNum in state.activeCalendarDays
                        val heat = if (mins > 0) (0.25f + 0.75f * (mins.toFloat() / maxDay)).coerceAtMost(1f) else 0f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(if (heat > 0f) FOCUS.copy(alpha = heat * 0.55f) else if (active) Color(0xFF1F4030) else Color(0xFF0E1613), RoundedCornerShape(6.dp))
                                .border(1.dp, if (dayNum == today) Color(0xFFE5B54B) else Color(0xFF22332B), RoundedCornerShape(6.dp))
                                .clickable(enabled = dayNum <= today) { picked = dayNum },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$dayNum", color = if (active) Color(0xFFEAF3EE) else Color(0xFF7D9389), fontSize = 10.sp,
                                    fontWeight = if (active || dayNum == today) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                                if (mins > 0) Text(if (mins >= 60) "${mins / 60}h" else "${mins}m", color = Color(0xFFDDF5E8), fontSize = 8.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            Text("Tap a day to see it. Darker green = more focus.", color = Color(0xFF7D9389), fontSize = 10.sp)
        }
    }

    picked?.let { d ->
        val key = "$monthPrefix-${"%02d".format(d)}"
        val mins = state.focusByDay[key] ?: 0
        val blocks = state.focusBlocksByDay[key] ?: 0
        val fp = state.focusFpByDay[key] ?: 0
        val title = runCatching {
            SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(key)!!)
        }.getOrDefault(key)
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text(title) },
            text = {
                Text(
                    if (mins == 0 && blocks == 0) "No focus logged on this day."
                    else "Focus: ${FocusLog.label(mins)}\nBlocks finished: $blocks\nFP from focus: $fp"
                )
            },
            confirmButton = { TextButton(onClick = { picked = null }) { Text("OK") } }
        )
    }
}
