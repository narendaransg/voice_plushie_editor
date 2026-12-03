package com.raccoon.plushie.data

/** Riddles that hint at the hidden features. Answers live in docs/EASTER_EGGS_SPOILERS.md, not in the app. */
object EasterEggClues {
    val riddles = listOf(
        "Three blocks bring eyes in the sky. Five bring a gift from above. Seven bring the bird. Count them in a single day.",
        "The keeper of your points is shy. Knock on it seven times, quickly, and your next block may be worth twice as much.",
        "The walls hum with an element no periodic table admits. Its number opens more than the gate.",
        "Walk away before a quarter of the mission is done, and a familiar voice will try to console you."
    )

    fun random(): String = riddles.random()
}
