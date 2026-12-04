package com.raccoon.plushie

/**
 * FULL edition: adds music controls (notification access). Play Protect blocks apps with that
 * permission when they come from a browser, so this edition is installed and updated over USB.
 */
object Edition {
    const val FULL = true
    const val NAME = "full"
    /** version.json field holding this edition's download link (1.1 and older read it too). */
    const val APK_URL_KEY = "apk_url"
}
