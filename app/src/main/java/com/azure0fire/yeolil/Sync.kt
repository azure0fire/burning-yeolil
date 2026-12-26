package com.azure0fire.yeolil

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build

/** 바뀐 내용을 위젯과 상단 알림에 한꺼번에 반영한다. */
object Sync {
    fun all(c: Context) {
        YeolilWidget.updateAll(c)
        Notifier.show(c)
    }

    fun openApp(c: Context, focusAdd: Boolean): PendingIntent =
        PendingIntent.getActivity(
            c, if (focusAdd) 11 else 10,
            Intent(c, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_FOCUS_ADD, focusAdd)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
}

object Notifier {
    private const val CHANNEL = "now"
    private const val ID = 1

    fun canPost(c: Context) =
        Build.VERSION.SDK_INT < 33 ||
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val tasks = Store.tasks(c)
        val first = tasks.firstOrNull()
        if (!Store.notifyOn(c) || first == null || !canPost(c)) {
            nm.cancel(ID)
            return
        }
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "지금 이거", NotificationManager.IMPORTANCE_LOW).apply {
                description = "지금 할 일을 알림창 맨 위에 띄워요"
                setShowBadge(false)
            }
        )
        val sub = if (tasks.size > 1) "다음: ${tasks[1].text} · 남은 ${tasks.size}개" else "마지막 하나"
        val done = Notification.Action.Builder(
            Icon.createWithResource(c, R.drawable.ic_flame), "끝! 불 끄기",
            ActionReceiver.pi(c, ActionReceiver.DONE)
        ).build()
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_flame)
            .setColor(0xFFFF6A1A.toInt())
            .setContentTitle(first.text)
            .setContentText(sub)
            .setSubText("지금 이거")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(Sync.openApp(c, false))
            .addAction(done)
            .build()
        nm.notify(ID, n)
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            DONE -> Store.burnFirst(c)
            UNDO -> Store.undo(c)
            ITEM -> {
                val id = i.getLongExtra("id", -1)
                when (i.getStringExtra("op")) {
                    "burn" -> Store.burn(c, id)
                    "top" -> Store.toTop(c, id)
                }
            }
        }
        Sync.all(c)
    }

    companion object {
        const val DONE = "com.azure0fire.yeolil.DONE"
        const val UNDO = "com.azure0fire.yeolil.UNDO"
        const val ITEM = "com.azure0fire.yeolil.ITEM"

        fun pi(c: Context, action: String, mutable: Boolean = false): PendingIntent =
            PendingIntent.getBroadcast(
                c, action.hashCode(),
                Intent(c, ActionReceiver::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE
            )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) Sync.all(c)
    }
}
