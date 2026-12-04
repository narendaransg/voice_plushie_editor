package com.raccoon.plushie

/**
 * LITE edition: no notification access and no accessibility service, so Play Protect lets it
 * install straight from the browser, and updates are a download from inside the app.
 */
object Edition {
    const val FULL = false
    const val NAME = "lite"
    /** version.json field holding this edition's download link. */
    const val APK_URL_KEY = "lite_apk_url"
}
