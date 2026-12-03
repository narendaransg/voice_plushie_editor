package com.raccoon.plushie

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import com.raccoon.plushie.nav.DeepLinks
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.raccoon.plushie.alarm.TaskAlarmScheduler
import com.raccoon.plushie.alarm.TimePickers
import com.raccoon.plushie.data.SaveRoomBackup
import com.raccoon.plushie.music.MusicDeck
import com.raccoon.plushie.music.NowPlaying
import com.raccoon.plushie.reels.ReelsCounter
import com.raccoon.plushie.audio.SaveRoomSoundEffects
import com.raccoon.plushie.care.AxolotlCareService
import com.raccoon.plushie.data.Biome
import com.raccoon.plushie.data.BotanicalCatalog
import com.raccoon.plushie.data.CompletedEventRecord
import com.raccoon.plushie.data.DarkChocTier
import com.raccoon.plushie.data.ForestPlot
import com.raccoon.plushie.data.HabitatCatalog
import com.raccoon.plushie.data.HabitatSpec
import com.raccoon.plushie.data.LevelPropCatalog
import com.raccoon.plushie.data.PetSpec
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.data.PlushieStorage
import com.raccoon.plushie.data.ProgressionCatalog
import com.raccoon.plushie.data.ReRewardCatalog
import com.raccoon.plushie.data.ReRewardItem
import com.raccoon.plushie.data.RewardPropSpec
import com.raccoon.plushie.data.SanctuaryMode
import com.raccoon.plushie.data.TodoItem
import com.raccoon.plushie.data.TreeSpecies
import com.raccoon.plushie.data.defaultNineGardenPlots
import com.raccoon.plushie.overlay.LeonOverlayService
import com.raccoon.plushie.poster.RemotePosterRepository
import com.raccoon.plushie.poster.SaveRoomPoster
import com.raccoon.plushie.sensors.SensorRig
import com.raccoon.plushie.service.ContainmentService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// TEMP_TEST_FEATURE: Set ENABLE_QA_LAB = false and strip QA lab blocks once testing completes
private const val ENABLE_QA_LAB = true

private enum class AppSection(val title: String) {
    HOME("Save Room"),
    TASKS("Tasks"),
    CALENDAR("Calendar"),
    CHALLENGES("Challenges"),
    SANCTUARY("Pet & Forest"),
    MARKETPLACE("Marketplace"),
    RE_VAULT("RE Rewards"),
    MOTIVATION("Motivation"),
    LEVELS("30-Lv Loop"),
    REELS_FRIENDS("Reels & Stats"),
    HISTORY("History"),
    SETTINGS("Settings & Perms"),
    LAB("QA Test Lab")
}

/** Short labels for the sub-tab pills inside a bottom tab. */
private val AppSection.shortLabel: String
    get() = when (this) {
        AppSection.HOME -> "Save Room"
        AppSection.TASKS -> "Tasks"
        AppSection.CALENDAR -> "Calendar"
        AppSection.CHALLENGES -> "Challenges"
        AppSection.SANCTUARY -> "Pets & Garden"
        AppSection.RE_VAULT -> "Vault"
        AppSection.MARKETPLACE -> "Shop"
        AppSection.LEVELS -> "30-Lv Loop"
        AppSection.HISTORY -> "History"
        AppSection.MOTIVATION -> "Motivation"
        AppSection.REELS_FRIENDS -> "Stats"
        AppSection.SETTINGS -> "Settings"
        AppSection.LAB -> "QA Lab"
    }

/** Four bottom tabs, one job each. Every existing screen keeps working underneath. */
private enum class MainTab(val label: String, val icon: ImageVector, val sections: List<AppSection>) {
    SAVE_ROOM("Save Room", Icons.Default.Home, listOf(AppSection.HOME)),
    SANCTUARY("Sanctuary", Icons.Default.Favorite, listOf(AppSection.SANCTUARY, AppSection.RE_VAULT, AppSection.MARKETPLACE)),
    ATTACHE("Attaché", Icons.Default.DateRange, listOf(AppSection.TASKS, AppSection.CALENDAR, AppSection.CHALLENGES)),
    COMMS("Comms", Icons.Default.Notifications, listOf(AppSection.MOTIVATION, AppSection.REELS_FRIENDS, AppSection.LEVELS, AppSection.HISTORY, AppSection.SETTINGS, AppSection.LAB));

    fun visibleSections(): List<AppSection> =
        if (ENABLE_QA_LAB) sections else sections.filterNot { it == AppSection.LAB }
}

private fun tabOf(section: AppSection): MainTab =
    MainTab.entries.first { section in it.sections }

private val SaveRoomDarkScheme = darkColorScheme(
    primary = Color(0xFF39D98A),
    onPrimary = Color(0xFF07130D),
    secondary = Color(0xFFE5B54B),
    onSecondary = Color(0xFF1A1404),
    background = Color(0xFF0B100E),
    onBackground = Color(0xFFEAF3EE),
    surface = Color(0xFF131C18),
    onSurface = Color(0xFFEAF3EE),
    surfaceVariant = Color(0xFF1C2822),
    onSurfaceVariant = Color(0xFFB5C7BE),
    error = Color(0xFFFF5C6C)
)

class MainActivity : ComponentActivity() {
    // Section name (and optional feature) asked for by a notification or poster
    private val deepLinkTarget = mutableStateOf<Pair<String, String?>?>(null)
    // Gate pass: ask for the passcode again when returning after more than 60 s away
    private val lockRequests = mutableIntStateOf(0)
    private var stoppedAtMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readDeepLink(intent)
        setContent {
            MaterialTheme(colorScheme = SaveRoomDarkScheme) {
                SaveRoomApp(
                    deepLink = deepLinkTarget.value,
                    onDeepLinkHandled = { deepLinkTarget.value = null },
                    lockRequests = lockRequests.intValue
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAtMs = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAtMs != 0L && System.currentTimeMillis() - stoppedAtMs > 60_000L) {
            lockRequests.intValue += 1
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readDeepLink(intent)
    }

    private fun readDeepLink(intent: Intent?) {
        val target = intent?.getStringExtra(DeepLinks.EXTRA_TARGET_SECTION) ?: return
        deepLinkTarget.value = target to intent.getStringExtra(DeepLinks.EXTRA_HIGHLIGHT_FEATURE)
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    return runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return@runCatching false
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        if (mode == AppOpsManager.MODE_ALLOWED) return@runCatching true
        if (mode == AppOpsManager.MODE_DEFAULT) {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm?.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
            return@runCatching !stats.isNullOrEmpty()
        }
        false
    }.getOrDefault(false)
}

private fun nowTimeLabel(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

private fun todayDayOfMonth(): Int =
    Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceIn(1, 31)

@Composable
private fun drawableIdOrZero(context: Context, name: String): Int =
    context.resources.getIdentifier(name, "drawable", context.packageName)

/** Evo frames from [code] down to 01, so a pet missing a late frame shows its nearest older one, not the baby. */
private fun evoFallback(prefix: String, code: Int): List<String> =
    (code.coerceAtMost(9) downTo 1).map { "${prefix}_evo_${it.toString().padStart(2, '0')}" }

@Composable
private fun PetSpriteFrame(
    petPrefix: String,
    stage: Int,
    moodHappy: Boolean,
    breach: Boolean,
    roaming: Boolean,
    cheering: Boolean = false,
    animTick: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val safeStage = stage.coerceIn(1, 3)

    val candidates = remember(petPrefix, safeStage, moodHappy, breach, roaming, cheering, animTick) {
        if (breach) {
            listOf(
                "${petPrefix}_breach_${((animTick % 3) + 1).toString().padStart(2, '0')}",
                "${petPrefix}_breach_01"
            )
        } else if (cheering) {
            val shortName = petPrefix.substringAfterLast("_")
            val cheerFrame = ((animTick % 3) + 1).toString().padStart(2, '0')
            val evoCode = (((safeStage - 1) * 3) + 2).coerceIn(1, 9)
            listOf(
                "sheet_${shortName}_cheer_${cheerFrame}",
                "sheet_axolotl_cheer_${cheerFrame}"
            ) + evoFallback(petPrefix, evoCode)
        } else {
            val ageSliceStart = ((safeStage - 1) * 2) + 1
            val frameCode = (ageSliceStart + (animTick % 2)).toString().padStart(2, '0')
            val evoCode = (((safeStage - 1) * 3) + (if (moodHappy) 2 else 1)).coerceIn(1, 9)

            if (roaming) {
                listOf(
                    "${petPrefix}_swim_${frameCode}",
                    "${petPrefix}_move_${frameCode}"
                ) + evoFallback(petPrefix, evoCode)
            } else {
                listOf("${petPrefix}_evo_${evoCode.toString().padStart(2, '0')}", "${petPrefix}_move_${frameCode}") +
                    evoFallback(petPrefix, evoCode - 1)
            }
        }
    }

    val resId = candidates.firstNotNullOfOrNull { name ->
        drawableIdOrZero(context, name).takeIf { it != 0 }
    } ?: 0

    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF1D2C25), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (breach) "BREACH" else "St.$safeStage",
                color = if (breach) Color(0xFFFF5C6C) else Color(0xFF39D98A),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TreeSpriteFrame(
    plot: ForestPlot,
    breach: Boolean,
    animTick: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sp = plot.species
    if (sp == null) {
        Box(
            modifier = modifier.background(Color(0xFF16211C), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Empty Slot", color = Color(0xFF7D9389), fontSize = 11.sp, maxLines = 1, softWrap = false)
        }
        return
    }
    val prefix = sp.prefix
    val safeStage = plot.stage.coerceIn(1, 4)

    // Youngest sapling is strictly mapped to _growth_01 and _anim_01/_anim_02
    val candidates = remember(prefix, safeStage, breach, animTick) {
        if (breach) {
            listOf(
                "${prefix}_breach_${((animTick % 3) + 1).toString().padStart(2, '0')}",
                "${prefix}_breach_01"
            )
        } else if (safeStage == 1) {
            val sproutAnim = ((animTick % 2) + 1).toString().padStart(2, '0')
            listOf(
                "${prefix}_growth_01",
                "${prefix}_anim_${sproutAnim}"
            )
        } else {
            val animNum = (((safeStage - 1) * 2).coerceAtMost(5) + (animTick % 2)).coerceIn(1, 6)
            listOf(
                "${prefix}_growth_${safeStage.toString().padStart(2, '0')}",
                "${prefix}_anim_${animNum.toString().padStart(2, '0')}",
                "${prefix}_growth_01"
            )
        }
    }
    val resId = candidates.firstNotNullOfOrNull { name ->
        drawableIdOrZero(context, name).takeIf { it != 0 }
    } ?: 0

    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF1A2A22), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("St.$safeStage", color = Color(0xFF39D98A), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun HabitatBackdrop(
    mode: SanctuaryMode,
    biome: Biome,
    activeHabitat: HabitatSpec,
    saveRoomBackdrop: Boolean,
    breach: Boolean,
    nightOps: Boolean,
    attachedProps: List<RewardPropSpec>,
    activePetId: String,
    activeSpeciesId: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resName = when {
        breach -> "bg_night_ops"
        mode == SanctuaryMode.FOREST -> if (saveRoomBackdrop || nightOps) "bg_forest_night_starlight" else "bg_forest_day_meadow"
        else -> activeHabitat.drawableName
    }
    val resId = drawableIdOrZero(context, resName)
    val borderCol = when {
        breach -> Color(0xFFFF5C6C)
        saveRoomBackdrop -> Color(0xFFE5B54B)
        else -> Color(0xFF283B32)
    }

    val matchingProps = remember(attachedProps, mode, activePetId, activeSpeciesId) {
        attachedProps.filter { p ->
            if (mode == SanctuaryMode.PET_ROOM) p.fitsPet(activePetId) else p.fitsSpecies(activeSpeciesId)
        }.take(4)
    }

    Box(
        modifier = modifier
            .background(Color(0xFF0E1613), RoundedCornerShape(14.dp))
            .border(if (breach || saveRoomBackdrop) 2.dp else 1.dp, borderCol, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (nightOps || breach) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (breach) Color(0x33FF2A40) else Color(0x2E070D0A))
            )
        }
        matchingProps.forEachIndexed { idx, prop ->
            val pRes = drawableIdOrZero(context, prop.drawableName)
            if (pRes != 0) {
                val align = when (idx) {
                    0 -> Alignment.BottomStart
                    1 -> Alignment.BottomEnd
                    2 -> Alignment.TopEnd
                    else -> Alignment.TopStart
                }
                Image(
                    painter = painterResource(pRes),
                    contentDescription = prop.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(align)
                        .padding(8.dp)
                        .size(30.dp)
                        .background(Color(0xA60E1613), RoundedCornerShape(6.dp))
                        .padding(3.dp)
                )
            }
        }
    }
}

@Composable
private fun TopResourceStrip(state: PlushieState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF101814))
            .border(1.dp, Color(0xFF1F2E27))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("FP ${state.focusPoints}", color = Color(0xFFE5B54B), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text("Herbs ${state.greenHerbsCount}", color = Color(0xFF39D98A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        Text("Sprays ${state.firstAidSpraysCount}", color = Color(0xFFFF7A88), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        Text("Ribbons ${state.inkRibbonsCount}", color = Color(0xFF93C5FD), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveRoomApp(
    deepLink: Pair<String, String?>? = null,
    onDeepLinkHandled: () -> Unit = {},
    lockRequests: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val soundEffects = remember { SaveRoomSoundEffects(context) }

    var state by remember { mutableStateOf(ReelsCounter.rollover(PlushieStorage.load(context))) }
    var reelsWatcherOn by remember { mutableStateOf(ReelsCounter.watcherEnabled(context)) }
    val visibleSections = remember {
        if (ENABLE_QA_LAB) AppSection.entries else AppSection.entries.filterNot { it == AppSection.LAB }
    }
    var section by remember { mutableStateOf(AppSection.HOME) }

    // Deep links: jump straight to the section a notification or poster asked for
    LaunchedEffect(deepLink) {
        val target = deepLink ?: return@LaunchedEffect
        AppSection.entries.firstOrNull { it.name == target.first }
            ?.takeIf { it != AppSection.LAB || ENABLE_QA_LAB }
            ?.let { section = it }
        when (target.second) {
            "cure" -> snackbarHostState.showSnackbar("Use a Green Herb on the breach banner to cure it.")
            "tasks" -> snackbarHostState.showSnackbar("Your task alarm — here's your list.")
            "pet" -> snackbarHostState.showSnackbar("Your pet is waiting in Pets & Garden.")
            "box" -> snackbarHostState.showSnackbar("Your Mystery Box is just below the timer.")
            "streak" -> snackbarHostState.showSnackbar("Pick 15 minutes and start — that keeps the streak.")
            "garden" -> snackbarHostState.showSnackbar("Switch to 3x3 Garden to sell the full harvest.")
            else -> {}
        }
        onDeepLinkHandled()
    }

    var timerRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    // Length the current block started from, so the reward matches what she chose.
    var sessionMinutes by remember { mutableIntStateOf(25) }
    LaunchedEffect(state.focusMinutes) {
        if (!timerRunning) {
            sessionMinutes = state.focusMinutes
            remainingSeconds = state.focusMinutes * 60
        }
    }
    var animTick by remember { mutableIntStateOf(0) }
    var newTaskTitle by remember { mutableStateOf("") }
    var passcodeDraft by remember { mutableStateOf("") }
    var lowLightNightOps by remember { mutableStateOf(false) }
    var inkStampVisible by remember { mutableStateOf(false) }
    var sensorStatus by remember { mutableStateOf("Sensors ready: hold face-down 1.5s to lock, tilt or shake") }
    var tiltRoll by remember { mutableFloatStateOf(0f) }
    var tiltPitch by remember { mutableFloatStateOf(0f) }
    var squeezeScale by remember { mutableFloatStateOf(1f) }
    var activePoster by remember { mutableStateOf<SaveRoomPoster?>(null) }

    var petNameDraft by remember(state.activePetId, state.petCustomNames) {
        val currentPet = ProgressionCatalog.allPets.firstOrNull { it.id == state.activePetId }
        mutableStateOf(currentPet?.let { state.petCustomNames[it.id].orEmpty() } ?: "")
    }

    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var usageGranted by remember { mutableStateOf(hasUsageAccess(context)) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    fun updateState(transform: (PlushieState) -> PlushieState) {
        val updated = transform(state)
        state = updated
        PlushieStorage.save(context, updated)
    }

    fun triggerInkRibbonLedger() {
        soundEffects.playTypewriterSave()
        inkStampVisible = true
        scope.launch {
            delay(1300L)
            inkStampVisible = false
        }
    }

    val backupExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            SaveRoomBackup.export(context, uri, state)
                .onSuccess {
                    updateState { it.copy(lastBackupAtMs = System.currentTimeMillis()) }
                    scope.launch { snackbarHostState.showSnackbar("Backup saved. Keep that file safe.") }
                }
                .onFailure { e -> scope.launch { snackbarHostState.showSnackbar("Backup failed: ${e.message}") } }
        }
    }
    val backupRestorer = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            SaveRoomBackup.restore(context, uri)
                .onSuccess { loaded ->
                    updateState { loaded }
                    scope.launch { snackbarHostState.showSnackbar("Progress restored from backup.") }
                }
                .onFailure { e -> scope.launch { snackbarHostState.showSnackbar("Restore failed: ${e.message}") } }
        }
    }

    val stravaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            triggerInkRibbonLedger()
            updateState { s ->
                s.copy(
                    stravaProofUri = uri.toString(),
                    levelOutdoorDone = true,
                    activeCalendarDays = s.activeCalendarDays + todayDayOfMonth()
                )
            }
            scope.launch { snackbarHostState.showSnackbar("Strava workout proof attached — outdoor step complete!") }
        }
    }

    fun syncContainmentLock(startFocus: Boolean) {
        val targets = ArrayList(
            (state.blockedPackages + listOf("com.instagram.android", "com.google.android.youtube"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        )
        updateState { it.copy(isTimerRunning = startFocus, timerModeBreak = false) }
        if (startFocus && !hasUsageAccess(context)) {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val intent = Intent(context, ContainmentService::class.java).apply {
            action = if (startFocus) ContainmentService.ACTION_START_LOCK else ContainmentService.ACTION_STOP_LOCK
            if (startFocus) putStringArrayListExtra(ContainmentService.EXTRA_BLOCKED_PKGS, targets)
        }
        context.startService(intent)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(usageGranted, overlayGranted) {
        if (usageGranted && overlayGranted) {
            runCatching {
                context.startService(
                    Intent(context, ContainmentService::class.java).apply {
                        action = ContainmentService.ACTION_START_LOCK
                        putStringArrayListExtra(
                            ContainmentService.EXTRA_BLOCKED_PKGS,
                            ArrayList((state.blockedPackages + listOf("com.instagram.android", "com.google.android.youtube")).distinct())
                        )
                    }
                )
            }
        }
    }

    LaunchedEffect(state.careAlertsEnabled, notifGranted) {
        if (state.careAlertsEnabled && notifGranted) {
            runCatching {
                context.startService(
                    Intent(context, AxolotlCareService::class.java).apply {
                        action = AxolotlCareService.ACTION_START_CARE
                    }
                )
            }
        }
    }

    fun cureBreachWithSupply(useSpray: Boolean) {
        val isBreach = state.breachAlertActive || state.breachActive
        if (!isBreach) return
        if (useSpray && state.firstAidSpraysCount > 0) {
            soundEffects.playHerbChime()
            TaskAlarmScheduler.cancelBreachNotification(context)
            updateState { s ->
                s.copy(
                    firstAidSpraysCount = (s.firstAidSpraysCount - 1).coerceAtLeast(0),
                    breachAlertActive = false,
                    breachActive = false,
                    infectedUntilMs = 0L,
                    axolotlHunger = (s.axolotlHunger + 20).coerceAtMost(100),
                    axolotlAffection = (s.axolotlAffection + 15).coerceAtMost(100)
                )
            }
            scope.launch { snackbarHostState.showSnackbar("First Aid Spray administered — care & feeding restored!") }
        } else if (!useSpray && state.greenHerbsCount > 0) {
            soundEffects.playHerbChime()
            TaskAlarmScheduler.cancelBreachNotification(context)
            updateState { s ->
                s.copy(
                    greenHerbsCount = (s.greenHerbsCount - 1).coerceAtLeast(0),
                    breachAlertActive = false,
                    breachActive = false,
                    infectedUntilMs = 0L,
                    axolotlAffection = (s.axolotlAffection + 10).coerceAtMost(100)
                )
            }
            scope.launch { snackbarHostState.showSnackbar("Green Herb applied — quarantine lifted!") }
        }
    }

    fun consumeDarkChoc(tier: DarkChocTier) {
        val count = state.darkChocInventory[tier.id] ?: 0
        if (count <= 0) return
        if (tier == DarkChocTier.CHOC_100) soundEffects.playRareChoc() else soundEffects.playHerbChime()
        if (tier == DarkChocTier.CHOC_99 || tier == DarkChocTier.CHOC_100) {
            TaskAlarmScheduler.cancelBreachNotification(context)
        }
        updateState { s ->
            val nextInv = s.darkChocInventory.toMutableMap().apply {
                val rem = (count - 1).coerceAtLeast(0)
                if (rem == 0) remove(tier.id) else put(tier.id, rem)
            }
            val selIdx = s.selectedGardenIndex.coerceIn(0, 8)
            val nextGrid = if (tier == DarkChocTier.CHOC_85) {
                s.gardenPlots9.mapIndexed { i, p ->
                    if (i == selIdx && p.species != null && p.stage < 4) p.copy(sessionsCompleted = p.sessionsCompleted + 2, stageOverride = null) else p
                }
            } else s.gardenPlots9

            s.copy(
                darkChocInventory = nextInv,
                focusPoints = s.focusPoints + when (tier) {
                    DarkChocTier.CHOC_70 -> 40
                    DarkChocTier.CHOC_99 -> 65
                    DarkChocTier.CHOC_100 -> 150
                    else -> 0
                },
                axolotlHunger = if (tier == DarkChocTier.CHOC_55) (s.axolotlHunger + 20).coerceAtMost(100) else s.axolotlHunger,
                axolotlAffection = if (tier == DarkChocTier.CHOC_55) (s.axolotlAffection + 15).coerceAtMost(100) else s.axolotlAffection,
                inkRibbonsCount = if (tier == DarkChocTier.CHOC_99) s.inkRibbonsCount + 1 else s.inkRibbonsCount,
                firstAidSpraysCount = if (tier == DarkChocTier.CHOC_100) s.firstAidSpraysCount + 1 else s.firstAidSpraysCount,
                focusStreakDays = if (tier == DarkChocTier.CHOC_100) s.focusStreakDays + 1 else s.focusStreakDays,
                breachAlertActive = if (tier == DarkChocTier.CHOC_99 || tier == DarkChocTier.CHOC_100) false else s.breachAlertActive,
                breachActive = if (tier == DarkChocTier.CHOC_99 || tier == DarkChocTier.CHOC_100) false else s.breachActive,
                gardenPlots9 = nextGrid,
                latestUnlockTip = "Consumed ${tier.title}: ${tier.buffText}"
            )
        }
        scope.launch { snackbarHostState.showSnackbar("Used ${tier.title}: ${tier.buffText}") }
    }

    val sensorRig = remember(context) {
        SensorRig(
            context = context,
            onShakeDetected = {
                squeezeScale = 0.84f
                animTick += 1
                soundEffects.playPetSqueeze()
                val breachNow = state.breachAlertActive || state.breachActive
                updateState { s ->
                    val bondGain = if (breachNow) 0 else if ("bandana" in s.attachedPropIds) 4 else 3
                    s.copy(
                        squeezeCount = s.squeezeCount + 1,
                        axolotlAffection = (s.axolotlAffection + bondGain).coerceIn(0, 100)
                    )
                }
                sensorStatus = "Shake — plushie squeezed & perked up!"
            },
            onFaceDownChanged = { faceDown ->
                if (faceDown && !timerRunning) {
                    timerRunning = true
                    syncContainmentLock(true)
                    triggerInkRibbonLedger()
                    sensorStatus = "Sustained face-down — Focus & lock started!"
                } else {
                    sensorStatus = if (faceDown) "Face-down focus active" else "Device upright"
                }
            },
            onLowLightChanged = { lowLight ->
                lowLightNightOps = lowLight
                sensorStatus = if (lowLight) "Low light (<12 lux) — Night-Ops active" else "Standard room lighting"
            },
            onTiltChanged = { pitch, roll ->
                tiltPitch = pitch.coerceIn(-1f, 1f)
                tiltRoll = roll.coerceIn(-1f, 1f)
                if (kotlin.math.abs(pitch) > 0.25f || kotlin.math.abs(roll) > 0.25f) {
                    sensorStatus = "Tilt (${String.format("%.1f", roll)}, ${String.format("%.1f", pitch)})"
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        activePoster = RemotePosterRepository.fetchActivePoster(context, 1)
    }

    LaunchedEffect(squeezeScale) {
        if (squeezeScale != 1f) {
            delay(180L)
            squeezeScale = 1f
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sensorRig) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    overlayGranted = Settings.canDrawOverlays(context)
                    usageGranted = hasUsageAccess(context)
                    reelsWatcherOn = ReelsCounter.watcherEnabled(context)
                    val refreshed = ReelsCounter.rollover(PlushieStorage.load(context))
                    if (
                        refreshed.reelsDayKey != state.reelsDayKey ||
                        refreshed.instaReelsToday != state.instaReelsToday ||
                        refreshed.ytShortsToday != state.ytShortsToday ||
                        refreshed.breachAlertActive != state.breachAlertActive ||
                        refreshed.breachActive != state.breachActive ||
                        refreshed.dailyReelsWatched != state.dailyReelsWatched ||
                        refreshed.axolotlHunger != state.axolotlHunger
                    ) {
                        state = refreshed
                    }
                    sensorRig.start()
                }
                Lifecycle.Event.ON_PAUSE -> sensorRig.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            sensorRig.stop()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose { soundEffects.release() }
    }

    fun setOverlayOptIn(enabled: Boolean) {
        if (enabled && !Settings.canDrawOverlays(context)) {
            updateState { it.copy(overlayEnabled = false) }
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        updateState { it.copy(overlayEnabled = enabled) }
        val intent = Intent(context, LeonOverlayService::class.java)
        if (enabled) context.startService(intent) else context.stopService(intent)
    }

    fun completeFocusSession(minutes: Int, countsForStreak: Boolean = true) {
        val habBonus = if (state.activeHabitatFor(state.activeBiome).affinityBuffText.contains("FP")) 5 else 0
        val propBonus = (if ("hourglass" in state.attachedPropIds) 10 else 0) +
            (if ("ribbon" in state.attachedPropIds) 15 else 0) +
            (state.prestigeCycle * 25)
        val baseEarned = (minutes * 2) + habBonus + propBonus
        val doubleXp = state.doubleXpArmed
        val earned = if (doubleXp) baseEarned * 2 else baseEarned
        val now = System.currentTimeMillis()
        val today = todayKey()
        val streakCount = if (!countsForStreak) state.blocksToday
            else if (state.blocksTodayKey == today) state.blocksToday + 1 else 1
        // Focus killstreaks: fire once each at exactly 3, 5 and 7 blocks in a day
        val streakMsg: String? = if (!countsForStreak) null else when (streakCount) {
            3 -> "UAV ONLINE — 3 blocks today. The perimeter is clear."
            5 -> "CARE PACKAGE INBOUND — 5 blocks! +1 70% Bitter Save & +2 Herbs."
            7 -> "CHOPPER GUNNER — 7 blocks today! +150 FP."
            else -> null
        }
        val record = CompletedEventRecord(
            id = "ev-$now",
            label = "Focus Block (${minutes}m)" + if (doubleXp) " • 2× XP" else "",
            fpEarned = earned,
            timestampLabel = nowTimeLabel()
        )
        updateState { s ->
            val selIdx = s.selectedGardenIndex.coerceIn(0, 8)
            val nextGrid = s.gardenPlots9.mapIndexed { idx, p ->
                if (idx == selIdx && p.species != null && p.stage < 4) {
                    p.copy(sessionsCompleted = p.sessionsCompleted + 1, stageOverride = null)
                } else p
            }
            val chocs = if (streakCount == 5 && countsForStreak)
                s.darkChocInventory.toMutableMap().apply { put("choc_70", (get("choc_70") ?: 0) + 1) }
            else s.darkChocInventory
            s.copy(
                focusPoints = (s.focusPoints + earned + if (streakCount == 7 && countsForStreak) 150 else 0).coerceAtLeast(0),
                greenHerbsCount = s.greenHerbsCount + if (streakCount == 5 && countsForStreak) 2 else 0,
                darkChocInventory = chocs,
                blocksTodayKey = if (countsForStreak) today else s.blocksTodayKey,
                blocksToday = streakCount,
                doubleXpArmed = false,
                latestUnlockTip = streakMsg ?: s.latestUnlockTip,
                completedFocusSessions = s.completedFocusSessions + 1,
                activeCalendarDays = s.activeCalendarDays + todayDayOfMonth(),
                lastSessionTickMs = now,
                levelFocusDone = true,
                gardenPlots9 = nextGrid,
                history = listOf(record) + s.history
            )
        }
        triggerInkRibbonLedger()
        if (streakMsg != null) soundEffects.playLevelUp()
        scope.launch {
            snackbarHostState.showSnackbar(
                streakMsg ?: if (doubleXp) "DOUBLE XP! Session logged: +$earned FP" else "Session logged: +$earned FP"
            )
        }
    }

    // Easter egg: tap the FP counter 7 times to arm Double XP for the next block (once a day)
    var fpTaps by remember { mutableIntStateOf(0) }
    var lastFpTapMs by remember { mutableStateOf(0L) }
    fun onFpCounterTap() {
        val now = System.currentTimeMillis()
        fpTaps = if (now - lastFpTapMs > 2_000L) 1 else fpTaps + 1
        lastFpTapMs = now
        if (fpTaps >= 7) {
            fpTaps = 0
            val today = todayKey()
            when {
                state.doubleXpArmed -> scope.launch { snackbarHostState.showSnackbar("Double XP is already armed for your next block.") }
                state.doubleXpDayKey == today -> scope.launch { snackbarHostState.showSnackbar("Double XP token already used today. Back tomorrow, operator.") }
                else -> {
                    soundEffects.playRareChoc()
                    updateState { it.copy(doubleXpArmed = true, doubleXpDayKey = today) }
                    scope.launch { snackbarHostState.showSnackbar("DOUBLE XP ACTIVE — your next focus block earns 2× FP.") }
                }
            }
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000L)
            if (remainingSeconds > 1) {
                remainingSeconds -= 1
            } else {
                timerRunning = false
                val done = sessionMinutes
                sessionMinutes = state.focusMinutes
                remainingSeconds = state.focusMinutes * 60
                syncContainmentLock(false)
                completeFocusSession(done)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(650L)
            animTick += 1
        }
    }

    // Fresh start of the app, or back after more than 60 s away: show the gate pass again
    LaunchedEffect(lockRequests) {
        if (state.doorUnlocked) {
            passcodeDraft = ""
            updateState { it.copy(doorUnlocked = false) }
        }
    }

    if (!state.doorUnlocked) {
        EntryGateScreen(
            operatorName = state.operatorName,
            passcode = passcodeDraft,
            onNameChange = { name -> updateState { it.copy(operatorName = name) } },
            onPasscodeChange = { code -> passcodeDraft = code },
            onEnter = {
                val code115 = passcodeDraft.trim() == "115" && !state.code115Claimed
                updateState {
                    it.copy(
                        code115Claimed = it.code115Claimed || code115,
                        focusPoints = it.focusPoints + if (code115) 115 else 0,
                        latestUnlockTip = if (code115) "Element 115 detected in the Save Room walls… the plushies hum. +115 FP" else it.latestUnlockTip,
                        doorUnlocked = true,
                        overlayEnabled = false,
                        activeCalendarDays = it.activeCalendarDays + todayDayOfMonth(),
                        lastSessionTickMs = System.currentTimeMillis()
                    )
                }
                passcodeDraft = ""
                triggerInkRibbonLedger()
                soundEffects.playOpeningPunchline(state.voiceTtsEnabled)
            }
        )
        return
    }

    run {
        Scaffold(
            containerColor = if (lowLightNightOps) Color(0xFF070B09) else Color(0xFF0B100E),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF101814)) {
                    val current = tabOf(section)
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == current,
                            onClick = {
                                soundEffects.playUiTap()
                                if (tab != current) section = tab.visibleSections().first()
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label, maxLines = 1, softWrap = false, fontSize = 12.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF34D399),
                                selectedTextColor = Color(0xFF34D399),
                                indicatorColor = Color(0xFF1E4D38),
                                unselectedIconColor = Color(0xFF9CB3A8),
                                unselectedTextColor = Color(0xFF9CB3A8)
                            )
                        )
                    }
                }
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111915)),
                    title = {
                        Text(
                            text = tabOf(section).label,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEAF3EE),
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    actions = {
                        Text(
                            text = "${state.focusPoints} FP" + if (state.doubleXpArmed) " ×2" else "",
                            color = Color(0xFFE5B54B),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) { onFpCounterTap() }
                                .padding(end = 14.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TopResourceStrip(state = state)

                val subSections = tabOf(section).visibleSections()
                if (subSections.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subSections.forEach { sub ->
                            val on = sub == section
                            Box(
                                modifier = Modifier
                                    .background(if (on) Color(0xFF1E4D38) else Color(0xFF151E19), RoundedCornerShape(12.dp))
                                    .border(1.dp, if (on) Color(0xFF34D399) else Color(0xFF23332B), RoundedCornerShape(12.dp))
                                    .clickable {
                                        soundEffects.playUiTap()
                                        section = sub
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    sub.shortLabel,
                                    color = if (on) Color(0xFFECFDF5) else Color(0xFF9CB3A8),
                                    fontSize = 13.sp,
                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                    when (section) {
                        AppSection.HOME, AppSection.TASKS, AppSection.CALENDAR, AppSection.CHALLENGES -> MinimalHomeScreen(
                            mode = homeModeOf(section),
                            state = state,
                            activePoster = activePoster,
                            onPosterCta = { name ->
                                AppSection.entries.firstOrNull { it.name == name }
                                    ?.takeIf { it != AppSection.LAB }
                                    ?.let { section = it }
                            },
                            onOpenTasks = { section = AppSection.TASKS },
                            sensorStatus = sensorStatus,
                            lowLightNightOps = lowLightNightOps,
                            remainingSeconds = remainingSeconds,
                            timerRunning = timerRunning,
                            animTick = animTick,
                            newTaskTitle = newTaskTitle,
                            onNewTaskChange = { newTaskTitle = it },
                            onDismissGuide = { updateState { it.copy(firstTimeGuideDismissed = true) } },
                            onClearUnlockTip = { updateState { it.copy(latestUnlockTip = "") } },
                            onOpenMysteryBox = {
                                val today = todayKey()
                                if (state.lastMysteryBoxDayKey == today) {
                                    scope.launch { snackbarHostState.showSnackbar("Today's Mystery Box already opened — return tomorrow!") }
                                } else {
                                    val roll = Random.nextInt(100)
                                    val rewardDesc: String
                                    if (roll < 5) {
                                        soundEffects.playRareChoc()
                                        rewardDesc = "MYTHIC DROP: 100% Pure Noir Cacao + 100 FP!"
                                        updateState { s ->
                                            val nextC = s.darkChocInventory.toMutableMap().apply { put("choc_100", (get("choc_100") ?: 0) + 1) }
                                            s.copy(
                                                lastMysteryBoxDayKey = today,
                                                lastMysteryBoxRewardText = rewardDesc,
                                                focusPoints = s.focusPoints + 100,
                                                darkChocInventory = nextC,
                                                latestUnlockTip = "Mystery Box: $rewardDesc"
                                            )
                                        }
                                    } else if (roll < 25) {
                                        soundEffects.playMysteryBox()
                                        rewardDesc = "85% Velvet Focus Chocolate + 1 Ink Ribbon!"
                                        updateState { s ->
                                            val nextC = s.darkChocInventory.toMutableMap().apply { put("choc_85", (get("choc_85") ?: 0) + 1) }
                                            s.copy(
                                                lastMysteryBoxDayKey = today,
                                                lastMysteryBoxRewardText = rewardDesc,
                                                inkRibbonsCount = s.inkRibbonsCount + 1,
                                                darkChocInventory = nextC,
                                                latestUnlockTip = "Mystery Box: $rewardDesc"
                                            )
                                        }
                                    } else if (roll < 60) {
                                        soundEffects.playMysteryBox()
                                        rewardDesc = "+2 Green Herbs & 70% Bitter Save Chocolate!"
                                        updateState { s ->
                                            val nextC = s.darkChocInventory.toMutableMap().apply { put("choc_70", (get("choc_70") ?: 0) + 1) }
                                            s.copy(
                                                lastMysteryBoxDayKey = today,
                                                lastMysteryBoxRewardText = rewardDesc,
                                                greenHerbsCount = s.greenHerbsCount + 2,
                                                darkChocInventory = nextC,
                                                latestUnlockTip = "Mystery Box: $rewardDesc"
                                            )
                                        }
                                    } else {
                                        soundEffects.playMysteryBox()
                                        rewardDesc = "+85 FP & 55% Cacao Reserve!"
                                        updateState { s ->
                                            val nextC = s.darkChocInventory.toMutableMap().apply { put("choc_55", (get("choc_55") ?: 0) + 1) }
                                            s.copy(
                                                lastMysteryBoxDayKey = today,
                                                lastMysteryBoxRewardText = rewardDesc,
                                                focusPoints = s.focusPoints + 85,
                                                darkChocInventory = nextC,
                                                latestUnlockTip = "Mystery Box: $rewardDesc"
                                            )
                                        }
                                    }
                                    scope.launch { snackbarHostState.showSnackbar("Mystery Box: $rewardDesc") }
                                }
                            },
                            onToggleTimer = {
                                soundEffects.playUiTap()
                                val nextRunning = !timerRunning
                                timerRunning = nextRunning
                                syncContainmentLock(nextRunning)
                            },
                            onCompleteNow = {
                                timerRunning = false
                                val done = sessionMinutes
                                val elapsedSec = (done * 60 - remainingSeconds).coerceAtLeast(0)
                                sessionMinutes = state.focusMinutes
                                remainingSeconds = state.focusMinutes * 60
                                syncContainmentLock(false)
                                if (elapsedSec < done * 60 / 4) {
                                    // Ended in the first quarter: only the minutes actually done count, no killstreak
                                    val doneMin = elapsedSec / 60
                                    if (doneMin > 0) completeFocusSession(doneMin, countsForStreak = false)
                                    scope.launch { snackbarHostState.showSnackbar("Mission failed. We'll get 'em next time.") }
                                } else {
                                    completeFocusSession(done)
                                }
                            },
                            onCureBreach = { useSpray -> cureBreachWithSupply(useSpray) },
                            onOpenSanctuary = {
                                soundEffects.playUiTap()
                                section = AppSection.SANCTUARY
                            },
                            onAddTask = {
                                val clean = newTaskTitle.trim()
                                if (clean.isNotEmpty()) {
                                    updateState { s ->
                                        s.copy(tasks = s.tasks + TodoItem("t-${System.currentTimeMillis()}", clean, false))
                                    }
                                    newTaskTitle = ""
                                    triggerInkRibbonLedger()
                                }
                            },
                            onToggleTask = { item ->
                                val nowDone = !item.done
                                val taskBonus = if ("scholar" in state.attachedPropIds) 15 else 0
                                val delta = 15 + taskBonus
                                updateState { s ->
                                    val nextTasks = s.tasks.map { if (it.id == item.id) it.copy(done = nowDone) else it }
                                    val nextHistory = if (nowDone) {
                                        listOf(
                                            CompletedEventRecord(
                                                id = "ev-${System.currentTimeMillis()}",
                                                label = "Task: ${item.title}",
                                                fpEarned = delta,
                                                timestampLabel = nowTimeLabel()
                                            )
                                        ) + s.history
                                    } else s.history
                                    s.copy(
                                        tasks = nextTasks,
                                        focusPoints = (s.focusPoints + if (nowDone) delta else -delta).coerceAtLeast(0),
                                        completedTasksCount = (s.completedTasksCount + if (nowDone) 1 else -1).coerceAtLeast(0),
                                        history = nextHistory
                                    )
                                }
                                if (nowDone) triggerInkRibbonLedger()
                            },
                            onRemoveTask = { target ->
                                val idx = state.tasks.indexOfFirst { it.id == target.id }
                                if (idx >= 0) {
                                    updateState { s -> s.copy(tasks = s.tasks.filterNot { it.id == target.id }) }
                                    soundEffects.playUiTap()
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Removed: ${target.title}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            updateState { s ->
                                                val list = s.tasks.toMutableList()
                                                list.add(idx.coerceIn(0, list.size), target)
                                                s.copy(tasks = list)
                                            }
                                        }
                                    }
                                }
                            },
                            onScheduleAlarm = { item ->
                                TimePickers.pickTime(context) { atMs ->
                                    TaskAlarmScheduler.openSystemAlarmSet(context, item.title, atMs)
                                }
                            },
                            onScheduleCalendar = { item ->
                                TimePickers.pickDateTime(context) { atMs ->
                                    TaskAlarmScheduler.openCalendarInsert(
                                        context,
                                        item.title,
                                        atMs,
                                        state.linkedGmail.ifBlank { null }
                                    )
                                }
                            },
                            onUseBeacon = {
                                if (state.scoutBeacons > 0) {
                                    soundEffects.playHerbChime()
                                    TaskAlarmScheduler.cancelBreachNotification(context)
                                    updateState { s ->
                                        s.copy(
                                            scoutBeacons = (s.scoutBeacons - 1).coerceAtLeast(0),
                                            breachAlertActive = false,
                                            breachActive = false,
                                            infectedUntilMs = 0L
                                        )
                                    }
                                    scope.launch { snackbarHostState.showSnackbar("Scout Beacon deployed — breach absorbed.") }
                                }
                            },
                            onSetFocusMinutes = { m ->
                                if (!timerRunning) updateState { it.copy(focusMinutes = m.coerceIn(5, 180)) }
                            }
                        )

                        AppSection.SANCTUARY -> SanctuaryScreen(
                            state = state,
                            soundEffects = soundEffects,
                            updateState = { fn -> updateState(fn) },
                            lowLightNightOps = lowLightNightOps,
                            animTick = animTick,
                            squeezeScale = squeezeScale,
                            tiltRoll = tiltRoll,
                            tiltPitch = tiltPitch,
                            petNameDraft = petNameDraft,
                            onPetNameDraftChange = { petNameDraft = it },
                            onCureBreach = { useSpray -> cureBreachWithSupply(useSpray) },
                            onSwitchMode = { mode ->
                                soundEffects.playUiTap()
                                updateState { it.copy(sanctuaryMode = mode) }
                            },
                            onToggleBackdrop = {
                                soundEffects.playUiTap()
                                updateState { it.copy(saveRoomBackdropMode = !it.saveRoomBackdropMode) }
                            },
                            onToggleRoaming = {
                                soundEffects.playUiTap()
                                updateState { it.copy(petRoamingEnabled = !it.petRoamingEnabled) }
                            },
                            onPetAndSqueeze = {
                                if (state.breachAlertActive || state.breachActive) {
                                    soundEffects.playBreachAlarm()
                                    scope.launch { snackbarHostState.showSnackbar("Breach active! Cure with Green Herb or Spray first.") }
                                } else {
                                    squeezeScale = 0.84f
                                    soundEffects.playPetSqueeze()
                                    val affinityBonus = if (state.activeHabitatFor(state.activeBiome).affinityBuffText.contains("Bond")) 5 else 3
                                    val outfitBonus = if ("bandana" in state.attachedPropIds || "mantle" in state.attachedPropIds) 2 else 0
                                    updateState { s ->
                                        s.copy(
                                            squeezeCount = s.squeezeCount + 1,
                                            axolotlAffection = (s.axolotlAffection + affinityBonus + outfitBonus).coerceIn(0, 100)
                                        )
                                    }
                                }
                            },
                            onFeedPet = {
                                if (state.breachAlertActive || state.breachActive) {
                                    soundEffects.playBreachAlarm()
                                    scope.launch { snackbarHostState.showSnackbar("Quarantine active — cure breach before feeding.") }
                                } else if (state.focusPoints >= 10) {
                                    soundEffects.playHerbChime()
                                    updateState { s ->
                                        s.copy(
                                            focusPoints = (s.focusPoints - 10).coerceAtLeast(0),
                                            axolotlHunger = (s.axolotlHunger + 15).coerceIn(0, 100)
                                        )
                                    }
                                }
                            },
                            onSelectBiome = { biome ->
                                soundEffects.playUiTap()
                                val firstInBiome = ProgressionCatalog.allPets.firstOrNull { it.biome == biome }
                                updateState { s ->
                                    s.copy(
                                        activeBiome = biome,
                                        activePetId = if (firstInBiome != null && firstInBiome.id in s.unlockedPetIds) firstInBiome.id else s.activePetId
                                    )
                                }
                            },
                            onSelectOrUnlockHabitat = { hab ->
                                if (state.sanctuaryLevel < hab.unlockLevel) {
                                    soundEffects.playUiTap()
                                    scope.launch { snackbarHostState.showSnackbar("${hab.name} unlocks at Sanctuary Lv.${hab.unlockLevel}") }
                                } else {
                                    val firstClaim = hab.id !in state.claimedHabitatIds
                                    soundEffects.playLevelUp()
                                    updateState { s ->
                                        s.copy(
                                            activeHabitatByBiome = s.activeHabitatByBiome + (hab.biome.name to hab.id),
                                            claimedHabitatIds = s.claimedHabitatIds + hab.id,
                                            focusPoints = s.focusPoints + if (firstClaim) hab.rewardFp else 0,
                                            greenHerbsCount = s.greenHerbsCount + if (firstClaim) hab.rewardHerbs else 0,
                                            latestUnlockTip = if (firstClaim) "Unlocked ${hab.name}: ${hab.affinityBuffText}" else s.latestUnlockTip
                                        )
                                    }
                                    if (firstClaim) {
                                        scope.launch { snackbarHostState.showSnackbar("Unlocked ${hab.name}: +${hab.rewardFp} FP & +${hab.rewardHerbs} Herbs!") }
                                    }
                                }
                            },
                            onSelectOrUnlockPet = { pet ->
                                if (pet.id in state.unlockedPetIds) {
                                    soundEffects.playUiTap()
                                    updateState { it.copy(activePetId = pet.id, activeBiome = pet.biome) }
                                } else if (state.sanctuaryLevel >= pet.unlockLevel && state.focusPoints >= pet.unlockCostFp) {
                                    soundEffects.playHerbChime()
                                    val ev = CompletedEventRecord(
                                        id = "ev-${System.currentTimeMillis()}",
                                        label = "Unlocked ${pet.name}",
                                        fpEarned = 0,
                                        timestampLabel = nowTimeLabel()
                                    )
                                    updateState { s ->
                                        s.copy(
                                            focusPoints = (s.focusPoints - pet.unlockCostFp).coerceAtLeast(0),
                                            unlockedPetIds = s.unlockedPetIds + pet.id,
                                            activePetId = pet.id,
                                            activeBiome = pet.biome,
                                            latestUnlockTip = "New Companion: ${pet.name} joined your ${pet.biome.label} sanctuary!",
                                            history = listOf(ev) + s.history
                                        )
                                    }
                                }
                            },
                            onSavePetName = { petId ->
                                if (state.canNamePets) {
                                    updateState { s ->
                                        val map = s.petCustomNames.toMutableMap()
                                        val clean = petNameDraft.trim()
                                        if (clean.isEmpty()) map.remove(petId) else map[petId] = clean
                                        s.copy(petCustomNames = map)
                                    }
                                    triggerInkRibbonLedger()
                                }
                            },
                            onSelectPlotIndex = { idx ->
                                soundEffects.playUiTap()
                                val chosen = state.gardenPlots9.getOrNull(idx)
                                updateState { s ->
                                    s.copy(
                                        selectedGardenIndex = idx.coerceIn(0, 8),
                                        selectedForestSpecies = chosen?.species ?: s.selectedForestSpecies
                                    )
                                }
                            },
                            onPlantSaplingInSlot = { idx, species ->
                                if (state.breachAlertActive || state.breachActive) {
                                    soundEffects.playBreachAlarm()
                                    scope.launch { snackbarHostState.showSnackbar("Cure breach before planting saplings.") }
                                } else if (state.sanctuaryLevel < species.unlockLevel) {
                                    scope.launch { snackbarHostState.showSnackbar("${species.displayName} unlocks at Lv.${species.unlockLevel}") }
                                } else if (state.focusPoints >= species.plantCostFp) {
                                    soundEffects.playTreeGrow()
                                    updateState { s ->
                                        val nextGrid = s.gardenPlots9.mapIndexed { i, p ->
                                            if (i == idx) ForestPlot("g-$i-${System.currentTimeMillis()}", species, sessionsCompleted = 0) else p
                                        }
                                        s.copy(
                                            focusPoints = (s.focusPoints - species.plantCostFp).coerceAtLeast(0),
                                            selectedGardenIndex = idx,
                                            selectedForestSpecies = species,
                                            gardenPlots9 = nextGrid
                                        )
                                    }
                                }
                            },
                            onNurtureSlot = { idx ->
                                val target = state.gardenPlots9.getOrNull(idx) ?: return@SanctuaryScreen
                                val cost = 30
                                if (state.breachAlertActive || state.breachActive) {
                                    soundEffects.playBreachAlarm()
                                    scope.launch { snackbarHostState.showSnackbar("Quarantine active — cure breach before nurturing trees.") }
                                } else if (target.species != null && target.stage < 4 && state.focusPoints >= cost) {
                                    soundEffects.playTreeGrow()
                                    val step = if ("scarf" in state.attachedPropIds) 2 else 1
                                    updateState { s ->
                                        val nextGrid = s.gardenPlots9.mapIndexed { i, p ->
                                            if (i == idx) p.copy(sessionsCompleted = p.sessionsCompleted + step, stageOverride = null) else p
                                        }
                                        s.copy(
                                            focusPoints = (s.focusPoints - cost).coerceAtLeast(0),
                                            lastSessionTickMs = System.currentTimeMillis(),
                                            gardenPlots9 = nextGrid
                                        )
                                    }
                                }
                            },
                            onHarvestAndSellGarden = {
                                if (!state.allNineMature) return@SanctuaryScreen
                                triggerInkRibbonLedger()
                                val distinctCount = state.gardenPlots9.mapNotNull { it.species }.distinct().size
                                val diversityBonus = if (distinctCount >= 4) 100 else 0
                                val earnedFp = 240 + diversityBonus
                                val ev = CompletedEventRecord(
                                    id = "ev-${System.currentTimeMillis()}",
                                    label = if (diversityBonus > 0) "Sold 3x3 Garden (Diversity +$earnedFp FP)" else "Sold Full 3x3 Garden (+$earnedFp FP)",
                                    fpEarned = earnedFp,
                                    timestampLabel = nowTimeLabel()
                                )
                                updateState { s ->
                                    s.copy(
                                        focusPoints = s.focusPoints + earnedFp,
                                        greenHerbsCount = s.greenHerbsCount + 4,
                                        firstAidSpraysCount = s.firstAidSpraysCount + if (diversityBonus > 0) 2 else 1,
                                        inkRibbonsCount = s.inkRibbonsCount + 2,
                                        gardenPlots9 = defaultNineGardenPlots(),
                                        selectedGardenIndex = 0,
                                        history = listOf(ev) + s.history
                                    )
                                }
                                scope.launch {
                                    snackbarHostState.showSnackbar("Sold 3x3 Garden: +$earnedFp FP, +4 Herbs, +Spray & +2 Ribbons!")
                                }
                            }
                        )

                        AppSection.MARKETPLACE -> MarketplaceScreen(
                            state = state,
                            onBuyProp = { prop ->
                                if (prop.id in state.attachedPropIds) {
                                    soundEffects.playUiTap()
                                    updateState { it.copy(attachedPropIds = it.attachedPropIds - prop.id) }
                                } else if (state.focusPoints >= prop.costFp && state.sanctuaryLevel >= prop.unlockLevel) {
                                    triggerInkRibbonLedger()
                                    updateState { s ->
                                        val cap = s.maxAllowedProps
                                        val nextSet = if (cap <= 1) {
                                            setOf(prop.id)
                                        } else {
                                            (s.attachedPropIds + prop.id).toList().takeLast(cap).toSet()
                                        }
                                        s.copy(
                                            focusPoints = (s.focusPoints - prop.costFp).coerceAtLeast(0),
                                            attachedPropIds = nextSet
                                        )
                                    }
                                }
                            },
                            onBuySapling = { sp ->
                                val emptyIdx = state.gardenPlots9.indexOfFirst { it.isEmpty }
                                val targetIdx = if (emptyIdx >= 0) emptyIdx else state.selectedGardenIndex.coerceIn(0, 8)
                                if (state.sanctuaryLevel >= sp.unlockLevel && state.focusPoints >= sp.plantCostFp) {
                                    soundEffects.playTreeGrow()
                                    updateState { s ->
                                        val nextGrid = s.gardenPlots9.mapIndexed { i, p ->
                                            if (i == targetIdx) ForestPlot("g-$i-${System.currentTimeMillis()}", sp, sessionsCompleted = 0) else p
                                        }
                                        s.copy(
                                            focusPoints = (s.focusPoints - sp.plantCostFp).coerceAtLeast(0),
                                            selectedGardenIndex = targetIdx,
                                            selectedForestSpecies = sp,
                                            gardenPlots9 = nextGrid
                                        )
                                    }
                                    scope.launch { snackbarHostState.showSnackbar("Planted ${sp.displayName} sapling in slot #${targetIdx + 1}") }
                                }
                            },
                            onApplyFertilizer = {
                                val selIdx = state.selectedGardenIndex.coerceIn(0, 8)
                                val target = state.gardenPlots9.getOrNull(selIdx)
                                if (target?.species != null && target.stage < 4 && state.focusPoints >= 45) {
                                    soundEffects.playTreeGrow()
                                    updateState { s ->
                                        val nextGrid = s.gardenPlots9.mapIndexed { i, p ->
                                            if (i == selIdx) p.copy(sessionsCompleted = p.sessionsCompleted + 3, stageOverride = null) else p
                                        }
                                        s.copy(focusPoints = (s.focusPoints - 45).coerceAtLeast(0), gardenPlots9 = nextGrid)
                                    }
                                }
                            },
                            onTradeHerb = {
                                if (state.focusPoints >= 25) {
                                    soundEffects.playHerbChime()
                                    updateState { s ->
                                        s.copy(
                                            focusPoints = (s.focusPoints - 25).coerceAtLeast(0),
                                            greenHerbsCount = s.greenHerbsCount + 1
                                        )
                                    }
                                }
                            },
                            onTradeSpray = {
                                if (state.focusPoints >= 60) {
                                    soundEffects.playHerbChime()
                                    updateState { s ->
                                        s.copy(
                                            focusPoints = (s.focusPoints - 60).coerceAtLeast(0),
                                            firstAidSpraysCount = s.firstAidSpraysCount + 1
                                        )
                                    }
                                }
                            },
                            onBuyRation = {
                                if (state.focusPoints >= 35) {
                                    soundEffects.playHerbChime()
                                    updateState { s -> s.copy(focusPoints = s.focusPoints - 35, energyRations = s.energyRations + 1) }
                                }
                            },
                            onBuyBeacon = {
                                if (state.focusPoints >= 80) {
                                    triggerInkRibbonLedger()
                                    updateState { s -> s.copy(focusPoints = s.focusPoints - 80, scoutBeacons = s.scoutBeacons + 1) }
                                }
                            },
                            onTradeRibbon = {
                                if (state.focusPoints >= 30) {
                                    triggerInkRibbonLedger()
                                    updateState { s ->
                                        s.copy(
                                            focusPoints = (s.focusPoints - 30).coerceAtLeast(0),
                                            inkRibbonsCount = s.inkRibbonsCount + 1
                                        )
                                    }
                                }
                            }
                        )

                        AppSection.RE_VAULT -> ReRewardsVaultScreen(
                            state = state,
                            onClaimVaultReward = { item ->
                                val currentCycle = state.prestigeCycle
                                val claimsMap = if (state.reVaultCycleIndex == currentCycle) state.reVaultClaimsInCycle else emptyMap()
                                val used = claimsMap[item.id] ?: 0
                                if (state.sanctuaryLevel >= item.requiredLevel && used < item.maxClaimsPerLoop) {
                                    if (item.grantChocId == "choc_100") soundEffects.playRareChoc() else triggerInkRibbonLedger()
                                    val ev = CompletedEventRecord(
                                        id = "ev-${System.currentTimeMillis()}",
                                        label = "RE Vault Claimed: ${item.title}",
                                        fpEarned = item.grantFp,
                                        timestampLabel = nowTimeLabel()
                                    )
                                    updateState { s ->
                                        val nextClaims = claimsMap.toMutableMap().apply { put(item.id, used + 1) }
                                        val nextChocs = s.darkChocInventory.toMutableMap().apply {
                                            item.grantChocId?.let { cid -> put(cid, (get(cid) ?: 0) + 1) }
                                        }
                                        s.copy(
                                            reVaultCycleIndex = currentCycle,
                                            reVaultClaimsInCycle = nextClaims,
                                            focusPoints = s.focusPoints + item.grantFp,
                                            greenHerbsCount = s.greenHerbsCount + item.grantHerbs,
                                            firstAidSpraysCount = s.firstAidSpraysCount + item.grantSprays,
                                            inkRibbonsCount = s.inkRibbonsCount + item.grantRibbons,
                                            darkChocInventory = nextChocs,
                                            history = listOf(ev) + s.history
                                        )
                                    }
                                    scope.launch { snackbarHostState.showSnackbar("Claimed ${item.title} (${used + 1}/${item.maxClaimsPerLoop} in Cycle ${currentCycle + 1})") }
                                }
                            },
                            onConsumeDarkChoc = { tier -> consumeDarkChoc(tier) }
                        )

                        AppSection.MOTIVATION -> MotivationCornerScreen(
                            state = state,
                            onCheerSqueeze = {
                                squeezeScale = 0.84f
                                soundEffects.playCheerChime()
                                updateState { s ->
                                    s.copy(
                                        squeezeCount = s.squeezeCount + 1,
                                        axolotlAffection = (s.axolotlAffection + 5).coerceIn(0, 100)
                                    )
                                }
                            },
                            onStartQuickFocus = {
                                sessionMinutes = 15
                                remainingSeconds = 15 * 60
                                timerRunning = true
                                syncContainmentLock(true)
                                triggerInkRibbonLedger()
                                section = AppSection.HOME
                            }
                        )

                        AppSection.LEVELS -> LevelsLoopScreen(
                            state = state,
                            onToggleOutdoorTask = {
                                soundEffects.playCalendarStamp()
                                updateState {
                                    it.copy(
                                        levelOutdoorDone = !it.levelOutdoorDone,
                                        activeCalendarDays = it.activeCalendarDays + todayDayOfMonth()
                                    )
                                }
                            },
                            onPickStravaProof = {
                                stravaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onCompleteLevel = {
                                val tpl = ProgressionCatalog.templateForLevel(state.sanctuaryLevel)
                                val ribbonBonus = if ("ribbon" in state.attachedPropIds || state.inkRibbonsCount > 0) 15 else 0
                                val reward = tpl.baseFpReward + (state.prestigeCycle * 50) + ribbonBonus
                                val completedLv = state.sanctuaryLevel
                                val nextLv = completedLv + 1
                                val enteredOverclock = ProgressionCatalog.isMultiPropOverclockWindow(nextLv) &&
                                    !ProgressionCatalog.isMultiPropOverclockWindow(completedLv)
                                val tipMsg = if (enteredOverclock) {
                                    "30-Lv Loop Complete! Multi-Prop Overclock active for Levels $nextLv–${nextLv + 4} (equip up to 4 props!)."
                                } else {
                                    "Reached Lv.$nextLv (${ProgressionCatalog.templateForLevel(nextLv).title})! Check RE Vault & Garden."
                                }
                                val ev = CompletedEventRecord(
                                    id = "ev-${System.currentTimeMillis()}",
                                    label = "Completed Lv.$completedLv (${tpl.title})",
                                    fpEarned = reward,
                                    timestampLabel = nowTimeLabel()
                                )
                                updateState { s ->
                                    val nextCycle = ProgressionCatalog.prestigeCycle(nextLv)
                                    s.copy(
                                        sanctuaryLevel = nextLv,
                                        focusPoints = (s.focusPoints + reward).coerceAtLeast(0),
                                        inkRibbonsCount = if (s.inkRibbonsCount > 0) s.inkRibbonsCount - 1 else 0,
                                        reVaultCycleIndex = nextCycle,
                                        reVaultClaimsInCycle = if (nextCycle != s.reVaultCycleIndex) emptyMap() else s.reVaultClaimsInCycle,
                                        activeCalendarDays = s.activeCalendarDays + todayDayOfMonth(),
                                        levelFocusDone = false,
                                        levelOutdoorDone = false,
                                        stravaProofUri = "",
                                        latestUnlockTip = tipMsg,
                                        history = listOf(ev) + s.history
                                    )
                                }
                                triggerInkRibbonLedger()
                                soundEffects.playLevelUp()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Level $completedLv complete! +$reward FP -> ${ProgressionCatalog.prestigeBadge(nextLv)}")
                                }
                            }
                        )

                        AppSection.REELS_FRIENDS -> ReelsAnalyticsScreen(
                            state = state,
                            watcherOn = reelsWatcherOn,
                            onEnableWatcher = {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onLogReel = { delta ->
                                val nextCount = (state.dailyReelsWatched + delta).coerceAtLeast(0)
                                val overCap = nextCount > state.dailyReelsCap
                                if (overCap && delta > 0) {
                                    soundEffects.playBreachAlarm()
                                    TaskAlarmScheduler.showBreachNotification(context, "Reels/Shorts cap exceeded ($nextCount/${state.dailyReelsCap})")
                                } else {
                                    soundEffects.playUiTap()
                                }
                                updateState { s ->
                                    val nextDay = s.reelsDaySeries.toMutableList().apply {
                                        if (isNotEmpty()) this[lastIndex] = nextCount
                                    }
                                    s.copy(
                                        dailyReelsWatched = nextCount,
                                        reelsDaySeries = nextDay,
                                        breachAlertActive = overCap,
                                        breachActive = overCap
                                    )
                                }
                            },
                            onResetReels = {
                                soundEffects.playHerbChime()
                                TaskAlarmScheduler.cancelBreachNotification(context)
                                updateState { s ->
                                    val nextDay = s.reelsDaySeries.toMutableList().apply {
                                        if (isNotEmpty()) this[lastIndex] = 0
                                    }
                                    s.copy(
                                        dailyReelsWatched = 0,
                                        estimatedSessionReels = 0,
                                        reelsDaySeries = nextDay,
                                        breachAlertActive = false,
                                        breachActive = false
                                    )
                                }
                            },
                            onChangeCap = { delta ->
                                updateState { it.copy(dailyReelsCap = (it.dailyReelsCap + delta).coerceIn(5, 80)) }
                            },
                            onChangeScrollRatio = { delta ->
                                updateState { it.copy(scrollsPerReel = (it.scrollsPerReel + delta).coerceIn(1, 10)) }
                            },
                            onSaveInstaHandle = { handle ->
                                triggerInkRibbonLedger()
                                updateState { it.copy(linkedInstaHandle = handle.trim()) }
                                scope.launch { snackbarHostState.showSnackbar("Instagram handle linked for scroll-session tracking") }
                            },
                            onLinkGmail = { email ->
                                triggerInkRibbonLedger()
                                updateState { it.copy(linkedGmail = email.trim()) }
                                scope.launch { snackbarHostState.showSnackbar("Gmail saved for calendar events. For a real backup, use Settings → Backup.") }
                            }
                        )

                        AppSection.HISTORY -> HistoryScreen(
                            history = state.history,
                            onClearHistory = {
                                soundEffects.playUiTap()
                                updateState { it.copy(history = emptyList()) }
                            }
                        )

                        AppSection.SETTINGS -> SettingsAndPermissionsScreen(
                            state = state,
                            overlayGranted = overlayGranted,
                            usageGranted = usageGranted,
                            notifGranted = notifGranted,
                            onToggleOverlay = { setOverlayOptIn(it) },
                            onToggleCareAlerts = { enabled ->
                                updateState { it.copy(careAlertsEnabled = enabled) }
                                val svc = Intent(context, AxolotlCareService::class.java).apply {
                                    action = if (enabled) AxolotlCareService.ACTION_START_CARE else AxolotlCareService.ACTION_STOP_CARE
                                }
                                context.startService(svc)
                            },
                            onToggleCrt = { updateState { s -> s.copy(crtScanlinesEnabled = !s.crtScanlinesEnabled) } },
                            onToggleVoice = { updateState { s -> s.copy(voiceTtsEnabled = !s.voiceTtsEnabled) } },
                            onReopenGuide = {
                                updateState { it.copy(firstTimeGuideDismissed = false) }
                                section = AppSection.HOME
                            },
                            onTestSound = { soundEffects.playOpeningPunchline(state.voiceTtsEnabled) },
                            onRequestNotifPerm = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenAppSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onOpenOverlaySettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onOpenUsageSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onStartContainment = {
                                syncContainmentLock(true)
                                triggerInkRibbonLedger()
                            },
                            onSaveBackup = { email ->
                                updateState { it.copy(linkedGmail = email.trim()) }
                                triggerInkRibbonLedger()
                                scope.launch { snackbarHostState.showSnackbar("Calendar account saved: ${email.trim()}") }
                            },
                            onExportBackup = { backupExporter.launch(SaveRoomBackup.suggestedFileName()) },
                            onImportBackup = { backupRestorer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                        )

                        AppSection.LAB -> {
                            // TEMP_TEST_FEATURE: Remove AppSection.LAB branch after QA testing
                            QaTimeLabScreen(
                                state = state,
                                onFastForwardHours = { hrs ->
                                    val shiftMs = hrs.toLong() * 3_600_000L
                                    updateState { cur ->
                                        cur.copy(
                                            lastSessionTickMs = if (cur.lastSessionTickMs > 0L) cur.lastSessionTickMs - shiftMs else System.currentTimeMillis() - shiftMs,
                                            focusPoints = (cur.focusPoints + (hrs * 5)).coerceAtLeast(0)
                                        )
                                    }
                                    soundEffects.playTreeGrow()
                                },
                                onTriggerBreach = {
                                    updateState { it.copy(breachAlertActive = true, breachActive = true, infectedUntilMs = System.currentTimeMillis() + 120_000L) }
                                    TaskAlarmScheduler.showBreachNotification(context, "QA Simulated Biohazard Breach")
                                    soundEffects.playBreachAlarm()
                                },
                                onCureBreach = {
                                    TaskAlarmScheduler.cancelBreachNotification(context)
                                    updateState { it.copy(breachAlertActive = false, breachActive = false, infectedUntilMs = 0L) }
                                    soundEffects.playHerbChime()
                                },
                                onSqueezePet = {
                                    squeezeScale = 0.84f
                                    updateState { it.copy(squeezeCount = it.squeezeCount + 1, focusPoints = it.focusPoints + 5) }
                                    soundEffects.playPetSqueeze()
                                },
                                onPlayBreachSound = {
                                    soundEffects.playBreachAlarm()
                                },
                                onStepLevel = { delta ->
                                    soundEffects.playLevelUp()
                                    updateState { cur ->
                                        val nextLv = (cur.sanctuaryLevel + delta).coerceAtLeast(1)
                                        val nextCycle = ProgressionCatalog.prestigeCycle(nextLv)
                                        cur.copy(
                                            sanctuaryLevel = nextLv,
                                            reVaultCycleIndex = nextCycle,
                                            reVaultClaimsInCycle = if (nextCycle != cur.reVaultCycleIndex) emptyMap() else cur.reVaultClaimsInCycle,
                                            focusPoints = (cur.focusPoints + (delta * 80)).coerceAtLeast(0)
                                        )
                                    }
                                },
                                onStepMission = {
                                    triggerInkRibbonLedger()
                                    updateState { cur ->
                                        when {
                                            !cur.levelFocusDone -> cur.copy(levelFocusDone = true)
                                            !cur.levelOutdoorDone -> cur.copy(levelOutdoorDone = true)
                                            else -> cur.copy(
                                                sanctuaryLevel = cur.sanctuaryLevel + 1,
                                                focusPoints = cur.focusPoints + 100,
                                                levelFocusDone = false,
                                                levelOutdoorDone = false
                                            )
                                        }
                                    }
                                },
                                onAdvancePetStage = {
                                    soundEffects.playHerbChime()
                                    updateState { cur ->
                                        val pet = ProgressionCatalog.allPets.firstOrNull { it.id == cur.activePetId } ?: ProgressionCatalog.allPets.first()
                                        val nextStage = (cur.petGrowthStage(pet) % 3) + 1
                                        cur.copy(petStageOverride = cur.petStageOverride + (pet.id to nextStage))
                                    }
                                },
                                onAdvanceTreeStage = {
                                    soundEffects.playTreeGrow()
                                    val idx = state.selectedGardenIndex.coerceIn(0, 8)
                                    updateState { cur ->
                                        val nextGrid = cur.gardenPlots9.mapIndexed { i, p ->
                                            if (i == idx) {
                                                val sp = p.species ?: cur.selectedForestSpecies
                                                val nextSt = if (p.species == null) 1 else ((p.stage % 4) + 1)
                                                p.copy(species = sp, sessionsCompleted = (nextSt - 1) * 2, stageOverride = nextSt)
                                            } else p
                                        }
                                        cur.copy(gardenPlots9 = nextGrid)
                                    }
                                },
                                onFillGarden = {
                                    soundEffects.playTreeGrow()
                                    updateState { cur ->
                                        val filled = (0 until 9).map { idx ->
                                            val sp = TreeSpecies.entries[idx % TreeSpecies.entries.size]
                                            ForestPlot("qa-g-$idx", sp, sessionsCompleted = 6, stageOverride = 4)
                                        }
                                        cur.copy(gardenPlots9 = filled)
                                    }
                                },
                                onPreviewAdminBanner = {
                                    soundEffects.playTypewriterSave()
                                    activePoster = SaveRoomPoster(
                                        posterId = "qa-preview-${System.currentTimeMillis()}",
                                        title = "SAVE ROOM DISPATCH • TEST BANNER",
                                        message = "Verified admin dispatch preview active on Save Room Home.",
                                        badgeTag = "ADMIN PREVIEW"
                                    )
                                    section = AppSection.HOME
                                },
                                onTestReelsPill = {
                                    if (Settings.canDrawOverlays(context)) {
                                        context.startService(
                                            Intent(context, ContainmentService::class.java).apply {
                                                action = ContainmentService.ACTION_SHOW_REELS_PILL
                                            }
                                        )
                                    } else {
                                        scope.launch { snackbarHostState.showSnackbar("Grant Display Over Other Apps first") }
                                    }
                                },
                                onResetFreshState = {
                                    soundEffects.playUiTap()
                                    TaskAlarmScheduler.cancelBreachNotification(context)
                                    val fresh = PlushieState(doorUnlocked = true, lastSessionTickMs = System.currentTimeMillis())
                                    state = fresh
                                    PlushieStorage.save(context, fresh)
                                    scope.launch { snackbarHostState.showSnackbar("Reset to fresh Lv.1 Save Room") }
                                }
                            )
                        }
                    }

                    if (inkStampVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .background(Color(0xE614231C), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF39D98A), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "INK RIBBON SAVED",
                                color = Color(0xFF39D98A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (state.crtScanlinesEnabled) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var y = 0f
                            val step = if (lowLightNightOps) 6f else 8f
                            val lineAlpha = if (lowLightNightOps) 0x1EFFFFFF else 0x10FFFFFF
                            while (y < size.height) {
                                drawLine(
                                    color = Color(lineAlpha),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f
                                )
                                y += step
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryGateScreen(
    operatorName: String,
    passcode: String,
    onNameChange: (String) -> Unit,
    onPasscodeChange: (String) -> Unit,
    onEnter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B100E))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("SAVE ROOM GATEKEEPER", color = Color(0xFF39D98A), fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Spacer(Modifier.height(6.dp))
        Text(
            "Enter operator ID & any dummy keycode to unseal Save Room.",
            color = Color(0xFFB5C7BE),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = operatorName,
            onValueChange = onNameChange,
            label = { Text("Operator Name", maxLines = 1, softWrap = false) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = passcode,
            onValueChange = onPasscodeChange,
            label = { Text("Dummy Passcode (any entry)", maxLines = 1, softWrap = false) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onEnter,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Unlock Save Room", maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun StreakCalendarCard(state: PlushieState) {
    val today = todayDayOfMonth()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Streak Calendar • ${state.focusStreakDays}d Active", color = Color(0xFFE5B54B), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                Text("Day $today", color = Color(0xFF39D98A), fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
            for (week in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (d in 1..7) {
                        val dayNum = week * 7 + d
                        val checked = dayNum in state.activeCalendarDays
                        val isToday = dayNum == today
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .background(if (checked) Color(0xFF1F4030) else Color(0xFF0E1613), RoundedCornerShape(6.dp))
                                .border(1.dp, if (isToday) Color(0xFFE5B54B) else Color(0xFF22332B), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$dayNum",
                                color = if (checked) Color(0xFF39D98A) else Color(0xFF7D9389),
                                fontSize = 10.sp,
                                fontWeight = if (checked || isToday) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalmFocusCard(
    state: PlushieState,
    timeText: String,
    onPause: () -> Unit,
    onEndBlock: () -> Unit
) {
    val workingOn = state.tasks.firstOrNull { !it.done }?.title
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101814))) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Shield active · ${state.sessionDistractionHits} breach${if (state.sessionDistractionHits == 1) "" else "es"}",
                    fontSize = 11.sp,
                    color = Color(0xFF9BB5A8),
                    maxLines = 1
                )
                Text(timeText, fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Color(0xFF39D98A), maxLines = 1, softWrap = false)
                Text("remaining", fontSize = 12.sp, color = Color(0xFF9BB5A8))
                Spacer(Modifier.height(6.dp))
                Text("WORKING ON", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB5C7BE))
                Text(workingOn ?: "Free focus", fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        MusicDeckCard()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f)) { Text("Pause", maxLines = 1) }
            Button(onClick = onEndBlock, modifier = Modifier.weight(1f)) { Text("End block", maxLines = 1) }
        }
        Text(
            "No quotes, posters or mystery boxes until the break. Rewards appear when the block ends.",
            fontSize = 11.sp,
            color = Color(0xFF9BB5A8)
        )
    }
}

@Composable
private fun MusicDeckCard() {
    val context = LocalContext.current
    var access by remember { mutableStateOf(MusicDeck.hasAccess(context)) }
    var nowPlaying by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            access = MusicDeck.hasAccess(context)
            nowPlaying = if (access) MusicDeck.read(context) else null
            delay(1000L)
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("MUSIC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB5C7BE))
            val np = nowPlaying
            when {
                !access -> {
                    Text("Control Spotify or any music app from here, without leaving focus.", fontSize = 13.sp)
                    Text(
                        "Android calls this \"notification access\". Save Room only reads the song name and artist; it ignores your notifications and stores nothing.",
                        fontSize = 11.sp,
                        color = Color(0xFF9BB5A8)
                    )
                    OutlinedButton(onClick = { MusicDeck.openAccessSettings(context) }) {
                        Text("Connect music controls", maxLines = 1)
                    }
                }
                np == null -> {
                    Text("Nothing playing.", fontSize = 13.sp)
                    OutlinedButton(onClick = {
                        if (!MusicDeck.openMusicApp(context)) {
                            android.widget.Toast.makeText(context, "No music app found", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Open music app", maxLines = 1) }
                }
                else -> {
                    Text(np.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(np.artist, np.appLabel).filter { it.isNotBlank() }.joinToString(" · "),
                        fontSize = 12.sp,
                        color = Color(0xFF9BB5A8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { MusicDeck.previous(context) }) { Text("⏮ Prev") }
                        Button(onClick = { MusicDeck.togglePlay(context); nowPlaying = np.copy(playing = !np.playing) }) {
                            Text(if (np.playing) "Pause" else "Play")
                        }
                        TextButton(onClick = { MusicDeck.next(context) }) { Text("Next ⏭") }
                    }
                }
            }
        }
    }
}

/** Which slice of the home screen to show. HOME is the calm view; the rest live under Attaché. */
private enum class HomeMode { HOME, TASKS, CALENDAR, CHALLENGES }

private fun homeModeOf(section: AppSection): HomeMode = when (section) {
    AppSection.TASKS -> HomeMode.TASKS
    AppSection.CALENDAR -> HomeMode.CALENDAR
    AppSection.CHALLENGES -> HomeMode.CHALLENGES
    else -> HomeMode.HOME
}

@Composable
private fun MinimalHomeScreen(
    state: PlushieState,
    activePoster: SaveRoomPoster?,
    onPosterCta: (String) -> Unit = {},
    sensorStatus: String,
    lowLightNightOps: Boolean,
    remainingSeconds: Int,
    timerRunning: Boolean,
    animTick: Int,
    newTaskTitle: String,
    onNewTaskChange: (String) -> Unit,
    onDismissGuide: () -> Unit,
    onClearUnlockTip: () -> Unit,
    onOpenMysteryBox: () -> Unit,
    onToggleTimer: () -> Unit,
    onCompleteNow: () -> Unit,
    onCureBreach: (Boolean) -> Unit,
    onOpenSanctuary: () -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (TodoItem) -> Unit,
    onRemoveTask: (TodoItem) -> Unit,
    onScheduleAlarm: (TodoItem) -> Unit,
    onScheduleCalendar: (TodoItem) -> Unit,
    mode: HomeMode = HomeMode.HOME,
    onOpenTasks: () -> Unit = {},
    onSetFocusMinutes: (Int) -> Unit = {},
    onUseBeacon: () -> Unit = {},
    showPetCard: Boolean = false
) {
    val activePet = ProgressionCatalog.allPets.firstOrNull { it.id == state.activePetId }
        ?: ProgressionCatalog.allPets.first()
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val isBreach = state.breachAlertActive || state.breachActive
    val boxReady = state.lastMysteryBoxDayKey != todayKey()
    // Calm focus mode: while a block runs, home shows only the clock, the task and music.
    val home = mode == HomeMode.HOME && !timerRunning

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (home && !state.firstTimeGuideDismissed) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF16241E))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FIRST-TIME OPERATOR BRIEFING", color = Color(0xFF39D98A), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        Text(
                            "1. Hold phone face-down 1.5s or tap Start Focus to lock distractions & earn FP.\n2. Grow 9 saplings in the 3x3 Garden, sell full harvests, and claim capped RE Vault relics.\n3. Open your Daily Mystery Box for Dark Chocolates (up to rare 100% Cacao!).",
                            color = Color(0xFFEAF3EE),
                            fontSize = 12.sp
                        )
                        OutlinedButton(onClick = onDismissGuide, modifier = Modifier.fillMaxWidth()) {
                            Text("Got It — Hide Guide", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (home && state.latestUnlockTip.isNotBlank()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2A1A))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(state.latestUnlockTip, color = Color(0xFFE5B54B), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onClearUnlockTip) { Text("OK", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }

        if (home && activePoster != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF18221D))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(activePoster.badgeTag, color = Color(0xFFE5B54B), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text(activePoster.title, color = Color(0xFFEAF3EE), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text(activePoster.message, color = Color(0xFFB5C7BE), fontSize = 12.sp)
                        if (activePoster.targetSection.isNotBlank() && activePoster.ctaLabel.isNotBlank()) {
                            OutlinedButton(onClick = { onPosterCta(activePoster.targetSection) }) {
                                Text(activePoster.ctaLabel, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (mode == HomeMode.HOME && isBreach) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1216))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("QUARANTINE BREACH — CARE & GROWTH LOCKED", color = Color(0xFFFF5C6C), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        Text("Herbs: ${state.greenHerbsCount} • Sprays: ${state.firstAidSpraysCount}", color = Color(0xFFEAF3EE), fontSize = 12.sp, maxLines = 1, softWrap = false)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onCureBreach(false) },
                                enabled = state.greenHerbsCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Use Green Herb", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { onCureBreach(true) },
                                enabled = state.firstAidSpraysCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Use First Aid Spray", maxLines = 1, softWrap = false)
                            }
                        }
                        if (state.scoutBeacons > 0) {
                            OutlinedButton(onClick = onUseBeacon, modifier = Modifier.fillMaxWidth()) {
                                Text("Deploy Scout Beacon (${state.scoutBeacons})", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (mode == HomeMode.HOME && timerRunning) item {
            CalmFocusCard(
                state = state,
                timeText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                onPause = onToggleTimer,
                onEndBlock = onCompleteNow
            )
        }

        if (home) item {
            Card(colors = CardDefaults.cardColors(containerColor = if (isBreach) Color(0xFF281216) else if (lowLightNightOps) Color(0xFF101814) else Color(0xFF131C18))) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isBreach) "CONTAINMENT BREACH ACTIVE" else if (lowLightNightOps) "SAVE ROOM • NIGHT-OPS" else "SAVE ROOM TIMER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBreach) Color(0xFFFF5C6C) else Color(0xFFB5C7BE),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBreach) Color(0xFFFF5C6C) else Color(0xFF39D98A),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = sensorStatus,
                        fontSize = 11.sp,
                        color = Color(0xFF9BB5A8),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (!timerRunning) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onSetFocusMinutes(state.focusMinutes - 5) }, enabled = state.focusMinutes > 5) { Text("−5") }
                            Text("${state.focusMinutes} min block", fontSize = 13.sp, maxLines = 1, softWrap = false)
                            TextButton(onClick = { onSetFocusMinutes(state.focusMinutes + 5) }, enabled = state.focusMinutes < 180) { Text("+5") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 25, 45, 60).forEach { m ->
                                FilterChip(
                                    selected = state.focusMinutes == m,
                                    onClick = { onSetFocusMinutes(m) },
                                    label = { Text("$m", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onToggleTimer) {
                            Text(if (timerRunning) "Pause" else "Start Focus", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onCompleteNow) {
                            Text("Finish Block", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (home) item {
            val open = state.tasks.filterNot { it.done }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Today's top 3", fontWeight = FontWeight.Bold)
                    if (open.isEmpty()) {
                        Text("No open tasks. Add one in Attaché → Tasks.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        open.take(3).forEach { t ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = false, onCheckedChange = { onToggleTask(t) })
                                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (open.size > 3) Text("+${open.size - 3} more", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onOpenTasks) { Text("All tasks") }
                }
            }
        }
        if (home) item {
            val boxRes = drawableIdOrZero(LocalContext.current, "prop_mystery_box")
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (boxRes != 0) {
                        Image(painter = painterResource(boxRes), contentDescription = "Mystery Box", contentScale = ContentScale.Fit, modifier = Modifier.size(44.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Save Room Mystery Box", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), fontSize = 13.sp, maxLines = 1, softWrap = false)
                        Text(
                            text = if (boxReady) "Ready to unseal today's reward!" else state.lastMysteryBoxRewardText.ifBlank { "Claimed today" },
                            color = Color(0xFFB5C7BE),
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(onClick = onOpenMysteryBox, enabled = boxReady) {
                        Text(if (boxReady) "Open" else "Opened", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (mode == HomeMode.CHALLENGES) item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Latest Updates & Daily Challenges", fontWeight = FontWeight.Bold, color = Color(0xFF39D98A), fontSize = 13.sp, maxLines = 1, softWrap = false)
                    Text("• Focus Challenge: ${if (state.levelFocusDone) "Done" else "Complete 1 focus block"}", color = Color(0xFFEAF3EE), fontSize = 12.sp, maxLines = 1, softWrap = false)
                    Text("• Reels Discipline: ${state.dailyReelsWatched}/${state.dailyReelsCap} watched today", color = Color(0xFFEAF3EE), fontSize = 12.sp, maxLines = 1, softWrap = false)
                    Text("• Update: 30-Lv Overclock, 100% Dark Cacao & Scroll Counter active", color = Color(0xFFB5C7BE), fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        if (mode == HomeMode.CALENDAR) item {
            StreakCalendarCard(state = state)
        }

        if (showPetCard) item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18)),
                modifier = Modifier.fillMaxWidth().clickable { onOpenSanctuary() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.sanctuaryMode == SanctuaryMode.FOREST) state.selectedPlot.species?.displayName ?: state.selectedForestSpecies.displayName else state.petDisplayName(activePet),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFFEAF3EE),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (state.sanctuaryMode == SanctuaryMode.FOREST)
                                "3x3 Garden ${state.maturePlotCount}/9 mature • Tap"
                            else
                                "${activePet.biome.label} • Stage ${state.petGrowthStage(activePet)} • Tap to interact",
                            color = Color(0xFFB5C7BE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                        if (state.sanctuaryMode == SanctuaryMode.FOREST) {
                            TreeSpriteFrame(
                                plot = state.selectedPlot,
                                breach = isBreach,
                                animTick = animTick,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PetSpriteFrame(
                                petPrefix = activePet.prefix,
                                stage = state.petGrowthStage(activePet),
                                moodHappy = !isBreach && state.levelFocusDone,
                                breach = isBreach,
                                roaming = state.petRoamingEnabled,
                                animTick = animTick,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        if (mode == HomeMode.CHALLENGES) item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Reels Trend: ${state.dailyReelsWatched} / ${state.dailyReelsCap} today",
                        color = if (state.dailyReelsWatched > state.dailyReelsCap) Color(0xFFFF5C6C) else Color(0xFF39D98A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    ReelsLineChart(values = state.reelsDaySeries, modifier = Modifier.height(84.dp))
                }
            }
        }

        if (mode == HomeMode.TASKS) item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = onNewTaskChange,
                    placeholder = { Text("Add a task...", maxLines = 1, softWrap = false) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onAddTask) { Text("Add", maxLines = 1, softWrap = false) }
            }
        }

        if (mode == HomeMode.TASKS) items(state.tasks, key = { it.id }) { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF22332B), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (item.done) "[x]" else "[ ]",
                        color = if (item.done) Color(0xFF39D98A) else Color(0xFFB5C7BE),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onToggleTask(item) }.padding(end = 10.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = item.title,
                        color = if (item.done) Color(0xFF7D9389) else Color(0xFFEAF3EE),
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f).clickable { onToggleTask(item) }
                    )
                    IconButton(onClick = { onRemoveTask(item) }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove task", tint = Color(0xFF9FB4AA))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onScheduleAlarm(item) }) {
                        Text("Alarm", fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { onScheduleCalendar(item) }) {
                        Text("Calendar", fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SanctuaryScreen(
    state: PlushieState,
    soundEffects: SaveRoomSoundEffects,
    updateState: ((PlushieState) -> PlushieState) -> Unit,
    lowLightNightOps: Boolean,
    animTick: Int,
    squeezeScale: Float,
    tiltRoll: Float,
    tiltPitch: Float,
    petNameDraft: String,
    onPetNameDraftChange: (String) -> Unit,
    onCureBreach: (Boolean) -> Unit,
    onSwitchMode: (SanctuaryMode) -> Unit,
    onToggleBackdrop: () -> Unit,
    onToggleRoaming: () -> Unit,
    onPetAndSqueeze: () -> Unit,
    onFeedPet: () -> Unit,
    onSelectBiome: (Biome) -> Unit,
    onSelectOrUnlockHabitat: (HabitatSpec) -> Unit,
    onSelectOrUnlockPet: (PetSpec) -> Unit,
    onSavePetName: (String) -> Unit,
    onSelectPlotIndex: (Int) -> Unit,
    onPlantSaplingInSlot: (Int, TreeSpecies) -> Unit,
    onNurtureSlot: (Int) -> Unit,
    onHarvestAndSellGarden: () -> Unit
) {
    val activePet = ProgressionCatalog.allPets.firstOrNull { it.id == state.activePetId }
        ?: ProgressionCatalog.allPets.first()
    val activeHabitat = state.activeHabitatFor(state.activeBiome)
    val isBreach = state.breachAlertActive || state.breachActive
    val equippedProps = LevelPropCatalog.props.filter { it.id in state.attachedPropIds }

    val motionTransition = rememberInfiniteTransition(label = "pet_life")
    val phase by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831853f,
        animationSpec = infiniteRepeatable(animation = tween(2800), repeatMode = RepeatMode.Restart),
        label = "life_phase"
    )

    val roamX = if (state.petRoamingEnabled) {
        when (activePet.biome) {
            Biome.WATER -> kotlin.math.cos(phase) * 26f
            Biome.AIR -> kotlin.math.sin(phase * 0.8f) * 22f
            Biome.LAND -> kotlin.math.sin(phase) * 14f
        } + (tiltRoll * 12f)
    } else {
        when (activePet.biome) {
            Biome.WATER -> kotlin.math.sin(phase * 0.7f) * 4f
            Biome.AIR -> kotlin.math.cos(phase * 0.9f) * 5f
            Biome.LAND -> 0f
        } + (tiltRoll * 4f)
    }

    val roamY = if (state.petRoamingEnabled) {
        when (activePet.biome) {
            Biome.WATER -> kotlin.math.sin(phase * 1.5f) * 10f
            Biome.AIR -> kotlin.math.cos(phase * 1.3f) * 12f
            Biome.LAND -> kotlin.math.abs(kotlin.math.sin(phase * 2f)) * -5f
        } + (tiltPitch * 10f)
    } else {
        when (activePet.biome) {
            Biome.WATER -> kotlin.math.sin(phase * 1.2f) * 4f
            Biome.AIR -> kotlin.math.sin(phase * 1.6f) * 5f
            Biome.LAND -> kotlin.math.abs(kotlin.math.sin(phase * 1.4f)) * -2.5f
        } + (tiltPitch * 4f)
    }

    val idleBreathScale = if (!state.petRoamingEnabled && squeezeScale >= 1f) {
        1f + (kotlin.math.sin(phase * 1.5f) * 0.035f)
    } else 1f

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = state.sanctuaryMode == SanctuaryMode.PET_ROOM,
                    onClick = { onSwitchMode(SanctuaryMode.PET_ROOM) },
                    label = { Text("Pet Room", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = state.sanctuaryMode == SanctuaryMode.FOREST,
                    onClick = { onSwitchMode(SanctuaryMode.FOREST) },
                    label = { Text("3x3 Garden", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = state.saveRoomBackdropMode,
                    onClick = onToggleBackdrop,
                    label = { Text("Save Room", maxLines = 1, softWrap = false) }
                )
            }
        }

        if (isBreach) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1216))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("BREACH LOCKED — Cure before Pet/Feed/Grow", color = Color(0xFFFF5C6C), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onCureBreach(false) }, enabled = state.greenHerbsCount > 0, modifier = Modifier.weight(1f)) {
                                Text("Herb (${state.greenHerbsCount})", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = { onCureBreach(true) }, enabled = state.firstAidSpraysCount > 0, modifier = Modifier.weight(1f)) {
                                Text("Spray (${state.firstAidSpraysCount})", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (state.sanctuaryMode == SanctuaryMode.PET_ROOM) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Biome.entries.forEach { b ->
                        FilterChip(
                            selected = state.activeBiome == b,
                            onClick = { onSelectBiome(b) },
                            label = { Text(b.label, maxLines = 1, softWrap = false) }
                        )
                    }
                    FilterChip(
                        selected = state.petRoamingEnabled,
                        onClick = onToggleRoaming,
                        label = { Text(if (state.petRoamingEnabled) "Roam: ON" else "Roam: OFF", maxLines = 1, softWrap = false) }
                    )
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                    Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                        HabitatBackdrop(
                            mode = SanctuaryMode.PET_ROOM,
                            biome = state.activeBiome,
                            activeHabitat = activeHabitat,
                            saveRoomBackdrop = state.saveRoomBackdropMode,
                            breach = isBreach,
                            nightOps = lowLightNightOps,
                            attachedProps = equippedProps,
                            activePetId = activePet.id,
                            activeSpeciesId = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        PetSpriteFrame(
                            petPrefix = activePet.prefix,
                            stage = state.petGrowthStage(activePet),
                            moodHappy = !isBreach,
                            breach = isBreach,
                            roaming = state.petRoamingEnabled,
                            animTick = animTick,
                            modifier = Modifier
                                .size(134.dp)
                                .align(Alignment.Center)
                                .offset(x = roamX.dp, y = roamY.dp)
                                .graphicsLayer {
                                    scaleX = squeezeScale * idleBreathScale
                                    scaleY = if (squeezeScale < 1f) 1.12f else idleBreathScale
                                }
                                .clickable { onPetAndSqueeze() }
                        )
                    }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${state.petDisplayName(activePet)} • Stage ${state.petGrowthStage(activePet)} • ${activeHabitat.name}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEAF3EE),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "Bond ${state.axolotlAffection}% • Fullness ${state.axolotlHunger}% • ${activeHabitat.affinityBuffText}",
                            color = Color(0xFFB5C7BE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onPetAndSqueeze, enabled = !isBreach, modifier = Modifier.weight(1f)) {
                                Text("Pet & Squeeze", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onFeedPet, enabled = !isBreach && state.focusPoints >= 10, modifier = Modifier.weight(1f)) {
                                Text("Feed (10 FP)", maxLines = 1, softWrap = false)
                            }
                        }
                        if (state.energyRations > 0) {
                            val rationRes = drawableIdOrZero(LocalContext.current, "item_energy_ration")
                            OutlinedButton(
                                onClick = {
                                    soundEffects.playHerbChime()
                                    updateState { s ->
                                        s.copy(
                                            energyRations = (s.energyRations - 1).coerceAtLeast(0),
                                            axolotlHunger = (s.axolotlHunger + 25).coerceIn(0, 100)
                                        )
                                    }
                                },
                                enabled = !isBreach,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (rationRes != 0) {
                                    Image(painter = painterResource(rationRes), contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text("Energy Ration ×${state.energyRations} (+25 fullness)", maxLines = 1, softWrap = false)
                            }
                        }
                        if (state.canNamePets) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = petNameDraft,
                                    onValueChange = onPetNameDraftChange,
                                    label = { Text("Custom Name", maxLines = 1, softWrap = false) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = { onSavePetName(activePet.id) }) { Text("Save", maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                }
            }

            item {
                Text("${state.activeBiome.label} Habitats (Level Rewards)", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), maxLines = 1, softWrap = false)
            }

            items(HabitatCatalog.habitatsForBiome(state.activeBiome), key = { it.id }) { hab ->
                val unlocked = state.sanctuaryLevel >= hab.unlockLevel
                val isSelected = activeHabitat.id == hab.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${hab.name} (Lv.${hab.unlockLevel})", fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Text(
                            text = "Reward: +${hab.rewardFp} FP, +${hab.rewardHerbs} Herb • ${hab.affinityBuffText}",
                            color = if (unlocked) Color(0xFF39D98A) else Color(0xFFB5C7BE),
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(onClick = { onSelectOrUnlockHabitat(hab) }, enabled = unlocked) {
                        Text(if (isSelected) "Active" else if (unlocked) "Use" else "Lv.${hab.unlockLevel}", maxLines = 1, softWrap = false)
                    }
                }
            }

            item {
                Text("${state.activeBiome.label} Pets", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
            }

            items(ProgressionCatalog.allPets.filter { it.biome == state.activeBiome }, key = { it.id }) { pet ->
                val owned = pet.id in state.unlockedPetIds
                val levelOk = state.sanctuaryLevel >= pet.unlockLevel
                val canAfford = !owned && levelOk && state.focusPoints >= pet.unlockCostFp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.petDisplayName(pet), fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Text(
                            text = if (owned) "Unlocked" else if (!levelOk) "Unlocks at Lv.${pet.unlockLevel}" else "${pet.unlockCostFp} FP to unlock",
                            color = if (owned) Color(0xFF39D98A) else Color(0xFFE5B54B),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(onClick = { onSelectOrUnlockPet(pet) }, enabled = owned || canAfford) {
                        Text(
                            text = if (pet.id == state.activePetId) "Active" else if (owned) "Select" else "Unlock",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        } else {
            val selIdx = state.selectedGardenIndex.coerceIn(0, 8)
            val selPlot = state.selectedPlot

            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                    Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                        HabitatBackdrop(
                            mode = SanctuaryMode.FOREST,
                            biome = state.activeBiome,
                            activeHabitat = activeHabitat,
                            saveRoomBackdrop = state.saveRoomBackdropMode,
                            breach = isBreach,
                            nightOps = lowLightNightOps,
                            attachedProps = equippedProps,
                            activePetId = activePet.id,
                            activeSpeciesId = selPlot.species?.id,
                            modifier = Modifier.fillMaxSize()
                        )
                        TreeSpriteFrame(
                            plot = selPlot,
                            breach = isBreach,
                            animTick = animTick,
                            modifier = Modifier.size(120.dp).align(Alignment.BottomCenter).padding(bottom = 8.dp)
                        )
                    }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Slot #${selIdx + 1}: ${selPlot.species?.displayName ?: "Empty Soil"} • St.${selPlot.stage}/4 • Mature ${state.maturePlotCount}/9",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEAF3EE),
                            maxLines = 1,
                            softWrap = false
                        )
                        for (row in 0 until 3) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                for (col in 0 until 3) {
                                    val idx = row * 3 + col
                                    val slot = state.gardenPlots9[idx]
                                    val selectedSlot = idx == selIdx
                                    val slotBorder = when {
                                        selectedSlot -> Color(0xFFE5B54B)
                                        slot.isMature -> Color(0xFF39D98A)
                                        else -> Color(0xFF283B32)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(Color(0xFF0E1613), RoundedCornerShape(8.dp))
                                            .border(if (selectedSlot || slot.isMature) 2.dp else 1.dp, slotBorder, RoundedCornerShape(8.dp))
                                            .clickable { onSelectPlotIndex(idx) }
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "#${idx + 1} ${slot.species?.displayName?.take(5) ?: "Empty"}",
                                            color = Color(0xFFEAF3EE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = if (slot.species == null) "Seedling Slot" else if (slot.isMature) "Ready" else "St.${slot.stage}/4",
                                            color = if (slot.isMature) Color(0xFF39D98A) else Color(0xFFB5C7BE),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        if (state.allNineMature) {
                            Button(onClick = onHarvestAndSellGarden, modifier = Modifier.fillMaxWidth()) {
                                Text("Sell Full 3x3 Garden (+FP, Herbs & Spray)", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            item {
                Text("Plant Sapling in Slot #${selIdx + 1}", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(6.dp))
                BotanicalCatalog.allSpecies.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { sp ->
                            val lvlOk = state.sanctuaryLevel >= sp.unlockLevel
                            OutlinedButton(
                                onClick = { onPlantSaplingInSlot(selIdx, sp) },
                                enabled = !isBreach && lvlOk && state.focusPoints >= sp.plantCostFp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (!lvlOk) "${sp.displayName.substringBefore(" ")} Lv.${sp.unlockLevel}" else "${sp.displayName.substringBefore(" ")} ${sp.plantCostFp}FP",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nurture Slot #${selIdx + 1}", fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Text(
                            text = if (selPlot.species == null) "Plant a sapling first" else "${selPlot.species.displayName} • Stage ${selPlot.stage}/4 (30 FP)",
                            color = Color(0xFFB5C7BE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = { onNurtureSlot(selIdx) },
                        enabled = !isBreach && selPlot.species != null && selPlot.stage < 4 && state.focusPoints >= 30
                    ) {
                        Text(if (selPlot.isMature) "Mature" else "Grow 30 FP", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketplaceScreen(
    state: PlushieState,
    onBuyProp: (RewardPropSpec) -> Unit,
    onBuySapling: (TreeSpecies) -> Unit,
    onApplyFertilizer: () -> Unit,
    onTradeHerb: () -> Unit,
    onTradeSpray: () -> Unit,
    onTradeRibbon: () -> Unit,
    onBuyRation: () -> Unit = {},
    onBuyBeacon: () -> Unit = {}
) {
    val ctx = LocalContext.current
    var marketTab by remember { mutableStateOf("Relics") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = marketTab == "Relics",
                    onClick = { marketTab = "Relics" },
                    label = { Text("Pets & Relics", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = marketTab == "Plants",
                    onClick = { marketTab = "Plants" },
                    label = { Text("Saplings & Botanicals", maxLines = 1, softWrap = false) }
                )
            }
        }

        if (marketTab == "Relics") {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (state.isMultiPropOverclock) "OVERCLOCK ACTIVE: Equip up to ${state.maxAllowedProps} props!" else "Prop Slots: ${state.attachedPropIds.size}/${state.maxAllowedProps} (Multi-Prop unlocks after Lv.30)",
                            fontWeight = FontWeight.Bold,
                            color = if (state.isMultiPropOverclock) Color(0xFFE5B54B) else Color(0xFF39D98A),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onTradeHerb, enabled = state.focusPoints >= 25, modifier = Modifier.weight(1f)) {
                                Text("+Herb (25 FP)", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onTradeRibbon, enabled = state.focusPoints >= 30, modifier = Modifier.weight(1f)) {
                                Text("+Ribbon (30 FP)", maxLines = 1, softWrap = false)
                            }
                        }
                        Button(onClick = onTradeSpray, enabled = state.focusPoints >= 60, modifier = Modifier.fillMaxWidth()) {
                            Text("Breach Antidote Spray (60 FP)", maxLines = 1, softWrap = false)
                        }
                        listOf(
                            Triple("item_energy_ration", "Energy Ration (35 FP) · +25 pet fullness", 35 to onBuyRation),
                            Triple("item_scout_beacon", "Scout Beacon (80 FP) · absorbs one breach", 80 to onBuyBeacon)
                        ).forEach { (res, label, costAndAction) ->
                            val rid = drawableIdOrZero(ctx, res)
                            OutlinedButton(
                                onClick = costAndAction.second,
                                enabled = state.focusPoints >= costAndAction.first,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (rid != 0) {
                                    Image(painter = painterResource(rid), contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            items(LevelPropCatalog.props, key = { it.id }) { prop ->
                val attached = prop.id in state.attachedPropIds
                val levelMet = state.sanctuaryLevel >= prop.unlockLevel
                val resId = drawableIdOrZero(ctx, prop.drawableName)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(resId),
                            contentDescription = prop.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${prop.title} (Lv.${prop.unlockLevel})", fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Text(prop.buffSummary, color = Color(0xFFB5C7BE), fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onBuyProp(prop) },
                        enabled = attached || (levelMet && state.focusPoints >= prop.costFp)
                    ) {
                        Text(
                            text = if (attached) "Equipped" else if (!levelMet) "Lv.${prop.unlockLevel}" else "${prop.costFp} FP",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        } else {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3x3 Garden Fertilizer & Sapling Nursery", fontWeight = FontWeight.Bold, color = Color(0xFF39D98A), maxLines = 1, softWrap = false)
                        Text("Slot #${state.selectedGardenIndex + 1} • Mature plots: ${state.maturePlotCount}/9", color = Color(0xFFB5C7BE), fontSize = 12.sp, maxLines = 1, softWrap = false)
                        Button(
                            onClick = onApplyFertilizer,
                            enabled = state.selectedPlot.species != null && !state.selectedPlot.isMature && state.focusPoints >= 45,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply 3x3 Fertilizer (+3 Growth • 45 FP)", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            items(BotanicalCatalog.allSpecies, key = { it.id }) { sp ->
                val lvlOk = state.sanctuaryLevel >= sp.unlockLevel
                val resId = drawableIdOrZero(ctx, "${sp.prefix}_growth_01")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(resId),
                            contentDescription = sp.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sp.displayName} (Lv.${sp.unlockLevel})", fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Text(sp.growthRateNote, color = Color(0xFFB5C7BE), fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onBuySapling(sp) },
                        enabled = lvlOk && state.focusPoints >= sp.plantCostFp
                    ) {
                        Text(
                            text = if (!lvlOk) "Lv.${sp.unlockLevel}" else "Plant ${sp.plantCostFp}FP",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReRewardsVaultScreen(
    state: PlushieState,
    onClaimVaultReward: (ReRewardItem) -> Unit,
    onConsumeDarkChoc: (DarkChocTier) -> Unit
) {
    val ctx = LocalContext.current
    val currentCycle = state.prestigeCycle
    val claimsMap = if (state.reVaultCycleIndex == currentCycle) state.reVaultClaimsInCycle else emptyMap()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RESIDENT EVIL REWARDS VAULT • CYCLE ${currentCycle + 1}", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), maxLines = 1, softWrap = false)
                    Text(
                        "Each reward is capped per 30-level loop (resets on next 30-Lv cycle).",
                        color = Color(0xFFB5C7BE),
                        fontSize = 12.sp
                    )
                }
            }
        }

        items(ReRewardCatalog.items, key = { it.id }) { item ->
            val unlocked = state.sanctuaryLevel >= item.requiredLevel
            val used = claimsMap[item.id] ?: 0
            val canClaim = unlocked && used < item.maxClaimsPerLoop
            val resId = drawableIdOrZero(ctx, item.drawableName)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (resId != 0) {
                    Image(painter = painterResource(resId), contentDescription = item.title, contentScale = ContentScale.Fit, modifier = Modifier.size(40.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${item.title} ($used/${item.maxClaimsPerLoop})", fontWeight = FontWeight.SemiBold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Text(item.tacticalEffect, color = if (unlocked) Color(0xFF39D98A) else Color(0xFF7D9389), fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
                Button(onClick = { onClaimVaultReward(item) }, enabled = canClaim) {
                    Text(
                        text = if (!unlocked) "Lv.${item.requiredLevel}" else if (used >= item.maxClaimsPerLoop) "Maxed" else "Claim",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        item {
            Text("Dark Chocolate Vault (55% to Rare 100% Cacao)", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), maxLines = 1, softWrap = false)
        }

        items(DarkChocTier.entries, key = { it.id }) { tier ->
            val qty = state.darkChocInventory[tier.id] ?: 0
            val resId = drawableIdOrZero(ctx, tier.drawableName)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (tier == DarkChocTier.CHOC_100) Color(0xFF1C2318) else Color(0xFF131C18), RoundedCornerShape(10.dp))
                    .border(1.dp, if (tier == DarkChocTier.CHOC_100) Color(0xFFE5B54B) else Color(0xFF22332B), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (resId != 0) {
                    Image(painter = painterResource(resId), contentDescription = tier.title, contentScale = ContentScale.Fit, modifier = Modifier.size(40.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${tier.title} • x$qty (${tier.rarityTag})", fontWeight = FontWeight.SemiBold, color = if (tier == DarkChocTier.CHOC_100) Color(0xFFE5B54B) else Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Text(tier.buffText, color = Color(0xFFB5C7BE), fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
                Button(onClick = { onConsumeDarkChoc(tier) }, enabled = qty > 0) {
                    Text(if (qty > 0) "Use" else "0", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun MotivationCornerScreen(
    state: PlushieState,
    onCheerSqueeze: () -> Unit,
    onStartQuickFocus: () -> Unit
) {
    val squad = ProgressionCatalog.allPets.filter { it.id in state.unlockedPetIds }
    var fastTick by remember { mutableIntStateOf(0) }   // quotes: slow
    var danceTick by remember { mutableIntStateOf(0) }  // squad dance frames: fast
    var cuteActionTag by remember { mutableStateOf("Happy Hop!") }

    val cuteActions = listOf("Happy Hop!", "Heart Burst!", "Star Wiggle!", "Cozy Spin!", "Squad Salute!")
    val quotes = listOf(
        "Save Room secured — lock in for one clean block!",
        "Your squad is cheering! Every minute builds your streak.",
        "Nurture your 3x3 garden — rare 100% Cacao awaits!",
        "Zero distractions in the perimeter. You've got this!",
        "Small focus blocks stack into massive 30-level loops!"
    )

    // Calm cadence: one quote every 20 s (was 2.6 s) so it doesn't pull focus
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000L)
            fastTick += 1
            cuteActionTag = cuteActions[Random.nextInt(cuteActions.size)]
        }
    }

    // The squad keeps dancing: a new cheer frame / hop every 650 ms
    LaunchedEffect(Unit) {
        while (true) {
            delay(650L)
            danceTick += 1
        }
    }

    val line = quotes[fastTick % quotes.size]
    val bgRes = drawableIdOrZero(LocalContext.current, "bg_motivation_sanctuary")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    if (bgRes != 0) {
                        Image(painter = painterResource(bgRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x880B100E)))
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MOTIVATION CORNER • $cuteActionTag", fontWeight = FontWeight.Bold, color = Color(0xFF39D98A), maxLines = 1, softWrap = false)
                        Text(line, color = Color(0xFFEAF3EE), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            fastTick += 1
                            cuteActionTag = cuteActions[Random.nextInt(cuteActions.size)]
                            onCheerSqueeze()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Squad Cheer (+Bond)", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onStartQuickFocus, modifier = Modifier.weight(1f)) {
                        Text("Start 15m Focus", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cheering Squad (${squad.size})", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), maxLines = 1, softWrap = false)
                    squad.chunked(3).forEachIndexed { rowIdx, rowPets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowPets.forEachIndexed { colIdx, pet ->
                                val jumpOffset = if ((danceTick + rowIdx + colIdx) % 2 == 0) (-5).dp else 0.dp
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .offset(y = jumpOffset)
                                        .background(Color(0xFF0E1613), RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PetSpriteFrame(
                                        petPrefix = pet.prefix,
                                        stage = state.petGrowthStage(pet),
                                        moodHappy = true,
                                        breach = false,
                                        roaming = false,
                                        cheering = true,
                                        animTick = danceTick + colIdx,
                                        modifier = Modifier.size(68.dp)
                                    )
                                    Text(
                                        text = state.petDisplayName(pet),
                                        color = Color(0xFFEAF3EE),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelsLoopScreen(
    state: PlushieState,
    onToggleOutdoorTask: () -> Unit,
    onPickStravaProof: () -> Unit,
    onCompleteLevel: () -> Unit
) {
    val tpl = ProgressionCatalog.templateForLevel(state.sanctuaryLevel)
    val reward = tpl.baseFpReward + (state.prestigeCycle * 50)
    val reelsOk = state.dailyReelsWatched <= state.dailyReelsCap
    val ready = state.levelFocusDone && state.levelOutdoorDone && reelsOk
    val attachedProps = LevelPropCatalog.props.filter { it.id in state.attachedPropIds }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.isMultiPropOverclock) item {
            val emblem = drawableIdOrZero(LocalContext.current, "item_overclock_emblem")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1C2318), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFE5B54B), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (emblem != 0) {
                    Image(painter = painterResource(emblem), contentDescription = "Overclock Emblem", contentScale = ContentScale.Fit, modifier = Modifier.size(44.dp))
                }
                Column {
                    Text("OVERCLOCK EMBLEM", color = Color(0xFFE5B54B), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    Text("Loop cleared. Equip up to ${state.maxAllowedProps} props until Lv.${(state.prestigeCycle * 30) + 5}.", color = Color(0xFFEAF3EE), fontSize = 11.sp)
                }
            }
        }

        item {
            Text(
                text = "${ProgressionCatalog.prestigeBadge(state.sanctuaryLevel)} — ${tpl.title}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF39D98A),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "30-Lv Cycle ${state.prestigeCycle + 1} • Reward: +$reward FP • Props: ${attachedProps.size}/${state.maxAllowedProps}",
                color = Color(0xFFE5B54B),
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Focus: ${tpl.focusGoalText} (${if (state.levelFocusDone) "Done" else "Pending"})", color = Color(0xFFEAF3EE))
                    Text("2. Reels Cap: ${state.dailyReelsWatched}/${state.dailyReelsCap} (${if (reelsOk) "OK" else "Over"})", color = Color(0xFFEAF3EE))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleOutdoorTask() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("3. Outdoor: ${tpl.outdoorGoalText}", color = Color(0xFFEAF3EE), modifier = Modifier.weight(1f))
                        Text(
                            text = if (state.levelOutdoorDone) "DONE" else "CHECK",
                            color = if (state.levelOutdoorDone) Color(0xFF39D98A) else Color(0xFFE5B54B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(onClick = onPickStravaProof, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (state.stravaProofUri.isNotBlank()) "Strava Proof Verified" else "Attach Strava Workout Screenshot",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onCompleteLevel,
                enabled = ready,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (ready) "Advance Lv.${state.sanctuaryLevel + 1} (+$reward FP)" else "Complete Objectives to Advance",
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Attached Relics & Active Buffs", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    val ctx = LocalContext.current
                    attachedProps.forEach { prop ->
                        val resId = drawableIdOrZero(ctx, prop.drawableName)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (resId != 0) {
                                Image(painter = painterResource(resId), contentDescription = prop.title, contentScale = ContentScale.Fit, modifier = Modifier.size(34.dp))
                            }
                            Column {
                                Text(prop.title, color = Color(0xFFEAF3EE), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                Text(prop.buffSummary, color = Color(0xFF39D98A), fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelsLineChart(values: List<Int>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(120.dp).background(Color(0xFF0E1613), RoundedCornerShape(10.dp)).padding(10.dp)) {
        if (values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
        val stepX = size.width / (values.size - 1).toFloat()
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v.toFloat() / maxVal) * size.height)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = Color(0xFFE5B54B), radius = 4f, center = Offset(x, y))
        }
        drawPath(path = path, color = Color(0xFF39D98A), style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

@Composable
private fun ReelsAnalyticsScreen(
    state: PlushieState,
    onLogReel: (Int) -> Unit,
    onResetReels: () -> Unit,
    onChangeCap: (Int) -> Unit,
    onChangeScrollRatio: (Int) -> Unit,
    onSaveInstaHandle: (String) -> Unit,
    onLinkGmail: (String) -> Unit,
    watcherOn: Boolean = false,
    onEnableWatcher: () -> Unit = {}
) {
    var period by remember { mutableStateOf("Day") }
    var emailInput by remember(state.linkedGmail) { mutableStateOf(state.linkedGmail) }
    var instaInput by remember(state.linkedInstaHandle) { mutableStateOf(state.linkedInstaHandle) }
    val chartValues = when (period) {
        "Month" -> state.reelsMonthSeries
        "Year" -> state.reelsYearSeries
        else -> state.reelsDaySeries
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = if (watcherOn) Color(0xFF13241B) else Color(0xFF241F12))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (watcherOn) "Automatic reel counter: ON" else "Automatic reel counter: OFF",
                        fontWeight = FontWeight.Bold,
                        color = if (watcherOn) Color(0xFF39D98A) else Color(0xFFE5B54B),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "Counts Instagram reels automatically — one per new reel, never taps or feed scrolling. " +
                            "YouTube Shorts: tap +1 on the pill. Android calls this an accessibility service; it can't read the screen, messages or typing, and stores only the daily counts.",
                        color = Color(0xFFB5C7BE),
                        fontSize = 11.sp
                    )
                    if (!watcherOn) {
                        Text(
                            "If Android says \"Restricted setting\": open App info → ⋮ (top right) → Allow restricted settings, then try again.",
                            color = Color(0xFF9BB5A8),
                            fontSize = 11.sp
                        )
                        Button(onClick = onEnableWatcher, modifier = Modifier.fillMaxWidth()) {
                            Text("Turn on: Installed apps → Save Room reel counter", maxLines = 1, softWrap = false)
                        }
                    } else {
                        Text("On OPPO/Realme phones: allow background running for Save Room in Battery settings, or Android may switch the counter off.", color = Color(0xFF9BB5A8), fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Reels / Shorts Counter: ${state.dailyReelsWatched} / ${state.dailyReelsCap}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.dailyReelsWatched > state.dailyReelsCap) Color(0xFFFF5C6C) else Color(0xFF39D98A),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Instagram ${state.instaReelsToday} · YouTube ${state.ytShortsToday} · counted automatically today",
                        color = Color(0xFFEAF3EE),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Scroll-estimated Reels/Shorts: ${state.estimatedSessionReels} (${state.scrollsPerReel} scrolls ≈ 1 Reel)",
                        color = Color(0xFFB5C7BE),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onLogReel(1) }) { Text("+1 Reel", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onLogReel(5) }) { Text("+5 Reels", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = onResetReels) { Text("Reset", maxLines = 1, softWrap = false) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily Cap:", color = Color(0xFFB5C7BE), maxLines = 1, softWrap = false)
                        OutlinedButton(onClick = { onChangeCap(-5) }) { Text("-5", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onChangeCap(5) }) { Text("+5", maxLines = 1, softWrap = false) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Scrolls/Reel:", color = Color(0xFFB5C7BE), maxLines = 1, softWrap = false)
                        OutlinedButton(onClick = { onChangeScrollRatio(-1) }) { Text("-1", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onChangeScrollRatio(1) }) { Text("+1", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personal Reels Trend ($period)", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Day", "Month", "Year").forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    ReelsLineChart(values = chartValues)
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Instagram Handle & Calendar Account", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    OutlinedTextField(
                        value = instaInput,
                        onValueChange = { instaInput = it },
                        label = { Text("Instagram Handle (@username)", maxLines = 1, softWrap = false) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveInstaHandle(instaInput) },
                        enabled = instaInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Link Handle for Scroll Tracking", maxLines = 1, softWrap = false)
                    }
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Gmail Address", maxLines = 1, softWrap = false) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onLinkGmail(emailInput) },
                        enabled = emailInput.contains("@"),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Gmail for Calendar", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    history: List<CompletedEventRecord>,
    onClearHistory: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Completed Events (${history.size})", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
            if (history.isNotEmpty()) {
                OutlinedButton(onClick = onClearHistory) { Text("Clear", maxLines = 1, softWrap = false) }
            }
        }
        if (history.isEmpty()) {
            Text("No completed sessions or milestones logged yet.", color = Color(0xFFB5C7BE))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history, key = { it.id }) { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF131C18), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.label, color = Color(0xFFEAF3EE), fontWeight = FontWeight.Medium)
                            Text(ev.timestampLabel, color = Color(0xFFB5C7BE), fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        if (ev.fpEarned > 0) {
                            Text("+${ev.fpEarned} FP", color = Color(0xFF39D98A), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

// TEMP_TEST_FEATURE: reel-counter calibration. Records scroll details only, never screen content.
@Composable
private fun ScrollProbeCard() {
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var running by remember { mutableStateOf(com.raccoon.plushie.reels.ScrollProbe.isRunning(context)) }
    var results by remember { mutableStateOf(com.raccoon.plushie.reels.ScrollProbe.results(context)) }
    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            running = com.raccoon.plushie.reels.ScrollProbe.isRunning(context)
        }
        results = com.raccoon.plushie.reels.ScrollProbe.results(context)
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TEMP QA — REEL COUNTER SCROLL PROBE", fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD), maxLines = 1, softWrap = false)
            Text(
                "Needs the reel counter switched on. Tap Start, then within 60 s: swipe 5 Instagram reels, scroll the IG feed a little, watch 3 YouTube Shorts. Come back and tap Copy.",
                color = Color(0xFFB5C7BE),
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { com.raccoon.plushie.reels.ScrollProbe.start(context); running = true },
                    enabled = !running,
                    modifier = Modifier.weight(1f)
                ) { Text(if (running) "Recording…" else "Start 60 s", maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        results = com.raccoon.plushie.reels.ScrollProbe.results(context)
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(results))
                        android.widget.Toast.makeText(context, "Copied ${results.lines().size} lines", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Copy results", maxLines = 1) }
            }
            if (results.isNotBlank()) {
                Text(results.lines().takeLast(12).joinToString("\n"), color = Color(0xFF9BB5A8), fontSize = 10.sp)
            }
        }
    }
}

// TEMP_TEST_FEATURE: Remove QaTimeLabScreen & AppSection.LAB after testing completes
@Composable
private fun QaTimeLabScreen(
    state: PlushieState,
    onFastForwardHours: (Int) -> Unit,
    onTriggerBreach: () -> Unit,
    onCureBreach: () -> Unit,
    onSqueezePet: () -> Unit,
    onPlayBreachSound: () -> Unit,
    onStepLevel: (Int) -> Unit,
    onStepMission: () -> Unit,
    onAdvancePetStage: () -> Unit,
    onAdvanceTreeStage: () -> Unit,
    onFillGarden: () -> Unit,
    onPreviewAdminBanner: () -> Unit,
    onTestReelsPill: () -> Unit,
    onResetFreshState: () -> Unit
) {
    val activePet = ProgressionCatalog.allPets.firstOrNull { it.id == state.activePetId } ?: ProgressionCatalog.allPets.first()
    val activePlot = state.selectedPlot

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { ScrollProbeCard() }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TEMP QA — 30-LV LOOP & MISSIONS", fontWeight = FontWeight.Bold, color = Color(0xFFE5B54B), maxLines = 1, softWrap = false)
                    Text(
                        "Lv.${state.sanctuaryLevel} • Overclock=${state.isMultiPropOverclock} • Focus=${state.levelFocusDone} • Outdoor=${state.levelOutdoorDone}",
                        color = Color(0xFFEAF3EE),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onStepLevel(1) }, modifier = Modifier.weight(1f)) {
                            Text("Next Lv (+1)", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onStepMission, modifier = Modifier.weight(1f)) {
                            Text("Step Mission", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onStepLevel(30) }, modifier = Modifier.weight(1f)) {
                            Text("Jump +30 Lv", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { onFastForwardHours(12) }, modifier = Modifier.weight(1f)) {
                            Text("+12h Time", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TEMP QA — PETS, 3x3 GARDEN & METALLIC SFX", fontWeight = FontWeight.Bold, color = Color(0xFF39D98A), maxLines = 1, softWrap = false)
                    Text(
                        "${activePet.name} St.${state.petGrowthStage(activePet)}/3 • Plot #${state.selectedGardenIndex + 1} St.${activePlot.stage}/4 • Mature ${state.maturePlotCount}/9",
                        color = Color(0xFFB5C7BE),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAdvancePetStage, modifier = Modifier.weight(1f)) {
                            Text("Grow Pet", maxLines = 1, softWrap = false)
                        }
                        Button(onClick = onAdvanceTreeStage, modifier = Modifier.weight(1f)) {
                            Text("Grow Tree", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onFillGarden, modifier = Modifier.weight(1f)) {
                            Text("Fill 3x3", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onSqueezePet, modifier = Modifier.weight(1f)) {
                            Text("Squeeze", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onTriggerBreach, modifier = Modifier.weight(1f)) {
                            Text("Breach", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onCureBreach, modifier = Modifier.weight(1f)) {
                            Text("Clear Breach", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPreviewAdminBanner, modifier = Modifier.weight(1f)) {
                            Text("Test Banner", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onTestReelsPill, modifier = Modifier.weight(1f)) {
                            Text("Test Reels Pill", maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(onClick = onPlayBreachSound, modifier = Modifier.fillMaxWidth()) {
                        Text("Test Metallic RE Breach SFX", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onResetFreshState, modifier = Modifier.fillMaxWidth()) {
                        Text("Reset to Fresh Lv.1 State", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAndPermissionsScreen(
    state: PlushieState,
    overlayGranted: Boolean,
    usageGranted: Boolean,
    notifGranted: Boolean,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleCareAlerts: (Boolean) -> Unit,
    onToggleCrt: () -> Unit,
    onToggleVoice: () -> Unit,
    onReopenGuide: () -> Unit,
    onTestSound: () -> Unit,
    onRequestNotifPerm: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onStartContainment: () -> Unit,
    onSaveBackup: (String) -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {}
) {
    var gmailDraft by remember(state.linkedGmail) { mutableStateOf(state.linkedGmail) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Save Room, Care & Audio Preferences", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Opt-In Floating Overlay", color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Switch(checked = state.overlayEnabled, onCheckedChange = onToggleOverlay)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pet care & daily reminders", color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Switch(checked = state.careAlertsEnabled, onCheckedChange = onToggleCareAlerts)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("CRT Scanlines", color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Switch(checked = state.crtScanlinesEnabled, onCheckedChange = { onToggleCrt() })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Spoken TTS Intro", color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                        Switch(checked = state.voiceTtsEnabled, onCheckedChange = { onToggleVoice() })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTestSound, modifier = Modifier.weight(1f)) {
                            Text("Test Sound", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onStartContainment, modifier = Modifier.weight(1f)) {
                            Text("Arm Watcher", maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(onClick = onReopenGuide, modifier = Modifier.fillMaxWidth()) {
                        Text("Show First-Time Operator Guide", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    var confirmRestore by remember { mutableStateOf(false) }
                    Text("Backup & Restore", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Text(
                        text = if (state.lastBackupAtMs > 0L)
                            "Last backup: " + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(state.lastBackupAtMs))
                        else "No backup yet",
                        color = Color(0xFFB5C7BE),
                        fontSize = 12.sp
                    )
                    Text(
                        "Saves all progress to a file you pick — phone storage or Google Drive. Nothing is sent anywhere else.",
                        color = Color(0xFF9BB5A8),
                        fontSize = 11.sp
                    )
                    Button(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) {
                        Text("Save backup file", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { confirmRestore = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Restore from backup file", maxLines = 1, softWrap = false)
                    }
                    if (confirmRestore) {
                        AlertDialog(
                            onDismissRequest = { confirmRestore = false },
                            title = { Text("Replace current progress?") },
                            text = { Text("Everything in the app will be replaced by the backup file. Your current progress is kept once as a spare copy inside the app.") },
                            confirmButton = {
                                TextButton(onClick = { confirmRestore = false; onImportBackup() }) { Text("Choose file") }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmRestore = false }) { Text("Cancel") }
                            }
                        )
                    }
                    HorizontalDivider()
                    Text("Calendar account (optional)", fontSize = 12.sp, color = Color(0xFFB5C7BE))
                    OutlinedTextField(
                        value = gmailDraft,
                        onValueChange = { gmailDraft = it },
                        label = { Text("Gmail for calendar events", maxLines = 1, softWrap = false) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveBackup(gmailDraft) },
                        enabled = gmailDraft.contains("@"),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save calendar account", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131C18))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Android System Permissions", fontWeight = FontWeight.Bold, color = Color(0xFFEAF3EE), maxLines = 1, softWrap = false)
                    Text("Notifications (Android 13+): ${if (notifGranted) "Granted" else "Needs Action"}", color = Color(0xFFB5C7BE), fontSize = 13.sp, maxLines = 1, softWrap = false)
                    Text("Display over other apps: ${if (overlayGranted) "Granted" else "Needs Action"}", color = Color(0xFFB5C7BE), fontSize = 13.sp, maxLines = 1, softWrap = false)
                    Text("Usage access (Reels/Shorts & lock): ${if (usageGranted) "Granted" else "Needs Action"}", color = Color(0xFFB5C7BE), fontSize = 13.sp, maxLines = 1, softWrap = false)
                    if (!notifGranted) {
                        Button(onClick = onRequestNotifPerm, modifier = Modifier.fillMaxWidth()) {
                            Text("Grant Notification Permission", maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Open App Info Settings", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onOpenOverlaySettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Display Over Other Apps Settings", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onOpenUsageSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Usage Access Settings", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

