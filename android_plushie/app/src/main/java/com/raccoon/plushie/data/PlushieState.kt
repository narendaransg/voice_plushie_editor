package com.raccoon.plushie.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class SanctuaryMode { PET_ROOM, FOREST }
enum class Biome(val label: String) { WATER("Water"), AIR("Air"), LAND("Land") }

enum class TreeSpecies(
    val id: String,
    val displayName: String,
    val prefix: String,
    val unlockLevel: Int,
    val plantCostFp: Int,
    val growthRateNote: String
) {
    BIRCH("birch", "Silver Birch", "tree_birch", 1, 40, "Steady 4-stage growth"),
    SAKURA("sakura", "Sakura Blossom", "tree_sakura", 2, 65, "Bonus calm & petal bloom"),
    PINE("pine", "Himalayan Pine", "tree_pine", 4, 85, "High-yield alpine timber"),
    BAMBOO("bamboo", "Bamboo Cluster", "tree_bamboo", 6, 95, "Fast-sprouting grove stalk")
}

object BotanicalCatalog {
    val allSpecies: List<TreeSpecies> = TreeSpecies.entries
    fun speciesForId(id: String?): TreeSpecies =
        allSpecies.firstOrNull { it.id == id } ?: TreeSpecies.BIRCH
}

data class HabitatSpec(
    val id: String,
    val name: String,
    val biome: Biome,
    val drawableName: String,
    val unlockLevel: Int,
    val rewardFp: Int,
    val rewardHerbs: Int,
    val affinityBuffText: String
)

object HabitatCatalog {
    val allHabitats: List<HabitatSpec> = listOf(
        HabitatSpec("water_tank", "Glass Tank", Biome.WATER, "bg_habitat_water_tank", 1, 50, 1, "+10% Bond gain"),
        HabitatSpec("water_abyss", "Abyssal Grotto", Biome.WATER, "bg_habitat_water_abyss", 4, 100, 2, "+5 FP per focus session"),
        HabitatSpec("water_reef", "Coral Reef Sanctuary", Biome.WATER, "bg_habitat_water_reef", 8, 160, 3, "+15% Bond & +5 FP"),

        HabitatSpec("air_roost", "Cloud Roost", Biome.AIR, "bg_habitat_air_roost", 1, 50, 1, "+5 FP per focus session"),
        HabitatSpec("air_aurora", "Aurora Spire", Biome.AIR, "bg_habitat_air_aurora", 4, 100, 2, "+10% Bond gain"),
        HabitatSpec("air_belfry", "Starlight Belfry", Biome.AIR, "bg_habitat_air_belfry", 8, 160, 3, "+15% Bond & +5 FP"),

        HabitatSpec("land_terrarium", "Moss Terrarium", Biome.LAND, "bg_habitat_land_terrarium", 1, 50, 1, "+10% Bond gain"),
        HabitatSpec("land_nook", "Save Room Nook", Biome.LAND, "bg_habitat_land_nook", 4, 100, 2, "+5 FP per focus session"),
        HabitatSpec("land_glade", "Ancient Glade", Biome.LAND, "bg_habitat_land_glade", 8, 160, 3, "+15% Bond & +5 FP")
    )

    fun habitatsForBiome(biome: Biome): List<HabitatSpec> =
        allHabitats.filter { it.biome == biome }
}

data class PetSpec(
    val id: String,
    val name: String,
    val biome: Biome,
    val prefix: String,
    val unlockCostFp: Int,
    val unlockLevel: Int = 1
)

data class TodoItem(
    val id: String,
    val title: String,
    val done: Boolean = false
)

data class CompletedEventRecord(
    val id: String,
    val label: String,
    val fpEarned: Int,
    val timestampLabel: String
)

data class ForestPlot(
    val id: String,
    val species: TreeSpecies?,
    val sessionsCompleted: Int = 0,
    val stageOverride: Int? = null
) {
    val isEmpty: Boolean get() = species == null
    val stage: Int
        get() = if (species == null) 0 else (stageOverride ?: when {
            sessionsCompleted >= 6 -> 4
            sessionsCompleted >= 4 -> 3
            sessionsCompleted >= 2 -> 2
            else -> 1
        })
    val isMature: Boolean get() = species != null && stage >= 4
}

data class LevelTemplate(
    val templateLevel: Int,
    val title: String,
    val focusGoalText: String,
    val outdoorGoalText: String,
    val baseFpReward: Int
)

object ProgressionCatalog {
    val allPets: List<PetSpec> = listOf(
        PetSpec("axolotl", "Axolotl #AX-01", Biome.WATER, "pet_water_axolotl", 0, 1),
        PetSpec("koi", "Sunburst Koi", Biome.WATER, "pet_water_koi", 120, 1),
        PetSpec("jelly", "Moon Jelly", Biome.WATER, "pet_water_jelly", 220, 2),
        PetSpec("wyrmling", "Night Wyrmling", Biome.AIR, "pet_air_wyrmling", 0, 1),
        PetSpec("owl", "Gale Barn-Owl", Biome.AIR, "pet_air_owl", 120, 1),
        PetSpec("moth", "Cloud Silk-Moth", Biome.AIR, "pet_air_moth", 220, 2),
        PetSpec("tortoise", "Moss Tortoise", Biome.LAND, "pet_land_tortoise", 0, 1),
        PetSpec("panda", "Dusk Red Panda", Biome.LAND, "pet_land_panda", 120, 1),
        PetSpec("fennec", "Dune Fennec", Biome.LAND, "pet_land_fennec", 220, 2)
    )

    val levels30: List<LevelTemplate> = listOf(
        LevelTemplate(1, "First Save", "Complete 1 focus block & stay under the daily app-time limit", "10m sunlight / balcony break (Strava proof optional)", 80),
        LevelTemplate(2, "Steady Ink", "Complete focus block & finish tasks", "15m phone-free outdoor walk", 90),
        LevelTemplate(3, "Scroll Brake", "Stay under the daily app-time limit", "10m outdoor stretch + hydrate with water", 100),
        LevelTemplate(4, "Deep Current", "Finish focus block in Save Room", "20m golden-hour outdoor check-in", 110),
        LevelTemplate(5, "First Grove", "Nurture 3x3 garden plot & stay focused", "25m park, coastal, or tree-lined walk", 125),
        LevelTemplate(6, "Morning Bell", "Complete a morning focus block", "15m fresh morning air before social apps", 115),
        LevelTemplate(7, "Clean Slate", "Complete to-do tasks cleanly", "Walk or cycle for a local errand", 120),
        LevelTemplate(8, "Zero Doom", "Keep daily app time under the limit", "45m screen-free evening wind-down", 130),
        LevelTemplate(9, "Iron Ribbon", "Complete focus blocks in one day", "30m outdoor walk, jog, or cycle", 140),
        LevelTemplate(10, "Sanctuary Keeper", "Hold Save Room containment", "Tech-free meal away from screens", 150),
        LevelTemplate(11, "Quiet Mind", "Complete focus block with zero breaches", "15m sky/cloud break outdoors", 145),
        LevelTemplate(12, "Rhythm Check", "Stay under the app-time limit & log progress", "Walk & talk with a friend or family member", 155),
        LevelTemplate(13, "Flow State", "Sustained focus session", "40m outdoor exploration on a new route", 160),
        LevelTemplate(14, "Task Surgeon", "Complete tasks cleanly", "Read 10 pages of a physical book outdoors", 165),
        LevelTemplate(15, "Grand Botanist", "Grow 3x3 garden trees & bond pets", "60m weekend outdoor walk or ride", 180),
        LevelTemplate(16, "Unbreakable", "Low app-time discipline check", "20m morning daylight walk after waking", 175),
        LevelTemplate(17, "Marathon Ink", "Complete focus blocks in a week", "Step outside & log a quick nature note", 185),
        LevelTemplate(18, "Minimalist Monk", "Low app time + focus blocks", "2+ hours offline outdoor reset", 195),
        LevelTemplate(19, "Echoes of Focus", "Deep Save Room session", "45m sunset walk or ride without earbuds", 200),
        LevelTemplate(20, "Vault Sentinel", "Unlock RE Vault relics & stay focused", "Outdoor walk with zero social scrolling", 210),
        LevelTemplate(21, "Amber Lantern", "Complete evening Save Room block", "20m sunset stretch outdoors", 215),
        LevelTemplate(22, "Botanical Surge", "Grow 3x3 garden slots cleanly", "30m nature walk or cycling loop", 220),
        LevelTemplate(23, "Steel Discipline", "Zero breaches across focus blocks", "Hydrate & step outside for 15m", 225),
        LevelTemplate(24, "Ribbon Master", "Finish daily focus & tasks", "Outdoor errand without headphones", 230),
        LevelTemplate(25, "Noir Cacao", "Maintain streak & app-time discipline", "40m brisk walk or Strava activity", 240),
        LevelTemplate(26, "Perimeter Watch", "Keep containment intact", "25m park or terrace break", 245),
        LevelTemplate(27, "Grove Warden", "Advance 3x3 saplings toward maturity", "35m outdoor movement", 250),
        LevelTemplate(28, "Typewriter Oath", "Complete deep focus block", "Tech-free evening walk", 260),
        LevelTemplate(29, "Final Prep", "Finish all daily tasks & stay under cap", "45m outdoor endurance session", 275),
        LevelTemplate(30, "30-Lv Overclock", "Complete 30-Lv Loop & unlock 5-Lv Multi-Prop!", "Celebrate with a Strava-logged outdoor session", 350)
    )

    fun templateForLevel(level: Int): LevelTemplate {
        val safeLevel = level.coerceAtLeast(1)
        val idx = (safeLevel - 1) % 30
        return levels30[idx]
    }

    fun prestigeCycle(level: Int): Int = ((level.coerceAtLeast(1)) - 1) / 30

    // After completing a 30-level loop (Lv.31..35, Lv.61..65, etc.), allow equipping multiple props
    fun isMultiPropOverclockWindow(level: Int): Boolean {
        val safe = level.coerceAtLeast(1)
        if (safe <= 30) return false
        val posInCycle = ((safe - 1) % 30) + 1
        return posInCycle in 1..5
    }

    fun maxEquippableProps(level: Int): Int =
        if (isMultiPropOverclockWindow(level)) 4 else 1

    fun prestigeBadge(level: Int): String {
        val cycle = prestigeCycle(level)
        return if (cycle <= 0) "Lv.$level" else "Lv.$level ★$cycle"
    }
}

data class RewardPropSpec(
    val id: String,
    val title: String,
    val unlockLevel: Int,
    val costFp: Int,
    val drawableName: String,
    val buffSummary: String,
    val allowedPetIds: Set<String> = emptySet(),
    val allowedSpeciesIds: Set<String> = emptySet(),
    val slotAlign: String = "bottom_start"
) {
    fun fitsPet(petId: String): Boolean = allowedPetIds.isEmpty() || petId in allowedPetIds
    fun fitsSpecies(speciesId: String?): Boolean =
        speciesId != null && (allowedSpeciesIds.isEmpty() || speciesId in allowedSpeciesIds)
}

object LevelPropCatalog {
    val props: List<RewardPropSpec> = listOf(
        RewardPropSpec("ribbon", "Ink Ribbon", 1, 40, "prop_ink_ribbon", "+15 Bonus FP on Save / Level-Up", slotAlign = "bottom_start"),
        RewardPropSpec("hourglass", "Focus Hourglass", 3, 75, "prop_focus_hourglass", "+10 Bonus FP per Focus Block", slotAlign = "bottom_end"),
        RewardPropSpec("lantern", "Brass Lantern", 5, 90, "prop_brass_lantern", "Save Room calm & +5% Bond", slotAlign = "top_end"),
        RewardPropSpec("bandana", "Explorer Bandana", 6, 100, "outfit_explorer_bandana", "Water/Land pet +10% Bond on Squeeze", allowedPetIds = setOf("axolotl", "koi", "tortoise", "panda", "fennec"), slotAlign = "bottom_start"),
        RewardPropSpec("scarf", "Ranger Scarf", 8, 120, "outfit_ranger_scarf", "Air/Land pet +10% Bond & Tree nurture boost", allowedPetIds = setOf("wyrmling", "owl", "moth", "panda", "fennec"), allowedSpeciesIds = setOf("birch", "pine", "bamboo"), slotAlign = "bottom_end"),
        RewardPropSpec("scholar", "Scholar Set", 10, 140, "outfit_scholar_set", "+15 FP per Completed Task", slotAlign = "top_end"),
        RewardPropSpec("mantle", "Starlight Mantle", 14, 175, "outfit_starlight_mantle", "Sakura/Bamboo & Night-Ops +15% Bond", allowedSpeciesIds = setOf("sakura", "bamboo"), slotAlign = "bottom_start"),
        RewardPropSpec("crest", "Prestige Crest", 18, 200, "prop_prestige_crest", "+35 Prestige Loop Bonus FP", slotAlign = "bottom_end")
    )
}

enum class DarkChocTier(
    val id: String,
    val title: String,
    val cacaoPercent: Int,
    val drawableName: String,
    val buffText: String,
    val rarityTag: String
) {
    CHOC_55("choc_55", "55% Cacao Reserve", 55, "choc_55", "+15% Pet Bond", "Common"),
    CHOC_70("choc_70", "70% Bitter Save", 70, "choc_70", "+40 Instant Focus Points (FP)", "Uncommon"),
    CHOC_85("choc_85", "85% Velvet Focus", 85, "choc_85", "+2 Growth Ticks on Selected Garden Slot", "Rare"),
    CHOC_99("choc_99", "99% Noir Elixir", 99, "choc_99", "Cures Breach + +1 Ink Ribbon & +65 FP", "Epic"),
    CHOC_100("choc_100", "100% Pure Noir Cacao", 100, "choc_100", "ULTRA RARE: Full Breach Cleanse + +150 FP + +1 Spray + Streak Boost", "Mythic 100%")
}

data class ReRewardItem(
    val id: String,
    val title: String,
    val requiredLevel: Int,
    val maxClaimsPerLoop: Int,
    val drawableName: String,
    val tacticalEffect: String,
    val grantFp: Int = 0,
    val grantHerbs: Int = 0,
    val grantSprays: Int = 0,
    val grantRibbons: Int = 0,
    val grantChocId: String? = null
)

object ReRewardCatalog {
    val items: List<ReRewardItem> = listOf(
        ReRewardItem("re_ribbon_ledger", "Ink Ribbon Ledger", 1, 2, "prop_ink_ribbon", "Grants +2 Ink Ribbons & +1 Green Herb (2x per 30-Lv loop)", grantHerbs = 1, grantRibbons = 2),
        ReRewardItem("re_choc_55_pack", "55% Cacao Ration", 3, 2, "choc_55", "Grants 55% Dark Chocolate & +30 FP (2x per 30-Lv loop)", grantFp = 30, grantChocId = "choc_55"),
        ReRewardItem("re_first_aid", "First Aid Spray Kit", 6, 2, "first_aid_spray_icon", "Grants +1 First Aid Spray & 70% Dark Chocolate (2x per 30-Lv loop)", grantSprays = 1, grantChocId = "choc_70"),
        ReRewardItem("re_armory_key", "Save Room Armory Key", 12, 1, "re_armory_key", "Grants +100 FP & 85% Velvet Focus Chocolate (1x per 30-Lv loop)", grantFp = 100, grantChocId = "choc_85"),
        ReRewardItem("re_noir_99", "99% Noir Cacao Case", 20, 1, "choc_99", "Grants 99% Noir Elixir & +1 Spray (1x per 30-Lv loop)", grantSprays = 1, grantChocId = "choc_99"),
        ReRewardItem("re_pure_100_vault", "100% Pure Cacao Relic", 30, 1, "choc_100", "30-Lv Loop Crown: Ultra-Rare 100% Dark Chocolate + +200 FP (1x per loop)", grantFp = 200, grantChocId = "choc_100")
    )
}

fun defaultNineGardenPlots(): List<ForestPlot> =
    (0 until 9).map { idx ->
        if (idx == 0) ForestPlot("g-0", TreeSpecies.BIRCH, sessionsCompleted = 0)
        else ForestPlot("g-$idx", null, sessionsCompleted = 0)
    }

data class PlushieState(
    val operatorName: String = "",
    val doorUnlocked: Boolean = false,
    val firstTimeGuideDismissed: Boolean = false,
    val focusMinutes: Int = 25,
    // Stage C: easter eggs and new items
    val blocksTodayKey: String = "",
    val blocksToday: Int = 0,
    val doubleXpArmed: Boolean = false,
    val doubleXpDayKey: String = "",
    val code115Claimed: Boolean = false,
    val energyRations: Int = 0,
    val scoutBeacons: Int = 0,
    val reelsDayKey: String = "",
    val instaReelsToday: Int = 0,
    val ytShortsToday: Int = 0,
    val calendarMonthKey: String = "",
    val lastFocusDayKey: String = "",
    val activeSessionMinutes: Int = 25,
    val latestUnlockTip: String = "",
    val focusPoints: Int = 220,
    val herbPoints: Int = 120,
    val sanctuaryLevel: Int = 1,
    val completedFocusSessions: Int = 0,
    val completedTasksCount: Int = 0,
    val focusStreakDays: Int = 0,
    val activeCalendarDays: Set<Int> = emptySet(),
    val levelFocusDone: Boolean = false,
    val levelOutdoorDone: Boolean = false,
    val stravaProofUri: String = "",
    val sanctuaryMode: SanctuaryMode = SanctuaryMode.PET_ROOM,
    val activeBiome: Biome = Biome.WATER,
    val activeHabitatByBiome: Map<String, String> = mapOf(
        Biome.WATER.name to "water_tank",
        Biome.AIR.name to "air_roost",
        Biome.LAND.name to "land_terrarium"
    ),
    val claimedHabitatIds: Set<String> = setOf("water_tank", "air_roost", "land_terrarium"),
    val activePetId: String = "axolotl",
    val unlockedPetIds: Set<String> = setOf("axolotl", "wyrmling", "tortoise"),
    val petCustomNames: Map<String, String> = emptyMap(),
    val attachedPropIds: Set<String> = setOf("ribbon"),
    val reVaultClaimsInCycle: Map<String, Int> = emptyMap(),
    val reVaultCycleIndex: Int = 0,
    val darkChocInventory: Map<String, Int> = mapOf("choc_55" to 1),
    val lastMysteryBoxDayKey: String = "",
    val lastMysteryBoxRewardText: String = "",
    val gardenPlots9: List<ForestPlot> = defaultNineGardenPlots(),
    val selectedGardenIndex: Int = 0,
    val gardenCapacity: Int = 9,
    val greenHerbsCount: Int = 2,
    val firstAidSpraysCount: Int = 1,
    val inkRibbonsCount: Int = 2,
    val petStageOverride: Map<String, Int> = emptyMap(),
    val dailyReelsWatched: Int = 0,                     // minutes in restricted apps today (see AppTime)
    val dailyReelsCap: Int = 30,                        // daily limit for restricted apps, in minutes
    val estimatedSessionReels: Int = 0,
    val scrollsPerReel: Int = 2,
    val linkedInstaHandle: String = "",
    val reelsDaySeries: List<Int> = List(7) { 0 },      // last 7 days
    val reelsMonthSeries: List<Int> = List(4) { 0 },    // last 4 weeks
    val reelsYearSeries: List<Int> = listOf(0),         // last 12 months
    val breachAlertActive: Boolean = false,
    val breachActive: Boolean = false,
    val isTimerRunning: Boolean = false,
    val timerModeBreak: Boolean = false,
    val remainingSeconds: Int = 1500,
    val targetEndTimeMs: Long = 0L,
    val sessionDistractionHits: Int = 0,
    val axolotlHunger: Int = 85,
    val axolotlAffection: Int = 80,
    val careAlertsEnabled: Boolean = true,
    val blockedPackages: List<String> = listOf("com.instagram.android", "com.google.android.youtube"),
    val overlayEnabled: Boolean = false,
    val leonOverlayEnabled: Boolean = false,
    val crtScanlinesEnabled: Boolean = true,
    val saveRoomBackdropMode: Boolean = false,
    val linkedGmail: String = "",
    val lastBackupAtMs: Long = 0L,
    val lastSessionTickMs: Long = 0L,
    val squeezeCount: Int = 0,
    val petRoamingEnabled: Boolean = true,
    val infectedUntilMs: Long = 0L,
    val unlockedTreeSlots: Int = 1,
    val selectedForestSpecies: TreeSpecies = TreeSpecies.BIRCH,
    val voiceTtsEnabled: Boolean = false,
    val posterFeedUrl: String = "",
    val posterAdminId: String = "narendaransg",
    val posterSigningKey: String = "",
    val tasks: List<TodoItem> = listOf(
        TodoItem("t1", "Complete 25m Save Room focus block", false),
        TodoItem("t2", "10-min outdoor sunlight / balcony break", false),
        TodoItem("t3", "Keep daily app time under the limit", false)
    ),
    val history: List<CompletedEventRecord> = emptyList(),
    // 1.3: a paused block survives the app closing
    val pausedRemainingSec: Int = 0,
    // 1.3: focus history per day (yyyy-MM-dd), see FocusLog
    val focusByDay: Map<String, Int> = emptyMap(),
    val focusBlocksByDay: Map<String, Int> = emptyMap(),
    val focusFpByDay: Map<String, Int> = emptyMap(),
    // 1.3: three meals a day, see PetMeals (bit 0 breakfast, 1 lunch, 2 dinner)
    val petMealsDayKey: String = "",
    val petMealsFed: Int = 0,
    val petMealsPenalized: Int = 0,
    val lastFedMs: Long = 0L,
    // 1.3: daily crate rarity of today's opening, and the weekly event (see OutbreakOps)
    val lastMysteryBoxRarity: String = "",
    val eventDropDayKey: String = "",
    val eventBlocksDayKey: String = "",
    val eventBlocks: Int = 0,
    val eventBadges: Int = 0,
    val eventBadgeDayKey: String = ""
) {
    val templateLevel: Int get() = ((sanctuaryLevel.coerceAtLeast(1)) - 1) % 30 + 1
    val prestigeCycle: Int get() = ProgressionCatalog.prestigeCycle(sanctuaryLevel)
    val isMultiPropOverclock: Boolean get() = ProgressionCatalog.isMultiPropOverclockWindow(sanctuaryLevel)
    val maxAllowedProps: Int get() = ProgressionCatalog.maxEquippableProps(sanctuaryLevel)
    val canNamePets: Boolean get() = sanctuaryLevel >= 2 || focusPoints >= 150
    val maxPetSlots: Int get() = 9

    val selectedPlot: ForestPlot
        get() = gardenPlots9.getOrElse(selectedGardenIndex.coerceIn(0, 8)) { gardenPlots9.first() }

    val maturePlotCount: Int
        get() = gardenPlots9.count { it.isMature }

    val allNineMature: Boolean
        get() = gardenPlots9.size == 9 && gardenPlots9.all { it.isMature }

    fun activeHabitatFor(biome: Biome): HabitatSpec {
        val chosenId = activeHabitatByBiome[biome.name]
        return HabitatCatalog.habitatsForBiome(biome).firstOrNull { it.id == chosenId }
            ?: HabitatCatalog.habitatsForBiome(biome).first()
    }

    fun petDisplayName(pet: PetSpec): String =
        petCustomNames[pet.id]?.takeIf { it.isNotBlank() } ?: pet.name

    fun petGrowthStage(pet: PetSpec, nowMs: Long = System.currentTimeMillis()): Int {
        petStageOverride[pet.id]?.let { return it.coerceIn(1, 3) }
        val elapsedHours = if (lastSessionTickMs > 0L && nowMs > lastSessionTickMs) {
            ((nowMs - lastSessionTickMs) / 7_200_000L).toInt().coerceAtMost(48)
        } else {
            0
        }
        val petSessions = (completedFocusSessions * 8) + elapsedHours
        return when {
            petSessions >= 96 -> 3
            petSessions >= 40 -> 2
            else -> 1
        }
    }
}

object PlushieStorage {
    private const val PREFS_NAME = "save_room_plushie_v2"
    private const val KEY_JSON = "state_json"

    private fun intMap(o: JSONObject?): Map<String, Int> {
        if (o == null) return emptyMap()
        val m = mutableMapOf<String, Int>()
        o.keys().forEach { k -> m[k] = o.optInt(k, 0).coerceAtLeast(0) }
        return m
    }

    private fun jsonArrayToIntList(arr: JSONArray?, fallback: List<Int>): List<Int> {
        if (arr == null || arr.length() == 0) return fallback
        val out = mutableListOf<Int>()
        for (i in 0 until arr.length()) out.add(arr.optInt(i, 0).coerceAtLeast(0))
        return if (out.isEmpty()) fallback else out
    }

    fun load(context: Context): PlushieState {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return PlushieState()
        return runCatching {
            val obj = JSONObject(raw)
            val unlockedArr = obj.optJSONArray("unlockedPetIds")
            val unlocked = mutableSetOf<String>()
            if (unlockedArr != null) {
                for (i in 0 until unlockedArr.length()) unlocked.add(unlockedArr.optString(i))
            }
            if (unlocked.isEmpty()) unlocked.addAll(listOf("axolotl", "wyrmling", "tortoise"))

            val attachedArr = obj.optJSONArray("attachedPropIds")
            val attached = mutableSetOf<String>()
            if (attachedArr != null) {
                for (i in 0 until attachedArr.length()) attached.add(attachedArr.optString(i))
            }
            if (attached.isEmpty()) attached.add("ribbon")

            val claimedArr = obj.optJSONArray("claimedHabitatIds")
            val claimed = mutableSetOf<String>()
            if (claimedArr != null) {
                for (i in 0 until claimedArr.length()) claimed.add(claimedArr.optString(i))
            }
            claimed.addAll(listOf("water_tank", "air_roost", "land_terrarium"))

            val calArr = obj.optJSONArray("activeCalendarDays")
            val calDays = mutableSetOf<Int>()
            if (calArr != null) {
                for (i in 0 until calArr.length()) calDays.add(calArr.optInt(i, 1).coerceIn(1, 31))
            }

            val reClaimsObj = obj.optJSONObject("reVaultClaimsInCycle") ?: JSONObject()
            val reClaims = mutableMapOf<String, Int>()
            reClaimsObj.keys().forEach { k -> reClaims[k] = reClaimsObj.optInt(k, 0).coerceAtLeast(0) }

            val chocObj = obj.optJSONObject("darkChocInventory") ?: JSONObject()
            val chocMap = mutableMapOf<String, Int>()
            chocObj.keys().forEach { k -> chocMap[k] = chocObj.optInt(k, 0).coerceAtLeast(0) }

            val habMapObj = obj.optJSONObject("activeHabitatByBiome") ?: JSONObject()
            val habMap = mutableMapOf(
                Biome.WATER.name to habMapObj.optString(Biome.WATER.name, "water_tank"),
                Biome.AIR.name to habMapObj.optString(Biome.AIR.name, "air_roost"),
                Biome.LAND.name to habMapObj.optString(Biome.LAND.name, "land_terrarium")
            )

            val namesObj = obj.optJSONObject("petCustomNames") ?: JSONObject()
            val names = mutableMapOf<String, String>()
            namesObj.keys().forEach { k -> names[k] = namesObj.optString(k) }

            val gridArr = obj.optJSONArray("gardenPlots9") ?: JSONArray()
            val plots9 = if (gridArr.length() == 9) {
                (0 until 9).map { idx ->
                    val p = gridArr.optJSONObject(idx)
                    val spId = p?.optString("species", "") ?: ""
                    val sp = if (spId.isBlank()) null else BotanicalCatalog.speciesForId(spId)
                    val ov = if (p != null && p.has("stageOverride") && !p.isNull("stageOverride")) p.optInt("stageOverride") else null
                    ForestPlot(
                        id = p?.optString("id", "g-$idx") ?: "g-$idx",
                        species = sp,
                        sessionsCompleted = p?.optInt("sessions", 0)?.coerceAtLeast(0) ?: 0,
                        stageOverride = ov
                    )
                }
            } else {
                defaultNineGardenPlots()
            }

            val tasksArr = obj.optJSONArray("tasks") ?: JSONArray()
            val tasks = mutableListOf<TodoItem>()
            for (i in 0 until tasksArr.length()) {
                val t = tasksArr.optJSONObject(i) ?: continue
                tasks.add(
                    TodoItem(
                        id = t.optString("id", "task-$i"),
                        title = t.optString("title", "Focus Task"),
                        done = t.optBoolean("done", false)
                    )
                )
            }

            val histArr = obj.optJSONArray("history") ?: JSONArray()
            val hist = mutableListOf<CompletedEventRecord>()
            for (i in 0 until histArr.length()) {
                val h = histArr.optJSONObject(i) ?: continue
                hist.add(
                    CompletedEventRecord(
                        id = h.optString("id", "h-$i"),
                        label = h.optString("label", "Completed Event"),
                        fpEarned = h.optInt("fp", 0),
                        timestampLabel = h.optString("time", "Today")
                    )
                )
            }

            val pkgsArr = obj.optJSONArray("blockedPackages")
            val pkgs = mutableListOf<String>()
            if (pkgsArr != null) {
                for (i in 0 until pkgsArr.length()) pkgs.add(pkgsArr.optString(i))
            }
            if (pkgs.isEmpty()) pkgs.addAll(listOf("com.instagram.android", "com.google.android.youtube"))

            val biomeStr = obj.optString("activeBiome", Biome.WATER.name)
            val activeBiome = Biome.entries.firstOrNull { it.name == biomeStr } ?: Biome.WATER
            val modeStr = obj.optString("sanctuaryMode", SanctuaryMode.PET_ROOM.name)
            val mode = SanctuaryMode.entries.firstOrNull { it.name == modeStr } ?: SanctuaryMode.PET_ROOM
            val selSpStr = obj.optString("selectedForestSpecies", TreeSpecies.BIRCH.name)
            val selSp = TreeSpecies.entries.firstOrNull { it.name == selSpStr } ?: TreeSpecies.BIRCH

            // Up to 1.1 these fields counted reels; from 1.2 they hold minutes. Old reel numbers are
            // dropped once (they can't be turned into minutes) and the limit starts at 30 minutes.
            val inMinutes = obj.optString("limitUnit", "") == "min"
            val reelsWatched = if (inMinutes) obj.optInt("dailyReelsWatched", 0).coerceAtLeast(0) else 0
            val daySeries = if (inMinutes) {
                jsonArrayToIntList(obj.optJSONArray("reelsDaySeries"), List(6) { 0 } + reelsWatched).toMutableList()
            } else {
                MutableList(7) { 0 }
            }
            if (daySeries.isNotEmpty()) daySeries[daySeries.lastIndex] = reelsWatched

            PlushieState(
                operatorName = obj.optString("operatorName", ""),
                doorUnlocked = obj.optBoolean("doorUnlocked", false),
                firstTimeGuideDismissed = obj.optBoolean("firstTimeGuideDismissed", false),
                focusMinutes = obj.optInt("focusMinutes", 25).coerceIn(5, 180),
                blocksTodayKey = obj.optString("blocksTodayKey", ""),
                blocksToday = obj.optInt("blocksToday", 0).coerceAtLeast(0),
                doubleXpArmed = obj.optBoolean("doubleXpArmed", false),
                doubleXpDayKey = obj.optString("doubleXpDayKey", ""),
                code115Claimed = obj.optBoolean("code115Claimed", false),
                energyRations = obj.optInt("energyRations", 0).coerceAtLeast(0),
                scoutBeacons = obj.optInt("scoutBeacons", 0).coerceAtLeast(0),
                reelsDayKey = if (inMinutes) obj.optString("reelsDayKey", "") else "",
                instaReelsToday = if (inMinutes) obj.optInt("instaReelsToday", 0).coerceAtLeast(0) else 0,
                ytShortsToday = if (inMinutes) obj.optInt("ytShortsToday", 0).coerceAtLeast(0) else 0,
                calendarMonthKey = obj.optString("calendarMonthKey", ""),
                lastFocusDayKey = obj.optString("lastFocusDayKey", ""),
                activeSessionMinutes = obj.optInt("activeSessionMinutes", 25).coerceIn(1, 180),
                latestUnlockTip = obj.optString("latestUnlockTip", ""),
                focusPoints = obj.optInt("focusPoints", 220).coerceAtLeast(0),
                herbPoints = obj.optInt("herbPoints", 120).coerceAtLeast(0),
                sanctuaryLevel = obj.optInt("sanctuaryLevel", 1).coerceAtLeast(1),
                completedFocusSessions = obj.optInt("completedFocusSessions", 0).coerceAtLeast(0),
                completedTasksCount = obj.optInt("completedTasksCount", 0).coerceAtLeast(0),
                focusStreakDays = obj.optInt("focusStreakDays", 0).coerceAtLeast(0),
                activeCalendarDays = calDays,
                levelFocusDone = obj.optBoolean("levelFocusDone", false),
                levelOutdoorDone = obj.optBoolean("levelOutdoorDone", false),
                stravaProofUri = obj.optString("stravaProofUri", ""),
                sanctuaryMode = mode,
                activeBiome = activeBiome,
                activeHabitatByBiome = habMap,
                claimedHabitatIds = claimed,
                activePetId = obj.optString("activePetId", "axolotl"),
                unlockedPetIds = unlocked,
                petCustomNames = names,
                attachedPropIds = attached,
                reVaultClaimsInCycle = reClaims,
                reVaultCycleIndex = obj.optInt("reVaultCycleIndex", 0).coerceAtLeast(0),
                darkChocInventory = chocMap,
                lastMysteryBoxDayKey = obj.optString("lastMysteryBoxDayKey", ""),
                lastMysteryBoxRewardText = obj.optString("lastMysteryBoxRewardText", ""),
                gardenPlots9 = plots9,
                selectedGardenIndex = obj.optInt("selectedGardenIndex", 0).coerceIn(0, 8),
                gardenCapacity = 9,
                greenHerbsCount = obj.optInt("greenHerbsCount", 2).coerceAtLeast(0),
                firstAidSpraysCount = obj.optInt("firstAidSpraysCount", 1).coerceAtLeast(0),
                inkRibbonsCount = obj.optInt("inkRibbonsCount", 2).coerceAtLeast(0),
                dailyReelsWatched = reelsWatched,
                dailyReelsCap = if (inMinutes) obj.optInt("dailyReelsCap", 30).coerceIn(5, 240) else 30,
                estimatedSessionReels = 0,
                scrollsPerReel = obj.optInt("scrollsPerReel", 2).coerceIn(1, 10),
                linkedInstaHandle = obj.optString("linkedInstaHandle", ""),
                reelsDaySeries = daySeries,
                reelsMonthSeries = if (inMinutes) jsonArrayToIntList(obj.optJSONArray("reelsMonthSeries"), List(4) { 0 }) else List(4) { 0 },
                reelsYearSeries = if (inMinutes) jsonArrayToIntList(obj.optJSONArray("reelsYearSeries"), listOf(0)) else listOf(0),
                breachAlertActive = obj.optBoolean("breachAlertActive", false),
                breachActive = obj.optBoolean("breachActive", false),
                isTimerRunning = obj.optBoolean("isTimerRunning", false),
                timerModeBreak = obj.optBoolean("timerModeBreak", false),
                remainingSeconds = obj.optInt("remainingSeconds", 1500),
                targetEndTimeMs = obj.optLong("targetEndTimeMs", 0L),
                sessionDistractionHits = obj.optInt("sessionDistractionHits", 0),
                axolotlHunger = obj.optInt("axolotlHunger", 85).coerceIn(0, 100),
                axolotlAffection = obj.optInt("axolotlAffection", 80).coerceIn(0, 100),
                careAlertsEnabled = obj.optBoolean("careAlertsEnabled", true),
                blockedPackages = pkgs,
                overlayEnabled = obj.optBoolean("overlayEnabled", false),
                leonOverlayEnabled = obj.optBoolean("leonOverlayEnabled", false),
                crtScanlinesEnabled = obj.optBoolean("crtScanlinesEnabled", true),
                voiceTtsEnabled = obj.optBoolean("voiceTtsEnabled", false),
                saveRoomBackdropMode = obj.optBoolean("saveRoomBackdropMode", false),
                linkedGmail = obj.optString("linkedGmail", ""),
                lastBackupAtMs = obj.optLong("lastBackupAtMs", 0L),
                lastSessionTickMs = obj.optLong("lastSessionTickMs", 0L),
                squeezeCount = obj.optInt("squeezeCount", 0).coerceAtLeast(0),
                petRoamingEnabled = obj.optBoolean("petRoamingEnabled", true),
                infectedUntilMs = obj.optLong("infectedUntilMs", 0L),
                unlockedTreeSlots = obj.optInt("unlockedTreeSlots", 1).coerceAtLeast(1),
                selectedForestSpecies = selSp,
                petStageOverride = runCatching {
                    val o = obj.optJSONObject("petStageOverride") ?: JSONObject()
                    val map = mutableMapOf<String, Int>()
                    o.keys().forEach { k -> map[k] = o.optInt(k, 1).coerceIn(1, 3) }
                    map
                }.getOrDefault(emptyMap()),
                posterFeedUrl = obj.optString("posterFeedUrl", ""),
                posterAdminId = obj.optString("posterAdminId", "narendaransg"),
                posterSigningKey = obj.optString("posterSigningKey", ""),
                tasks = tasks,
                history = hist,
                pausedRemainingSec = obj.optInt("pausedRemainingSec", 0).coerceIn(0, 180 * 60),
                focusByDay = intMap(obj.optJSONObject("focusByDay")),
                focusBlocksByDay = intMap(obj.optJSONObject("focusBlocksByDay")),
                focusFpByDay = intMap(obj.optJSONObject("focusFpByDay")),
                petMealsDayKey = obj.optString("petMealsDayKey", ""),
                petMealsFed = obj.optInt("petMealsFed", 0) and 7,
                petMealsPenalized = obj.optInt("petMealsPenalized", 0) and 7,
                lastFedMs = obj.optLong("lastFedMs", 0L),
                lastMysteryBoxRarity = obj.optString("lastMysteryBoxRarity", ""),
                eventDropDayKey = obj.optString("eventDropDayKey", ""),
                eventBlocksDayKey = obj.optString("eventBlocksDayKey", ""),
                eventBlocks = obj.optInt("eventBlocks", 0).coerceAtLeast(0),
                eventBadges = obj.optInt("eventBadges", 0).coerceAtLeast(0),
                eventBadgeDayKey = obj.optString("eventBadgeDayKey", "")
            )
        }.getOrElse { PlushieState() }
    }

    fun save(context: Context, state: PlushieState) {
        val obj = JSONObject().apply {
            put("operatorName", state.operatorName)
            put("doorUnlocked", state.doorUnlocked)
            put("firstTimeGuideDismissed", state.firstTimeGuideDismissed)
            put("focusMinutes", state.focusMinutes)
            put("blocksTodayKey", state.blocksTodayKey)
            put("blocksToday", state.blocksToday)
            put("doubleXpArmed", state.doubleXpArmed)
            put("doubleXpDayKey", state.doubleXpDayKey)
            put("code115Claimed", state.code115Claimed)
            put("energyRations", state.energyRations)
            put("scoutBeacons", state.scoutBeacons)
            put("limitUnit", "min")
            put("reelsDayKey", state.reelsDayKey)
            put("instaReelsToday", state.instaReelsToday)
            put("ytShortsToday", state.ytShortsToday)
            put("calendarMonthKey", state.calendarMonthKey)
            put("lastFocusDayKey", state.lastFocusDayKey)
            put("activeSessionMinutes", state.activeSessionMinutes)
            put("latestUnlockTip", state.latestUnlockTip)
            put("focusPoints", state.focusPoints.coerceAtLeast(0))
            put("herbPoints", state.herbPoints.coerceAtLeast(0))
            put("sanctuaryLevel", state.sanctuaryLevel.coerceAtLeast(1))
            put("completedFocusSessions", state.completedFocusSessions.coerceAtLeast(0))
            put("completedTasksCount", state.completedTasksCount.coerceAtLeast(0))
            put("focusStreakDays", state.focusStreakDays.coerceAtLeast(1))
            put("activeCalendarDays", JSONArray(state.activeCalendarDays.toList()))
            put("levelFocusDone", state.levelFocusDone)
            put("levelOutdoorDone", state.levelOutdoorDone)
            put("stravaProofUri", state.stravaProofUri)
            put("sanctuaryMode", state.sanctuaryMode.name)
            put("activeBiome", state.activeBiome.name)
            put("activeHabitatByBiome", JSONObject(state.activeHabitatByBiome))
            put("claimedHabitatIds", JSONArray(state.claimedHabitatIds.toList()))
            put("activePetId", state.activePetId)
            put("unlockedPetIds", JSONArray(state.unlockedPetIds.toList()))
            put("petCustomNames", JSONObject(state.petCustomNames))
            put("attachedPropIds", JSONArray(state.attachedPropIds.toList()))
            put("reVaultClaimsInCycle", JSONObject(state.reVaultClaimsInCycle))
            put("reVaultCycleIndex", state.reVaultCycleIndex)
            put("darkChocInventory", JSONObject(state.darkChocInventory))
            put("lastMysteryBoxDayKey", state.lastMysteryBoxDayKey)
            put("lastMysteryBoxRewardText", state.lastMysteryBoxRewardText)
            put("gardenPlots9", JSONArray().apply {
                state.gardenPlots9.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("species", p.species?.id.orEmpty())
                        put("sessions", p.sessionsCompleted)
                        if (p.stageOverride != null) put("stageOverride", p.stageOverride)
                    })
                }
            })
            put("selectedGardenIndex", state.selectedGardenIndex.coerceIn(0, 8))
            put("dailyReelsWatched", state.dailyReelsWatched.coerceAtLeast(0))
            put("dailyReelsCap", state.dailyReelsCap)
            put("estimatedSessionReels", state.estimatedSessionReels.coerceAtLeast(0))
            put("scrollsPerReel", state.scrollsPerReel.coerceIn(1, 10))
            put("linkedInstaHandle", state.linkedInstaHandle)
            put("reelsDaySeries", JSONArray(state.reelsDaySeries))
            put("reelsMonthSeries", JSONArray(state.reelsMonthSeries))
            put("reelsYearSeries", JSONArray(state.reelsYearSeries))
            put("breachAlertActive", state.breachAlertActive)
            put("breachActive", state.breachActive)
            put("isTimerRunning", state.isTimerRunning)
            put("timerModeBreak", state.timerModeBreak)
            put("remainingSeconds", state.remainingSeconds)
            put("targetEndTimeMs", state.targetEndTimeMs)
            put("sessionDistractionHits", state.sessionDistractionHits)
            put("axolotlHunger", state.axolotlHunger.coerceIn(0, 100))
            put("axolotlAffection", state.axolotlAffection.coerceIn(0, 100))
            put("careAlertsEnabled", state.careAlertsEnabled)
            put("blockedPackages", JSONArray(state.blockedPackages))
            put("overlayEnabled", state.overlayEnabled)
            put("leonOverlayEnabled", state.leonOverlayEnabled)
            put("crtScanlinesEnabled", state.crtScanlinesEnabled)
            put("voiceTtsEnabled", state.voiceTtsEnabled)
            put("saveRoomBackdropMode", state.saveRoomBackdropMode)
            put("linkedGmail", state.linkedGmail)
            put("lastBackupAtMs", state.lastBackupAtMs)
            put("lastSessionTickMs", state.lastSessionTickMs)
            put("squeezeCount", state.squeezeCount.coerceAtLeast(0))
            put("petRoamingEnabled", state.petRoamingEnabled)
            put("infectedUntilMs", state.infectedUntilMs)
            put("unlockedTreeSlots", state.unlockedTreeSlots)
            put("selectedForestSpecies", state.selectedForestSpecies.name)
            put("petStageOverride", JSONObject(state.petStageOverride))
            put("gardenCapacity", 9)
            put("greenHerbsCount", state.greenHerbsCount.coerceAtLeast(0))
            put("firstAidSpraysCount", state.firstAidSpraysCount.coerceAtLeast(0))
            put("inkRibbonsCount", state.inkRibbonsCount.coerceAtLeast(0))
            put("posterFeedUrl", state.posterFeedUrl)
            put("posterAdminId", state.posterAdminId)
            put("posterSigningKey", state.posterSigningKey)
            put("pausedRemainingSec", state.pausedRemainingSec)
            put("focusByDay", JSONObject(state.focusByDay))
            put("focusBlocksByDay", JSONObject(state.focusBlocksByDay))
            put("focusFpByDay", JSONObject(state.focusFpByDay))
            put("petMealsDayKey", state.petMealsDayKey)
            put("petMealsFed", state.petMealsFed)
            put("petMealsPenalized", state.petMealsPenalized)
            put("lastFedMs", state.lastFedMs)
            put("lastMysteryBoxRarity", state.lastMysteryBoxRarity)
            put("eventDropDayKey", state.eventDropDayKey)
            put("eventBlocksDayKey", state.eventBlocksDayKey)
            put("eventBlocks", state.eventBlocks)
            put("eventBadges", state.eventBadges)
            put("eventBadgeDayKey", state.eventBadgeDayKey)
            put("tasks", JSONArray().apply {
                state.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("done", t.done)
                    })
                }
            })
            put("history", JSONArray().apply {
                state.history.take(50).forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("label", h.label)
                        put("fp", h.fpEarned)
                        put("time", h.timestampLabel)
                    })
                }
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }
}

class PlushiePrefs(private val context: Context) {
    fun loadInitial(): PlushieState = PlushieStorage.load(context)
    fun save(state: PlushieState) = PlushieStorage.save(context, state)

    companion object {
        fun loadInitial(context: Context): PlushieState = PlushieStorage.load(context)
        fun save(context: Context, state: PlushieState) = PlushieStorage.save(context, state)
    }
}
