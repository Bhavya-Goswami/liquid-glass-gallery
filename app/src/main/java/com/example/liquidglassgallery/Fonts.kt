package com.example.liquidglassgallery

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

/**
 * Bundled Roboto (res/font/roboto_*.ttf) applied explicitly to every TextView.
 *
 * Why: on some devices the system-selected font remaps the "sans-serif" family
 * to a serif face, which made the whole app render in serif (including the
 * library widgets' labels, which ask for "sans-serif-medium"). Using a bundled
 * font guarantees the intended look everywhere. [applyToAll] also reaches into
 * the Liquid Glass widgets' internal labels.
 */
object AppFonts {
    private var regularTf: Typeface? = null
    private var mediumTf: Typeface? = null
    private var boldTf: Typeface? = null

    fun regular(context: Context): Typeface =
        regularTf ?: ResourcesCompat.getFont(context, R.font.roboto_regular)
            ?.also { regularTf = it } ?: Typeface.DEFAULT

    fun medium(context: Context): Typeface =
        mediumTf ?: ResourcesCompat.getFont(context, R.font.roboto_medium)
            ?.also { mediumTf = it } ?: Typeface.DEFAULT

    fun bold(context: Context): Typeface =
        boldTf ?: ResourcesCompat.getFont(context, R.font.roboto_bold)
            ?.also { boldTf = it } ?: Typeface.DEFAULT

    /** Sets Roboto on every TextView under [root] (bold stays bold). */
    fun applyToAll(root: View) {
        walk(root) { tv ->
            tv.typeface = if (tv.typeface?.style == Typeface.BOLD) bold(tv.context)
            else regular(tv.context)
        }
    }

    /** Forces Roboto Medium on every TextView under [root]. */
    fun applyMedium(root: View) {
        walk(root) { tv -> tv.typeface = medium(tv.context) }
    }

    private fun walk(view: View, transform: (TextView) -> Unit) {
        if (view is TextView) transform(view)
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) walk(view.getChildAt(i), transform)
        }
    }
}
