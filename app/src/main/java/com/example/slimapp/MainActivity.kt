package com.example.slimapp

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private enum class BaseMode(val radix: Int, val label: String) {
        HEX(16, "16进制"),
        DEC(10, "10进制"),
        OCT(8, "8进制"),
        BIN(2, "2进制")
    }

    private lateinit var etHex: EditText
    private lateinit var etDec: EditText
    private lateinit var etOct: EditText
    private lateinit var etBin: EditText

    private lateinit var cardHex: LinearLayout
    private lateinit var cardDec: LinearLayout
    private lateinit var cardOct: LinearLayout
    private lateinit var cardBin: LinearLayout

    private lateinit var tvStatus: TextView

    private var activeMode: BaseMode = BaseMode.DEC
    private var isUpdating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<TextView>(R.id.tvTitle).text = getString(R.string.app_name)
        tvStatus = findViewById(R.id.tvStatus)

        etHex = findViewById(R.id.etHex)
        etDec = findViewById(R.id.etDec)
        etOct = findViewById(R.id.etOct)
        etBin = findViewById(R.id.etBin)

        cardHex = findViewById(R.id.cardHex)
        cardDec = findViewById(R.id.cardDec)
        cardOct = findViewById(R.id.cardOct)
        cardBin = findViewById(R.id.cardBin)

        setupModeBinding(etHex, cardHex, BaseMode.HEX)
        setupModeBinding(etDec, cardDec, BaseMode.DEC)
        setupModeBinding(etOct, cardOct, BaseMode.OCT)
        setupModeBinding(etBin, cardBin, BaseMode.BIN)

        findViewById<View>(R.id.btnClear).setOnClickListener {
            clearAll()
        }

        findViewById<View>(R.id.btnCopyHex).setOnClickListener {
            copyText("16进制", etHex.text.toString().trim())
        }
        findViewById<View>(R.id.btnCopyDec).setOnClickListener {
            copyText("10进制", etDec.text.toString().trim())
        }
        findViewById<View>(R.id.btnCopyOct).setOnClickListener {
            copyText("8进制", etOct.text.toString().trim())
        }
        findViewById<View>(R.id.btnCopyBin).setOnClickListener {
            copyText("2进制", etBin.text.toString().replace(" ", "").trim())
        }

        highlightActiveCard(BaseMode.DEC)
    }

    private fun setupModeBinding(editText: EditText, card: LinearLayout, mode: BaseMode) {
        val focusListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                activeMode = mode
                highlightActiveCard(mode)
            }
        }
        editText.onFocusChangeListener = focusListener

        card.setOnClickListener {
            activeMode = mode
            highlightActiveCard(mode)
            editText.requestFocus()
        }

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable?) {
                if (isUpdating) return
                activeMode = mode
                highlightActiveCard(mode)
                handleInput(mode, s?.toString().orEmpty())
            }
        })
    }

    private fun highlightActiveCard(mode: BaseMode) {
        val pairs = listOf(
            BaseMode.HEX to cardHex,
            BaseMode.DEC to cardDec,
            BaseMode.OCT to cardOct,
            BaseMode.BIN to cardBin
        )
        for ((m, card) in pairs) {
            val isSelected = (m == mode)
            val strokeColor = if (isSelected) Color.parseColor("#38BDF8") else Color.parseColor("#334155")
            val bgColor = if (isSelected) Color.parseColor("#1E293B") else Color.parseColor("#162033")
            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f
                setColor(bgColor)
                setStroke(if (isSelected) 4 else 2, strokeColor)
            }
            card.background = drawable
        }
    }

    private fun handleInput(sourceMode: BaseMode, rawInput: String) {
        val cleaned = normalizeRawInput(sourceMode, rawInput)
        if (cleaned.isEmpty()) {
            isUpdating = true
            setAllFields("", "", "", "", except = sourceMode)
            isUpdating = false
            setStatus("已清空（当前主输入：${sourceMode.label}）", "#94A3B8")
            return
        }

        val filtered = filterByRadix(sourceMode, cleaned)
        if (filtered.isEmpty()) {
            isUpdating = true
            setAllFields("", "", "", "", except = sourceMode)
            isUpdating = false
            setStatus("${sourceMode.label}中无有效字符", "#FBBF24")
            return
        }

        val parsed = try {
            java.lang.Long.parseUnsignedLong(filtered, sourceMode.radix)
        } catch (_: NumberFormatException) {
            setStatus("数值超出无符号 64 位范围或格式无效", "#F87171")
            return
        }

        val hexStr = java.lang.Long.toUnsignedString(parsed, 16).uppercase()
        val decStr = java.lang.Long.toUnsignedString(parsed, 10)
        val octStr = java.lang.Long.toUnsignedString(parsed, 8)
        val binRaw = java.lang.Long.toUnsignedString(parsed, 2)
        val binGrouped = groupBinary(binRaw)

        isUpdating = true
        if (sourceMode != BaseMode.HEX && etHex.text.toString() != hexStr) {
            etHex.setText(hexStr)
        }
        if (sourceMode != BaseMode.DEC && etDec.text.toString() != decStr) {
            etDec.setText(decStr)
        }
        if (sourceMode != BaseMode.OCT && etOct.text.toString() != octStr) {
            etOct.setText(octStr)
        }
        if (sourceMode != BaseMode.BIN && etBin.text.toString() != binGrouped) {
            etBin.setText(binGrouped)
        }
        if (sourceMode == BaseMode.HEX && rawInput != hexStr) {
            etHex.setText(hexStr)
            etHex.setSelection(etHex.text.length)
        } else if (sourceMode == BaseMode.BIN && rawInput != binGrouped) {
            etBin.setText(binGrouped)
            etBin.setSelection(etBin.text.length)
        } else if (sourceMode != BaseMode.HEX && sourceMode != BaseMode.BIN && rawInput != filtered) {
            val targetEdit = when (sourceMode) {
                BaseMode.DEC -> etDec
                BaseMode.OCT -> etOct
                else -> etDec
            }
            targetEdit.setText(filtered)
            targetEdit.setSelection(targetEdit.text.length)
        }
        isUpdating = false

        setStatus("当前以 ${sourceMode.label} 为准 · 无符号 64 位整数", "#4ADE80")
    }

    private fun normalizeRawInput(mode: BaseMode, raw: String): String {
        var s = raw.trim().replace(" ", "").replace("_", "")
        when (mode) {
            BaseMode.HEX -> {
                if (s.startsWith("0x", ignoreCase = true)) {
                    s = s.substring(2)
                }
            }
            BaseMode.BIN -> {
                if (s.startsWith("0b", ignoreCase = true)) {
                    s = s.substring(2)
                }
            }
            BaseMode.OCT -> {
                if (s.startsWith("0o", ignoreCase = true)) {
                    s = s.substring(2)
                }
            }
            BaseMode.DEC -> Unit
        }
        return s
    }

    private fun filterByRadix(mode: BaseMode, input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            val upper = ch.uppercaseChar()
            val valid = when (mode) {
                BaseMode.BIN -> upper == '0' || upper == '1'
                BaseMode.OCT -> upper in '0'..'7'
                BaseMode.DEC -> upper in '0'..'9'
                BaseMode.HEX -> (upper in '0'..'9') || (upper in 'A'..'F')
            }
            if (valid) {
                sb.append(upper)
            }
        }
        return sb.toString()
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

    private fun setAllFields(hex: String, dec: String, oct: String, bin: String, except: BaseMode) {
        if (except != BaseMode.HEX) etHex.setText(hex)
        if (except != BaseMode.DEC) etDec.setText(dec)
        if (except != BaseMode.OCT) etOct.setText(oct)
        if (except != BaseMode.BIN) etBin.setText(bin)
    }

    private fun clearAll() {
        isUpdating = true
        etHex.setText("")
        etDec.setText("")
        etOct.setText("")
        etBin.setText("")
        isUpdating = false
        setStatus("已全部清空", "#94A3B8")
    }

    private fun copyText(label: String, value: String) {
        if (value.isEmpty()) {
            Toast.makeText(this, "$label 内容为空", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(this, "已复制 $label：$value", Toast.LENGTH_SHORT).show()
    }

    private fun setStatus(msg: String, colorHex: String) {
        tvStatus.text = msg
        tvStatus.setTextColor(Color.parseColor(colorHex))
    }
}
