package com.edu.clearspend.sync

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.edu.clearspend.MainActivity
import com.edu.clearspend.R
import com.edu.clearspend.notifications.model.NotificationUi

/** Posts notifications to the system tray. */
interface SystemNotifier {
    fun show(notifications: List<NotificationUi>)
    fun cancelAll()
}

private const val CHANNEL_ID = "account_alerts"

class AndroidSystemNotifier(private val context: Context) : SystemNotifier {

    @SuppressLint("MissingPermission") // checked in canPost()
    override fun show(notifications: List<NotificationUi>) {
        if (notifications.isEmpty() || !canPost()) return
        createChannel()
        val manager = NotificationManagerCompat.from(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // The lock screen gets no amounts or names.
        val publicVersion = builder().setContentText(context.getString(R.string.notification_public_text)).build()
        notifications.take(MAX_AT_ONCE).forEach { notification ->
            manager.notify(
                notification.id.hashCode(),
                builder()
                    .setContentText(notification.message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicVersion)
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build(),
            )
        }
    }

    override fun cancelAll() = NotificationManagerCompat.from(context).cancelAll()

    private fun builder() = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(R.string.app_name))

    private fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private companion object {
        const val MAX_AT_ONCE = 5
    }
}
