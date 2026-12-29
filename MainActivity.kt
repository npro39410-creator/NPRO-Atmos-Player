package com.npro.atmosplayer

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioDeviceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Rational
import android.util.Size
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

class IconView(ctx: Context, var kind: String) : View(ctx) {
    var tint: Int = Color.parseColor("#8E95A2")
        set(v) { field = v; invalidate() }
    var label: String = ""
    var glyphDp: Float = 24f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        paint.color = tint; fill.color = tint; textPaint.color = tint
        paint.strokeWidth = 2.35f
        val s = glyphDp * resources.displayMetrics.density / 24f
        c.save()
        c.translate(width / 2f, height / 2f)
        c.scale(s, s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            c.drawLine(x1, y1, x2, y2, paint)
        fun pathOf(vararg pts: Float, close: Boolean = false): Path {
            val p = Path(); p.moveTo(pts[0], pts[1])
            var i = 2
            while (i < pts.size) { p.lineTo(pts[i], pts[i + 1]); i += 2 }
            if (close) p.close(); return p }
        fun filledTri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val p = pathOf(x1, y1, x2, y2, x3, y3, close = true)
            c.drawPath(p, fill)
            paint.strokeWidth = 2.6f; c.drawPath(p, paint); paint.strokeWidth = 2.35f }
        fun rrect(l: Float, t: Float, r: Float, b: Float, rad: Float, filled: Boolean = false) =
            c.drawRoundRect(l, t, r, b, rad, rad, if (filled) fill else paint)
        when (kind) {
            "play" -> filledTri(-3.8f, -6.8f, 6.6f, 0f, -3.8f, 6.8f)
            "pause" -> { rrect(-5.8f, -6.8f, -1.3f, 6.8f, 1.4f, true)
                rrect(1.3f, -6.8f, 5.8f, 6.8f, 1.4f, true) }
            "next" -> { filledTri(-7.8f, -6.4f, 2.4f, 0f, -7.8f, 6.4f)
                rrect(4.4f, -6.6f, 7.6f, 6.6f, 1.2f, true) }
            "prev" -> { filledTri(7.8f, -6.4f, -2.4f, 0f, 7.8f, 6.4f)
                rrect(-7.6f, -6.6f, -4.4f, 6.6f, 1.2f, true) }
            "library" -> { rrect(-8.6f, -7.4f, -4.4f, 7.8f, 1.2f, true)
                rrect(-2.6f, -7.4f, 1.6f, 7.8f, 1.2f)
                c.drawPath(pathOf(4.2f, -6.6f, 8.4f, -5.4f, 5.6f, 7.8f, 2.4f, 6.8f, close = true), paint)
                paint.strokeWidth = 2.8f; line(-8.6f, 9.8f, 8.6f, 9.8f) }
            "circle-play" -> { c.drawCircle(0f, 0f, 8.8f, paint)
                filledTri(-2.7f, -4f, 4.1f, 0f, -2.7f, 4f) }
            "sliders" -> { val xs = listOf(-6.2f, 0f, 6.2f); val ys = listOf(-2.6f, 3.2f, -4.2f)
                paint.strokeWidth = 2.6f
                for (i in 0..2) { line(xs[i], -8.4f, xs[i], 8.4f)
                    c.drawCircle(xs[i], ys[i], 2.7f, fill) } }
            "gear" -> { paint.strokeWidth = 3.4f
                for (i in 0 until 8) { val a = i * Math.PI / 4
                    line((Math.cos(a) * 5.6f).toFloat(), (Math.sin(a) * 5.6f).toFloat(),
                        (Math.cos(a) * 8.6f).toFloat(), (Math.sin(a) * 8.6f).toFloat()) }
                c.drawCircle(0f, 0f, 6f, fill)
                val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL; color = Color.parseColor("#0B0D10") }
                c.drawCircle(0f, 0f, 2.5f, hole) }
            "plus" -> { paint.strokeWidth = 2.8f
                line(-7.2f, 0f, 7.2f, 0f); line(0f, -7.2f, 0f, 7.2f) }
            "search" -> { paint.strokeWidth = 2.6f
                c.drawCircle(-2.5f, -2.5f, 6.4f, paint); line(2.3f, 2.3f, 8.4f, 8.4f) }
            "chevron-left" -> { paint.strokeWidth = 2.8f
                c.drawPath(pathOf(4.2f, -7.8f, -4.2f, 0f, 4.2f, 7.8f), paint) }
            "chevron-right" -> { paint.strokeWidth = 2.8f
                c.drawPath(pathOf(-4.2f, -7.8f, 4.2f, 0f, -4.2f, 7.8f), paint) }
            "chevron-down" -> { paint.strokeWidth = 2.8f
                c.drawPath(pathOf(-7.8f, -4.2f, 0f, 4.2f, 7.8f, -4.2f), paint) }
            "ellipsis" -> for (i in -1..1) c.drawCircle(i * 6.2f, 0f, 1.8f, fill)
            "music" -> { c.drawCircle(-5.8f, 6.2f, 3.2f, fill)
                c.drawCircle(6.6f, 4.4f, 3.2f, fill)
                paint.strokeWidth = 2.8f
                line(-2.6f, 6.2f, -2.6f, -7.6f); line(9.8f, 4.4f, 9.8f, -9.4f)
                line(-2.6f, -7.6f, 9.8f, -9.4f) }
            "rewind", "forward" -> {
                val fwd = kind == "forward"
                paint.strokeWidth = 2.5f
                c.drawArc(-7.8f, -7.8f, 7.8f, 7.8f,
                    -90f, if (fwd) -305f else 305f, false, paint)
                paint.strokeWidth = 2.7f
                if (fwd) c.drawPath(pathOf(-0.6f, -11.2f, 3.4f, -7.8f, -0.6f, -4.4f), paint)
                else c.drawPath(pathOf(0.6f, -11.2f, -3.4f, -7.8f, 0.6f, -4.4f), paint)
                textPaint.textSize = 7.4f
                c.drawText(label.ifEmpty { "10" }, 0f, 2.7f, textPaint) }
            "shuffle" -> { paint.strokeWidth = 2.6f
                val a = Path(); a.moveTo(-8.8f, -5.8f); a.lineTo(-3.4f, -5.8f)
                a.cubicTo(0f, -5.8f, 1.6f, 5.8f, 5f, 5.8f); a.lineTo(7.2f, 5.8f)
                c.drawPath(a, paint)
                c.drawPath(pathOf(4.6f, 1.8f, 8.8f, 5.8f, 4.6f, 9.8f), paint)
                val b = Path(); b.moveTo(-8.8f, 5.8f); b.lineTo(-3.4f, 5.8f)
                b.cubicTo(0f, 5.8f, 1.6f, -5.8f, 5f, -5.8f); b.lineTo(7.2f, -5.8f)
                c.drawPath(b, paint)
                c.drawPath(pathOf(4.6f, -9.8f, 8.8f, -5.8f, 4.6f, -1.8f), paint) }
            "repeat", "repeat1" -> { paint.strokeWidth = 2.5f
                val top = Path(); top.moveTo(-9f, 0.5f); top.lineTo(-9f, -1.5f)
                top.quadTo(-9f, -6f, -4.5f, -6f); top.lineTo(7.6f, -6f)
                c.drawPath(top, paint)
                c.drawPath(pathOf(3.8f, -9.8f, 8f, -6f, 3.8f, -2.2f), paint)
                val bot = Path(); bot.moveTo(9f, -0.5f); bot.lineTo(9f, 1.5f)
                bot.quadTo(9f, 6f, 4.5f, 6f); bot.lineTo(-7.6f, 6f)
                c.drawPath(bot, paint)
                c.drawPath(pathOf(-3.8f, 9.8f, -8f, 6f, -3.8f, 2.2f), paint)
                if (kind == "repeat1") { textPaint.textSize = 7.6f
                    c.drawText("1", 0f, 2.7f, textPaint) } }
            "star" -> { val p = Path()
                for (i in 0 until 10) { val a = -Math.PI / 2 + i * Math.PI / 5
                    val rad = if (i % 2 == 0) 9f else 4.1f
                    val x = (Math.cos(a) * rad).toFloat()
                    val y = (Math.sin(a) * rad).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
                p.close()
                if (tint == Color.WHITE) c.drawPath(p, fill)
                paint.strokeWidth = 2.4f; c.drawPath(p, paint) }
            "lyrics" -> { paint.strokeWidth = 2.9f
                line(-8.4f, -6.4f, 8.4f, -6.4f); line(-8.4f, -2f, 3.4f, -2f)
                line(-8.4f, 2.4f, 8.4f, 2.4f); line(-8.4f, 6.8f, 1.4f, 6.8f) }
            "queue" -> { paint.strokeWidth = 2.9f
                for (i in 0..2) { val y = -6f + i * 6f
                    c.drawCircle(-7.4f, y, 1.7f, fill); line(-3.6f, y, 8.8f, y) } }
            "timer" -> { paint.strokeWidth = 2.6f
                c.drawCircle(0f, 1.6f, 7.6f, paint)
                line(0f, 1.6f, 0f, -3.8f); line(0f, 1.6f, 4f, 3.9f)
                paint.strokeWidth = 3f
                line(-3.6f, -9.4f, 3.6f, -9.4f); line(0f, -9.4f, 0f, -6.2f) }
            "cc" -> { paint.strokeWidth = 2.5f
                rrect(-9.4f, -6.6f, 9.4f, 6.6f, 2.6f)
                textPaint.textSize = 7.2f
                c.drawText("CC", 0f, 2.6f, textPaint) }
            "pip" -> { paint.strokeWidth = 2.5f
                rrect(-9.4f, -7f, 9.4f, 7f, 2.2f)
                rrect(0.6f, 0.4f, 7.2f, 5.2f, 1.3f, true) }
            "fullscreen" -> { paint.strokeWidth = 2.9f
                c.drawPath(pathOf(-3.2f, -8.8f, -8.8f, -8.8f, -8.8f, -3.2f), paint)
                c.drawPath(pathOf(3.2f, -8.8f, 8.8f, -8.8f, 8.8f, -3.2f), paint)
                c.drawPath(pathOf(8.8f, 3.2f, 8.8f, 8.8f, 3.2f, 8.8f), paint)
                c.drawPath(pathOf(-3.2f, 8.8f, -8.8f, 8.8f, -8.8f, 3.2f), paint) }
            "download" -> { paint.strokeWidth = 2.5f
                c.drawCircle(0f, 0f, 9.2f, paint)
                paint.strokeWidth = 2.9f
                line(0f, -5.4f, 0f, 2.4f)
                c.drawPath(pathOf(-3.8f, -0.8f, 0f, 3.2f, 3.8f, -0.8f), paint)
                line(-4.4f, 6f, 4.4f, 6f) }
            "folder", "import" -> {
                val p = Path()
                p.moveTo(-9.2f, 7.2f); p.lineTo(-9.2f, -5.8f)
                p.lineTo(-2.8f, -5.8f); p.lineTo(0.4f, -2.6f)
                p.lineTo(9.2f, -2.6f); p.lineTo(9.2f, 7.2f); p.close()
                val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL; color = tint; alpha = 70 }
                c.drawPath(p, soft)
                paint.strokeWidth = 2.5f; c.drawPath(p, paint)
                if (kind == "import") { paint.strokeWidth = 2.9f
                    line(0f, -9.8f, 0f, 1.4f)
                    c.drawPath(pathOf(-3.6f, -1.8f, 0f, 2f, 3.6f, -1.8f), paint) } }
            "playlist" -> { c.drawCircle(-5.6f, 5.8f, 3f, fill)
                paint.strokeWidth = 2.8f
                line(-2.6f, 5.8f, -2.6f, -7.4f); line(-2.6f, -7.4f, 3f, -6f)
                line(4.8f, 0.2f, 9.4f, 0.2f); line(4.8f, 5.8f, 9.4f, 5.8f) }
            "headphones" -> { paint.strokeWidth = 3f
                c.drawArc(-7.8f, -8.8f, 7.8f, 6.8f, 180f, 180f, false, paint)
                rrect(-9.6f, -2.6f, -5.6f, 7.8f, 2f, true)
                rrect(5.6f, -2.6f, 9.6f, 7.8f, 2f, true) }
            "volume", "volume-x" -> {
                val p = pathOf(-8.8f, -3f, -4.8f, -3f, 0.6f, -7.8f,
                    0.6f, 7.8f, -4.8f, 3f, -8.8f, 3f, close = true)
                c.drawPath(p, fill)
                paint.strokeWidth = 2.7f
                if (kind == "volume") {
                    c.drawArc(1.4f, -5.6f, 9f, 5.6f, -52f, 104f, false, paint)
                    c.drawArc(4f, -8.6f, 12f, 8.6f, -52f, 104f, false, paint) }
                else { line(3.8f, -3.8f, 9.2f, 3.8f); line(9.2f, -3.8f, 3.8f, 3.8f) } }
            "dolby" -> for (sgn in listOf(-1f, 1f)) {
                val p = Path(); val x = sgn * 1.1f
                p.moveTo(x, -7.4f); p.lineTo(x + sgn * 4.8f, -7.4f)
                p.quadTo(x + sgn * 9f, 0f, x + sgn * 4.8f, 7.4f)
                p.lineTo(x, 7.4f); p.close(); c.drawPath(p, fill) }
            "cpu" -> { paint.strokeWidth = 2.5f
                rrect(-5.8f, -5.8f, 5.8f, 5.8f, 1.5f)
                rrect(-2.3f, -2.3f, 2.3f, 2.3f, 0.9f, true)
                for (i in -1..1) { line(i * 4f, -9.4f, i * 4f, -5.8f)
                    line(i * 4f, 5.8f, i * 4f, 9.4f)
                    line(-9.4f, i * 4f, -5.8f, i * 4f)
                    line(5.8f, i * 4f, 9.4f, i * 4f) } }
            else -> c.drawCircle(0f, 0f, 6.4f, paint)
        }
        c.restore()
    }
}

class EqView(ctx: Context, val points: FloatArray, val onChange: () -> Unit) : View(ctx) {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3.5f; color = Color.WHITE
        strokeCap = Paint.Cap.ROUND }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.5f
        color = Color.parseColor("#262B36") }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = Color.WHITE }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8E95A2"); textAlign = Paint.Align.CENTER
        textSize = 11f * ctx.resources.displayMetrics.density }
    private val freqs = listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    private fun px(i: Int) = (width * (i + .5f) / 10f)
    private fun py(db: Float): Float {
        val top = height * .10f; val bottom = height * .82f
        return top + (12f - db) / 24f * (bottom - top) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        for (db in listOf(12f, 0f, -12f)) c.drawLine(width * .06f, py(db), width * .94f, py(db), gridPaint)
        for (i in 0 until 10) c.drawLine(px(i), py(12f), px(i), py(-12f), gridPaint)
        val path = Path()
        for (i in 0 until 10) {
            val x = px(i); val y = py(points[i])
            if (i == 0) path.moveTo(x, y) else {
                val prevX = px(i - 1); val prevY = py(points[i - 1])
                path.cubicTo((prevX + x) / 2, prevY, (prevX + x) / 2, y, x, y) } }
        c.drawPath(path, linePaint)
        for (i in 0 until 10) {
            c.drawCircle(px(i), py(points[i]), 17f, dotPaint)
            c.drawText(freqs[i], px(i), height * .96f, labelPaint) }
        labelPaint.textAlign = Paint.Align.LEFT
        c.drawText("+12", 8f, py(12f) + 10f, labelPaint)
        c.drawText("0", 8f, py(0f) + 10f, labelPaint)
        c.drawText("-12", 8f, py(-12f) + 10f, labelPaint)
        labelPaint.textAlign = Paint.Align.CENTER
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
            parent?.requestDisallowInterceptTouchEvent(true)
            val i = (e.x / width * 10).toInt().coerceIn(0, 9)
            val top = height * .10f; val bottom = height * .82f
            val db = 12f - (e.y - top) / (bottom - top) * 24f
            points[i] = db.coerceIn(-12f, 12f)
            invalidate(); onChange(); return true }
        return super.onTouchEvent(e)
    }
}

data class Item(val uri: Uri, val title: String, val video: Boolean, val dur: Long,
    val artist: String = "", val bucket: String = "", val path: String = "",
    val imported: Boolean = false)
data class Cue(val start: Long, val end: Long, val text: String)

class MainActivity : Activity() {
    private val BG = "#0B0D10"; private val RAIL = "#101217"
    private val CARD = "#15181E"; private val CARD2 = "#1E222B"
    private val LINE = "#262B36"; private val SUB = "#8E95A2"
    private val PILL = "#3A3F4B"
    private lateinit var prefs: SharedPreferences
    private var mp: MediaPlayer? = null
    private var eq: Equalizer? = null
    private var virt: Virtualizer? = null
    private var loud: LoudnessEnhancer? = null
    private var items = mutableListOf<Item>()
    private var cur = -1
    private var screen = 0
    private var filter = "All"
    private var query = ""
    private var viewAudio = false
    private var shuffle = false
    private var repeatMode = 0
    private var prepared = false
    private var fullscreen = false
    private var inspectorTab = "Up Next"
    private var cues = listOf<Cue>()
    private var subtitleName = "Off"
    private var lyricsText = ""
    private var sleepMin = 0
    private var speed = 1.0f
    private var tickCount = 0
    private val eqPoints = FloatArray(10)
    private val thumbCache = HashMap<String, Bitmap>()
    private var artwork: Bitmap? = null
    private var metaArtist = ""
    private var metaBitrate = 0
    private var metaWidth = 0
    private var metaHeight = 0
    private val handler = Handler(Looper.getMainLooper())

    // settings
    private var atmosOn = true
    private var eqMode = "Music"
    private var autoPlayNext = true
    private var resumeOn = true
    private var skipSec = 10
    private var hwDecode = true
    private var backgroundAudio = true
    private var subtitleSize = "Medium"
    private var pipOn = true
    private var loudnessOn = false
    private var headphoneMode = "Binaural"
    private var speakerVirt = "Off"
    private var syncMs = 0
    private var passthrough = "Auto"

    // views (rebuilt on rotation / tablet change)
    private var screens = listOf<LinearLayout>()
    private var navIcons = mutableListOf<IconView>()
    private var navLabels = mutableListOf<TextView>()
    private var railIcons = mutableListOf<IconView>()
    private var railLabels = mutableListOf<TextView>()
    private var libList: LinearLayout? = null
    private var recentRow: LinearLayout? = null
    private var chipViews = mutableMapOf<String, TextView>()
    private var browseCountViews = mutableMapOf<String, TextView>()
    private var miniBar: LinearLayout? = null
    private var miniTitle: TextView? = null
    private var miniSub: TextView? = null
    private var miniPlay: IconView? = null
    private var miniThumb: ImageView? = null
    private var titleTv: TextView? = null
    private var artistTv: TextView? = null
    private var pillsRow: LinearLayout? = null
    private var seekBar: SeekBar? = null
    private var timeCur: TextView? = null
    private var timeRem: TextView? = null
    private var playIcon: IconView? = null
    private var centerIcon: IconView? = null
    private var textureView: TextureView? = null
    private var activeTexture: TextureView? = null
    private var pendingPrepare = false
    private var retried = false
    private var attachedTexture: SurfaceTexture? = null
    private var attachedSurface: Surface? = null
    private var videoBox: FrameLayout? = null
    private var audioBox: FrameLayout? = null
    private var artworkView: ImageView? = null
    private var mediaSession: android.media.session.MediaSession? = null
    private val mediaReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: android.content.Context?,
            intent: android.content.Intent?) {
            when (intent?.action) {
                "com.npro.atmosplayer.PLAY" -> togglePlay()
                "com.npro.atmosplayer.NEXT" -> step(1)
                "com.npro.atmosplayer.PREV" -> step(-1)
                "com.npro.atmosplayer.STOP" -> {
                    try { mp?.pause() } catch (_: Exception) {}
                    refreshPlayerUI() } } } }
    private var artIconView: IconView? = null
    private var resLabel: TextView? = null
    private var overlayTime: TextView? = null
    private var subtitleTv: TextView? = null
    private var segVideo: TextView? = null
    private var segAudio: TextView? = null
    private var shuffleIcon: IconView? = null
    private var repeatIcon: IconView? = null
    private var favIcon: IconView? = null
    private var outputLabels = mutableListOf<TextView>()
    private var eqView: EqView? = null
    private var modePills = mutableMapOf<String, TextView>()
    private var inspectorBox: LinearLayout? = null
    private var inspectorTabs = mutableMapOf<String, TextView>()
    private var volumeBar: SeekBar? = null

    private val ticker = object : Runnable {
        override fun run() {
            tickCount++
            try {
                val p = mp
                if (p != null && prepared && p.duration > 0) {
                    seekBar?.max = p.duration
                    if (seekBar?.isPressed != true) seekBar?.progress = p.currentPosition
                    timeCur?.text = fmt(p.currentPosition.toLong())
                    timeRem?.text = "-" + fmt((p.duration - p.currentPosition).toLong())
                    overlayTime?.text = fmt(p.currentPosition.toLong()) + " / " + fmt(p.duration.toLong())
                    val cuePos = p.currentPosition - syncMs
                    val cue = cues.firstOrNull {
                        cuePos >= it.start && cuePos <= it.end }
                    subtitleTv?.text = cue?.text ?: ""
                    if (tickCount % 10 == 0) saveResume()
                }
            } catch (_: Exception) {}
            handler.postDelayed(this, 500)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun widthDp() = resources.configuration.screenWidthDp
    private fun isTabletLandscape() = widthDp() >= 840 &&
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    private fun bg(c: String, r: Int, stroke: Boolean = false) = GradientDrawable().apply {
        setColor(Color.parseColor(c)); cornerRadius = dp(r).toFloat()
        if (stroke) setStroke(dp(1), Color.parseColor(LINE)) }
    private fun tv(t: String, size: Float, c: String, bold: Boolean = false) =
        TextView(this).apply { text = t; textSize = size
            setTextColor(Color.parseColor(c))
            if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun fmt(ms: Long): String { val s = max(0L, ms / 1000)
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
        else "%02d:%02d".format(s / 60, s % 60) }
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = bg(CARD, 16, true)
        setPadding(dp(16), dp(8), dp(16), dp(8))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) } }
    private fun divider() = View(this).apply {
        setBackgroundColor(Color.parseColor(LINE))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)) }
    private fun section(t: String) = tv(t, 13f, SUB, true).apply {
        letterSpacing = 0.08f; setPadding(dp(2), dp(22), 0, dp(2)) }
    private fun icon(kind: String, size: Int, tint: String = SUB): IconView =
        IconView(this, kind).apply { this.tint = Color.parseColor(tint)
            glyphDp = size.toFloat()
            contentDescription = kind
            try { val ta = obtainStyledAttributes(intArrayOf(
                    android.R.attr.selectableItemBackgroundBorderless))
                background = ta.getDrawable(0); ta.recycle() }
            catch (_: Exception) {}
            layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)) }
    private fun pillBtn(t: String, active: Boolean, act: () -> Unit) =
        tv(t, 14f, if (active) "#FFFFFF" else SUB, active).apply {
            background = bg(if (active) PILL else CARD, 999, true)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(8) }
            setOnClickListener { act() } }
    private fun stylePill(v: TextView, active: Boolean) {
        v.background = bg(if (active) PILL else CARD, 999, true)
        v.setTextColor(Color.parseColor(if (active) "#FFFFFF" else SUB))
        v.typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
    private fun dolbyPill(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        background = bg("#101217", 10, true)
        setPadding(dp(10), dp(6), dp(12), dp(6))
        addView(icon("dolby", 18, "#FFFFFF"))
        addView(tv("Dolby Atmos", 14f, "#FFFFFF", true).apply {
            setPadding(dp(6), 0, 0, 0) }) }
    private fun styledSwitch(checked: Boolean, act: (Boolean) -> Unit) =
        Switch(this).apply { isChecked = checked; showText = false
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.parseColor("#101217"), Color.parseColor("#8E95A2")))
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.parseColor("#2A2F3A")))
            setOnCheckedChangeListener { _, on -> act(on) } }
    private fun switchRow(parent: LinearLayout, label: String, checked: Boolean,
        first: Boolean = false, act: (Boolean) -> Unit) {
        if (!first) parent.addView(divider())
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8)) }
        row.addView(tv(label, 16f, "#FFFFFF").apply {
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        row.addView(styledSwitch(checked, act))
        parent.addView(row) }
    private fun valueRow(parent: LinearLayout, label: String, value: String,
        first: Boolean = false, act: () -> Unit): TextView {
        if (!first) parent.addView(divider())
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(14), 0, dp(14))
            setOnClickListener { act() } }
        row.addView(tv(label, 16f, "#FFFFFF").apply {
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        val v = tv(value, 15f, SUB)
        row.addView(v)
        row.addView(icon("chevron-right", 20).apply {
            (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6) })
        parent.addView(row)
        return v }


    private fun crumb(stage: String) {
        try { prefs.edit().putString("crumb", stage).commit() } catch (_: Exception) {} }
    private fun installCrashHandler() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            try {
                val sw = java.io.StringWriter()
                e.printStackTrace(java.io.PrintWriter(sw))
                prefs.edit().putString("crashLog",
                    e.toString() + "\n" + sw.toString().take(3000)).commit()
            } catch (_: Exception) {}
            if (prev != null) prev.uncaughtException(thread, e)
            else android.os.Process.killProcess(android.os.Process.myPid()) } }
    private fun showCrashIfAny() {
        val log = prefs.getString("crashLog", "") ?: ""
        val stage = prefs.getString("crumb", "") ?: ""
        if (log.isEmpty() && stage.isEmpty()) return
        prefs.edit().remove("crashLog").remove("crumb").apply()
        val msg = buildString {
            if (stage.isNotEmpty()) append("Last play stopped at: " + stage + "\n\n")
            if (log.isNotEmpty()) append(log.take(1500))
            else append("App closed during playback (native crash). " +
                "Screenshot this and send to Muse bro.") }
        AlertDialog.Builder(this).setTitle("Crash report")
            .setMessage(msg).setPositiveButton("OK", null).show() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("atmos", MODE_PRIVATE)
        installCrashHandler()
        loadSettings()
        buildUI()
        handler.post(ticker)
        requestPerms()
        scanLibrary()
        android.os.Handler(mainLooper).postDelayed({ checkUpdate(false) }, 2500)
        initMediaSession()
        handler.postDelayed({ showCrashIfAny() }, 600)
    }
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!fullscreen) buildUI()
    }
    private fun loadSettings() {
        atmosOn = prefs.getBoolean("atmos", true)
        eqMode = prefs.getString("eqMode", "Music") ?: "Music"
        autoPlayNext = prefs.getBoolean("autoNext", true)
        resumeOn = prefs.getBoolean("resume", true)
        skipSec = prefs.getInt("skip", 10)
        hwDecode = prefs.getBoolean("hw", true)
        backgroundAudio = prefs.getBoolean("bgAudio", true)
        subtitleSize = prefs.getString("subSize", "Medium") ?: "Medium"
        pipOn = prefs.getBoolean("pip", true)
        loudnessOn = prefs.getBoolean("loud", false)
        headphoneMode = prefs.getString("hp", "Binaural") ?: "Binaural"
        speakerVirt = prefs.getString("spk", "Off") ?: "Off"
        syncMs = prefs.getInt("sync", 0)
        passthrough = prefs.getString("pass", "Auto") ?: "Auto"
        val saved = prefs.getString("eqPoints", "") ?: ""
        if (saved.isNotEmpty()) saved.split(",").forEachIndexed { i, v ->
            if (i < 10) eqPoints[i] = v.toFloatOrNull() ?: 0f }
        else applyPresetPoints(eqMode)
    }
    private fun saveSettings() {
        prefs.edit().putBoolean("atmos", atmosOn).putString("eqMode", eqMode)
            .putBoolean("autoNext", autoPlayNext).putBoolean("resume", resumeOn)
            .putInt("skip", skipSec).putBoolean("hw", hwDecode)
            .putBoolean("bgAudio", backgroundAudio).putString("subSize", subtitleSize)
            .putBoolean("pip", pipOn).putBoolean("loud", loudnessOn)
            .putString("hp", headphoneMode).putString("spk", speakerVirt)
            .putInt("sync", syncMs).putString("pass", passthrough)
            .putString("eqPoints", eqPoints.joinToString(",")).apply() }
    private fun requestPerms() {
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO), 7)
        else if (Build.VERSION.SDK_INT >= 26) requestPermissions(arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE), 7) }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) {
        super.onRequestPermissionsResult(r, p, g); scanLibrary() }

    private fun buildUI() {
        navIcons.clear(); navLabels.clear(); railIcons.clear(); railLabels.clear()
        outputLabels.clear(); chipViews.clear(); modePills.clear(); inspectorTabs.clear()
        val tablet = isTabletLandscape()
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(BG))
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f) }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        val pad = if (widthDp() >= 600) dp(24) else dp(16)
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(pad, dp(14), pad, dp(90)) }
        scroll.addView(holder); content.addView(scroll)
        content.addView(buildMini())
        screens = listOf(libraryScreen(), playerScreen(), eqScreen(), settingsScreen())
        screens.forEach { holder.addView(it) }
        if (tablet) {
            val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor(BG)) }
            root.addView(buildRail())
            root.addView(content)
            setContentView(root)
        } else {
            content.addView(buildBottomNav())
            setContentView(content)
        }
        show(screen)
        refreshPlayerUI()
        renderLib()
    }
    private fun navItem(kind: String, label: String, index: Int, rail: Boolean): LinearLayout {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER; contentDescription = label
            setPadding(0, dp(6), 0, dp(6))
            setOnClickListener { show(index) } }
        val ic = icon(kind, 27)
        val lb = tv(label, 12f, SUB).apply { gravity = Gravity.CENTER }
        col.addView(ic); col.addView(lb)
        if (rail) { railIcons.add(ic); railLabels.add(lb) }
        else { navIcons.add(ic); navLabels.add(lb) }
        return col }
    private fun buildBottomNav(): LinearLayout {
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor(RAIL))
            setPadding(0, dp(4), 0, dp(8)) }
        val kinds = listOf("library", "circle-play", "sliders", "gear")
        val labels = listOf("Library", "Player", "Equalizer", "Settings")
        labels.forEachIndexed { i, l ->
            nav.addView(navItem(kinds[i], l, i, false).apply {
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }) }
        return nav }
    private fun buildRail(): LinearLayout {
        val rail = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor(RAIL))
            setPadding(0, dp(90), 0, dp(20))
            layoutParams = LinearLayout.LayoutParams(dp(78),
                ViewGroup.LayoutParams.MATCH_PARENT) }
        val kinds = listOf("library", "circle-play", "sliders", "gear")
        val labels = listOf("Library", "Player", "Equalizer", "Settings")
        labels.forEachIndexed { i, l ->
            rail.addView(navItem(kinds[i], l, i, true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(26) } }) }
        return rail }
    private fun buildMini(): LinearLayout {
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg(CARD, 16, true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(12); rightMargin = dp(12); bottomMargin = dp(8) }
            visibility = View.GONE
            setOnClickListener { show(1) } }
        miniThumb = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP
            background = bg(CARD2, 10)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)) }
        bar.addView(miniThumb)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        miniTitle = tv("", 15f, "#FFFFFF", true).apply { maxLines = 1 }
        miniSub = tv("", 13f, SUB).apply { maxLines = 1 }
        col.addView(miniTitle); col.addView(miniSub); bar.addView(col)
        miniPlay = icon("pause", 28, "#FFFFFF").apply {
            setOnClickListener { togglePlay() } }
        bar.addView(miniPlay)
        bar.addView(icon("next", 28, "#FFFFFF").apply {
            (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(14)
            setOnClickListener { step(1) } })
        miniBar = bar
        return bar }
    private fun show(i: Int) {
        screen = i
        screens.forEachIndexed { idx, s ->
            s.visibility = if (idx == i) View.VISIBLE else View.GONE }
        navIcons.forEachIndexed { idx, ic ->
            ic.tint = Color.parseColor(if (idx == i) "#FFFFFF" else SUB) }
        navLabels.forEachIndexed { idx, lb ->
            lb.setTextColor(Color.parseColor(if (idx == i) "#FFFFFF" else SUB)) }
        railIcons.forEachIndexed { idx, ic ->
            ic.tint = Color.parseColor(if (idx == i) "#FFFFFF" else SUB) }
        railLabels.forEachIndexed { idx, lb ->
            lb.setTextColor(Color.parseColor(if (idx == i) "#FFFFFF" else SUB)) }
        miniBar?.visibility = if (cur >= 0 && i != 1) View.VISIBLE else View.GONE
    }

    // ---------- Library ----------
    private fun libraryScreen(): LinearLayout {
        val s = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        top.addView(tv("N", 18f, "#FFFFFF", true).apply {
            background = bg(PILL, 999); gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)) })
        top.addView(tv("Library", 21f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        top.addView(icon("plus", 28, "#FFFFFF").apply {
            contentDescription = "Import MP4 or MP3"
            setOnClickListener { openFiles() } })
        s.addView(top)
        val searchBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; background = bg(CARD, 14, true)
            setPadding(dp(14), 0, dp(10), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) } }
        searchBox.addView(icon("search", 22))
        searchBox.addView(EditText(this).apply {
            hint = "Search videos, audio, playlists..."
            setHintTextColor(Color.parseColor(SUB)); setTextColor(Color.WHITE)
            background = null; textSize = 15f; setText(query)
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(e: android.text.Editable?) {
                    query = e?.toString()?.lowercase() ?: ""; renderLib() }
                override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {} }) })
        s.addView(searchBox)
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(14), dp(16), dp(4)) }
        listOf("All", "Videos (MP4)", "Audio (MP3)", "Dolby Atmos").forEach { f ->
            val chip = pillBtn(f, f == filter) {
                filter = f
                chipViews.forEach { (k, v) -> stylePill(v, k == filter) }
                renderLib() }
            chipViews[f] = chip; chips.addView(chip) }
        s.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(chips) })
        val recentHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(18), 0, dp(10)) }
        recentHead.addView(tv("Recently Played", 19f, "#FFFFFF", true).apply {
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        recentHead.addView(tv("See All", 14f, SUB).apply {
            setOnClickListener { filter = "All"; query = ""
                chipViews.forEach { (k, v) -> stylePill(v, k == "All") }
                renderLib() } })
        s.addView(recentHead)
        recentRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, dp(16), dp(4)) }
        s.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(recentRow) })
        s.addView(tv("Browse", 19f, "#FFFFFF", true).apply {
            setPadding(0, dp(20), 0, 0) })
        val browse = card()
        val rows = listOf(
            Triple("download", "Downloads", "Downloads"),
            Triple("import", "Local Imports", "Local Imports"),
            Triple("playlist", "Playlists", "Playlists"),
            Triple("folder", "Folders", "Folders"))
        rows.forEachIndexed { i, (kind, label, key) ->
            if (i > 0) browse.addView(divider())
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(14), 0, dp(14))
                setOnClickListener { browseTap(key) } }
            row.addView(icon(kind, 28))
            row.addView(tv(label, 16f, "#FFFFFF").apply {
                setPadding(dp(14), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            val count = tv("0", 15f, SUB)
            browseCountViews[key] = count
            row.addView(count)
            row.addView(icon("chevron-right", 20).apply {
                (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6) })
            browse.addView(row) }
        s.addView(browse)
        libList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        s.addView(libList)
        return s }
    private fun browseTap(key: String) {
        when (key) {
            "Local Imports" -> openFiles()
            "Playlists" -> showFavorites()
            "Folders" -> showFolders()
            else -> renderLib("__downloads") } }
    private fun showFavorites() {
        val favs = favorites()
        val list = items.filter { favs.contains(it.uri.toString()) }
        if (list.isEmpty()) { toast("No favorites yet. Tap star in Player."); return }
        AlertDialog.Builder(this).setTitle("Favorites")
            .setItems(list.map { it.title }.toTypedArray()) { _, i ->
                playItem(items.indexOf(list[i])) }.show() }
    private fun showFolders() {
        val folders = items.map { it.bucket.ifEmpty { "Device" } }.distinct().sorted()
        if (folders.isEmpty()) { toast("No folders scanned yet"); return }
        AlertDialog.Builder(this).setTitle("Folders")
            .setItems(folders.toTypedArray()) { _, i ->
                query = ""; renderLib(folder = folders[i]) }.show() }
    private fun favorites(): MutableSet<String> =
        (prefs.getStringSet("favs", emptySet()) ?: emptySet()).toMutableSet()
    private fun recents(): List<String> =
        (prefs.getString("recents", "") ?: "").split("\n").filter { it.isNotEmpty() }
    private fun filteredItems(folder: String? = null): List<Item> = items.filter {
        (folder == null || it.bucket == folder ||
            (folder == "__downloads" && it.path.lowercase().contains("download"))) &&
        (when (filter) {
            "Videos (MP4)" -> it.video
            "Audio (MP3)" -> !it.video
            "Dolby Atmos" -> it.title.lowercase().let { t ->
                t.contains("atmos") || t.contains("dolby") ||
                t.contains("7.1") || t.contains("5.1") }
            else -> true }) &&
        (query.isEmpty() || it.title.lowercase().contains(query) ||
            it.artist.lowercase().contains(query)) }
    private fun loadThumb(iv: ImageView, item: Item) {
        val key = item.uri.toString()
        thumbCache[key]?.let { iv.setImageBitmap(it); return }
        iv.tag = key
        Thread {
            var bmp: Bitmap? = null
            try {
                if (Build.VERSION.SDK_INT >= 29)
                    bmp = contentResolver.loadThumbnail(item.uri, Size(360, 240), null)
            } catch (_: Exception) {}
            if (bmp == null && !item.video) try {
                val r = MediaMetadataRetriever()
                r.setDataSource(this, item.uri)
                r.embeddedPicture?.let { bmp = BitmapFactory.decodeByteArray(it, 0, it.size) }
                r.release()
            } catch (_: Exception) {}
            val real = bmp
            val b = real ?: placeholderBitmap(item.video)
            runOnUiThread {
                if (real != null) thumbCache[key] = real
                if (iv.tag == key) iv.setImageBitmap(b) }
        }.start() }

    private fun placeholderBitmap(video: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(360, 240, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val grad = Paint().apply { shader = android.graphics.LinearGradient(
            0f, 0f, 360f, 240f, Color.parseColor("#1E222B"),
            Color.parseColor("#12151B"), android.graphics.Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, 360f, 240f, grad)
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL; color = Color.parseColor("#3A3F4B") }
        if (video) {
            val tri = Path()
            tri.moveTo(168f, 102f); tri.lineTo(168f, 138f); tri.lineTo(200f, 120f)
            tri.close(); c.drawPath(tri, fg)
        } else {
            c.drawCircle(164f, 136f, 9f, fg)
            c.drawCircle(198f, 130f, 9f, fg)
            val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#3A3F4B") }
            c.drawLine(172f, 136f, 172f, 102f, stem)
            c.drawLine(206f, 130f, 206f, 96f, stem)
            c.drawLine(172f, 102f, 206f, 96f, stem)
        }
        return bmp
    }
    private fun renderLib(folder: String? = null) {
        val list = libList ?: return
        list.removeAllViews()
        // browse counts (real)
        browseCountViews["Downloads"]?.text =
            items.count { it.path.lowercase().contains("download") }.toString()
        browseCountViews["Local Imports"]?.text =
            items.count { it.imported }.toString()
        browseCountViews["Playlists"]?.text = favorites().size.toString()
        browseCountViews["Folders"]?.text =
            items.map { it.bucket }.filter { it.isNotEmpty() }.distinct().size.toString()
        // recently played strip
        recentRow?.let { row ->
            row.removeAllViews()
            val recentItems = recents().mapNotNull { u ->
                items.firstOrNull { it.uri.toString() == u } }
            val strip = recentItems
            if (strip.isEmpty()) row.addView(tv(
                if (items.isEmpty()) "No media yet bro. Tap + to import MP4 / MP3."
                else "Play a file below, it will show here.", 15f, SUB))
            strip.take(12).forEach { item ->
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(dp(168),
                        ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(14) }
                    setOnClickListener { playItem(items.indexOf(item)) } }
                val thumb = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = bg(CARD2, 14)
                    layoutParams = LinearLayout.LayoutParams(dp(168),
                        if (item.video) dp(95) else dp(168)) }
                loadThumb(thumb, item)
                col.addView(thumb)
                col.addView(tv(item.title, 15f, "#FFFFFF", true).apply {
                    maxLines = 1; setPadding(0, dp(8), 0, 0) })
                col.addView(tv((if (item.video) "MP4" else "MP3") + "  •  " +
                    fmt(item.dur), 13f, SUB))
                row.addView(col) } }
        val shown = filteredItems(folder)
        if (shown.isEmpty()) {
            list.addView(tv(if (filter == "Dolby Atmos")
                "No Atmos-tagged files found. Files with Atmos / Dolby / 7.1 / 5.1 in the name show here."
                else "Nothing matches. Tap + import, or allow permission and Refresh in Settings.",
                15f, SUB).apply { setPadding(0, dp(16), 0, 0) })
            return }
        list.addView(tv(when (folder) { null -> "All Media"
            "__downloads" -> "Downloads"; else -> folder },
            17f, "#FFFFFF", true).apply { setPadding(0, dp(20), 0, dp(4)) })
        if (widthDp() >= 600) {
            shown.take(90).chunked(3).forEach { chunk ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                chunk.forEach { item ->
                    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                        background = bg(CARD, 14, true); setPadding(dp(10), dp(10), dp(10), dp(10))
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            rightMargin = dp(10); topMargin = dp(10) }
                        setOnClickListener { playItem(items.indexOf(item)) } }
                    val thumb = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        background = bg(CARD2, 10)
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(110)) }
                    loadThumb(thumb, item)
                    col.addView(thumb)
                    col.addView(tv(item.title, 14f, "#FFFFFF", true).apply {
                        maxLines = 2; setPadding(0, dp(8), 0, 0) })
                    col.addView(tv((if (item.video) "MP4" else "MP3") + "  •  " +
                        fmt(item.dur), 12f, SUB))
                    row.addView(col) }
                repeat(3 - chunk.size) { row.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }) }
                list.addView(row) }
        } else {
            shown.take(100).forEach { item ->
                val row = card(); row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                row.setPadding(dp(12), dp(10), dp(12), dp(10))
                val thumb = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = bg(CARD2, 12)
                    layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)) }
                loadThumb(thumb, item)
                row.addView(thumb)
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
                col.addView(tv(item.title, 16f, "#FFFFFF", true).apply { maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END })
                col.addView(tv((if (item.video) "MP4 Video" else "MP3 Audio") +
                    "  •  " + fmt(item.dur) +
                    if (item.artist.isNotEmpty()) "  •  " + item.artist else "",
                    13f, SUB).apply { maxLines = 1 })
                row.addView(col)
                row.addView(icon("circle-play", 26, "#FFFFFF"))
                row.setOnClickListener { playItem(items.indexOf(item)) }
                list.addView(row) } }
    }
    private fun scanLibrary() {
        Thread {
            val found = mutableListOf<Item>()
            fun scan(uri: Uri, video: Boolean) {
                try {
                    val cols = mutableListOf(
                        MediaStore.MediaColumns._ID,
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.DURATION,
                        MediaStore.MediaColumns.ARTIST,
                        MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    if (Build.VERSION.SDK_INT >= 29)
                        cols.add(MediaStore.MediaColumns.RELATIVE_PATH)
                    contentResolver.query(uri, cols.toTypedArray(), null, null,
                        MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { c ->
                        while (c.moveToNext() && found.size < 400) {
                            found.add(Item(
                                ContentUris.withAppendedId(uri, c.getLong(0)),
                                c.getString(1) ?: "Media", video,
                                if (c.isNull(2)) 0 else c.getLong(2),
                                c.getString(3) ?: "", c.getString(4) ?: "",
                                if (c.columnCount > 5) c.getString(5) ?: "" else ""))
                        } }
                } catch (_: Exception) {} }
            scan(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true)
            scan(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, false)
            runOnUiThread {
                val imported = items.filter { it.imported }
                items = (imported + found).toMutableList()
                renderLib(); fillInspector() }
        }.start() }

    // ---------- Player ----------
    private fun playerScreen(): LinearLayout {
        val tablet = isTabletLandscape()
        val main = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // header
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        top.addView(icon("chevron-left", 28, "#FFFFFF").apply {
            contentDescription = "Back to Library"
            setOnClickListener { show(0) } })
        top.addView(tv("Now Playing", 20f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        top.addView(icon("ellipsis", 28, "#FFFFFF").apply {
            contentDescription = "More options"
            setOnClickListener { playerMenu() } })
        main.addView(top)
        // segmented Video / Audio (view switch, engine keeps playing)
        val seg = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            background = bg(CARD, 14, true); setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) } }
        segVideo = tv("Video (MP4)", 15f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { setViewAudio(false) } }
        segAudio = tv("Audio (MP3)", 15f, SUB).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { setViewAudio(true) } }
        seg.addView(segVideo); seg.addView(segAudio)
        main.addView(seg)
        // video surface 16:9
        val videoH = if (tablet) dp(285)
            else dp(min(420, max(190, (widthDp() - 32) * 9 / 16)))
        val vbox = FrameLayout(this).apply {
            background = bg("#000000", 16)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, videoH).apply { topMargin = dp(16) } }
        val surface = TextureView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT) }
        textureView = surface
        surface.surfaceTextureListener = textureListener(surface)
        vbox.addView(surface)
        resLabel = tv("", 13f, "#FFFFFF").apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
                leftMargin = dp(14); topMargin = dp(12) } }
        vbox.addView(resLabel)
        val topRight = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.END
                rightMargin = dp(12); topMargin = dp(10) } }
        topRight.addView(icon("pip", 26, "#FFFFFF").apply {
            contentDescription = "Picture in picture"
            setOnClickListener { enterPip() } })
        topRight.addView(icon("cc", 26, "#FFFFFF").apply {
            contentDescription = "Subtitles"
            (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(14)
            setOnClickListener { subtitleMenu() } })
        vbox.addView(topRight)
        centerIcon = icon("pause", 28, "#FFFFFF").apply {
            background = bg("#66000000", 999)
            layoutParams = FrameLayout.LayoutParams(dp(72), dp(72)).apply {
                gravity = Gravity.CENTER }
            setOnClickListener { togglePlay() } }
        vbox.addView(centerIcon)
        overlayTime = tv("00:00 / 00:00", 13f, "#FFFFFF").apply {
            fontFeatureSettings = "tnum"
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.START
                leftMargin = dp(14); bottomMargin = dp(12) } }
        vbox.addView(overlayTime)
        subtitleTv = tv("", 16f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER
            setShadowLayer(6f, 0f, 2f, Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM
                leftMargin = dp(20); rightMargin = dp(20); bottomMargin = dp(38) } }
        vbox.addView(subtitleTv)
        vbox.addView(icon("fullscreen", 26, "#FFFFFF").apply {
            contentDescription = "Fullscreen"
            layoutParams = FrameLayout.LayoutParams(dp(30), dp(30)).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                rightMargin = dp(12); bottomMargin = dp(10) }
            setOnClickListener { enterFullscreen() } })
        videoBox = vbox
        main.addView(vbox)
        // audio artwork
        val artSize = dp(min(340, max(220, (widthDp() * 0.82f).toInt())))
        val abox = FrameLayout(this).apply {
            background = bg(CARD2, 16, true); clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(artSize, artSize).apply {
                gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(18) }
            visibility = View.GONE }
        artworkView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT) }
        abox.addView(artworkView)
        artIconView = icon("music", 44, "#3A3F4B").apply {
            layoutParams = FrameLayout.LayoutParams(dp(44), dp(44)).apply {
                gravity = Gravity.CENTER } }
        abox.addView(artIconView)
        abox.addView(dolbyPill().apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                rightMargin = dp(12); bottomMargin = dp(12) } })
        audioBox = abox
        main.addView(abox)
        // title / artist / pills
        titleTv = tv("No file selected", 23f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER; maxLines = 2
            setPadding(dp(8), dp(18), dp(8), 0) }
        main.addView(titleTv)
        artistTv = tv("Tap + in Library to import MP4 / MP3", 14f, SUB).apply {
            gravity = Gravity.CENTER; maxLines = 1; setPadding(0, dp(4), 0, 0) }
        main.addView(artistTv)
        pillsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        main.addView(pillsRow)
        // seek
        seekBar = SeekBar(this).apply {
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList =
                ColorStateList.valueOf(Color.parseColor(PILL))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) {
                    if (u) try { mp?.seekTo(p) } catch (_: Exception) {} }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {} }) }
        main.addView(seekBar)
        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        timeCur = tv("00:00", 13f, SUB).apply { fontFeatureSettings = "tnum"
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        timeRem = tv("-00:00", 13f, SUB).apply { fontFeatureSettings = "tnum" }
        times.addView(timeCur); times.addView(timeRem)
        main.addView(times)
        // transport
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, 0) }
        fun ctl(kind: String, size: Int, tint: String = "#FFFFFF",
            act: () -> Unit): IconView =
            icon(kind, size, tint).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
                setOnClickListener { act() } }
        shuffleIcon = ctl("shuffle", 27, SUB) { shuffle = !shuffle
            shuffleIcon?.tint = Color.parseColor(if (shuffle) "#FFFFFF" else SUB)
            toast(if (shuffle) "Shuffle On" else "Shuffle Off") }
        shuffleIcon?.tint = Color.parseColor(if (shuffle) "#FFFFFF" else SUB)
        controls.addView(shuffleIcon)
        controls.addView(ctl("rewind", 31, SUB) { seekBy(-skipSec * 1000) }
            .apply { label = skipSec.toString() })
        controls.addView(ctl("prev", 31) { step(-1) })
        val playCircle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64))
            setOnClickListener { togglePlay() } }
        playIcon = IconView(this, "play").apply { tint = Color.BLACK
            glyphDp = 30f
            contentDescription = "Play or pause"
            layoutParams = FrameLayout.LayoutParams(dp(32), dp(32)).apply {
                gravity = Gravity.CENTER } }
        playCircle.addView(playIcon)
        controls.addView(playCircle)
        controls.addView(ctl("next", 31) { step(1) })
        controls.addView(ctl("forward", 31, SUB) { seekBy(skipSec * 1000) }
            .apply { label = skipSec.toString() })
        repeatIcon = ctl(if (repeatMode == 2) "repeat1" else "repeat", 27, SUB) {
            repeatMode = (repeatMode + 1) % 3
            toast(listOf("Repeat Off", "Repeat All", "Repeat One")[repeatMode])
            buildUI(); show(1) }
        repeatIcon?.tint = Color.parseColor(if (repeatMode > 0) "#FFFFFF" else SUB)
        controls.addView(repeatIcon)
        main.addView(controls)
        // utility row
        val util = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0) }
        fun utilBtn(kind: String, desc: String, act: () -> Unit): IconView =
            icon(kind, 26).apply { contentDescription = desc
                layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
                setOnClickListener { act() } }
        favIcon = utilBtn("star", "Favorite") { toggleFavorite() }
        util.addView(favIcon)
        util.addView(utilBtn("lyrics", "Lyrics") { showLyrics() })
        util.addView(utilBtn("queue", "Queue") { showQueue() })
        util.addView(utilBtn("timer", "Sleep timer") { sleepMenu() })
        if (!tablet) main.addView(util)
        // volume
        val volRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) }
        volRow.addView(icon("volume-x", 22))
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        volumeBar = SeekBar(this).apply {
            max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList =
                ColorStateList.valueOf(Color.parseColor(PILL))
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(10); rightMargin = dp(10) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) {
                    if (u) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0) }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {} }) }
        volRow.addView(volumeBar)
        volRow.addView(icon("volume", 22))
        if (!tablet) { main.addView(volRow); main.addView(outputPill()) }
        // audio / subtitles rows (phone)
        if (!tablet) {
            val opts = card()
            valueRow(opts, "Audio track", "Default", true) { audioTrackMenu() }
            valueRow(opts, "Subtitles", subtitleName) { subtitleMenu() }
            valueRow(opts, "Output", outputName()) { openOutputSettings() }
            main.addView(opts)
            return main
        }
        // tablet two-pane: main 65% + inspector 35%
        val split = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        main.layoutParams = LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 65f)
        split.addView(main)
        val inspector = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(20), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 35f) }
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            background = bg(CARD, 14, true); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        listOf("Up Next", "Audio", "Subtitles").forEach { t ->
            val tab = tv(t, 14f, if (t == inspectorTab) "#FFFFFF" else SUB,
                t == inspectorTab).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
                background = bg(if (t == inspectorTab) PILL else CARD, 10)
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { inspectorTab = t; fillInspector()
                    inspectorTabs.forEach { (k, v) ->
                        v.background = bg(if (k == t) PILL else CARD, 10)
                        v.setTextColor(Color.parseColor(
                            if (k == t) "#FFFFFF" else SUB)) } } }
            inspectorTabs[t] = tab; tabs.addView(tab) }
        inspector.addView(tabs)
        inspectorBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0) }
        inspector.addView(inspectorBox)
        inspector.addView(outputPill())
        split.addView(inspector)
        fillInspector()
        return split }
    private fun outputPill(): LinearLayout {
        val pill = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; background = bg(CARD, 16, true)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) }
            setOnClickListener { openOutputSettings() } }
        pill.addView(icon("headphones", 24, "#FFFFFF"))
        val label = tv(outputName(), 15f, "#FFFFFF").apply {
            setPadding(dp(12), 0, 0, 0); maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        outputLabels.add(label)
        pill.addView(label)
        pill.addView(icon("chevron-right", 20))
        return pill }
    private fun outputName(): String {
        return try {
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
            val wired = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
            when {
                bt != null -> (bt.productName?.toString()?.ifEmpty { null }
                    ?: "Bluetooth") + " (Spatial Audio)"
                wired != null -> "Wired Headphones (Spatial Audio)"
                else -> "Device Speakers" }
        } catch (_: Exception) { "Device Speakers" } }
    private fun openOutputSettings() {
        try { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
        catch (_: Exception) { toast(outputName()) } }
    private fun setViewAudio(audio: Boolean) {
        viewAudio = audio
        videoBox?.visibility = if (audio) View.GONE else View.VISIBLE
        audioBox?.visibility = if (audio) View.VISIBLE else View.GONE
        segVideo?.let { it.background = bg(if (audio) CARD else PILL, 10)
            it.setTextColor(Color.parseColor(if (audio) SUB else "#FFFFFF")) }
        segAudio?.let { it.background = bg(if (audio) PILL else CARD, 10)
            it.setTextColor(Color.parseColor(if (audio) "#FFFFFF" else SUB)) }
        if (!audio) attachSurface() }

    private fun textureListener(view: TextureView) =
        object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                activeTexture = view
                attachSurface()
                fitTexture()
                maybeStartPrepare() }
            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                if (view == activeTexture) fitTexture() }
            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                if (view == activeTexture) {
                    activeTexture = null
                    if (st === attachedTexture) {
                        attachedTexture = null
                        try { mp?.setSurface(null) } catch (_: Exception) {}
                        try { attachedSurface?.release() } catch (_: Exception) {}
                        attachedSurface = null } }
                return false }
            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {} }
    private fun attachSurface() {
        val view = activeTexture ?: textureView ?: return
        val st = view.surfaceTexture ?: return
        if (st === attachedTexture && attachedSurface != null) return
        try {
            val surface = Surface(st)
            mp?.setSurface(surface)
            try { attachedSurface?.release() } catch (_: Exception) {}
            attachedSurface = surface
            attachedTexture = st
        } catch (_: Exception) {} }
    private fun fitTexture() {
        val view = activeTexture ?: return
        val vw = view.width.toFloat(); val vh = view.height.toFloat()
        if (vw <= 0 || vh <= 0 || metaWidth <= 0 || metaHeight <= 0) return
        val viewAspect = vw / vh
        val videoAspect = metaWidth.toFloat() / metaHeight.toFloat()
        val matrix = Matrix()
        if (videoAspect > viewAspect) {
            val scaleY = viewAspect / videoAspect
            matrix.setScale(1f, scaleY, vw / 2, vh / 2)
        } else {
            val scaleX = videoAspect / viewAspect
            matrix.setScale(scaleX, 1f, vw / 2, vh / 2) }
        view.setTransform(matrix) }
    private fun maybeStartPrepare() {
        if (!pendingPrepare) return
        val item = items.getOrNull(cur) ?: return
        val p = mp ?: return
        if (item.video) {
            val view = activeTexture ?: textureView
            if (view?.isAvailable != true) {
                titleTv?.text = "Loading video..."
                return }
            attachSurface() }
        pendingPrepare = false
        crumb("prepareAsync")
        try { p.prepareAsync() } catch (e: Exception) {
            toast("Cannot play: ${e.message}") }
        val idx = cur
        handler.postDelayed({
            if (cur == idx && !prepared && mp != null)
                toast("Still loading bro, file may be heavy or unsupported codec")
        }, 15000) }
    private fun fillInspector() {
        val box = inspectorBox ?: return
        box.removeAllViews()
        when (inspectorTab) {
            "Audio" -> {
                box.addView(tv("Audio track", 16f, "#FFFFFF", true)
                    .apply { setPadding(0, dp(10), 0, dp(6)) })
                val tracks = audioTracks()
                if (tracks.isEmpty()) box.addView(tv(
                    "Default track. Play a file with multiple audio tracks to switch.",
                    14f, SUB))
                tracks.forEachIndexed { i, (idx, lang) ->
                    box.addView(tv("Track ${i + 1}" +
                        if (lang.isNotEmpty()) "  •  $lang" else "", 15f, "#FFFFFF")
                        .apply { setPadding(0, dp(12), 0, dp(12))
                            setOnClickListener { try { mp?.selectTrack(idx)
                                toast("Audio track ${i + 1}") } catch (_: Exception) {} } })
                    box.addView(divider()) }
                box.addView(tv("Spatial: " + if (atmosOn) "Dolby Atmos style ON"
                    else "OFF", 14f, SUB).apply { setPadding(0, dp(14), 0, 0) }) }
            "Subtitles" -> {
                box.addView(tv("Subtitles", 16f, "#FFFFFF", true)
                    .apply { setPadding(0, dp(10), 0, dp(6)) })
                box.addView(tv("Current: $subtitleName", 15f, SUB))
                box.addView(pillBtn("Load SRT file", true) { openSubtitle() }
                    .apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(14) })
                if (cues.isNotEmpty()) box.addView(
                    pillBtn("Turn off", false) { cues = emptyList()
                        subtitleName = "Off"; subtitleTv?.text = ""; fillInspector() }
                        .apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(10) }) }
            else -> {
                if (items.isEmpty()) box.addView(tv(
                    "Queue empty. Import MP4 / MP3 in Library.", 14f, SUB)
                    .apply { setPadding(0, dp(12), 0, 0) })
                items.take(30).forEachIndexed { i, item ->
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, dp(10), 0, dp(10))
                        setOnClickListener { playItem(i) } }
                    val thumb = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        background = bg(CARD2, 10)
                        layoutParams = LinearLayout.LayoutParams(dp(72), dp(48)) }
                    loadThumb(thumb, item)
                    row.addView(thumb)
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), 0, dp(8), 0)
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
                    col.addView(tv(item.title, 15f,
                        if (i == cur) "#FFFFFF" else "#E8EAF0", i == cur)
                        .apply { maxLines = 1 })
                    col.addView(tv((if (item.video) "MP4" else "MP3") +
                        if (i == cur) "  •  Now playing" else "", 13f, SUB))
                    row.addView(col)
                    row.addView(tv(fmt(item.dur), 13f, SUB).apply {
                        fontFeatureSettings = "tnum" })
                    box.addView(row)
                    box.addView(divider()) } } } }
    private fun playerMenu() {
        val opts = arrayOf("Import MP4 / MP3", "Load subtitles (SRT)",
            "Playback speed: ${speed}x", "Sleep timer" +
                if (sleepMin > 0) ": $sleepMin min" else "",
            "Audio & Dolby Atmos")
        AlertDialog.Builder(this).setTitle("Now Playing")
            .setItems(opts) { _, i -> when (i) {
                0 -> openFiles()
                1 -> openSubtitle()
                2 -> cycleSpeed()
                3 -> sleepMenu()
                else -> show(2) } }.show() }
    private fun cycleSpeed() {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        speed = speeds[(speeds.indexOf(speed) + 1) % speeds.size]
        try { mp?.playbackParams = mp!!.playbackParams.setSpeed(speed) }
        catch (_: Exception) {}
        toast("Speed ${speed}x") }
    private fun sleepMenu() {
        val opts = arrayOf("Off", "15 minutes", "30 minutes", "60 minutes")
        AlertDialog.Builder(this).setTitle("Sleep Timer")
            .setItems(opts) { _, i ->
                sleepMin = listOf(0, 15, 30, 60)[i]
                handler.removeCallbacks(sleepRunnable)
                if (sleepMin > 0) {
                    handler.postDelayed(sleepRunnable, sleepMin * 60000L)
                    toast("Sleep in $sleepMin min") }
                else toast("Sleep timer off") }.show() }
    private val sleepRunnable = Runnable {
        try { if (mp?.isPlaying == true) { mp?.pause(); refreshPlayerUI() } }
        catch (_: Exception) {}
        toast("Sleep timer: paused") }
    private fun showQueue() {
        if (items.isEmpty()) { toast("Queue empty bro"); return }
        AlertDialog.Builder(this).setTitle("Up Next")
            .setItems(items.mapIndexed { i, it ->
                (if (i == cur) "Now: " else "") + it.title }.toTypedArray())
            { _, i -> playItem(i) }.show() }
    private fun toggleFavorite() {
        val item = items.getOrNull(cur) ?: run { toast("Play a file first"); return }
        val favs = favorites()
        val key = item.uri.toString()
        if (favs.contains(key)) { favs.remove(key); toast("Removed favorite") }
        else { favs.add(key); toast("Added to Favorites") }
        prefs.edit().putStringSet("favs", favs).apply()
        refreshPlayerUI(); renderLib() }
    private fun showLyrics() {
        if (lyricsText.isNotEmpty()) {
            AlertDialog.Builder(this).setTitle("Lyrics")
                .setMessage(lyricsText.take(4000))
                .setPositiveButton("Close", null)
                .setNeutralButton("Load file") { _, _ -> openLyrics() }.show()
            return }
        AlertDialog.Builder(this).setTitle("Lyrics")
            .setMessage("No lyrics loaded for this file. Load a .lrc or .txt file.")
            .setPositiveButton("Load lyrics") { _, _ -> openLyrics() }
            .setNegativeButton("Close", null).show() }
    private fun audioTracks(): List<Pair<Int, String>> {
        return try {
            mp?.trackInfo?.mapIndexedNotNull { idx, info ->
                if (info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO)
                    Pair(idx, info.language ?: "") else null } ?: emptyList()
        } catch (_: Exception) { emptyList() } }
    private fun audioTrackMenu() {
        val tracks = audioTracks()
        if (tracks.isEmpty()) { toast("Only default audio track"); return }
        AlertDialog.Builder(this).setTitle("Audio Track")
            .setItems(tracks.mapIndexed { i, t ->
                "Track ${i + 1}" + if (t.second.isNotEmpty()) " • ${t.second}" else ""
            }.toTypedArray()) { _, i ->
                try { mp?.selectTrack(tracks[i].first)
                    toast("Audio track ${i + 1}") } catch (_: Exception) {} }.show() }
    private fun subtitleMenu() {
        val opts = arrayOf("Load SRT file", "Off (current: $subtitleName)")
        AlertDialog.Builder(this).setTitle("Subtitles")
            .setItems(opts) { _, i ->
                if (i == 0) openSubtitle()
                else { cues = emptyList(); subtitleName = "Off"
                    subtitleTv?.text = ""; toast("Subtitles off") } }.show() }
    private fun enterPip() {
        if (!pipOn) { toast("Turn on Picture-in-Picture in Settings"); return }
        if (Build.VERSION.SDK_INT >= 26) try {
            enterPictureInPictureMode(PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9)).build())
        } catch (_: Exception) { toast("PiP not available") } }
    private fun enterFullscreen() {
        if (cur < 0) { toast("Play a video first bro"); return }
        fullscreen = true
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val frame = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val surface = TextureView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT) }
        surface.surfaceTextureListener = textureListener(surface)
        frame.addView(surface)
        val sub = tv("", 18f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER; setShadowLayer(6f, 0f, 2f, Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM; bottomMargin = dp(54)
                leftMargin = dp(24); rightMargin = dp(24) } }
        subtitleTv = sub
        frame.addView(sub)
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg("#CC101217", 0)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.BOTTOM } }
        bar.addView(icon("chevron-down", 30, "#FFFFFF").apply {
            contentDescription = "Exit fullscreen"
            setOnClickListener { exitFullscreen() } })
        bar.addView(icon("rewind", 30, "#FFFFFF").apply {
            label = skipSec.toString()
            (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(18)
            setOnClickListener { seekBy(-skipSec * 1000) } })
        val fsPlay = icon(if (mp?.isPlaying == true) "pause" else "play", 34, "#FFFFFF")
            .apply { (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(18)
                setOnClickListener { togglePlay()
                    // icon kind is fixed; rebuild bar state via toast-free refresh
                    fsPlayRefresh(this) } }
        bar.addView(fsPlay)
        bar.addView(icon("forward", 30, "#FFFFFF").apply {
            label = skipSec.toString()
            (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(18)
            setOnClickListener { seekBy(skipSec * 1000) } })
        bar.addView(tv(items.getOrNull(cur)?.title ?: "", 15f, "#FFFFFF", true)
            .apply { maxLines = 1; setPadding(dp(18), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        frame.addView(bar)
        frame.setOnClickListener {
            bar.visibility = if (bar.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        setContentView(frame)
        hideSystemBars() }
    private fun fsPlayRefresh(v: IconView) {
        v.kind = if (mp?.isPlaying == true) "pause" else "play"
        v.invalidate() }
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE } }
        else @Suppress("DEPRECATION") {
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY } }
    private fun showSystemBars() {
        if (Build.VERSION.SDK_INT >= 30)
            window.insetsController?.show(WindowInsets.Type.systemBars())
        else @Suppress("DEPRECATION") {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE } }
    private fun exitFullscreen() {
        fullscreen = false
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        showSystemBars()
        buildUI(); show(1) }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (fullscreen) exitFullscreen()
        else if (screen != 0) show(0)
        else super.onBackPressed() }

    // ---------- Equalizer / Atmos ----------
    private fun eqScreen(): LinearLayout {
        val s = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        top.addView(icon("chevron-left", 28, "#FFFFFF").apply {
            contentDescription = "Back"
            setOnClickListener { show(1) } })
        top.addView(tv("Audio & Dolby Atmos", 20f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        top.addView(tv("Reset", 15f, SUB).apply {
            setPadding(dp(10), dp(10), dp(4), dp(10))
            setOnClickListener {
                for (i in 0 until 10) eqPoints[i] = 0f
                eqMode = "Custom"; saveSettings(); applyEqToDevice()
                eqView?.invalidate()
                modePills.forEach { (k, v) -> stylePill(v, k == "Custom") }
                toast("EQ reset flat 0 dB") } })
        s.addView(top)
        val master = card(); master.orientation = LinearLayout.HORIZONTAL
        master.gravity = Gravity.CENTER_VERTICAL
        master.setPadding(dp(16), dp(14), dp(16), dp(14))
        val mcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        mcol.addView(tv("Dolby Atmos Spatial Audio", 17f, "#FFFFFF", true))
        mcol.addView(tv("3D spatial audio for headphones and speakers", 13f, SUB)
            .apply { setPadding(0, dp(3), 0, 0) })
        master.addView(mcol)
        master.addView(styledSwitch(atmosOn) { on ->
            atmosOn = on; saveSettings(); applyAudio(); refreshPlayerUI()
            toast(if (on) "Spatial Audio ON" else "Spatial Audio OFF") })
        s.addView(master)
        s.addView(tv("Sound Modes", 17f, "#FFFFFF", true).apply {
            setPadding(0, dp(22), 0, dp(10)) })
        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, dp(16), dp(4)) }
        listOf("Dynamic", "Music", "Cinema", "Voice", "Custom").forEach { m ->
            val chip = pillBtn(m, m == eqMode) {
                eqMode = m
                if (m != "Custom") applyPresetPoints(m)
                saveSettings(); applyEqToDevice(); eqView?.invalidate()
                modePills.forEach { (k, v) -> stylePill(v, k == eqMode) }
                toast(m + " mode") }
            modePills[m] = chip; modes.addView(chip) }
        s.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(modes) })
        s.addView(tv("10-Band Equalizer", 17f, "#FFFFFF", true).apply {
            setPadding(0, dp(20), 0, dp(10)) })
        val eqCard = card(); eqCard.setPadding(dp(10), dp(14), dp(10), dp(10))
        eqView = EqView(this, eqPoints) {
            if (eqMode != "Custom") { eqMode = "Custom"
                modePills.forEach { (k, v) -> stylePill(v, k == "Custom") } }
            saveSettings(); applyEqToDevice() }.apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(250)) }
        eqCard.addView(eqView)
        val outCard = card()
        outCard.addView(tv("Output & Virtualization", 17f, "#FFFFFF", true)
            .apply { setPadding(0, dp(8), 0, dp(2)) })
        lateinit var hpVal: TextView
        hpVal = valueRow(outCard, "Headphone Spatialization", headphoneMode) {
            headphoneMode = if (headphoneMode == "Binaural") "Off" else "Binaural"
            hpVal.text = headphoneMode; saveSettings(); applyAudio() }
        lateinit var spkVal: TextView
        spkVal = valueRow(outCard, "Speaker Virtualization", speakerVirt) {
            speakerVirt = if (speakerVirt == "Off") "On" else "Off"
            spkVal.text = speakerVirt; saveSettings(); applyAudio() }
        lateinit var syncVal: TextView
        syncVal = valueRow(outCard, "Audio Sync / Delay", "$syncMs ms") {
            val opts = arrayOf("-200 ms", "-100 ms", "0 ms", "100 ms", "200 ms")
            AlertDialog.Builder(this).setTitle("Audio Sync / Delay")
                .setItems(opts) { _, i ->
                    syncMs = listOf(-200, -100, 0, 100, 200)[i]
                    syncVal.text = "$syncMs ms"; saveSettings()
                    toast("Sync delay saved: $syncMs ms") }.show() }
        lateinit var passVal: TextView
        passVal = valueRow(outCard, "Passthrough", passthrough) {
            val opts = arrayOf("Auto", "Bitstream", "PCM")
            AlertDialog.Builder(this).setTitle("Passthrough")
                .setItems(opts) { _, i ->
                    passthrough = opts[i]; passVal.text = passthrough
                    saveSettings() }.show() }
        if (widthDp() >= 840) {
            val split = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            eqCard.layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 55f).apply { rightMargin = dp(16) }
            outCard.layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 45f)
            split.addView(eqCard); split.addView(outCard)
            s.addView(split)
        } else { s.addView(eqCard); s.addView(outCard) }
        val status = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; background = bg(CARD, 14, true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) } }
        status.addView(icon("cpu", 22))
        status.addView(tv("Decoder: " + decoderStatus(), 14f, SUB).apply {
            setPadding(dp(10), 0, 0, 0) })
        s.addView(status)
        s.addView(tv("Real Dolby Atmos needs a licensed device decoder + Atmos media. " +
            "Otherwise this app uses software binaural spatial processing (Virtualizer + EQ).",
            13f, SUB).apply { setPadding(0, dp(12), 0, 0) })
        return s }
    private fun decoderStatus(): String {
        return try {
            var atmos = false; var dolby = false
            for (info in MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos) {
                if (info.isEncoder) continue
                for (type in info.supportedTypes) {
                    val t = type.lowercase()
                    if (t.contains("eac3-joc") || t.contains("atmos")) atmos = true
                    if (t.contains("ac3") || t.contains("eac3")) dolby = true } }
            when {
                atmos -> "Hardware Dolby Atmos decoder detected"
                dolby -> "Hardware Dolby decoder • Software Spatial Audio"
                else -> "Software Spatial Audio Mode" }
        } catch (_: Exception) { "Software Spatial Audio Mode" } }
    private fun applyPresetPoints(mode: String) {
        val preset = when (mode) {
            "Dynamic" -> floatArrayOf(6f, 5f, 3f, 1f, 0f, 0f, 2f, 4f, 5f, 6f)
            "Music" -> floatArrayOf(5f, 4f, 2f, -1f, -3f, -2f, 0f, 2f, 4f, 5f)
            "Cinema" -> floatArrayOf(7f, 6f, 3f, 0f, -1f, 0f, 2f, 4f, 5f, 6f)
            "Voice" -> floatArrayOf(-4f, -3f, 0f, 4f, 6f, 6f, 4f, 1f, -2f, -4f)
            else -> FloatArray(10) }
        for (i in 0 until 10) eqPoints[i] = preset[i] }
    private fun applyEqToDevice() {
        val e = eq ?: return
        try {
            val range = e.bandLevelRange
            val centers = doubleArrayOf(32.0, 64.0, 125.0, 250.0, 500.0,
                1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
            for (b in 0 until e.numberOfBands.toInt()) {
                val freq = e.getCenterFreq(b.toShort()) / 1000.0
                // interpolate the 10-point curve at this band (log scale)
                var db = eqPoints[9]
                if (freq <= centers[0]) db = eqPoints[0]
                else for (i in 1 until 10) {
                    if (freq <= centers[i]) {
                        val t = (ln(freq) - ln(centers[i - 1])) /
                            (ln(centers[i]) - ln(centers[i - 1]))
                        db = (eqPoints[i - 1] + t * (eqPoints[i] - eqPoints[i - 1])).toFloat()
                        break } }
                val mb = (db * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                e.setBandLevel(b.toShort(), mb.toShort()) }
        } catch (_: Exception) {} }

    // ---------- Settings ----------
    private fun settingsScreen(): LinearLayout {
        val s = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        s.addView(tv("Settings", 21f, "#FFFFFF", true).apply {
            gravity = Gravity.CENTER })
        s.addView(section("PLAYBACK"))
        val play = card(); play.layoutParams =
            (play.layoutParams as LinearLayout.LayoutParams).apply { topMargin = dp(6) }
        switchRow(play, "Auto-Play Next", autoPlayNext, true) {
            autoPlayNext = it; saveSettings() }
        switchRow(play, "Resume Last Position", resumeOn) {
            resumeOn = it; saveSettings() }
        lateinit var skipVal: TextView
        skipVal = valueRow(play, "Skip Interval", "$skipSec sec") {
            skipSec = when (skipSec) { 5 -> 10; 10 -> 15; 15 -> 30; else -> 5 }
            skipVal.text = "$skipSec sec"; saveSettings(); buildUI(); show(3) }
        s.addView(play)
        s.addView(section("VIDEO & SUBTITLES"))
        val vid = card(); vid.layoutParams =
            (vid.layoutParams as LinearLayout.LayoutParams).apply { topMargin = dp(6) }
        switchRow(vid, "Hardware Decoding", hwDecode, true) {
            hwDecode = it; saveSettings()
            if (!it) toast("Native engine keeps device decoder for smooth 4K") }
        switchRow(vid, "Background Audio", backgroundAudio) {
            backgroundAudio = it; saveSettings() }
        lateinit var subVal: TextView
        subVal = valueRow(vid, "Subtitle Size", subtitleSize) {
            subtitleSize = when (subtitleSize) {
                "Small" -> "Medium"; "Medium" -> "Large"; else -> "Small" }
            subVal.text = subtitleSize; saveSettings(); applySubtitleSize() }
        switchRow(vid, "Picture-in-Picture", pipOn) {
            pipOn = it; saveSettings() }
        s.addView(vid)
        s.addView(section("AUDIO & DOLBY ATMOS"))
        val aud = card(); aud.layoutParams =
            (aud.layoutParams as LinearLayout.LayoutParams).apply { topMargin = dp(6) }
        lateinit var modeVal: TextView
        modeVal = valueRow(aud, "Default Spatial Mode", eqMode, true) {
            val modes = listOf("Dynamic", "Music", "Cinema", "Voice", "Custom")
            eqMode = modes[(modes.indexOf(eqMode) + 1) % modes.size]
            if (eqMode != "Custom") applyPresetPoints(eqMode)
            modeVal.text = eqMode; saveSettings(); applyEqToDevice() }
        switchRow(aud, "Loudness Normalization", loudnessOn) {
            loudnessOn = it; saveSettings(); applyAudio() }
        s.addView(aud)
        s.addView(section("LIBRARY & STORAGE"))
        val lib = card(); lib.layoutParams =
            (lib.layoutParams as LinearLayout.LayoutParams).apply { topMargin = dp(6) }
        valueRow(lib, "Scan Local Folders", items.size.toString() + " files", true) {
            scanLibrary(); toast("Scanning library...") }
        lateinit var cacheVal: TextView
        cacheVal = valueRow(lib, "Clear Cache", cacheSize()) {
            try { cacheDir.deleteRecursively(); cacheDir.mkdirs() }
            catch (_: Exception) {}
            thumbCache.clear(); cacheVal.text = cacheSize()
            toast("Cache cleared") }
        s.addView(lib)
        s.addView(section("ABOUT"))
        val about = card(); about.layoutParams =
            (about.layoutParams as LinearLayout.LayoutParams).apply { topMargin = dp(6) }
        valueRow(about, "Audio Engine", "Native Spatial + EQ", true) {
            toast(decoderStatus()) }
        valueRow(about, "Version", "1.7.0") {
            toast("NPRO Atmos Player v1.7 ANDROID") }
        valueRow(about, "Check for Update", "GitHub") { checkUpdate(true) }
        s.addView(about)
        s.addView(tv("NPRO Atmos Player v1.7 ANDROID\nMP4 / MP3 local player. Works offline.",
            13f, SUB).apply { gravity = Gravity.CENTER
                setPadding(0, dp(20), 0, 0) })
        return s }

    private fun checkUpdate(manual: Boolean) {
        if (manual) toast("Checking for update...")
        Thread {
            var error = ""
            try {
                val conn = java.net.URL(
                    "https://api.github.com/repos/npro39410-creator/NPRO-Atmos-Player/releases/latest")
                    .openConnection() as java.net.HttpURLConnection
                conn.setRequestProperty("User-Agent", "NPRO-Atmos-Player")
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                if (conn.responseCode != 200) {
                    error = "HTTP " + conn.responseCode
                } else {
                    val json = org.json.JSONObject(
                        conn.inputStream.bufferedReader().readText())
                    val tag = json.optString("tag_name").trimStart('v', 'V')
                    val notes = json.optString("body")
                    var apkUrl = ""
                    val assets = json.optJSONArray("assets")
                    if (assets != null) for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        if (a.optString("name").endsWith(".apk", true))
                            apkUrl = a.optString("browser_download_url") }
                    val remote = tag.split(".").map { it.toIntOrNull() ?: 0 }
                    val local = listOf(1, 7, 0)
                    var newer = false
                    for (i in 0 until max(remote.size, local.size)) {
                        val r = remote.getOrElse(i) { 0 }
                        val l = local.getOrElse(i) { 0 }
                        if (r != l) { newer = r > l; break } }
                    runOnUiThread {
                        if (newer && apkUrl.isNotEmpty()) showUpdatePopup(tag, notes, apkUrl)
                        else if (manual) toast("You are on the latest version v1.6.0") }
                    return@Thread
                }
            } catch (e: Exception) { error = e.message ?: "network error" }
            if (manual) runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Update check")
                    .setMessage("Could not check update (" + error + ").\n\n" +
                        "Owner setup: create GitHub repo NPRO-Atmos-Player, " +
                        "publish a Release with tag v1.7 and attach the APK. " +
                        "Users then get the update popup automatically.")
                    .setPositiveButton("OK", null).show() }
        }.start() }
    private fun showUpdatePopup(version: String, notes: String, apkUrl: String) {
        val msg = "NPRO Atmos Player v" + version + " is available." +
            if (notes.isNotBlank()) "\n\nWhat's new:\n" + notes.take(600) else ""
        AlertDialog.Builder(this)
            .setTitle("Software Update")
            .setMessage(msg)
            .setPositiveButton("Update Now") { _, _ ->
                try { startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse(apkUrl))) } catch (_: Exception) {
                    toast("Open this link: " + apkUrl) } }
            .setNegativeButton("Later", null)
            .show() }
    private fun cacheSize(): String {
        return try {
            var bytes = 0L
            cacheDir.walkTopDown().forEach { if (it.isFile) bytes += it.length() }
            if (bytes < 1024 * 1024) "${bytes / 1024} KB"
            else "${bytes / (1024 * 1024)} MB"
        } catch (_: Exception) { "0 KB" } }
    private fun applySubtitleSize() {
        subtitleTv?.textSize = when (subtitleSize) {
            "Small" -> 13f; "Large" -> 21f; else -> 16f } }

    // ---------- Import / subtitles / lyrics ----------
    private fun openFiles() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "audio/*"))
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true) }, 42) }
    private fun openSubtitle() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }, 43) }
    private fun openLyrics() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }, 44) }
    private fun displayName(uri: Uri): String {
        var name = "Imported media"
        try { contentResolver.query(uri,
            arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0) ?: name } }
        catch (_: Exception) {}
        return name }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (res != RESULT_OK || data == null) return
        when (req) {
            42 -> {
                val uris = mutableListOf<Uri>()
                data.clipData?.let { cd ->
                    for (i in 0 until cd.itemCount) uris.add(cd.getItemAt(i).uri) }
                data.data?.let { if (uris.isEmpty()) uris.add(it) }
                if (uris.isEmpty()) return
                var firstIndex = -1
                uris.reversed().forEach { uri ->
                    try { contentResolver.takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    catch (_: Exception) {}
                    val type = contentResolver.getType(uri) ?: ""
                    val name = displayName(uri)
                    val video = type.startsWith("video") ||
                        name.lowercase().endsWith(".mp4") ||
                        name.lowercase().endsWith(".mkv") ||
                        name.lowercase().endsWith(".mov")
                    items.removeAll { it.uri == uri }
                    items.add(0, Item(uri, name, video, 0, "", "Imports",
                        "Import", true)) }
                firstIndex = 0
                renderLib(); playItem(firstIndex) }
            43 -> data.data?.let { uri -> loadSubtitles(uri) }
            44 -> data.data?.let { uri ->
                Thread {
                    try {
                        val text = contentResolver.openInputStream(uri)
                            ?.bufferedReader()?.readText() ?: ""
                        runOnUiThread { lyricsText = text; showLyrics() }
                    } catch (_: Exception) {
                        runOnUiThread { toast("Cannot read lyrics file") } }
                }.start() } } }
    private fun loadSubtitles(uri: Uri) {
        Thread {
            try {
                val text = contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.readText() ?: ""
                val parsed = parseSrt(text)
                runOnUiThread {
                    if (parsed.isEmpty()) toast("No subtitles found in file")
                    else { cues = parsed; subtitleName = displayName(uri)
                        toast("Subtitles loaded: ${parsed.size} lines")
                        fillInspector() } }
            } catch (_: Exception) {
                runOnUiThread { toast("Cannot read subtitle file") } }
        }.start() }
    private fun parseSrt(text: String): List<Cue> {
        val out = mutableListOf<Cue>()
        val timeRe = Regex("""(\d+):(\d+):(\d+)[,.](\d+)\s*-->\s*(\d+):(\d+):(\d+)[,.](\d+)""")
        fun ms(g: MatchResult, o: Int) =
            ((g.groupValues[o].toLong() * 60 + g.groupValues[o + 1].toLong()) * 60 +
                g.groupValues[o + 2].toLong()) * 1000 + g.groupValues[o + 3].toLong()
        text.replace("\r\n", "\n").split("\n\n").forEach { block ->
            val lines = block.trim().lines()
            val ti = lines.indexOfFirst { timeRe.containsMatchIn(it) }
            if (ti >= 0) {
                val m = timeRe.find(lines[ti])!!
                val body = lines.drop(ti + 1).joinToString("\n")
                    .replace(Regex("<[^>]+>"), "").trim()
                if (body.isNotEmpty()) out.add(Cue(ms(m, 1), ms(m, 5), body)) } }
        return out }

    // ---------- Playback ----------
    private fun playItem(index: Int, retry: Boolean = false) {
        val item = items.getOrNull(index) ?: return
        saveResume()
        cur = index; prepared = false; retried = retry
        artwork = null
        metaArtist = if (item.artist == "<unknown>") "" else item.artist; metaBitrate = 0
        metaWidth = 0; metaHeight = 0; lyricsText = ""
        viewAudio = !item.video
        show(1)
        // recents
        val rec = (listOf(item.uri.toString()) + recents())
            .distinct().take(20)
        prefs.edit().putString("recents", rec.joinToString("\n")).commit()
        crumb("playItem: " + item.title.take(60))
        try {
            releasePlayer()
            val p = MediaPlayer(); mp = p
            crumb("player created")
            p.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(if (item.video)
                    AudioAttributes.CONTENT_TYPE_MOVIE
                    else AudioAttributes.CONTENT_TYPE_MUSIC).build())
            p.setDataSource(this, item.uri)
            crumb("dataSource set")
            p.setOnVideoSizeChangedListener { _, w, h ->
                try { if (w > 0 && h > 0) { metaWidth = w; metaHeight = h
                    fitTexture() } } catch (_: Exception) {} }
            p.setOnPreparedListener { player ->
              try {
                crumb("onPrepared")
                prepared = true
                if (item.dur == 0L) items[index] = item.copy(
                    dur = player.duration.toLong())
                metaWidth = player.videoWidth; metaHeight = player.videoHeight
                attachSurface(); fitTexture()
                if (resumeOn) {
                    val savedUri = prefs.getString("resumeUri", "")
                    val savedPos = prefs.getInt("resumePos", 0)
                    if (savedUri == item.uri.toString() && savedPos > 3000 &&
                        savedPos < player.duration - 5000)
                        player.seekTo(savedPos) }
                try { player.playbackParams =
                    player.playbackParams.setSpeed(speed) } catch (_: Exception) {}
                crumb("starting playback")
                player.start()
                crumb("playing, applying audio effects")
                handler.postDelayed({
                    try { applyAudio() } catch (_: Exception) {}
                    if (mp === player) crumb("")
                }, 1200)
                refreshPlayerUI(); renderLib(); fillInspector()
              } catch (e: Exception) {
                crumb("onPrepared error: " + e.message)
                toast("Play error: " + e.message)
                refreshPlayerUI() } }
            p.setOnCompletionListener {
                saveResume(clear = true)
                when {
                    repeatMode == 2 -> playItem(cur)
                    shuffle && items.size > 1 -> {
                        var n = cur
                        while (n == cur) n = items.indices.random()
                        playItem(n) }
                    cur < items.size - 1 && (autoPlayNext || repeatMode == 1) -> step(1)
                    repeatMode == 1 && items.isNotEmpty() -> playItem(0)
                    else -> refreshPlayerUI() } }
            p.setOnErrorListener { _, what, extra ->
                prepared = false; pendingPrepare = false
                if (!retried && item.video) {
                    // surface may not have been ready on first try: one clean retry
                    handler.postDelayed({ playItem(index, true) }, 350)
                } else {
                    val reason = when (extra) {
                        -1004 -> "file cannot be read (IO)"
                        -1007 -> "file is damaged / malformed"
                        -1010 -> "codec not supported on this device"
                        -110 -> "timed out loading"
                        100 -> "media server died, try again"
                        else -> "error $what / $extra" }
                    AlertDialog.Builder(this)
                        .setTitle("Cannot play video")
                        .setMessage(item.title + "\n\n" + reason +
                            "\n\nTry another MP4 (H.264 plays best), or play next.")
                        .setPositiveButton("Next") { _, _ -> step(1) }
                        .setNegativeButton("Close", null).show()
                    refreshPlayerUI() }
                true }
            pendingPrepare = true
            maybeStartPrepare()
            titleTv?.text = "Loading..."
            loadMetadata(item)
            refreshPlayerUI()
        } catch (e: Exception) { toast("Error: ${e.message}") } }
    private fun loadMetadata(item: Item) {
        Thread {
            var artist = item.artist; var bitrate = 0
            var w = 0; var h = 0; var art: Bitmap? = null
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(this, item.uri)
                artist = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: artist
                if (artist == "<unknown>") artist = ""
                val album = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: ""
                if (album.isNotEmpty() && artist.isNotEmpty())
                    artist = "$artist  •  $album"
                bitrate = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
                val durMs = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
                if (durMs > 0) runOnUiThread {
                    val idx = items.indexOfFirst { it.uri == item.uri }
                    if (idx >= 0 && items[idx].dur == 0L) {
                        items[idx] = items[idx].copy(dur = durMs); renderLib() } }
                w = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                h = r.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                r.embeddedPicture?.let {
                    art = BitmapFactory.decodeByteArray(it, 0, it.size) }
                r.release()
            } catch (_: Exception) {}
            if (art == null && Build.VERSION.SDK_INT >= 29) try {
                art = contentResolver.loadThumbnail(item.uri, Size(640, 640), null)
            } catch (_: Exception) {}
            runOnUiThread {
                if (items.getOrNull(cur)?.uri == item.uri) {
                    metaArtist = artist; metaBitrate = bitrate
                    if (w > 0) { metaWidth = w; metaHeight = h }
                    artwork = art
                    refreshPlayerUI() } }
        }.start() }
    private fun releasePlayer() {
        try { eq?.release() } catch (_: Exception) {}
        try { virt?.release() } catch (_: Exception) {}
        try { loud?.release() } catch (_: Exception) {}
        try { mp?.release() } catch (_: Exception) {}
        eq = null; virt = null; loud = null; mp = null
        attachedTexture = null
        try { attachedSurface?.release() } catch (_: Exception) {}
        attachedSurface = null }
    private fun applyAudio() {
        try {
            val session = mp?.audioSessionId ?: return
            if (session == 0) return
            if (eq == null) eq = Equalizer(0, session).apply { enabled = true }
            applyEqToDevice()
            try { virt?.release() } catch (_: Exception) {}
            virt = null
            if (atmosOn && (headphoneMode == "Binaural" || speakerVirt == "On"))
                virt = Virtualizer(0, session).apply {
                    enabled = true
                    try { setStrength(850.toShort()) } catch (_: Exception) {} }
            try { loud?.release() } catch (_: Exception) {}
            loud = null
            if (loudnessOn) loud = LoudnessEnhancer(session).apply {
                setTargetGain(300); enabled = true }
        } catch (_: Exception) {} }

    private fun initMediaSession() {
        try {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 77)
            val filter = android.content.IntentFilter().apply {
                addAction("com.npro.atmosplayer.PLAY")
                addAction("com.npro.atmosplayer.NEXT")
                addAction("com.npro.atmosplayer.PREV")
                addAction("com.npro.atmosplayer.STOP") }
            if (Build.VERSION.SDK_INT >= 33)
                registerReceiver(mediaReceiver, filter, RECEIVER_NOT_EXPORTED)
            else registerReceiver(mediaReceiver, filter)
            mediaSession = android.media.session.MediaSession(
                this, "NPROAtmosPlayer").apply {
                setCallback(object :
                    android.media.session.MediaSession.Callback() {
                    override fun onPlay() { togglePlay() }
                    override fun onPause() { togglePlay() }
                    override fun onSkipToNext() { step(1) }
                    override fun onSkipToPrevious() { step(-1) }
                    override fun onSeekTo(pos: Long) {
                        try { mp?.seekTo(pos.toInt()) } catch (_: Exception) {}
                        updateMediaSession() }
                    override fun onStop() {
                        try { mp?.pause() } catch (_: Exception) {}
                        refreshPlayerUI() } })
                isActive = true }
            val nm = getSystemService(android.app.NotificationManager::class.java)
            nm.createNotificationChannel(android.app.NotificationChannel(
                "playback", "Playback",
                android.app.NotificationManager.IMPORTANCE_LOW).apply {
                description = "Lockscreen and notification controls" })
        } catch (_: Exception) {} }
    private fun updateMediaSession() {
        try {
            val item = items.getOrNull(cur) ?: return
            val session = mediaSession ?: return
            val playing = try { mp?.isPlaying == true } catch (_: Exception) { false }
            val pos = try { if (prepared) mp?.currentPosition?.toLong() ?: 0L else 0L }
                catch (_: Exception) { 0L }
            val dur = try { if (prepared) mp?.duration?.toLong() ?: item.dur else item.dur }
                catch (_: Exception) { item.dur }
            session.setMetadata(android.media.MediaMetadata.Builder()
                .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, item.title)
                .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST,
                    metaArtist.ifEmpty { if (item.video) "MP4 Video" else "MP3 Audio" })
                .putString(android.media.MediaMetadata.METADATA_KEY_ALBUM,
                    "NPRO Atmos Player")
                .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, dur)
                .putBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART,
                    artwork ?: placeholderBitmap(item.video))
                .build())
            session.setPlaybackState(
                android.media.session.PlaybackState.Builder()
                    .setActions(
                        android.media.session.PlaybackState.ACTION_PLAY or
                        android.media.session.PlaybackState.ACTION_PAUSE or
                        android.media.session.PlaybackState.ACTION_PLAY_PAUSE or
                        android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT or
                        android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        android.media.session.PlaybackState.ACTION_SEEK_TO or
                        android.media.session.PlaybackState.ACTION_STOP)
                    .setState(
                        if (playing) android.media.session.PlaybackState.STATE_PLAYING
                        else android.media.session.PlaybackState.STATE_PAUSED,
                        pos, if (playing) speed else 0f)
                    .build())
            fun pending(action: String, code: Int): android.app.PendingIntent =
                android.app.PendingIntent.getBroadcast(this, code,
                    android.content.Intent(action).setPackage(packageName),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_IMMUTABLE)
            val openApp = android.app.PendingIntent.getActivity(this, 10,
                android.content.Intent(this, MainActivity::class.java).apply {
                    flags = android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP },
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                    android.app.PendingIntent.FLAG_IMMUTABLE)
            val notif = android.app.Notification.Builder(this, "playback")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(item.title)
                .setContentText(metaArtist.ifEmpty {
                    if (item.video) "MP4 Video" else "MP3 Audio" })
                .setLargeIcon(artwork ?: placeholderBitmap(item.video))
                .setContentIntent(openApp)
                .setDeleteIntent(pending("com.npro.atmosplayer.STOP", 14))
                .setVisibility(android.app.Notification.VISIBILITY_PUBLIC)
                .setOngoing(playing)
                .setOnlyAlertOnce(true)
                .addAction(android.R.drawable.ic_media_previous, "Previous",
                    pending("com.npro.atmosplayer.PREV", 11))
                .addAction(
                    if (playing) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play,
                    if (playing) "Pause" else "Play",
                    pending("com.npro.atmosplayer.PLAY", 12))
                .addAction(android.R.drawable.ic_media_next, "Next",
                    pending("com.npro.atmosplayer.NEXT", 13))
                .setStyle(android.app.Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2))
                .build()
            getSystemService(android.app.NotificationManager::class.java)
                .notify(42, notif)
        } catch (_: Exception) {} }
    private fun togglePlay() {
        val p = mp
        if (p == null || cur < 0) { show(0); return }
        try {
            if (p.isPlaying) { p.pause(); saveResume() } else p.start()
            refreshPlayerUI()
        } catch (_: Exception) {} }
    private fun seekBy(d: Int) {
        try { val p = mp ?: return
            if (prepared) p.seekTo((p.currentPosition + d)
                .coerceIn(0, max(0, p.duration))) }
        catch (_: Exception) {} }
    private fun step(d: Int) {
        if (items.isEmpty()) return
        playItem((cur + d + items.size) % items.size) }
    private fun saveResume(clear: Boolean = false) {
        try {
            val item = items.getOrNull(cur) ?: return
            val p = mp ?: return
            if (!prepared) return
            prefs.edit().putString("resumeUri", item.uri.toString())
                .putInt("resumePos", if (clear) 0 else p.currentPosition).apply()
        } catch (_: Exception) {} }
    private fun refreshPlayerUI() {
        val item = items.getOrNull(cur)
        val playing = try { mp?.isPlaying == true } catch (_: Exception) { false }
        playIcon?.let { it.kind = if (playing) "pause" else "play"; it.invalidate() }
        centerIcon?.let { it.kind = if (playing) "pause" else "play"; it.invalidate() }
        miniPlay?.let { it.kind = if (playing) "pause" else "play"; it.invalidate() }
        if (item == null) {
            miniBar?.visibility = View.GONE
            return }
        titleTv?.text = item.title
        artistTv?.text = metaArtist.ifEmpty {
            if (item.video) "MP4 Video" else "MP3 Audio" }
        // metadata pills (real values only)
        pillsRow?.let { row ->
            row.removeAllViews()
            fun metaPill(t: String) {
                row.addView(tv(t, 13f, SUB).apply {
                    background = bg(CARD, 8, true)
                    setPadding(dp(12), dp(5), dp(12), dp(5))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        rightMargin = dp(8) } }) }
            metaPill(if (item.video) "MP4" else "MP3")
            if (item.video && metaHeight > 0)
                metaPill("${metaHeight}p" +
                    if (metaHeight >= 2160) " 4K" else "")
            if (!item.video && metaBitrate > 0)
                metaPill("${metaBitrate / 1000} kbps")
            if (atmosOn) metaPill("Spatial Audio") }
        resLabel?.text = if (item.video && metaHeight > 0)
            "${metaWidth}x$metaHeight  •  ${metaHeight}p" else ""
        artworkView?.setImageBitmap(artwork)
        artIconView?.visibility = if (artwork != null) View.GONE else View.VISIBLE
        miniTitle?.text = item.title
        miniSub?.text = (if (atmosOn) "Dolby Atmos  •  " else "") +
            if (item.video) "MP4" else "MP3"
        miniThumb?.setImageBitmap(artwork ?: thumbCache[item.uri.toString()])
        miniBar?.visibility = if (screen != 1) View.VISIBLE else View.GONE
        favIcon?.tint = Color.parseColor(
            if (favorites().contains(item.uri.toString())) "#FFFFFF" else SUB)
        outputLabels.forEach { it.text = outputName() }
        applySubtitleSize()
        setViewAudio(viewAudio)
        updateMediaSession() }
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        try {
            if (pipOn && mp?.isPlaying == true &&
                items.getOrNull(cur)?.video == true && !fullscreen)
                enterPip()
        } catch (_: Exception) {} }
    override fun onStop() {
        super.onStop()
        crumb("")
        saveResume()
        if (!backgroundAudio) try {
            if (mp?.isPlaying == true) { mp?.pause(); refreshPlayerUI() } }
            catch (_: Exception) {} }
    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(sleepRunnable)
        saveResume()
        try { unregisterReceiver(mediaReceiver) } catch (_: Exception) {}
        try { mediaSession?.isActive = false; mediaSession?.release() }
            catch (_: Exception) {}
        releasePlayer()
        super.onDestroy() }
}

