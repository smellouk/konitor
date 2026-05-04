package com.smellouk.konitor.ui

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Android persistent notification manager for KonitorUI (Phase 27).
 *
 * Renders a colorized dark card (#1E1E2E) via RemoteViews + DecoratedCustomViewStyle.
 * When [attachForeground] is provided (service mode), setColorized(true) is honored by
 * Android even on API 31+ — the system chrome (header row) also becomes dark, giving a
 * seamless fully-dark notification. Without it (test mode), colorization falls back to
 * what the OS permits for standard notifications.
 *
 * Lifecycle:
 *   - [start] creates the channel (idempotent) and begins observing state + settings.
 *   - [cancel] cancels the OS notification and stops observing.
 *   - [clear] cancels everything including the scope.
 *
 * Safety (D-06): every NotificationManagerCompat call is wrapped in try/catch.
 * Throttle: combine(state, settings).sample(2_000L) — emits latest value every 2 s.
 * Test seam: [dispatcher] is overridable for unit tests.
 */
@OptIn(FlowPreview::class)
internal class KonitorNotificationManager(
    private val context: Context,
    private val attachForeground: ((Notification) -> Unit)? = null,
    private val detachForeground: (() -> Unit)? = null,
    dispatcher: CoroutineContext = Dispatchers.Main
) {

    private val notificationManager = NotificationManagerCompat.from(context)
    private val scope = CoroutineScope(dispatcher + SupervisorJob())

    internal var updateJob: Job? = null
        private set

    fun ensureChannel() {
        try {
            val channel = NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Konitor Metrics")
                .setShowBadge(false)
                .build()
            notificationManager.createNotificationChannel(channel)
        } catch (_: Exception) {
            // D-06: channel creation failure is non-fatal
        }
    }

    fun start(
        state: StateFlow<KonitorUiState>,
        settings: StateFlow<KonitorUiSettings>
    ) {
        ensureChannel()

        val firstSettings = settings.value
        if (firstSettings.notificationEnabled) {
            postNotification(NotificationContentBuilder.build(state.value, firstSettings))
        }

        updateJob?.cancel()
        updateJob = scope.launch {
            combine(state, settings) { s, cfg -> s to cfg }
                .sample(SAMPLE_MS)
                .collect { (s, cfg) ->
                    if (cfg.notificationEnabled) {
                        postNotification(NotificationContentBuilder.build(s, cfg))
                    } else {
                        cancelOsNotification()
                    }
                }
        }
    }

    fun cancel() {
        updateJob?.cancel()
        updateJob = null
        cancelOsNotification()
    }

    fun clear() {
        cancel()
        scope.cancel()
    }

    internal fun buildNotification(content: NotificationContent): Notification {
        val pendingIntent = PendingIntentCompat.getActivity(
            context,
            0,
            Intent(context, KonitorPanelActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(content.title)
            .setSubText(content.subtitle)
            .setColor(COLOR_BASE)
            .setColorized(true)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomBigContentView(buildRemoteViews(content))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun postNotification(content: NotificationContent) {
        val notification = buildNotification(content)
        attachForeground?.invoke(notification)
        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // D-18: SecurityException when POST_NOTIFICATIONS not granted on API 33+. Absorb.
        }
    }

    // ── RemoteViews builder ───────────────────────────────────────────────────

    private fun buildRemoteViews(content: NotificationContent): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.konitor_notification)
        val metrics = content.lines.filterIsInstance<NotificationLine.Metric>()

        if (metrics.isNotEmpty()) {
            views.setViewVisibility(R.id.kn_txt_area, View.GONE)
            ROW_IDS.forEachIndexed { i, rowId ->
                if (i < metrics.size) {
                    val metric = metrics[i]
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(BARS_IDS[i], buildBarsSpannable(metric))
                    views.setTextViewText(VAL_IDS[i], metric.value)
                    views.setTextColor(VAL_IDS[i], metric.colorArgb)
                } else {
                    views.setViewVisibility(rowId, View.GONE)
                }
            }
        } else {
            ROW_IDS.forEach { views.setViewVisibility(it, View.GONE) }
            views.setViewVisibility(R.id.kn_txt_area, View.VISIBLE)
            val textLines = content.lines.filterIsInstance<NotificationLine.Text>()
            textLines.getOrNull(0)?.let { line ->
                views.setTextViewText(R.id.kn_txt0, line.text)
                val c0 = line.colorArgb.takeIf { it != NotificationLine.COLOR_NONE }
                    ?: NotificationLine.COLOR_TEXT
                views.setTextColor(R.id.kn_txt0, c0)
            }
            val line1 = textLines.getOrNull(1)
            if (line1 != null) {
                views.setViewVisibility(R.id.kn_txt1, View.VISIBLE)
                views.setTextViewText(R.id.kn_txt1, line1.text)
                val c1 = line1.colorArgb.takeIf { it != NotificationLine.COLOR_NONE }
                    ?: NotificationLine.COLOR_SUB
                views.setTextColor(R.id.kn_txt1, c1)
            } else {
                views.setViewVisibility(R.id.kn_txt1, View.GONE)
            }
        }

        return views
    }

    /**
     * Builds "■■■□□  CPU" as a SpannableString:
     *   [0, filledSegs)    → metric accent color
     *   [filledSegs, 5)    → dim surface color
     *   [LABEL_START, end) → label subtext color
     *
     * Value is rendered in a separate right-aligned TextView colored per metric.
     */
    private fun buildBarsSpannable(line: NotificationLine.Metric): CharSequence {
        val bars = FILLED.repeat(line.filledSegs) + EMPTY.repeat(BAR_COUNT - line.filledSegs)
        val text = "$bars  ${line.label.padEnd(LABEL_PAD)}"
        return SpannableString(text).apply {
            if (line.filledSegs > 0) {
                setSpan(
                    ForegroundColorSpan(line.colorArgb),
                    0, line.filledSegs,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            if (line.filledSegs < BAR_COUNT) {
                setSpan(
                    ForegroundColorSpan(NotificationLine.COLOR_DIM),
                    line.filledSegs, BAR_COUNT,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            setSpan(
                ForegroundColorSpan(NotificationLine.COLOR_SUB),
                LABEL_START, text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun cancelOsNotification() {
        detachForeground?.invoke()
        if (detachForeground == null) {
            try {
                notificationManager.cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
                // D-06
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "konitor_metrics"
        const val NOTIFICATION_ID = 0x4B4F4E54 // "KONT" in ASCII
        const val SAMPLE_MS = 2_000L
        const val FILLED = "■" // U+25A0 BLACK SQUARE
        const val EMPTY = "□" // U+25A1 WHITE SQUARE
        const val BAR_COUNT = 5
        const val LABEL_PAD = 3
        const val LABEL_START = 7 // BAR_COUNT + 2 spaces
        val COLOR_BASE = 0xFF1E1E2E.toInt() // Konitor dark BASE

        val ROW_IDS = intArrayOf(
            R.id.kn_row_0, R.id.kn_row_1, R.id.kn_row_2, R.id.kn_row_3, R.id.kn_row_4
        )
        val BARS_IDS = intArrayOf(
            R.id.kn_bars_0, R.id.kn_bars_1, R.id.kn_bars_2, R.id.kn_bars_3, R.id.kn_bars_4
        )
        val VAL_IDS = intArrayOf(
            R.id.kn_val_0, R.id.kn_val_1, R.id.kn_val_2, R.id.kn_val_3, R.id.kn_val_4
        )
    }
}
