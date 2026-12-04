package com.raccoon.plushie.crate

import com.raccoon.plushie.data.PlushieState
import kotlin.random.Random

enum class Rarity(val label: String, val glow: String, val color: Long) {
    COMMON("Common", "reward_glow_common", 0xFFD9E2DD),
    RARE("Rare", "reward_glow_rare", 0xFF5AA9FF),
    EPIC("Epic", "reward_glow_epic", 0xFFB57BFF),
    LEGENDARY("Legendary", "reward_glow_legendary", 0xFFFFC94A)
}

/** One possible crate reward: what the player sees, and what it does to the state. */
class Loot(val rarity: Rarity, val title: String, val icon: String, val apply: (PlushieState) -> PlushieState)

/**
 * The daily crate: the reward is rolled when it opens and only revealed by the animation.
 * Odds: Common 60%, Rare 28%, Epic 10%, Legendary 2%. The event supply drop uses better odds.
 */
object DailyCrate {
    private fun choc(s: PlushieState, id: String, n: Int = 1) =
        s.darkChocInventory.toMutableMap().apply { put(id, (get(id) ?: 0) + n) }

    private val table: Map<Rarity, List<Loot>> = mapOf(
        Rarity.COMMON to listOf(
            Loot(Rarity.COMMON, "+50 FP", "buff_fp_boost") { it.copy(focusPoints = it.focusPoints + 50) },
            Loot(Rarity.COMMON, "+1 Green Herb & +30 FP", "herb_cluster_icon") { it.copy(greenHerbsCount = it.greenHerbsCount + 1, focusPoints = it.focusPoints + 30) },
            Loot(Rarity.COMMON, "55% Cacao Reserve & +20 FP", "choc_55") { it.copy(darkChocInventory = choc(it, "choc_55"), focusPoints = it.focusPoints + 20) }
        ),
        Rarity.RARE to listOf(
            Loot(Rarity.RARE, "+100 FP", "buff_fp_boost") { it.copy(focusPoints = it.focusPoints + 100) },
            Loot(Rarity.RARE, "+2 Green Herbs & 70% Bitter Save", "choc_70") { it.copy(greenHerbsCount = it.greenHerbsCount + 2, darkChocInventory = choc(it, "choc_70")) },
            Loot(Rarity.RARE, "Energy Ration & +1 Ink Ribbon", "item_energy_ration") { it.copy(energyRations = it.energyRations + 1, inkRibbonsCount = it.inkRibbonsCount + 1) }
        ),
        Rarity.EPIC to listOf(
            Loot(Rarity.EPIC, "+200 FP", "buff_fp_boost") { it.copy(focusPoints = it.focusPoints + 200) },
            Loot(Rarity.EPIC, "85% Velvet Focus & First Aid Spray", "choc_85") { it.copy(darkChocInventory = choc(it, "choc_85"), firstAidSpraysCount = it.firstAidSpraysCount + 1) },
            Loot(Rarity.EPIC, "2 Energy Rations & a Scout Beacon", "item_energy_ration") { it.copy(energyRations = it.energyRations + 2, scoutBeacons = it.scoutBeacons + 1) }
        ),
        Rarity.LEGENDARY to listOf(
            Loot(Rarity.LEGENDARY, "+400 FP & 100% Pure Noir", "choc_100") { it.copy(focusPoints = it.focusPoints + 400, darkChocInventory = choc(it, "choc_100")) },
            Loot(Rarity.LEGENDARY, "+250 FP & Double XP armed", "buff_fp_boost") { it.copy(focusPoints = it.focusPoints + 250, doubleXpArmed = true) }
        )
    )

    /** [luck] shifts the odds: 0 = daily crate, 1 = event supply drop (Rare 45, Epic 20, Legendary 5). */
    fun roll(random: Random = Random.Default, luck: Int = 0): Loot {
        val r = random.nextInt(100)
        val rarity = if (luck == 0) when {
            r < 2 -> Rarity.LEGENDARY
            r < 12 -> Rarity.EPIC
            r < 40 -> Rarity.RARE
            else -> Rarity.COMMON
        } else when {
            r < 5 -> Rarity.LEGENDARY
            r < 25 -> Rarity.EPIC
            r < 70 -> Rarity.RARE
            else -> Rarity.COMMON
        }
        return table.getValue(rarity).random(random)
    }
}
