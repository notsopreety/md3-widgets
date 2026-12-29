package dev.md3.widgets.widget

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.SizeF

/** Launchers that do not say how large a widget really is. */
object Launchers {
    /**
     * vivo's launcher (it calls itself com.android.launcher3, but its classes do not) gives a widget a larger box than it says and then shrinks all of it into the
     * tile, so a picture of the size it names leaves a wide gap, most of all in a single row.
     */
    fun understates(context: Context): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.name.orEmpty().startsWith("com.bbk.launcher2.")
    }

    /** The box was wider by a sixth or more for a row, higher by a tenth for a square; a wide tile of two rows was about right. */
    fun real(told: SizeF): SizeF {
        val shape = told.width / told.height
        return when {
            shape > 2.5f -> SizeF(told.width * 1.15f, told.height * 1.06f)
            shape < 1.2f -> SizeF(told.width * 1.03f, told.height * 1.09f)
            else -> SizeF(told.width * 1.04f, told.height * 1.04f)
        }
    }
}
