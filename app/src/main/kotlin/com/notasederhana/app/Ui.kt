package com.notasederhana.app

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Filter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Pal {
    val bg = Color.parseColor("#F4F6F7")
    val surface = Color.WHITE
    val fg = Color.parseColor("#14202B")
    val muted = Color.parseColor("#5B6B78")
    val line = Color.parseColor("#DDE3E8")
    val accent = Color.parseColor("#0F6B63")
    val danger = Color.parseColor("#B42318")
    val warn = Color.parseColor("#B45309")
    val good = Color.parseColor("#1A7F4B")
}

/** Font aplikasi: Plus Jakarta Sans (tampilan) dan JetBrains Mono (nota). Berkas ada di assets/fonts. */
object Fonts {
    private val cache = HashMap<String, Typeface>()

    private fun load(ctx: Context, file: String, fallback: Typeface): Typeface =
        cache.getOrPut(file) {
            try {
                Typeface.createFromAsset(ctx.applicationContext.assets, "fonts/$file")
            } catch (e: Exception) {
                fallback
            }
        }

    fun body(ctx: Context): Typeface = load(ctx, "PlusJakartaSans_500Medium.ttf", Typeface.DEFAULT)
    fun bold(ctx: Context): Typeface = load(ctx, "PlusJakartaSans_700Bold.ttf", Typeface.DEFAULT_BOLD)
    fun heavy(ctx: Context): Typeface = load(ctx, "PlusJakartaSans_800ExtraBold.ttf", Typeface.DEFAULT_BOLD)
    fun mono(ctx: Context): Typeface = load(ctx, "JetBrainsMono_500Medium.ttf", Typeface.MONOSPACE)
    fun monoBold(ctx: Context): Typeface =
        load(ctx, "JetBrainsMono_700Bold.ttf", Typeface.create(Typeface.MONOSPACE, Typeface.BOLD))

    /** Terapkan font ke semua teks dalam sebuah tampilan (untuk dialog bawaan sistem). */
    fun applyTree(v: View, ctx: Context) {
        if (v is TextView) {
            val big = v.textSize >= 19f * ctx.resources.displayMetrics.scaledDensity
            v.typeface = if (v is Button || big) bold(ctx) else body(ctx)
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) applyTree(v.getChildAt(i), ctx)
        }
    }
}

/** Adapter daftar/spinner dengan font aplikasi. */
class StyledAdapter(
    ctx: Context,
    items: List<String>,
    layout: Int = android.R.layout.simple_list_item_1
) : ArrayAdapter<String>(ctx, layout, items) {
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getView(position, convertView, parent)
        Fonts.applyTree(v, context)
        return v
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getDropDownView(position, convertView, parent)
        Fonts.applyTree(v, context)
        return v
    }
}

fun AlertDialog.Builder.showStyled(): AlertDialog {
    val d = show()
    d.window?.decorView?.let { Fonts.applyTree(it, context) }
    return d
}

private val ID = Locale("id", "ID")

fun num(n: Long): String = NumberFormat.getInstance(ID).format(n)
fun rp(n: Long): String = "Rp " + num(n)
fun fmtDate(ms: Long): String = SimpleDateFormat("dd MMM yyyy HH:mm", ID).format(Date(ms))
fun fmtDay(ms: Long): String = SimpleDateFormat("EEEE, d MMMM yyyy", ID).format(Date(ms))
fun fmtMonth(ms: Long): String = SimpleDateFormat("MMMM yyyy", ID).format(Date(ms))
fun fmtDateShort(ms: Long): String = SimpleDateFormat("dd/MM/yyyy", ID).format(Date(ms))
fun dayKey(ms: Long): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(ms))

fun digits(s: CharSequence?): Long {
    val d = (s ?: "").toString().filter { it.isDigit() }
    return if (d.isEmpty()) 0L else d.take(15).toLong()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

fun Context.toast(msg: String) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}

fun Context.confirm(msg: String, okLabel: String, action: () -> Unit) {
    AlertDialog.Builder(this)
        .setMessage(msg)
        .setPositiveButton(okLabel) { _, _ -> action() }
        .setNegativeButton("Batal", null)
        .showStyled()
}

fun lp(w: Int, h: Int, weight: Float = 0f): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(w, h, weight)

val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.vbox(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
fun Context.hbox(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
}

fun Context.tv(
    text: String,
    size: Float = 14f,
    bold: Boolean = false,
    color: Int = Pal.fg
): TextView = TextView(this).apply {
    this.text = text
    textSize = size
    setTextColor(color)
    typeface = if (bold && size >= 20f) Fonts.heavy(this@tv) else if (bold) Fonts.bold(this@tv) else Fonts.body(this@tv)
}

fun Context.roundBg(fill: Int, stroke: Int = 0, radiusDp: Int = 10): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
    }

fun Context.card(): LinearLayout = vbox().apply {
    background = roundBg(Pal.surface, Pal.line)
    setPadding(dp(14), dp(12), dp(14), dp(12))
}

fun Context.btn(text: String, primary: Boolean = false, danger: Boolean = false, onClick: () -> Unit): Button =
    Button(this).apply {
        this.text = text
        isAllCaps = false
        typeface = Fonts.bold(this@btn)
        textSize = 15f
        stateListAnimator = null
        minHeight = dp(46)
        minimumHeight = dp(46)
        setPadding(dp(14), 0, dp(14), 0)
        when {
            primary -> {
                background = roundBg(Pal.accent)
                setTextColor(Color.WHITE)
            }
            danger -> {
                background = roundBg(Pal.surface, Pal.danger)
                setTextColor(Pal.danger)
            }
            else -> {
                background = roundBg(Pal.surface, Pal.line)
                setTextColor(Pal.fg)
            }
        }
        setOnClickListener { onClick() }
    }

fun Context.edit(
    hint: String,
    text: String = "",
    numeric: Boolean = false,
    multiline: Boolean = false,
    phone: Boolean = false
): EditText = EditText(this).apply {
    this.hint = hint
    setText(text)
    typeface = Fonts.body(this@edit)
    textSize = 16f
    setTextColor(Pal.fg)
    setHintTextColor(Pal.muted)
    background = roundBg(Pal.surface, Pal.line)
    setPadding(dp(12), dp(10), dp(12), dp(10))
    inputType = when {
        numeric -> InputType.TYPE_CLASS_NUMBER
        phone -> InputType.TYPE_CLASS_PHONE
        multiline -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
    }
    if (multiline) {
        minLines = 2
        gravity = Gravity.TOP
    }
}

/** Kolom teks dengan saran otomatis dari data yang pernah diketik. */
fun Context.autoEdit(
    hint: String,
    multiline: Boolean = false,
    phone: Boolean = false
): AutoCompleteTextView = AutoCompleteTextView(this).apply {
    this.hint = hint
    typeface = Fonts.body(this@autoEdit)
    textSize = 16f
    setTextColor(Pal.fg)
    setHintTextColor(Pal.muted)
    background = roundBg(Pal.surface, Pal.line)
    setPadding(dp(12), dp(10), dp(12), dp(10))
    inputType = when {
        phone -> InputType.TYPE_CLASS_PHONE
        multiline -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
    }
    if (multiline) {
        minLines = 2
        gravity = Gravity.TOP
    }
    threshold = 1
    dropDownHeight = WRAP
    setDropDownBackgroundDrawable(roundBg(Pal.surface, Pal.line))
}

/** Adapter saran yang cocok bila teks muncul di bagian mana pun, bukan hanya awalan. */
class SubstringAdapter(ctx: Context) : ArrayAdapter<String>(ctx, android.R.layout.simple_dropdown_item_1line) {
    private val all = ArrayList<String>()

    fun setItems(items: List<String>) {
        all.clear()
        all.addAll(items)
    }

    private val substringFilter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val q = constraint?.toString()?.trim()?.lowercase().orEmpty()
            val out = if (q.isEmpty()) all.take(8) else all.filter { it.lowercase().contains(q) }.take(8)
            return FilterResults().apply {
                values = out
                count = out.size
            }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            clear()
            addAll(results?.values as? List<String> ?: emptyList())
            notifyDataSetChanged()
        }
    }

    override fun getFilter(): Filter = substringFilter

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getView(position, convertView, parent)
        Fonts.applyTree(v, context)
        return v
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getDropDownView(position, convertView, parent)
        Fonts.applyTree(v, context)
        return v
    }
}

fun <T : View> T.margin(l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0): T {
    val c = context
    val p = (layoutParams as? LinearLayout.LayoutParams) ?: lp(MATCH, WRAP)
    p.setMargins(c.dp(l), c.dp(t), c.dp(r), c.dp(b))
    layoutParams = p
    return this
}

fun EditText.moneyFormat(onChange: () -> Unit = {}) {
    addTextChangedListener(object : TextWatcher {
        private var busy = false
        override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
        override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (busy) return
            busy = true
            val raw = s?.toString() ?: ""
            val formatted = if (raw.none { it.isDigit() }) "" else num(digits(raw))
            if (formatted != raw) {
                setText(formatted)
                setSelection(formatted.length)
            }
            busy = false
            onChange()
        }
    })
}

fun EditText.onTextChange(f: (String) -> Unit) {
    addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
        override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) {
            f(s?.toString() ?: "")
        }
    })
}
