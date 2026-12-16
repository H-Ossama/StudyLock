package com.deutschlock.app.lock

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.withSave

/** Brief transparent phase marker drawn over the resumed app by the accessibility service. */
class PhaseOverlayView(
    context: Context,
    private val phaseNumber: Int,
    private val phaseCount: Int,
    private val onFinished: () -> Unit,
) : View(context) {
    private val density = resources.displayMetrics.density
    private val ringUnderlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 9f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF7043.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val numberBacking = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6000000.toInt()
        style = Paint.Style.FILL
    }
    private val numberOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6000000.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 42f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        style = Paint.Style.STROKE
        strokeWidth = 5f * density
        strokeJoin = Paint.Join.ROUND
    }
    private val numberFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 42f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 12f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setShadowLayer(3f * density, 0f, 1f * density, 0xE6000000.toInt())
    }
    private var progress = 1f
    private val animator = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = 2_000L
        interpolator = LinearInterpolator()
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
        addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                onFinished()
            }
        })
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        progress = 1f
        animator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = 38f * density
        val left = centerX - radius
        val top = centerY - radius
        val right = centerX + radius
        val bottom = centerY + radius
        val startAngle = -90f + 360f * (1f - progress)
        val sweep = 360f * progress
        canvas.withSave {
            drawArc(left, top, right, bottom, startAngle, sweep, false, ringUnderlay)
            drawArc(left, top, right, bottom, startAngle, sweep, false, ring)
            drawCircle(centerX, centerY, 29f * density, numberBacking)
            val baseline = centerY - (numberFill.ascent() + numberFill.descent()) / 2f
            drawText(phaseNumber.toString(), centerX, baseline, numberOutline)
            drawText(phaseNumber.toString(), centerX, baseline, numberFill)
            drawText("PHASE $phaseNumber OF $phaseCount", centerX, centerY + 61f * density, label)
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }
}
