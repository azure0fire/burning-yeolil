package com.azure0fire.yeolil

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

/** 홈 화면 위젯. 칸 크기에 따라 작은/가로/세로 배치를 고른다. */
class YeolilWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { m.updateAppWidget(it, views(c)) }
    }

    companion object {
        fun updateAll(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, YeolilWidget::class.java)).forEach { m.updateAppWidget(it, views(c)) }
        }

        private fun views(c: Context): RemoteViews {
            val tasks = Store.tasks(c)
            val hasUndo = Store.undoText(c) != null

            fun build(layout: Int, list: Boolean): RemoteViews {
                val v = RemoteViews(c.packageName, layout)
                val first = tasks.firstOrNull()
                v.setTextViewText(R.id.label, if (first == null) "할 일 없음" else "지금 이거")
                v.setTextViewText(R.id.now, first?.text ?: "다 태웠다")
                v.setOnClickPendingIntent(R.id.now, Sync.openApp(c, false))
                v.setOnClickPendingIntent(R.id.add, Sync.openApp(c, true))
                if (first == null) {
                    v.setTextViewText(R.id.done, "＋ 적기")
                    v.setOnClickPendingIntent(R.id.done, Sync.openApp(c, true))
                } else {
                    v.setTextViewText(R.id.done, "끝!")
                    v.setContentDescription(R.id.done, "끝, ${first.text}")
                    v.setOnClickPendingIntent(R.id.done, ActionReceiver.pi(c, ActionReceiver.DONE))
                }
                v.setViewVisibility(R.id.undo, if (hasUndo) View.VISIBLE else View.INVISIBLE)
                v.setOnClickPendingIntent(R.id.undo, ActionReceiver.pi(c, ActionReceiver.UNDO))
                if (list) {
                    val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
                    tasks.drop(1).forEach { t ->
                        val r = RemoteViews(c.packageName, R.layout.widget_row)
                        r.setTextViewText(R.id.text, t.text)
                        r.setContentDescription(R.id.ring, "끝내기, ${t.text}")
                        r.setOnClickFillInIntent(R.id.ring, Intent().putExtra("op", "burn").putExtra("id", t.id))
                        r.setOnClickFillInIntent(R.id.text, Intent().putExtra("op", "top").putExtra("id", t.id))
                        items.addItem(t.id, r)
                    }
                    v.setRemoteAdapter(R.id.list, items.build())
                    v.setPendingIntentTemplate(R.id.list, ActionReceiver.pi(c, ActionReceiver.ITEM, mutable = true))
                    v.setEmptyView(R.id.list, R.id.empty)
                } else {
                    v.setTextViewText(R.id.count, if (tasks.size > 1) "다음 ${tasks.size - 1}개" else "")
                }
                return v
            }

            return RemoteViews(
                mapOf(
                    SizeF(100f, 100f) to build(R.layout.widget_small, false),
                    SizeF(240f, 100f) to build(R.layout.widget_wide, true),
                    SizeF(100f, 230f) to build(R.layout.widget_tall, true),
                    SizeF(240f, 230f) to build(R.layout.widget_tall, true),
                )
            )
        }
    }
}
