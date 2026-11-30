package com.example.slimapp

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private enum class BaseMode(val radix: Int, val tag: String) {
        HEX(16, "HEX 16"),
        DEC(10, "DEC 10"),
        OCT(8, "OCT 08"),
        BIN(2, "BIN 02")
    }

    private lateinit var etExpr: EditText
    private lateinit var tvBaseBadge: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvResHex: TextView
    private lateinit var tvResDec: TextView
    private lateinit var tvResOct: TextView
    private lateinit var tvResBin: TextView

    private lateinit var tabHex: TextView
    private lateinit var tabDec: TextView
    private lateinit var tabOct: TextView
    private lateinit var tabBin: TextView

    private var currentBase: BaseMode = BaseMode.DEC
    private var isInternalEdit = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<TextView>(R.id.tvTitle).text = getString(R.string.app_name)
        tvBaseBadge = findViewById(R.id.tvBaseBadge)
        tvStatus = findViewById(R.id.tvStatus)
        etExpr = findViewById(R.id.etExpr)

        tvResHex = findViewById(R.id.tvResHex)
        tvResDec = findViewById(R.id.tvResDec)
        tvResOct = findViewById(R.id.tvResOct)
        tvResBin = findViewById(R.id.tvResBin)

        tabHex = findViewById(R.id.tabHex)
        tabDec = findViewById(R.id.tabDec)
        tabOct = findViewById(R.id.tabOct)
        tabBin = findViewById(R.id.tabBin)

        tabHex.setOnClickListener { switchBase(BaseMode.HEX) }
        tabDec.setOnClickListener { switchBase(BaseMode.DEC) }
        tabOct.setOnClickListener { switchBase(BaseMode.OCT) }
        tabBin.setOnClickListener { switchBase(BaseMode.BIN) }

        bindKeypad()

        findViewById<View>(R.id.btnCopyHex).setOnClickListener { copyResult("16进制", tvResHex.text.toString()) }
        findViewById<View>(R.id.btnCopyDec).setOnClickListener { copyResult("10进制", tvResDec.text.toString()) }
        findViewById<View>(R.id.btnCopyOct).setOnClickListener { copyResult("8进制", tvResOct.text.toString()) }
        findViewById<View>(R.id.btnCopyBin).setOnClickListener {
            copyResult("2进制", tvResBin.text.toString().replace(" ", ""))
        }

        etExpr.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (isInternalEdit) return
                val raw = s?.toString().orEmpty()
                if (raw.isBlank()) {
                    renderZero("就绪（${currentBase.tag}）", "#94A3B8")
                }
            }
        })

        switchBase(BaseMode.DEC)
        renderZero("输入算式后点 = 计算", "#94A3B8")
    }

    private fun switchBase(mode: BaseMode) {
        currentBase = mode
        tvBaseBadge.text = "输入: ${mode.tag}"

        val tabs = listOf(
            BaseMode.HEX to tabHex,
            BaseMode.DEC to tabDec,
            BaseMode.OCT to tabOct,
            BaseMode.BIN to tabBin
        )
        for ((m, view) in tabs) {
            if (m == mode) {
                view.setBackgroundColor(Color.parseColor("#0284C7"))
                view.setTextColor(Color.WHITE)
            } else {
                view.setBackgroundColor(Color.parseColor("#1E293B"))
                view.setTextColor(
                    when (m) {
                        BaseMode.HEX -> Color.parseColor("#38BDF8")
                        BaseMode.DEC -> Color.parseColor("#4ADE80")
                        BaseMode.OCT -> Color.parseColor("#FBBF24")
                        BaseMode.BIN -> Color.parseColor("#C084FC")
                    }
                )
            }
        }
        updateDigitKeyAvailability()
    }

    private fun updateDigitKeyAvailability() {
        val hexKeys = listOf(R.id.keyA, R.id.keyB, R.id.keyC, R.id.keyD, R.id.keyE, R.id.keyF)
        val octKeys = listOf(R.id.key8, R.id.key9)
        val binKeys = listOf(R.id.key2, R.id.key3, R.id.key4, R.id.key5, R.id.key6, R.id.key7)

        for (id in hexKeys) {
            setKeyEnabled(findViewById(id), currentBase == BaseMode.HEX)
        }
        for (id in octKeys) {
            setKeyEnabled(findViewById(id), currentBase == BaseMode.HEX || currentBase == BaseMode.DEC)
        }
        for (id in binKeys) {
            setKeyEnabled(findViewById(id), currentBase != BaseMode.BIN)
        }
    }

    private fun setKeyEnabled(v: TextView, enabled: Boolean) {
        v.isEnabled = enabled
        v.alpha = if (enabled) 1.0f else 0.32f
    }

    private fun bindKeypad() {
        val inserts = mapOf(
            R.id.key0 to "0", R.id.key1 to "1", R.id.key2 to "2", R.id.key3 to "3",
            R.id.key4 to "4", R.id.key5 to "5", R.id.key6 to "6", R.id.key7 to "7",
            R.id.key8 to "8", R.id.key9 to "9",
            R.id.keyA to "A", R.id.keyB to "B", R.id.keyC to "C",
            R.id.keyD to "D", R.id.keyE to "E", R.id.keyF to "F",
            R.id.keyPlus to " + ", R.id.keyMinus to " - ",
            R.id.keyMul to " * ", R.id.keyDiv to " / ",
            R.id.keyAnd to " & ", R.id.keyOr to " | ", R.id.keyXor to " ^ ",
            R.id.keyShl to " << ", R.id.keyShr to " >> ",
            R.id.keyLparen to "(", R.id.keyRparen to ")",
            R.id.keySpace to " "
        )
        for ((id, text) in inserts) {
            findViewById<View>(id).setOnClickListener { insertText(text) }
        }

        findViewById<View>(R.id.keyClear).setOnClickListener {
            isInternalEdit = true
            etExpr.setText("")
            isInternalEdit = false
            renderZero("已清空", "#94A3B8")
        }

        findViewById<View>(R.id.keyBack).setOnClickListener {
            val start = etExpr.selectionStart.coerceAtLeast(0)
            val end = etExpr.selectionEnd.coerceAtLeast(0)
            val editable = etExpr.text ?: return@setOnClickListener
            isInternalEdit = true
            if (start != end) {
                editable.delete(minOf(start, end), maxOf(start, end))
            } else if (start > 0) {
                editable.delete(start - 1, start)
            }
            isInternalEdit = false
            if (editable.isEmpty()) {
                renderZero("已清空", "#94A3B8")
            }
        }

        findViewById<View>(R.id.keyEq).setOnClickListener {
            evaluateCurrentExpression()
        }
    }

    private fun insertText(token: String) {
        val editable = etExpr.text ?: return
        val start = etExpr.selectionStart.let { if (it < 0) editable.length else it }
        val end = etExpr.selectionEnd.let { if (it < 0) editable.length else it }
        isInternalEdit = true
        editable.replace(minOf(start, end), maxOf(start, end), token)
        isInternalEdit = false
        etExpr.requestFocus()
    }

    private fun evaluateCurrentExpression() {
        val expr = etExpr.text?.toString().orEmpty().trim()
        if (expr.isEmpty()) {
            renderZero("请输入算式", "#FBBF24")
            return
        }
        try {
            val value = ExpressionEvaluator(expr, currentBase.radix).evaluate()
            tvResHex.text = java.lang.Long.toUnsignedString(value, 16).uppercase()
            tvResDec.text = java.lang.Long.toUnsignedString(value, 10)
            tvResOct.text = java.lang.Long.toUnsignedString(value, 8)
            tvResBin.text = groupBinary(java.lang.Long.toUnsignedString(value, 2))
            setStatus("计算成功（默认数字按 ${currentBase.tag} 解析）", "#4ADE80")
        } catch (e: IllegalArgumentException) {
            setStatus(e.message ?: "算式格式错误", "#F87171")
        } catch (e: ArithmeticException) {
            setStatus(e.message ?: "算术运算错误", "#F87171")
        }
    }

    private fun renderZero(statusText: String, colorHex: String) {
        tvResHex.text = "0"
        tvResDec.text = "0"
        tvResOct.text = "0"
        tvResBin.text = "0"
        setStatus(statusText, colorHex)
    }

    private fun setStatus(msg: String, colorHex: String) {
        tvStatus.text = msg
        tvStatus.setTextColor(Color.parseColor(colorHex))
    }

    private fun copyResult(label: String, value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(this, "已复制 $label：$value", Toast.LENGTH_SHORT).show()
    }

    private fun groupBinary(bin: String): String {
        if (bin.length <= 4) return bin
        val rev = bin.reversed()
        val parts = ArrayList<String>((rev.length + 3) / 4)
        var i = 0
        while (i < rev.length) {
            val end = minOf(i + 4, rev.length)
            parts.add(rev.substring(i, end))
            i += 4
        }
        return parts.joinToString(" ").reversed()
    }

    private class ExpressionEvaluator(
        private val input: String,
        private val defaultRadix: Int
    ) {
        private var pos = 0

        fun evaluate(): Long {
            val result = parseBitOr()
            skipWhitespace()
            if (pos < input.length) {
                throw IllegalArgumentException("无法识别字符 '${input[pos]}'")
            }
            return result
        }

        private fun parseBitOr(): Long {
            var left = parseBitXor()
            while (match("|")) {
                left = left or parseBitXor()
            }
            return left
        }

        private fun parseBitXor(): Long {
            var left = parseBitAnd()
            while (match("^")) {
                left = left xor parseBitAnd()
            }
            return left
        }

        private fun parseBitAnd(): Long {
            var left = parseShift()
            while (match("&")) {
                left = left and parseShift()
            }
            return left
        }

        private fun parseShift(): Long {
            var left = parseAdditive()
            while (true) {
                when {
                    match("<<") -> {
                        val shift = parseAdditive().toInt() and 63
                        left = left shl shift
                    }
                    match(">>") -> {
                        val shift = parseAdditive().toInt() and 63
                        left = left ushr shift
                    }
                    else -> return left
                }
            }
        }

        private fun parseAdditive(): Long {
            var left = parseMultiplicative()
            while (true) {
                when {
                    match("+") -> left += parseMultiplicative()
                    match("-") -> left -= parseMultiplicative()
                    else -> return left
                }
            }
        }

        private fun parseMultiplicative(): Long {
            var left = parseUnary()
            while (true) {
                when {
                    match("*") -> left *= parseUnary()
                    match("/") -> {
                        val divisor = parseUnary()
                        if (divisor == 0L) throw ArithmeticException("除数不能为 0")
                        left /= divisor
                    }
                    else -> return left
                }
            }
        }

        private fun parseUnary(): Long {
            skipWhitespace()
            if (match("+")) return parseUnary()
            if (match("-")) return -parseUnary()
            if (match("~")) return parseUnary().inv()
            return parsePrimary()
        }

        private fun parsePrimary(): Long {
            skipWhitespace()
            if (match("(")) {
                val inner = parseBitOr()
                if (!match(")")) {
                    throw IllegalArgumentException("缺少右括号 ')'")
                }
                return inner
            }
            return parseNumberLiteral()
        }

        private fun parseNumberLiteral(): Long {
            skipWhitespace()
            if (pos >= input.length) {
                throw IllegalArgumentException("算式不完整")
            }
            val start = pos
            var radix = defaultRadix
            if (pos + 1 < input.length && input[pos] == '0') {
                val prefix = input[pos + 1].lowercaseChar()
                when (prefix) {
                    'x' -> {
                        radix = 16
                        pos += 2
                    }
                    'b' -> {
                        radix = 2
                        pos += 2
                    }
                    'o' -> {
                        radix = 8
                        pos += 2
                    }
                }
            }

            val tokenStart = pos
            while (pos < input.length) {
                val c = input[pos]
                if (c.isLetterOrDigit() || c == '_') {
                    pos++
                } else {
                    break
                }
            }

            val rawDigits = input.substring(tokenStart, pos).replace("_", "")
            if (rawDigits.isEmpty()) {
                throw IllegalArgumentException("位置 $start 缺少有效数字")
            }
            return try {
                java.lang.Long.parseUnsignedLong(rawDigits, radix)
            } catch (_: NumberFormatException) {
                throw IllegalArgumentException("数字 '$rawDigits' 在 ${radix} 进制下无效或溢出")
            }
        }

        private fun match(op: String): Boolean {
            skipWhitespace()
            if (input.startsWith(op, pos)) {
                if ((op == "&" || op == "|") && input.startsWith(op + op, pos)) {
                    return false
                }
                pos += op.length
                return true
            }
            return false
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
