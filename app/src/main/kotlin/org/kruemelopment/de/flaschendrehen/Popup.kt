package org.kruemelopment.de.flaschendrehen

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.Animation
import android.view.animation.DecelerateInterpolator
import android.view.animation.RotateAnimation
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.kruemelopment.de.flaschendrehen.data.PreferencesRepository
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation

object PopupServiceState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    internal fun setRunning(running: Boolean) {
        _isRunning.value = running
    }
}

class Popup : Service() {

    private var windowManager: WindowManager? = null
    private var bottleView: MiniEmeraldBottleView? = null
    private var containerView: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private lateinit var prefs: PreferencesRepository

    private var pivotX: Float = 0f
    private var pivotY: Float = 0f
    private var lastAngle: Float = 0f
    private var isSpinning: Boolean = false
    private var isOverlayAttached: Boolean = false

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesRepository(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopOverlayService()
            return START_NOT_STICKY
        }

        showNotification()
        if (!isOverlayAttached) {
            attachOverlay()
        }
        PopupServiceState.setRunning(true)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopOverlayService() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun showNotification() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Mini-Flaschendrehen",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPendingIntent = PendingIntent.getActivity(this, 0, openAppIntent, FLAG_IMMUTABLE)

        val stopIntent = Intent(applicationContext, Popup::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(this, 1, stopIntent, FLAG_IMMUTABLE)

        val largeIcon = runCatching {
            val drawable = ContextCompat.getDrawable(this, R.mipmap.ic_launcher_round)
            drawable?.let {
                val size = (48 * resources.displayMetrics.density).toInt().coerceAtLeast(64)
                createBitmap(size, size).apply {
                    val c = Canvas(this)
                    it.setBounds(0, 0, size, size)
                    it.draw(c)
                }
            }
        }.getOrNull()

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setColor(0xFFE7AA55.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPendingIntent)
            .apply { if (largeIcon != null) setLargeIcon(largeIcon) }
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.mini_flaschendrehen_running))
            .setSmallIcon(R.drawable.notifyicon)
            .addAction(NotificationCompat.Action(0, getString(R.string.stopp), stopPendingIntent))
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlay() {
        val dm = Resources.getSystem().displayMetrics
        val density = dm.density
        val minDimension = minOf(dm.widthPixels, dm.heightPixels)
        val containerSize = (minDimension * 0.42f).toInt().coerceIn((148 * density).toInt(), (210 * density).toInt())
        val cornerRadiusPx = 26f * density
        val bottleHeight = (containerSize * 0.72f).toInt()
        val bottleWidth = (bottleHeight * 0.50f).toInt()

        val container = FrameLayout(applicationContext).apply {
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
                }
            }
            elevation = 10f * density
        }

        // Nativ gezeichneter dunkler Eichenholz-Tisch mit goldenem Lounge-Rahmen
        val backgroundView = MiniLoungeTableView(applicationContext).apply {
            this.cornerRadiusPx = cornerRadiusPx
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(backgroundView)

        // Nativ gezeichnete smaragdgrüne Glasflasche
        val bottle = MiniEmeraldBottleView(applicationContext).apply {
            layoutParams = FrameLayout.LayoutParams(bottleWidth, bottleHeight, Gravity.CENTER)
        }
        container.addView(bottle)

        // Dezenter Schließen-Button oben rechts
        val closeSize = (28 * density).toInt()
        val closeMargin = (8 * density).toInt()
        val closeButton = MiniCloseButtonView(applicationContext).apply {
            layoutParams = FrameLayout.LayoutParams(closeSize, closeSize, Gravity.TOP or Gravity.END).apply {
                topMargin = closeMargin
                marginEnd = closeMargin
            }
            contentDescription = getString(R.string.stopp)
            setOnClickListener { stopOverlayService() }
        }
        container.addView(closeButton)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }

        val params = WindowManager.LayoutParams(
            containerSize,
            containerSize,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val saved = prefs.getPopupPosition()
            if (saved != null) {
                x = saved.first
                y = saved.second
            } else {
                x = (dm.widthPixels - containerSize) / 2
                y = (dm.heightPixels - containerSize) / 2
            }
        }

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop.toFloat()

        container.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var touchStartTime = 0L

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        touchStartTime = System.currentTimeMillis()
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        runCatching { wm.updateViewLayout(v, params) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = event.rawX - initialTouchX
                        val dy = event.rawY - initialTouchY
                        val distance = hypot(dx, dy)
                        val elapsed = System.currentTimeMillis() - touchStartTime
                        if (distance < touchSlop && elapsed < 350L) {
                            spinBottle()
                        } else {
                            prefs.savePopupPosition(params.x, params.y)
                        }
                        return true
                    }
                }
                return false
            }
        })

        runCatching {
            wm.addView(container, params)
            windowManager = wm
            containerView = container
            bottleView = bottle
            layoutParams = params
            pivotX = bottleWidth / 2f
            pivotY = bottleHeight / 2f
            isOverlayAttached = true
        }.onFailure {
            stopOverlayService()
        }
    }

    private fun spinBottle() {
        val bottle = bottleView ?: return
        if (isSpinning) return

        val rotations = Random.nextInt(4, 9)
        val targetAngle = Random.nextFloat() * 360f + 360f * rotations
        val anim = RotateAnimation(lastAngle, targetAngle, pivotX, pivotY).apply {
            duration = 1900L
            interpolator = DecelerateInterpolator(2.4f)
            fillAfter = true
            setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation) {
                    isSpinning = true
                }

                override fun onAnimationEnd(animation: Animation) {
                    isSpinning = false
                    lastAngle = targetAngle % 360f
                }

                override fun onAnimationRepeat(animation: Animation) = Unit
            })
        }
        bottle.startAnimation(anim)
    }

    override fun onDestroy() {
        if (isOverlayAttached) {
            runCatching {
                containerView?.let { windowManager?.removeViewImmediate(it) }
            }
            isOverlayAttached = false
        }
        containerView = null
        bottleView = null
        windowManager = null
        PopupServiceState.setRunning(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "stop"
        private const val CHANNEL_ID = "kanal"
        private const val NOTIFICATION_ID = 1
    }
}

private class MiniLoungeTableView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var cornerRadiusPx: Float = 26f * context.resources.displayMetrics.density

    private val plankCount = 5
    private val plankColors = arrayOf(
        intArrayOf(0xFF543117.toInt(), 0xFF6B4121.toInt(), 0xFF543117.toInt()),
        intArrayOf(0xFF5D371B.toInt(), 0xFF764926.toInt(), 0xFF5D371B.toInt()),
        intArrayOf(0xFF4F2E15.toInt(), 0xFF653C1E.toInt(), 0xFF4F2E15.toInt()),
        intArrayOf(0xFF60391C.toInt(), 0xFF7A4D29.toInt(), 0xFF60391C.toInt()),
        intArrayOf(0xFF523016.toInt(), 0xFF693F20.toInt(), 0xFF523016.toInt())
    )
    private val spotlightColors = intArrayOf(0x28FFD399, 0x35140B06, 0x8C0E0704.toInt())
    private val spotlightStops = floatArrayOf(0f, 0.58f, 1f)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rectF = RectF()

    private val plankShaders = arrayOfNulls<LinearGradient>(plankCount)
    private val darkGrainPath = Path()
    private val lightGrainPath = Path()
    private var spotlightShader: RadialGradient? = null
    private var borderShader: LinearGradient? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val wf = w.toFloat()
        val hf = h.toFloat()
        val plankWidth = wf / plankCount

        darkGrainPath.reset()
        lightGrainPath.reset()

        for (i in 0 until plankCount) {
            plankShaders[i] = LinearGradient(
                0f, 0f, 0f, hf,
                plankColors[i],
                null,
                Shader.TileMode.CLAMP
            )

            val left = i * plankWidth
            val lines = 5
            for (j in 0 until lines) {
                val baseX = left + plankWidth * ((j + 0.5f) / lines)
                val amp = plankWidth * 0.06f
                val targetPath = if ((i + j) % 2 == 0) darkGrainPath else lightGrainPath
                for (s in 0..10) {
                    val t = s / 10f
                    val y = t * hf
                    val x = (baseX + sin((t * 4.5f + i * 1.5f + j).toDouble()).toFloat() * amp)
                        .coerceIn(left + 2f, left + plankWidth - 2f)
                    if (s == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
                }
            }
        }

        spotlightShader = RadialGradient(
            wf / 2f, hf / 2f, maxOf(wf, hf) * 0.68f,
            spotlightColors,
            spotlightStops,
            Shader.TileMode.CLAMP
        )

        val stroke = 2f * resources.displayMetrics.density
        rectF.set(stroke / 2f, stroke / 2f, wf - stroke / 2f, hf - stroke / 2f)
        borderPaint.strokeWidth = stroke
        borderShader = LinearGradient(
            0f, 0f, 0f, hf,
            0xCCE7AA55.toInt(),
            0x668C621C,
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val plankWidth = w / plankCount
        for (i in 0 until plankCount) {
            val left = i * plankWidth
            fillPaint.shader = plankShaders[i]
            canvas.drawRect(left, 0f, left + plankWidth + 1f, h, fillPaint)
        }

        // Vorgerechnete Holzmaserung
        linePaint.strokeWidth = 1.4f
        linePaint.color = 0x24281306
        canvas.drawPath(darkGrainPath, linePaint)
        linePaint.color = 0x14FFE0B8
        canvas.drawPath(lightGrainPath, linePaint)

        // Plankenfugen
        linePaint.color = 0x551A0D05
        linePaint.strokeWidth = 2f
        for (i in 1 until plankCount) {
            val left = i * plankWidth
            canvas.drawLine(left, 0f, left, h, linePaint)
        }

        // Warmes Bar-Spotlight + dunkle Lounge-Abdunklung
        fillPaint.shader = spotlightShader
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        // Dezenter dunkler Lounge-Kreis in der Mitte
        val circleRadius = minOf(w, h) * 0.39f
        fillPaint.color = 0x30000000
        canvas.drawCircle(w / 2f, h / 2f, circleRadius, fillPaint)
        linePaint.color = 0x45E7AA55
        linePaint.strokeWidth = 1.5f * resources.displayMetrics.density
        canvas.drawCircle(w / 2f, h / 2f, circleRadius, linePaint)

        // Edler goldener Außenrahmen
        borderPaint.shader = borderShader
        canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, borderPaint)
    }
}

private class MiniEmeraldBottleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val bodyColors = intArrayOf(
        0xFF0A2E20.toInt(),
        0xFF15563C.toInt(),
        0xFF237D58.toInt(),
        0xFF1A6446.toInt(),
        0xFF0F3F2C.toInt(),
        0xFF082419.toInt()
    )
    private val bodyStops = floatArrayOf(0f, 0.18f, 0.42f, 0.65f, 0.86f, 1f)
    private val foilColors = intArrayOf(
        0xFF8C621C.toInt(),
        0xFFF3D281.toInt(),
        0xFFD7A548.toInt(),
        0xFF6E4B12.toInt()
    )
    private val capColors = intArrayOf(
        0xFF7A5416.toInt(),
        0xFFF7DC96.toInt(),
        0xFF9C6D20.toInt()
    )
    private val labelColors = intArrayOf(
        0xFFD6BE96.toInt(),
        0xFFFBF2E0.toInt(),
        0xFFE0C89F.toInt()
    )

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val silhouette = Path()
    private val foilPath = Path()
    private val diamondPath = Path()
    private val shoulderGloss = Path()
    private val capRect = RectF()
    private val labelRect = RectF()

    private var bodyShader: LinearGradient? = null
    private var foilShader: LinearGradient? = null
    private var capShader: LinearGradient? = null
    private var labelShader: LinearGradient? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val wf = w.toFloat()
        val hf = h.toFloat()

        silhouette.reset()
        silhouette.moveTo(wf * 0.39f, hf * 0.055f)
        silhouette.lineTo(wf * 0.61f, hf * 0.055f)
        silhouette.lineTo(wf * 0.61f, hf * 0.255f)
        silhouette.cubicTo(wf * 0.62f, hf * 0.335f, wf * 0.83f, hf * 0.365f, wf * 0.83f, hf * 0.455f)
        silhouette.lineTo(wf * 0.83f, hf * 0.90f)
        silhouette.quadTo(wf * 0.83f, hf * 0.965f, wf * 0.72f, hf * 0.965f)
        silhouette.lineTo(wf * 0.28f, hf * 0.965f)
        silhouette.quadTo(wf * 0.17f, hf * 0.965f, wf * 0.17f, hf * 0.90f)
        silhouette.lineTo(wf * 0.17f, hf * 0.455f)
        silhouette.cubicTo(wf * 0.17f, hf * 0.365f, wf * 0.38f, hf * 0.335f, wf * 0.39f, hf * 0.255f)
        silhouette.close()

        foilPath.reset()
        foilPath.moveTo(wf * 0.388f, hf * 0.055f)
        foilPath.lineTo(wf * 0.612f, hf * 0.055f)
        foilPath.lineTo(wf * 0.612f, hf * 0.205f)
        foilPath.lineTo(wf * 0.388f, hf * 0.205f)
        foilPath.close()

        capRect.set(wf * 0.36f, hf * 0.022f, wf * 0.64f, hf * 0.064f)

        val labelLeft = wf * 0.23f
        val labelTop = hf * 0.51f
        val labelRight = wf * 0.77f
        val labelBottom = hf * 0.795f
        labelRect.set(labelLeft, labelTop, labelRight, labelBottom)

        val cx = wf * 0.5f
        val cy = labelTop + (labelBottom - labelTop) * 0.45f
        val d = wf * 0.085f
        diamondPath.reset()
        diamondPath.moveTo(cx, cy - d)
        diamondPath.lineTo(cx + d * 0.78f, cy)
        diamondPath.lineTo(cx, cy + d)
        diamondPath.lineTo(cx - d * 0.78f, cy)
        diamondPath.close()

        shoulderGloss.reset()
        shoulderGloss.moveTo(wf * 0.43f, hf * 0.23f)
        shoulderGloss.cubicTo(wf * 0.42f, hf * 0.31f, wf * 0.27f, hf * 0.35f, wf * 0.265f, hf * 0.425f)

        bodyShader = LinearGradient(wf * 0.17f, 0f, wf * 0.83f, 0f, bodyColors, bodyStops, Shader.TileMode.CLAMP)
        foilShader = LinearGradient(wf * 0.388f, 0f, wf * 0.612f, 0f, foilColors, null, Shader.TileMode.CLAMP)
        capShader = LinearGradient(wf * 0.36f, 0f, wf * 0.64f, 0f, capColors, null, Shader.TileMode.CLAMP)
        labelShader = LinearGradient(labelLeft, 0f, labelRight, 0f, labelColors, null, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Schlagschatten
        canvas.withTranslation(w * 0.07f, h * 0.024f) {
            fillPaint.shader = null
            fillPaint.color = 0x45000000
            drawPath(silhouette, fillPaint)
        }

        // 2. Smaragdgrüner Glaskörper
        fillPaint.shader = bodyShader
        canvas.drawPath(silhouette, fillPaint)
        fillPaint.shader = null

        strokePaint.color = 0x45A8F0CE
        strokePaint.strokeWidth = w * 0.018f
        canvas.drawPath(silhouette, strokePaint)

        // 3. Goldene Halsfolie
        fillPaint.shader = foilShader
        canvas.drawPath(foilPath, fillPaint)

        // 4. Korken-Kappe oben
        fillPaint.shader = capShader
        canvas.drawRoundRect(capRect, w * 0.05f, w * 0.05f, fillPaint)

        // 5. Goldenes Lounge-Etikett
        fillPaint.shader = labelShader
        canvas.drawRoundRect(labelRect, w * 0.045f, w * 0.045f, fillPaint)
        fillPaint.shader = null

        strokePaint.color = 0xFFB8862D.toInt()
        strokePaint.strokeWidth = w * 0.02f
        canvas.drawRoundRect(labelRect, w * 0.045f, w * 0.045f, strokePaint)

        // Rauten-Emblem
        fillPaint.color = 0xFF175B40.toInt()
        canvas.drawPath(diamondPath, fillPaint)
        strokePaint.color = 0xFFC79538.toInt()
        strokePaint.strokeWidth = w * 0.015f
        canvas.drawPath(diamondPath, strokePaint)

        // 6. Glas-Glanzlichter
        strokePaint.color = 0x55FFFFFF
        strokePaint.strokeWidth = w * 0.045f
        canvas.drawLine(w * 0.26f, h * 0.46f, w * 0.26f, h * 0.89f, strokePaint)

        strokePaint.color = 0x58FFFFFF
        strokePaint.strokeWidth = w * 0.032f
        canvas.drawPath(shoulderGloss, strokePaint)
    }
}

private class MiniCloseButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA1C120B.toInt()
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x80E7AA55.toInt()
    }
    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - 1.5f
        val density = resources.displayMetrics.density

        canvas.drawCircle(cx, cy, r, bgPaint)
        borderPaint.strokeWidth = 1.2f * density
        canvas.drawCircle(cx, cy, r, borderPaint)

        crossPaint.strokeWidth = 1.8f * density
        val arm = r * 0.42f
        canvas.drawLine(cx - arm, cy - arm, cx + arm, cy + arm, crossPaint)
        canvas.drawLine(cx + arm, cy - arm, cx - arm, cy + arm, crossPaint)
    }
}
