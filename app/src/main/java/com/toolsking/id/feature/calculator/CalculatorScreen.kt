package com.toolsking.id.feature.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/**
 * Token-based evaluator: shunting-yard to RPN, then an RPN walk. Handles
 * + - × ÷ %, parentheses, decimals and unary minus. No eval, no WebView.
 */
private sealed interface Tok {
    data class Num(val value: Double) : Tok
    data class Op(val symbol: Char) : Tok
    data object LParen : Tok
    data object RParen : Tok
}

private fun precedence(c: Char) = when (c) {
    '+', '-' -> 1
    '*', '/', '%' -> 2
    else -> 0
}

private fun tokenize(src: String): List<Tok>? {
    val out = ArrayList<Tok>()
    var i = 0
    while (i < src.length) {
        val c = src[i]
        when {
            c.isWhitespace() -> i++
            c.isDigit() || c == '.' -> {
                val start = i
                while (i < src.length && (src[i].isDigit() || src[i] == '.')) i++
                val num = src.substring(start, i).toDoubleOrNull() ?: return null
                out.add(Tok.Num(num))
            }
            c == '(' -> { out.add(Tok.LParen); i++ }
            c == ')' -> { out.add(Tok.RParen); i++ }
            c == '×' || c == 'x' || c == 'X' -> { out.add(Tok.Op('*')); i++ }
            c == '÷' || c == '/' -> { out.add(Tok.Op('/')); i++ }
            c == '+' || c == '-' || c == '*' || c == '%' -> { out.add(Tok.Op(c)); i++ }
            else -> return null
        }
    }
    return out
}

/** Shunting-yard: infix tokens to RPN, inserting unary minus as 0 - x. */
private fun toRpn(tokens: List<Tok>): List<Tok>? {
    val output = ArrayList<Tok>()
    val ops = ArrayDeque<Char>()
    var prev: Tok? = null
    for (t in tokens) {
        when (t) {
            is Tok.Num -> { output.add(t); prev = t }
            is Tok.Op -> {
                // Unary minus: at the start, after an operator or after '('.
                val unary = t.symbol == '-' && (
                    prev == null || prev is Tok.Op || prev == Tok.LParen
                    )
                if (unary) {
                    output.add(Tok.Num(0.0))
                }
                // Postfix percent: "50%" = 50 / 100. Emitted straight to output.
                if (t.symbol == '%' && (prev is Tok.Num || prev == Tok.RParen)) {
                    output.add(t)
                    prev = t
                    continue
                }
                while (ops.isNotEmpty() && ops.first() != '(' &&
                    precedence(ops.first()) >= precedence(t.symbol)
                ) {
                    output.add(Tok.Op(ops.removeFirst()))
                }
                ops.addFirst(t.symbol)
                prev = t
            }
            Tok.LParen -> { ops.addFirst('('); prev = t }
            Tok.RParen -> {
                while (ops.isNotEmpty() && ops.first() != '(') {
                    output.add(Tok.Op(ops.removeFirst()))
                }
                if (ops.isEmpty()) return null
                ops.removeFirst() // drop '('
                prev = t
            }
        }
    }
    while (ops.isNotEmpty()) {
        if (ops.first() == '(') return null
        output.add(Tok.Op(ops.removeFirst()))
    }
    return output
}

private fun evalRpn(rpn: List<Tok>): Double? {
    val stack = ArrayDeque<Double>()
    for (t in rpn) {
        when (t) {
            is Tok.Num -> stack.addFirst(t.value)
            is Tok.Op -> {
                if (t.symbol == '%') {
                    if (stack.isEmpty()) return null
                    val a = stack.removeFirst()
                    stack.addFirst(a / 100.0)
                    continue
                }
                if (stack.size < 2) return null
                val b = stack.removeFirst()
                val a = stack.removeFirst()
                val r = when (t.symbol) {
                    '+' -> a + b
                    '-' -> a - b
                    '*' -> a * b
                    '/' -> if (b == 0.0) return null else a / b
                    else -> return null
                }
                stack.addFirst(r)
            }
            Tok.LParen, Tok.RParen -> return null
        }
    }
    return if (stack.size == 1) stack.first() else null
}

private fun evaluate(expr: String): Double? =
    tokenize(expr)?.let { toRpn(it) }?.let { evalRpn(it) }

private fun formatResult(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "Error"
    return if (v == v.toLong().toDouble()) {
        v.toLong().toString()
    } else {
        val s = "%.8f".format(v).trimEnd('0').trimEnd('.')
        s
    }
}

@Composable
fun CalculatorScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    fun press(t: String) {
        when (t) {
            "C" -> { expr = ""; result = "" }
            "⌫" -> {
                if (expr.isNotEmpty()) expr = expr.dropLast(1)
                result = ""
            }
            "=" -> {
                result = evaluate(expr)?.let { "= ${formatResult(it)}" } ?: "Error"
            }
            else -> {
                expr += t
                result = ""
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = s.calcTitle,
            eyebrow = s.toolsLabel,
            onBack = onBack,
            backIcon = IconBack
        )

        ScreenColumn(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(0.6f))

            // Display: expression on top, live result beneath.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(InkSoft)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Text(
                    text = expr.ifBlank { "0" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result,
                    style = MaterialTheme.typography.titleLarge,
                    color = Gold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1
                )
            }

            Spacer(Modifier.height(18.dp))

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("(", ")", "0", ".")
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            CalcKey(
                                label = key,
                                onClick = { press(key) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Equals spans the bottom, gold, so the primary action reads as one.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcKey(
                        label = "=",
                        onClick = { press("=") },
                        primary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    val isOp = label in listOf("÷", "×", "-", "+", "%")
    val bg = when {
        primary -> Gold
        isOp -> Gold.copy(alpha = 0.10f)
        else -> InkSoft
    }
    val fg = when {
        primary -> Ink
        isOp -> Gold
        else -> TextPrimary
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                1.dp,
                if (primary) Gold else HairlineStrong,
                RoundedCornerShape(14.dp)
            )
            .clickableNoIndication(onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = fg
        )
    }
}
