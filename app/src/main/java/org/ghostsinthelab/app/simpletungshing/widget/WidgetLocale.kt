package org.ghostsinthelab.app.simpletungshing.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.util.Log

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
        val config = context.resources.configuration
        val current = currentLocales(context)
        if (current.isEmpty || config.locales[0] == current[0]) return context
        Log.w(TAG, "Process locales [${config.locales.toLanguageTags()}] differ from current [${current.toLanguageTags()}]")
        return context.createConfigurationContext(Configuration(config).apply { setLocales(current) })
    }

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
