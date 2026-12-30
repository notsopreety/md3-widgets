package dev.md3.widgets

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.content.edit
import androidx.core.net.toUri
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.widget.Config

/**
 * What a tap opens. Every phone maker has its own weather, health and clock app, so each entry is a
 * list: the user's choice first, then the best way, then what nearly every phone has.
 */
object Launches {
    private const val GOOGLE = "com.google.android.googlequicksearchbox"
    const val KEEP = "com.google.android.keep"

    /** Kinds of apps the user can choose one of. Without a choice the app looks for one itself. */
    enum class Slot(val key: String, @param:StringRes val label: Int, val symbol: Char) {
        WEATHER("weather", R.string.weather, Sym.partly_cloudy_day), HEALTH("health", R.string.slot_health, Sym.monitor_heart),
        SCREEN("screen", R.string.slot_screen, Sym.hourglass_top), CLOCK("clock", R.string.slot_clock, Sym.schedule),
        CALENDAR("calendar", R.string.slot_calendar, Sym.calendar_month), MUSIC("music", R.string.slot_music, Sym.music_note),
        PHOTOS("photos", R.string.slot_photos, Sym.photo_library), MAIL("mail", R.string.slot_mail, Sym.mail),
    }

    /** Who answers questions. [apps] are tried before [site]. */
    enum class Mind(val key: String, val label: String, val site: String, vararg val apps: String) {
        GEMINI("gemini", "Gemini", "https://gemini.google.com/app", "com.google.android.apps.bard"),
        CHATGPT("chatgpt", "ChatGPT", "https://chatgpt.com/", "com.openai.chatgpt"),
        CLAUDE("claude", "Claude", "https://claude.ai/new", "com.anthropic.claude"),
        PERPLEXITY("perplexity", "Perplexity", "https://www.perplexity.ai/", "ai.perplexity.app.android"),
        AI_MODE("ai_mode", "Google AI Mode", "https://www.google.com/ai"),
        COPILOT("copilot", "Copilot", "https://copilot.microsoft.com/", "com.microsoft.copilot"),
        GROK("grok", "Grok", "https://grok.com/", "ai.x.grok"),
        DEEPSEEK("deepseek", "DeepSeek", "https://chat.deepseek.com/", "com.deepseek.chat"),
        MISTRAL("mistral", "Mistral", "https://chat.mistral.ai/", "ai.mistral.chat"),
    }

    fun chosen(context: Context, slot: Slot): String = Config.prefs(context).getString("open_${slot.key}", "")!!
    fun choose(context: Context, slot: Slot, app: String) = Config.prefs(context).edit { putString("open_${slot.key}", app) }

    /** The key of a [Mind]; "phone" for the phone's own assistant, or "app" for [mindApp]. */
    fun mind(context: Context): String = Config.prefs(context).getString("mind", "phone")!!
    fun mindApp(context: Context): String = Config.prefs(context).getString("mind_app", "")!!
    fun putMind(context: Context, key: String, app: String = "") = Config.prefs(context).edit { putString("mind", key); if (app.isNotEmpty()) putString("mind_app", app) }

    /** Whether to open the website even where the app is installed. */
    fun mindOnWeb(context: Context) = Config.prefs(context).getBoolean("mind_web", false)
    fun putMindOnWeb(context: Context, on: Boolean) = Config.prefs(context).edit { putBoolean("mind_web", on) }

    /** Whether notes are written in Google Keep rather than here. */
    fun keep(context: Context) = Config.prefs(context).getBoolean("keep", false)
    fun putKeep(context: Context, on: Boolean) = Config.prefs(context).edit { putBoolean("keep", on) }

    fun has(context: Context, name: String) = context.packageManager.getLaunchIntentForPackage(name) != null

    private fun app(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

    private fun start(context: Context, vararg names: String) = names.mapNotNull(context.packageManager::getLaunchIntentForPackage)

    private fun component(id: String) = listOfNotNull(ComponentName.unflattenFromString(id)?.let(Intent::makeMainActivity))

    private fun view(address: String) = Intent(Intent.ACTION_VIEW, address.toUri())

    /** In the browser, even if an app would like to have that address. */
    private fun browse(address: String) = listOf(app(Intent.CATEGORY_APP_BROWSER).setData(address.toUri()), view(address))

    /** Installed apps with one of [words] in their package name, the phone maker's own first. */
    private fun like(context: Context, vararg words: String): List<Intent> = context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { it.activityInfo }
        .filter { info -> info.packageName != context.packageName && words.any { it in info.packageName.lowercase() } }
        .sortedByDescending { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM }
        .map { Intent.makeMainActivity(ComponentName(it.packageName, it.name)) }

    private fun ask(context: Context, mind: Mind, web: Boolean) =
        if (web) browse(mind.site) else start(context, *mind.apps) + browse(mind.site)

    fun intents(context: Context, key: String): List<Intent> {
        val own = Slot.entries.firstOrNull { it.key == key }?.let { component(chosen(context, it)) }.orEmpty()
        Mind.entries.firstOrNull { it.key == key }?.let { return ask(context, it, mindOnWeb(context)) }
        return own + when (key) {
            "search" -> listOf(Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH), Intent(Intent.ACTION_WEB_SEARCH), app(Intent.CATEGORY_APP_BROWSER))
            // Google's app only lets in who waits for an answer; HelperActivity does.
            "lens" -> listOf(view("google://lens").setPackage(GOOGLE)) + start(context, "com.google.ar.lens") + browse("https://lens.google.com/") + Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "assistant" -> when (val mind = mind(context)) {
                "phone" -> listOf(Intent(Intent.ACTION_VOICE_COMMAND), Intent(Intent.ACTION_ASSIST)) + ask(context, Mind.GEMINI, false)
                "app" -> component(mindApp(context)) + Intent(Intent.ACTION_VOICE_COMMAND)
                else -> Mind.entries.firstOrNull { it.key == mind }?.let { ask(context, it, mindOnWeb(context)) }.orEmpty()
            }
            "voice" -> listOf(Intent("android.speech.action.WEB_SEARCH"), Intent(Intent.ACTION_VOICE_COMMAND))
            "music_rec" -> listOf(Intent("$GOOGLE.MUSIC_SEARCH"), Intent("com.shazam.android.intent.actions.START_TAGGING")) + start(context, "com.shazam.android") + app(Intent.CATEGORY_APP_MUSIC)
            "music" -> listOf(app(Intent.CATEGORY_APP_MUSIC)) + like(context, "music", "spotify")
            "camera" -> listOf(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            "files" -> listOf(app(Intent.CATEGORY_APP_FILES), Intent(Intent.ACTION_VIEW).setDataAndType("content://com.android.externalstorage.documents/root/primary".toUri(), "vnd.android.document/root"))
            "translator" -> listOf(DeskActivity.intent(context, "translate"))
            "notes" -> (if (keep(context)) start(context, KEEP) else emptyList()) + DeskActivity.intent(context, "notes")
            "keep" -> start(context, KEEP) + DeskActivity.intent(context, "notes")
            "note_new" -> (if (keep(context)) listOfNotNull(
                Intent("android.intent.action.CREATE_NOTE").setPackage(KEEP).takeIf { Build.VERSION.SDK_INT >= 34 },
                Intent(Intent.ACTION_INSERT).setType("vnd.android.cursor.dir/vnd.google.note").setPackage(KEEP),
            ) + start(context, KEEP) else emptyList()) + DeskActivity.intent(context, "note:0")
            "tasks" -> listOf(DeskActivity.intent(context, "tasks"))
            "wallpapers" -> listOf(Intent(Intent.ACTION_SET_WALLPAPER))
            "calculator" -> listOf(app(Intent.CATEGORY_APP_CALCULATOR)) + like(context, "calculator")
            "phone" -> listOf(Intent(Intent.ACTION_DIAL))
            "contacts" -> listOf(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI), app(Intent.CATEGORY_APP_CONTACTS))
            "maps" -> listOf(app(Intent.CATEGORY_APP_MAPS))
            "mail" -> listOf(app(Intent.CATEGORY_APP_EMAIL)) + start(context, "com.google.android.gm")
            "compose" -> listOf(Intent(Intent.ACTION_SENDTO, "mailto:".toUri()))
            "weather" -> start(context, "com.google.android.apps.weather") + listOfNotNull(app(CATEGORY_APP_WEATHER).takeIf { Build.VERSION.SDK_INT >= 33 }) +
                like(context, "weather") + view("dynact://velour/weather/ProxyActivity").setPackage(GOOGLE) + browse("https://www.google.com/search?q=weather")
            "clock" -> listOf(Intent(AlarmClock.ACTION_SHOW_ALARMS)) + like(context, "deskclock", "alarmclock", "clock")
            "timer" -> listOf(Intent(AlarmClock.ACTION_SHOW_TIMERS), Intent(AlarmClock.ACTION_SHOW_ALARMS)) + like(context, "deskclock", "alarmclock", "clock")
            "calendar" -> listOf(
                Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath("${System.currentTimeMillis()}").build()), app(Intent.CATEGORY_APP_CALENDAR),
            ) + like(context, "calendar")
            "photos" -> listOf(app(Intent.CATEGORY_APP_GALLERY)) + start(context, "com.google.android.apps.photos") + like(context, "gallery", "photos", "album")
            "health" -> start(
                context, "com.google.android.apps.fitness", "com.fitbit.FitbitMobile", "com.sec.android.app.shealth", "com.vivo.health", "com.mi.health", "com.xiaomi.wearable",
                "com.heytap.health.international", "com.huawei.health", "com.huami.watch.hmwatchmanager", "com.garmin.android.apps.connectmobile", "com.strava",
            ) + like(context, "health", "fitness", "wearable") + Intent("android.health.connect.action.HEALTH_HOME_SETTINGS")
            // Google's own first, by its page and not by its icon, which many phones hide; then what other makers built.
            "screen" -> listOf(
                Intent("com.google.android.apps.wellbeing.action.HOME"),
                Intent("android.settings.ACTION_DIGITAL_WELLBEING_SETTINGS"),
                Intent().setClassName("com.google.android.apps.wellbeing", "com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity"),
                Intent().setClassName("com.samsung.android.forest", "com.samsung.android.forest.launcher.LauncherActivity"),
            ) + like(context, "wellbeing", "familycare", "screentime", "parentalcontrol") + Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            "home_app" -> start(context, "io.homeassistant.companion.android")
            "hotspot" -> listOf(Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"), Intent(Settings.ACTION_WIRELESS_SETTINGS))
            "battery" -> listOf(Intent(Intent.ACTION_POWER_USAGE_SUMMARY), Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "device" -> listOf(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "storage" -> listOf(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "bluetooth" -> listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "data_use" -> listOf(Intent(Settings.ACTION_DATA_USAGE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "settings" -> listOf(Intent(Settings.ACTION_SETTINGS))
            else -> emptyList()
        }
    }

    /** Hands a note to Keep, which shows it once more and saves it to the user's account. */
    fun toKeep(title: String, text: String): Intent = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(KEEP)
        .putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TITLE, title).putExtra(Intent.EXTRA_TEXT, text)

    /** Intent.CATEGORY_APP_WEATHER, which Android 12 does not know yet. */
    private const val CATEGORY_APP_WEATHER = "android.intent.category.APP_WEATHER"
}
