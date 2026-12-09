package org.ghostsinthelab.app.simpletungshing.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.util.Log
import java.util.Locale

/**
 * Gives the widget a context in the language the user has chosen now, rather than the one
 * the process's resources happen to carry.
 *
 * A widget render can run in a process the midnight alarm has just started or woken from
 * the cached state, and such a render has been seen to resolve the default (English)
 * strings ("Lunar" instead of 「農曆」) while the device is set to 台灣漢語. So each render
 * asks the platform for the current locales (the per-app language if set, else the
 * system's) and, when the process disagrees, resolves the widget's strings in a
 * configuration context for them.
 */
internal object WidgetLocale {

    private const val TAG = "WidgetLocale"

    fun localize(context: Context): Context {
        val processLocales = context.resources.configuration.locales
        val current = currentLocales(context)
        if (current.isEmpty || sameLocale(processLocales[0], current[0])) return context
        Log.w(TAG, "Process locales [${processLocales.toLanguageTags()}] differ from current [${current.toLanguageTags()}]")
        // An override holding only the locales: every other field still follows the process.
        return context.createConfigurationContext(Configuration().apply { setLocales(current) })
    }

    /**
     * Whether two locales pick the same strings: language, script and region, ignoring
     * Unicode extensions such as Android 14's regional preferences (`zh-Hant-TW-u-fw-mon`),
     * which one source may carry and the other not.
     */
    fun sameLocale(a: Locale, b: Locale): Boolean = a.stripExtensions() == b.stripExtensions()

    /**
     * On Android 13+ [LocaleManager] answers from the system service, so it is current even
     * when this process's configuration is not; below that only the process-wide system
     * resources are available.
     */
    private fun currentLocales(context: Context): LocaleList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val manager = context.getSystemService(LocaleManager::class.java)
                if (manager != null) {
                    val app = manager.applicationLocales
                    return if (!app.isEmpty) app else manager.systemLocales
                }
            } catch (e: RuntimeException) {
                Log.w(TAG, "LocaleManager unavailable", e)
            }
        }
        return Resources.getSystem().configuration.locales
    }
}
