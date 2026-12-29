package dev.md3.widgets

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.net.toUri

/** How each entry of [dev.md3.widgets.engine.Launch] is opened: the best way first, then what nearly every phone has. */
object Launches {
    private fun app(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

    fun intents(context: Context, key: String): List<Intent> = when (key) {
        "search" -> listOf(Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH), Intent(Intent.ACTION_WEB_SEARCH), app(Intent.CATEGORY_APP_BROWSER))
        "lens" -> listOf(Intent(Intent.ACTION_VIEW, "google://lens".toUri()), Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        "assistant" -> listOf(Intent(Intent.ACTION_ASSIST), Intent(Intent.ACTION_VOICE_COMMAND), Intent(Intent.ACTION_WEB_SEARCH))
        "voice" -> listOf(Intent("android.speech.action.WEB_SEARCH"), Intent(Intent.ACTION_VOICE_COMMAND))
        "music_rec" -> listOf(Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH"), Intent("com.shazam.android.intent.actions.START_TAGGING"), app(Intent.CATEGORY_APP_MUSIC))
        "music" -> listOf(app(Intent.CATEGORY_APP_MUSIC))
        "camera" -> listOf(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        "files" -> listOf(app(Intent.CATEGORY_APP_FILES), Intent(Intent.ACTION_VIEW).setDataAndType("content://com.android.externalstorage.documents/root/primary".toUri(), "vnd.android.document/root"))
        "translator" -> listOf(DeskActivity.intent(context, "translate"))
        "notes" -> listOf(DeskActivity.intent(context, "notes"))
        "tasks" -> listOf(DeskActivity.intent(context, "tasks"))
        "wallpapers" -> listOf(Intent(Intent.ACTION_SET_WALLPAPER))
        "calculator" -> listOf(app(Intent.CATEGORY_APP_CALCULATOR))
        "phone" -> listOf(Intent(Intent.ACTION_DIAL))
        "maps" -> listOf(app(Intent.CATEGORY_APP_MAPS))
        "mail" -> listOf(app(Intent.CATEGORY_APP_EMAIL))
        "compose" -> listOf(Intent(Intent.ACTION_SENDTO, "mailto:".toUri()))
        "hotspot" -> listOf(Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"), Intent(Settings.ACTION_WIRELESS_SETTINGS))
        "settings" -> listOf(Intent(Settings.ACTION_SETTINGS))
        else -> emptyList()
    }
}
