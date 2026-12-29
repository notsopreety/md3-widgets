package dev.md3.widgets.widget

import android.app.Notification
import android.content.Context
import android.service.notification.StatusBarNotification
import dev.md3.widgets.R
import dev.md3.widgets.engine.Mail
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Sym
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Unread mail, as the mail app announces it. No other notification is looked into, and no mail is fetched. */
object MailSource : Source<List<Mail>>(Need.MAIL) {
    override fun setup(context: Context) = TrackSource.setup(context)?.let { Setup(Sym.mail_lock, R.string.need_mail, R.string.need_mail_hint, screen = it.screen) }

    override fun plan(context: Context, wanted: Boolean) = Unit // TrackSource starts and stops the service for both.

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): List<Mail>? {
        if (setup(context) != null) return null
        return PlayerService.running?.mail().orEmpty().map { note ->
            val about = note.notification.extras
            Mail(
                about.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(), about.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                LocalDateTime.ofInstant(Instant.ofEpochMilli(note.postTime), ZoneId.systemDefault()),
            )
        }.sortedByDescending { it.time }
    }

    internal fun isMail(note: StatusBarNotification) =
        note.notification.category == Notification.CATEGORY_EMAIL && note.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
}
