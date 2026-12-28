package il.co.pricedrop.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal class UpdateChecker(context: Context) {
    companion object {
        private const val CHANNEL_ID = "app_updates"
        private const val NOTIFICATION_ID = 1001
        private const val MAX_RESPONSE_CHARS = 262_144
        private const val LAST_ATTEMPT = "last_attempt"
        private const val LAST_NOTIFIED = "last_notified"
        private const val PREFERENCES = "update_checks"
        private const val RELEASE_API = "https://api.github.com/repos/Acamol/ksp-price-companion/releases/latest"
        private const val RELEASE_PAGE = "https://github.com/Acamol/ksp-price-companion/releases/latest"

        fun createChannel(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.update_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        fun notificationsEnabled(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            return manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
        }
    }

    private val app = context.applicationContext
    private val preferences = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private var nextProbe = 0L

    fun onKspEvent(isFocused: () -> Boolean) {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed < nextProbe) return
        nextProbe = elapsed + 1000
        val now = System.currentTimeMillis()
        if (!UpdatePolicy.shouldCheck(now, preferences.getLong(LAST_ATTEMPT, 0)) ||
            !notificationsEnabled(app) || !isFocused()) return

        preferences.edit().putLong(LAST_ATTEMPT, now).apply()
        Thread({ checkForUpdate() }, "update-check").start()
    }

    private fun checkForUpdate() {
        val tag = fetchLatestTag() ?: return
        @Suppress("DEPRECATION")
        val current = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
        if (!UpdatePolicy.isNewRelease(tag, current, preferences.getString(LAST_NOTIFIED, null))) return
        if (!notificationsEnabled(app)) return

        val localized = notificationContext()
        createChannel(localized)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_PAGE))
        val pending = PendingIntent.getActivity(app, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_price_history)
            .setContentTitle(localized.getString(R.string.update_available))
            .setContentText(localized.getString(R.string.update_available_detail, tag))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            app.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
            preferences.edit().putString(LAST_NOTIFIED, tag).apply()
        } catch (_: SecurityException) {
            // Notification permission may have been revoked during the request.
        }
    }

    private fun notificationContext(): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = app.getSystemService(LocaleManager::class.java).applicationLocales
            if (!locales.isEmpty) {
                val config = Configuration(app.resources.configuration)
                config.setLocales(locales)
                return app.createConfigurationContext(config)
            }
        }
        return app
    }

    private fun fetchLatestTag(): String? {
        var connection: HttpsURLConnection? = null
        return try {
            connection = URL(RELEASE_API).openConnection() as HttpsURLConnection
            connection.connectTimeout = 7000
            connection.readTimeout = 7000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "KSP-Price-Companion")
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader().use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (result.length + count > MAX_RESPONSE_CHARS) return null
                    result.append(buffer, 0, count)
                }
                result.toString()
            }
            val release = JSONObject(body)
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) null
            else release.optString("tag_name")
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
