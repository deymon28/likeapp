package com.deymon.ytlike

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Colours of the app, one set per theme. One accent (the YouTube Music red) on calm neutral surfaces. */
class Palette(val dark: Boolean) {
    private fun pick(light: Long, night: Long) = (if (dark) night else light).toInt()

    val bg = pick(0xFFF4F4F6, 0xFF0E0E10)
    val card = pick(0xFFFFFFFF, 0xFF1A1A1E)
    val stroke = pick(0xFFE6E6EB, 0xFF2A2A30)
    val text = pick(0xFF121216, 0xFFF2F2F5)
    val muted = pick(0xFF6A6A75, 0xFF9C9CA8)
    val accent = pick(0xFFE60032, 0xFFFF3358)
    val onAccent = 0xFFFFFFFF.toInt()
    val accentText = pick(0xFFD1002C, 0xFFFF6B86)
    val accentSoft = pick(0xFFFFE8EC, 0xFF3A1822)
    val chip = pick(0xFFEDEDF1, 0xFF26262C)
    val segmentSelected = pick(0xFFFFFFFF, 0xFF3C3C45)
    val success = pick(0xFF1B8A3A, 0xFF5FD38A)
    val successSoft = pick(0xFFE3F5E8, 0xFF15301F)
    val warning = pick(0xFFB26A00, 0xFFFFB547)
    val warningSoft = pick(0xFFFFF1DB, 0xFF33260F)
    val ripple = pick(0x1F000000, 0x2EFFFFFF)
    val switchOff = pick(0xFFC9C9D1, 0xFF4A4A54)
}

enum class ButtonStyle { PRIMARY, TONAL, NEUTRAL, TEXT }

/** Small view toolkit built on framework widgets: cards, rows, buttons, segmented controls. */
class Ui(val context: Context, val p: Palette) {
    companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()
    fun dpf(value: Float): Float = value * context.resources.displayMetrics.density

    // ---------- basics ----------

    /** Add [view] with margins given in dp. */
    fun LinearLayout.put(
        view: View,
        w: Int = MATCH,
        h: Int = WRAP,
        top: Int = 0,
        bottom: Int = 0,
        start: Int = 0,
        end: Int = 0,
        weight: Float = 0f,
    ): View {
        addView(view, LinearLayout.LayoutParams(w, h, weight).apply {
            topMargin = dp(top); bottomMargin = dp(bottom); marginStart = dp(start); marginEnd = dp(end)
        })
        return view
    }

    fun rounded(color: Int, radius: Float, stroke: Int? = null): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dpf(radius)
        if (stroke != null) setStroke(dp(1), stroke)
    }

    /** Background with a press ripple clipped to the same rounded shape. */
    fun pressable(color: Int?, radius: Float, stroke: Int? = null): Drawable {
        val content = color?.let { rounded(it, radius, stroke) }
        val mask = rounded(Color.BLACK, radius)
        return RippleDrawable(ColorStateList.valueOf(p.ripple), content, mask)
    }

    fun text(
        value: CharSequence,
        size: Float = 15f,
        color: Int = p.text,
        weight: Weight = Weight.REGULAR,
        maxLines: Int = Int.MAX_VALUE,
    ): TextView = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = weight.typeface
        if (maxLines != Int.MAX_VALUE) {
            this.maxLines = maxLines
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        includeFontPadding = false
    }

    enum class Weight(val typeface: Typeface) {
        REGULAR(Typeface.DEFAULT),
        MEDIUM(Typeface.create("sans-serif-medium", Typeface.NORMAL)),
        BOLD(Typeface.create("sans-serif", Typeface.BOLD)),
    }

    fun icon(res: Int, tint: Int, size: Int = 24): ImageView = ImageView(context).apply {
        setImageResource(res)
        imageTintList = ColorStateList.valueOf(tint)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Icon on a round tinted background. */
    fun badge(res: Int, fg: Int = p.accentText, bg: Int = p.accentSoft, size: Int = 36): View =
        FrameLayout(context).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(bg) }
            addView(icon(res, fg, size / 2 + 2).apply {
                layoutParams = FrameLayout.LayoutParams(dp(size / 2 + 2), dp(size / 2 + 2), Gravity.CENTER)
            })
        }

    fun pill(label: String, fg: Int, bg: Int): TextView = text(label, 12f, fg, Weight.MEDIUM).apply {
        background = rounded(bg, 100f)
        setPadding(dp(10), dp(5), dp(10), dp(5))
    }

    fun space(heightDp: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(MATCH, dp(heightDp))
    }

    fun divider(insetStartDp: Int = 16): View = View(context).apply {
        setBackgroundColor(p.stroke)
        layoutParams = LinearLayout.LayoutParams(MATCH, dp(1)).apply { marginStart = dp(insetStartDp) }
    }

    // ---------- containers ----------

    fun page(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(8), dp(16), dp(24))
    }

    fun screenTitle(title: String, subtitle: String? = null, trailing: View? = null): View =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(12), dp(4), dp(16))
            val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            column.put(text(title, 28f, p.text, Weight.BOLD))
            if (subtitle != null) column.put(text(subtitle, 14f, p.muted), top = 4)
            put(column, w = 0, weight = 1f)
            if (trailing != null) put(trailing, w = WRAP, start = 12)
        }

    fun sectionLabel(label: String): View =
        text(label, 13f, p.muted, Weight.MEDIUM).apply { setPadding(dp(4), dp(24), dp(4), dp(8)) }

    /** Rounded surface. Children get their own padding, so rows can be edge to edge with ripples. */
    fun card(padding: Int = 0, block: LinearLayout.() -> Unit): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(p.card, 20f, p.stroke)
        clipToOutline = true
        outlineProvider = ViewOutlineProvider.BACKGROUND
        setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
        block()
    }

    // ---------- rows and controls ----------

    fun row(
        icon: Int? = null,
        title: CharSequence,
        subtitle: CharSequence? = null,
        trailing: View? = null,
        iconFg: Int = p.accentText,
        iconBg: Int = p.accentSoft,
        onClick: (() -> Unit)? = null,
    ): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(60)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        if (icon != null) put(badge(icon, iconFg, iconBg), w = dp(36), h = dp(36), end = 14)
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.put(text(title, 16f, p.text, Weight.MEDIUM, maxLines = 2))
        if (subtitle != null) column.put(text(subtitle, 13f, p.muted, maxLines = 3), top = 3)
        put(column, w = 0, weight = 1f)
        if (trailing != null) put(trailing, w = WRAP, start = 12)
        if (onClick != null) {
            background = RippleDrawable(ColorStateList.valueOf(p.ripple), null, ColorDrawable(Color.BLACK))
            isClickable = true
            setOnClickListener { onClick() }
        }
    }

    fun chevron(): View = icon(R.drawable.ic_chevron_right, p.muted)

    fun switchRow(
        icon: Int? = null,
        title: CharSequence,
        subtitle: CharSequence? = null,
        checked: Boolean,
        onChange: (Boolean) -> Unit,
    ): LinearLayout {
        val toggle = Switch(context).apply {
            isChecked = checked
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(p.accent, p.switchOff),
            )
            setOnCheckedChangeListener { _, value -> onChange(value) }
        }
        return row(icon, title, subtitle, toggle, onClick = { toggle.toggle() })
    }

    /** Equal-width options in a pill; the chosen one is raised. */
    fun segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(p.chip, 14f)
            setPadding(dp(3), dp(3), dp(3), dp(3))
            val labels = options.mapIndexed { index, label ->
                text(label, 14f, if (index == selected) p.text else p.muted,
                    if (index == selected) Weight.MEDIUM else Weight.REGULAR, maxLines = 1).apply {
                    gravity = Gravity.CENTER
                    background = if (index == selected) rounded(p.segmentSelected, 11f) else null
                    setPadding(dp(4), 0, dp(4), 0)
                }
            }
            labels.forEachIndexed { index, view ->
                put(view, w = 0, h = dp(36), weight = 1f)
                view.setOnClickListener {
                    if (index == selected) return@setOnClickListener
                    labels.forEachIndexed { i, other ->
                        val on = i == index
                        other.setTextColor(if (on) p.text else p.muted)
                        other.typeface = (if (on) Weight.MEDIUM else Weight.REGULAR).typeface
                        other.background = if (on) rounded(p.segmentSelected, 11f) else null
                    }
                    onSelect(index)
                }
            }
        }

    fun chip(label: String, selected: Boolean, onClick: () -> Unit): TextView =
        text(label, 14f, if (selected) p.onAccent else p.text, Weight.MEDIUM, maxLines = 1).apply {
            gravity = Gravity.CENTER
            background = pressable(if (selected) p.accent else p.chip, 100f)
            setPadding(dp(14), 0, dp(14), 0)
            minHeight = dp(36)
            setOnClickListener { onClick() }
        }

    fun button(
        label: String,
        style: ButtonStyle = ButtonStyle.PRIMARY,
        icon: Int? = null,
        height: Int = 48,
        onClick: () -> Unit,
    ): LinearLayout {
        val (bg, fg) = when (style) {
            ButtonStyle.PRIMARY -> p.accent to p.onAccent
            ButtonStyle.TONAL -> p.accentSoft to p.accentText
            ButtonStyle.NEUTRAL -> p.chip to p.text
            ButtonStyle.TEXT -> null to p.accentText
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            minimumHeight = dp(height)
            setPadding(dp(16), 0, dp(16), 0)
            background = pressable(bg, 16f)
            isClickable = true
            if (icon != null) put(this@Ui.icon(icon, fg, 20), w = dp(20), h = dp(20), end = 8)
            put(text(label, 15f, fg, Weight.MEDIUM, maxLines = 1), w = WRAP)
            setOnClickListener { onClick() }
        }
    }

    fun iconButton(res: Int, description: String, onClick: () -> Unit): View = FrameLayout(context).apply {
        background = pressable(p.chip, 16f)
        contentDescription = description
        isClickable = true
        addView(icon(res, p.text, 22).apply {
            layoutParams = FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
        })
        setOnClickListener { onClick() }
    }

    fun slider(min: Int, max: Int, step: Int, value: Int, onChange: (Int) -> Unit, onDone: (Int) -> Unit): SeekBar =
        SeekBar(context).apply {
            this.max = (max - min) / step
            progress = (value - min) / step
            progressTintList = ColorStateList.valueOf(p.accent)
            progressBackgroundTintList = ColorStateList.valueOf(p.chip)
            thumbTintList = ColorStateList.valueOf(p.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) onChange(min + progress * step)
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = onDone(min + bar.progress * step)
            })
        }

    fun progress(fraction: Float): View = ProgressView(context, fraction, p.accent, p.chip)

    fun emptyState(icon: Int, title: String, hint: String, action: View? = null): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(40), dp(24), dp(40))
            put(badge(icon, p.muted, p.chip, 64), w = dp(64), h = dp(64), bottom = 16)
            put(text(title, 18f, p.text, Weight.BOLD).apply { gravity = Gravity.CENTER })
            put(text(hint, 14f, p.muted).apply { gravity = Gravity.CENTER }, top = 6)
            if (action != null) put(action, w = WRAP, top = 20)
        }

    // ---------- formatting ----------

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("d MMMM", Locale.getDefault())

    fun time(time: Long): String = timeFormat.format(Date(time))

    fun dayTitle(dayStart: Long, now: Long = System.currentTimeMillis()): String {
        val today = Stats.startOfDay(now)
        return when (dayStart) {
            today -> "Сегодня"
            Stats.daysAgo(today, 1) -> "Вчера"
            else -> dateFormat.format(Date(dayStart))
        }
    }

    /** Russian plural form for [n]: 1 день, 2 дня, 5 дней. */
    fun plural(n: Int, one: String, few: String, many: String): String {
        val mod100 = n % 100
        val mod10 = n % 10
        return when {
            mod100 in 11..14 -> many
            mod10 == 1 -> one
            mod10 in 2..4 -> few
            else -> many
        }
    }
}

/** Thin rounded progress bar. */
class ProgressView(context: Context, private val fraction: Float, private val fill: Int, private val track: Int) :
    View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), (8 * resources.displayMetrics.density).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val radius = height / 2f
        paint.color = track
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
        if (fraction > 0f) {
            paint.color = fill
            val right = maxOf(height.toFloat(), width * fraction.coerceIn(0f, 1f))
            canvas.drawRoundRect(0f, 0f, right, height.toFloat(), radius, radius, paint)
        }
    }
}

/** Stacked bars (likes on the bottom, dislikes on top) for the last days. */
class BarChartView(
    context: Context,
    private val days: List<DayBucket>,
    private val p: Palette,
) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val weekdays = SimpleDateFormat("EEEEEE", Locale.getDefault())
    private val dayOfMonth = SimpleDateFormat("d", Locale.getDefault())
    private val rect = RectF()

    init {
        contentDescription = "Лайки и дизлайки по дням: " +
            days.joinToString(", ") { "${dayOfMonth.format(Date(it.dayStart))} — ${it.total}" }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), (176 * density).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        if (days.isEmpty()) return
        val labelHeight = 24 * density
        val topPad = 20 * density
        val chartBottom = height - labelHeight
        val chartHeight = chartBottom - topPad
        val peak = maxOf(days.maxOf { it.total }, 1)
        val slot = width.toFloat() / days.size
        val dense = days.size > 10
        val barWidth = slot * if (dense) 0.62f else 0.5f
        val radius = minOf(barWidth / 2f, 8 * density)

        paint.color = p.stroke
        canvas.drawRect(0f, chartBottom, width.toFloat(), chartBottom + density, paint)

        textPaint.textSize = (if (dense) 10f else 12f) * density
        days.forEachIndexed { index, day ->
            val cx = slot * index + slot / 2
            val left = cx - barWidth / 2
            val right = cx + barWidth / 2
            val total = day.total
            val fullHeight = if (total == 0) 4 * density else maxOf(chartHeight * total / peak, 8 * density)
            val top = chartBottom - fullHeight

            if (total == 0) {
                paint.color = p.chip
                rect.set(left, top, right, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, paint)
            } else {
                val likeHeight = fullHeight * day.likes / total
                // Whole bar in the dislike colour, then the likes drawn over its lower part.
                paint.color = p.muted
                rect.set(left, top, right, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, paint)
                if (day.likes > 0) {
                    paint.color = p.accent
                    rect.set(left, chartBottom - likeHeight, right, chartBottom)
                    canvas.drawRoundRect(rect, radius, radius, paint)
                    if (day.dislikes > 0) {
                        // Square off the top of the likes so the two colours meet in a straight line.
                        rect.set(left, chartBottom - likeHeight, right, minOf(chartBottom, chartBottom - likeHeight + radius))
                        canvas.drawRect(rect, paint)
                    }
                }
                if (!dense) {
                    textPaint.color = p.text
                    canvas.drawText(total.toString(), cx, top - 6 * density, textPaint)
                }
            }

            val showLabel = !dense || index % 5 == days.size % 5 || index == days.size - 1
            if (showLabel) {
                textPaint.color = if (index == days.size - 1) p.text else p.muted
                val label = if (dense) dayOfMonth.format(Date(day.dayStart)) else weekdays.format(Date(day.dayStart))
                canvas.drawText(label, cx, height - 6 * density, textPaint)
            }
        }
    }
}
