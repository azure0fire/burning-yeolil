package com.azure0fire.yeolil

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    companion object {
        const val EXTRA_FOCUS_ADD = "focus_add"
        private const val GROUND = 0xFF1A0F0A.toInt()
        private const val BOX = 0xFF2A170D.toInt()
        private const val LINE = 0xFF4A2A1A.toInt()
        private const val INK = 0xFFFFF3E8.toInt()
        private const val SOFT = 0xFFCDB2A0.toInt()
        private const val FLAME = 0xFFFF6A1A.toInt()
        private const val EMBER = 0xFFFFC23D.toInt()
        private const val ON_FLAME = 0xFF1A0A03.toInt()
    }

    private lateinit var flame: FlameView
    private lateinit var nowLabel: TextView
    private lateinit var nowText: TextView
    private lateinit var doneBtn: TextView
    private lateinit var input: EditText
    private lateinit var undoBtn: TextView
    private lateinit var listTitle: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var todayText: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, r: Int, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat()
        if (stroke > 0) setStroke(dp(stroke), strokeColor)
    }
    private fun label(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun lp(w: Int, h: Int, weight: Float = 0f, top: Int = 0, start: Int = 0) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top); marginStart = dp(start) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(GROUND) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(24)) }
        scroll.addView(col)
        scroll.setOnApplyWindowInsetsListener { v, ins ->
            val b = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsets.CONSUMED
        }

        // 머리줄: 이름 + 상단 알림 스위치
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(TextView(this).apply {
            text = SpannableStringBuilder("열일 ").apply {
                val s = length; append("熱一")
                setSpan(ForegroundColorSpan(EMBER), s, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textSize = 20f; setTextColor(INK); typeface = Typeface.DEFAULT_BOLD
        }, lp(0, WRAP, 1f))
        head.addView(Switch(this).apply {
            text = "상단 알림"; textSize = 14f; setTextColor(SOFT)
            isChecked = Store.notifyOn(this@MainActivity)
            setOnCheckedChangeListener { _, on ->
                Store.setNotify(this@MainActivity, on)
                if (on) askNotify()
                Sync.all(this@MainActivity)
            }
        }, lp(WRAP, WRAP))
        col.addView(head)

        // 지금 이거 카드
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = round(BOX, 24); setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        flame = FlameView(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        top.addView(flame, lp(dp(68), dp(92)))
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        nowLabel = label("지금 이거", 15f, SOFT)
        nowText = label("", 30f, INK, true).apply { maxLines = 4; ellipsize = TextUtils.TruncateAt.END; setLineSpacing(0f, 1.1f) }
        words.addView(nowLabel)
        words.addView(nowText, lp(MATCH, WRAP, top = 4))
        top.addView(words, lp(0, WRAP, 1f, start = 14))
        card.addView(top)
        doneBtn = label("끝! 불 끄기", 18f, ON_FLAME, true).apply {
            gravity = Gravity.CENTER; background = round(FLAME, 99)
            setOnClickListener { onDone() }
        }
        card.addView(doneBtn, lp(MATCH, dp(56), top = 18))
        col.addView(card, lp(MATCH, WRAP, top = 16))

        // 적기
        val inputRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        input = EditText(this).apply {
            hint = "까먹기 전에 적기"; setHintTextColor(SOFT); setTextColor(INK); textSize = 17f
            background = round(BOX, 16); setPadding(dp(16), 0, dp(16), 0)
            isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_DONE
            setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_DONE) { addFromInput(); true } else false }
        }
        inputRow.addView(input, lp(0, dp(56), 1f))
        inputRow.addView(label("＋", 26f, ON_FLAME, true).apply {
            gravity = Gravity.CENTER; background = round(FLAME, 16); contentDescription = "할 일 추가"
            setOnClickListener { addFromInput() }
        }, lp(dp(56), dp(56), start = 8))
        col.addView(inputRow, lp(MATCH, WRAP, top = 16))

        undoBtn = label("", 15f, SOFT).apply {
            background = round(Color.TRANSPARENT, 12, 1, LINE); setPadding(dp(14), dp(12), dp(14), dp(12))
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { Store.undo(this@MainActivity); changed() }
        }
        col.addView(undoBtn, lp(MATCH, WRAP, top = 10))

        listTitle = label("", 15f, SOFT)
        col.addView(listTitle, lp(MATCH, WRAP, top = 20))
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(listBox, lp(MATCH, WRAP, top = 4))

        todayText = label("", 15f, SOFT)
        col.addView(todayText, lp(MATCH, WRAP, top = 20))

        setContentView(scroll)
        askNotify()
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Sync.all(this)
    }

    private fun askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && Store.notifyOn(this) && !Notifier.canPost(this)) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun handle(i: Intent?) {
        if (i == null) return
        if (i.action == Intent.ACTION_SEND) {
            i.getStringExtra(Intent.EXTRA_TEXT)?.let { if (add(it)) Toast.makeText(this, "넣었어요", Toast.LENGTH_SHORT).show() }
            i.action = null
        }
        if (i.getBooleanExtra(EXTRA_FOCUS_ADD, false)) {
            i.removeExtra(EXTRA_FOCUS_ADD)
            focusInput()
        }
    }

    private fun focusInput() {
        input.requestFocus()
        input.postDelayed({
            getSystemService(InputMethodManager::class.java).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }, 250)
    }

    private fun add(text: String): Boolean {
        if (Store.isFull(this)) { Toast.makeText(this, "가득 찼어요 (100개)", Toast.LENGTH_SHORT).show(); return false }
        val ok = Store.add(this, text)
        if (ok) changed()
        return ok
    }

    private fun addFromInput() {
        if (add(input.text.toString())) input.setText("")
    }

    private fun onDone() {
        if (Store.tasks(this).isEmpty()) { focusInput(); return }
        flame.flare()
        doneBtn.isEnabled = false
        nowText.animate().alpha(0f).translationY(-dp(12).toFloat()).setDuration(160).withEndAction {
            Store.burnFirst(this)
            changed()
            nowText.translationY = dp(12).toFloat()
            nowText.animate().alpha(1f).translationY(0f).setDuration(220).start()
            doneBtn.isEnabled = true
        }.start()
    }

    private fun changed() {
        Sync.all(this)
        refresh()
    }

    private fun refresh() {
        val tasks = Store.tasks(this)
        val first = tasks.firstOrNull()
        flame.level = if (first == null) 0f else (0.3f + tasks.size * 0.1f).coerceAtMost(1f)
        nowLabel.text = if (first == null) "할 일 없음" else "지금 이거"
        nowText.text = first?.text ?: "다 태웠다"
        doneBtn.text = if (first == null) "＋ 할 일 적기" else "끝! 불 끄기"

        val undo = Store.undoText(this)
        undoBtn.visibility = if (undo == null) View.GONE else View.VISIBLE
        undoBtn.text = "↶ 되돌리기 · ${undo ?: ""}"

        val rest = tasks.drop(1)
        listTitle.text = if (rest.isEmpty()) "다음 할 일 없음" else "다음 ${rest.size}개"
        listBox.removeAllViews()
        rest.forEachIndexed { i, t -> listBox.addView(row(t, i > 0)) }

        val n = Store.burnedAll(this)
        todayText.text = SpannableStringBuilder("태운 것 ${n}개  ").apply {
            val s = length; append("●".repeat(n.coerceAtMost(20)))
            setSpan(ForegroundColorSpan(EMBER), s, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun row(t: Task, divider: Boolean): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (divider) wrap.addView(View(this).apply { setBackgroundColor(LINE) }, lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; minimumHeight = dp(56) }
        val ringBox = FrameLayout(this).apply {
            contentDescription = "끝내기, ${t.text}"
            setOnClickListener { Store.burn(this@MainActivity, t.id); flame.flare(); changed() }
        }
        ringBox.addView(View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(dp(2), FLAME) }
        }, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        r.addView(ringBox, lp(dp(48), dp(48)))
        r.addView(label(t.text, 17f, INK).apply {
            setPadding(0, dp(12), 0, dp(12))
            contentDescription = "${t.text}, 지금 이거로 올리기"
            setOnClickListener { Store.toTop(this@MainActivity, t.id); flame.flare(); changed() }
        }, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f, start = 6))
        wrap.addView(r)
        return wrap
    }
}
