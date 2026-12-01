package com.ggapps.store

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

private const val UPDATE_CATALOG_URL = "https://raw.githubusercontent.com/ima707415-hub/GG-Apps/main/catalog.json"

class AppUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val connection = URL(UPDATE_CATALOG_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        val catalog = connection.inputStream.bufferedReader().use { JSONArray(it.readText()) }
        connection.disconnect()
        val pm = applicationContext.packageManager
        val prefs = applicationContext.getSharedPreferences("app_update_notifications", Context.MODE_PRIVATE)
        for (i in 0 until catalog.length()) {
            val item = catalog.getJSONObject(i)
            val packageName = item.optString("packageName")
            val latestCode = item.optLong("versionCode", 0L)
            if (packageName.isBlank() || latestCode <= 0L) continue
            val installed = try {
                if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
                else @Suppress("DEPRECATION") pm.getPackageInfo(packageName, 0)
            } catch (_: PackageManager.NameNotFoundException) { null } ?: continue
            val installedCode = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else @Suppress("DEPRECATION") installed.versionCode.toLong()
            if (latestCode > installedCode && latestCode > prefs.getLong(packageName, 0L)) {
                if (notifyUpdate(item.optString("name", "приложение"), packageName.hashCode())) {
                    prefs.edit().putLong(packageName, latestCode).apply()
                }
            }
        }
        Result.success()
    } catch (_: Exception) { Result.retry() }

    private fun notifyUpdate(name: String, id: Int): Boolean {
        val channel = "app_updates"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel(channel, "Обновления приложений", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(applicationContext, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Вышло обновление для \"$name\"")
            .setContentText("Скачайте его, перейдя в GG Apps")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT >= 33 && applicationContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        NotificationManagerCompat.from(applicationContext).notify(id, notification)
        return true
    }
}
