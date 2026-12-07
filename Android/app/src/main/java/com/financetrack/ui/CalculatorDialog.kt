package com.financetrack.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.financetrack.ui.theme.FT
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Small, safe arithmetic evaluator for the expense calculator. */
object CalculatorExpression {
    fun evaluate(input: String): Double? {
        if (input.isBlank() || input.length > 100) return null
        return runCatching { Parser(input).parse()?.toDouble() }.getOrNull()
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun parse(): BigDecimal? {
            val value = expression() ?: return null
            skip()
            return if (index == text.length) value else null
        }

        private fun expression(): BigDecimal? {
            var value = term() ?: return null
            while (true) {
                skip()
                when {
                    take('+') -> value = value.add(term() ?: return null)
                    take('-') -> value = value.subtract(term() ?: return null)
                    else -> return value
                }
            }
        }

        private fun term(): BigDecimal? {
            var value = factor() ?: return null
            while (true) {
                skip()
                when {
                    take('*') || take('×') -> value = value.multiply(factor() ?: return null)
                    take('/') || take('÷') -> {
                        val divisor = factor() ?: return null
                        if (divisor.compareTo(BigDecimal.ZERO) == 0) return null
                        value = value.divide(divisor, MathContext(12, RoundingMode.HALF_UP))
                    }
                    else -> return value
                }
            }
        }

        private fun factor(): BigDecimal? {
            skip()
            if (take('(')) {
                val value = expression() ?: return null
                skip()
                return if (take(')')) value else null
            }
            if (take('-')) return factor()?.negate()
            val start = index
            while (index < text.length && (text[index].isDigit() || text[index] == '.')) index++
            if (start == index) return null
            return text.substring(start, index).toBigDecimalOrNull()
        }

        private fun take(char: Char): Boolean {
            skip()
            if (index < text.length && text[index] == char) {
                index++
                return true
            }
            return false
        }

        private fun skip() {
            while (index < text.length && text[index].isWhitespace()) index++
        }
    }
}

private fun expressionForDisplay(value: String) = value
    .replace("*", "×")
    .replace("/", "÷")
    .replace("-", "−")

@Composable
fun CalculatorDialog(
    initial: String,
    onDismiss: () -> Unit,
    onUse: (String) -> Unit,
) {
    var expression by remember { mutableStateOf(initial.filter { it.isDigit() || it in ".+-*/×÷() " }) }
    val result = CalculatorExpression.evaluate(expression)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Amount calculator", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Add multiple amounts before saving: 120 + 45 + 30",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .35f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(
                            expressionForDisplay(expression).ifBlank { "0" },
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            result?.let { Fmt.money(it) } ?: "—",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (result == null) MaterialTheme.colorScheme.onSurfaceVariant else FT.Primary,
                        )
                    }
                }

                val keys = listOf(
                    listOf("7", "8", "9", "÷"),
                    listOf("4", "5", "6", "×"),
                    listOf("1", "2", "3", "−"),
                    listOf("0", ".", "(", ")"),
                    listOf("+", "C", "⌫", "="),
                )
                keys.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when (key) {
                                    "=" -> FT.Primary
                                    "C", "⌫" -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .30f)
                                },
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                TextButton(onClick = {
                                    when (key) {
                                        "C" -> expression = ""
                                        "⌫" -> expression = expression.dropLast(1)
                                        "=" -> result?.let { onUse(trimAmount(it)) }
                                        else -> {
                                            if (expression.length < 80) {
                                                expression += when (key) {
                                                    "×" -> "*"
                                                    "÷" -> "/"
                                                    "−" -> "-"
                                                    else -> key
                                                }
                                            }
                                        }
                                    }
                                }) {
                                    Text(
                                        key,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (key == "=") Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(
                        onClick = { result?.let { onUse(trimAmount(it)) } },
                        enabled = result != null,
                    ) {
                        Text("Use amount", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
