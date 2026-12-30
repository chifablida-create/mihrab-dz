package com.example.adhan

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.PrayerKey

class AdhanReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                AdhanScheduler.rescheduleFromSnapshot(context)
            }

            AdhanScheduler.ACTION_STOP_ADHAN -> {
                AdhanAudioController.stop()
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }

            AdhanScheduler.ACTION_TRIGGER_ADHAN -> {
                val prayerKeyName = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_KEY) ?: return
                val prayerKey = PrayerKey.entries.firstOrNull { it.name == prayerKeyName } ?: return
                val prayerTime = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_TIME).orEmpty()
                val cityName = intent.getStringExtra(AdhanScheduler.EXTRA_CITY_NAME).orEmpty()
                val muezzinId = intent.getStringExtra(AdhanScheduler.EXTRA_MUEZZIN_ID) ?: "makkah"

                val title = "حان الآن وقت صلاة ${prayerKey.labelAr}"
                val subtitle = buildString {
                    if (cityName.isNotBlank()) append(cityName)
                    if (prayerTime.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(prayerTime)
                    }
                }

                showNotification(context, title, subtitle)
                AdhanAudioController.play(
                    context = context,
                    muezzinId = muezzinId,
                    label = title,
                    isTest = false,
                )

                // Immediately reschedule next day's alarms using the country's timezone
                AdhanScheduler.rescheduleFromSnapshot(context)
            }
        }
    }

    private fun showNotification(context: Context, title: String, subtitle: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "الأذان ومواقيت الصلاة",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "تنبيهات الأذان الآلي حسب توقيت بلدك"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, AdhanReceiver::class.java).apply {
                action = AdhanScheduler.ACTION_STOP_ADHAN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle.ifBlank { "حيّ على الصلاة، حيّ على الفلاح" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "إيقاف الأذان", stopIntent)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "mihrab_adhan_channel"
        private const val NOTIFICATION_ID = 2026
    }
}
