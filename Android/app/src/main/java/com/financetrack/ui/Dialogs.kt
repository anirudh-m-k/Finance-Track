package com.financetrack.ui

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financetrack.ui.theme.FT
import java.time.LocalDate

/** Standard form sheet used by every create/edit flow. */
@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String = "Save",
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    busy: Boolean = false,
    destructiveLabel: String? = null,
    onDestructive: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (destructiveLabel != null && onDestructive != null) {
                        TextButton(onClick = onDestructive) {
                            Text(destructiveLabel, color = FT.Red, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Spacer(Modifier)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
                        PrimaryButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            loading = busy,
                            modifier = Modifier.height(44.dp).fillMaxWidth(0.45f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    tone: Color = FT.Red,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(22.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(onClick = onConfirm) { Text(confirmLabel, color = tone) }
                }
            }
        }
    }
}

/** Amount + optional account + note — used by contribute / deposit / withdraw. */
@Composable
fun AmountDialog(
    title: String,
    subtitle: String?,
    accounts: List<com.financetrack.data.Account>,
    confirmLabel: String,
    showAccountPicker: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, accountId: Int?, notes: String?) -> Unit,
    busy: Boolean = false,
) {
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var account by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.financetrack.data.Account?>(null)
    }
    val parsed = amount.toDoubleOrNull()
    val valid = parsed != null && parsed > 0

    FormDialog(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = confirmLabel,
        confirmEnabled = valid,
        busy = busy,
        onConfirm = {
            if (valid) onConfirm(parsed!!, account?.id, notes.ifBlank { null })
        },
    ) {
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FinanceField(
            amount,
            { amount = it.filter { c -> c.isDigit() || c == '.' } },
            "Amount",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        if (showAccountPicker && accounts.isNotEmpty()) {
            PickerField(
                label = "Account (optional)",
                options = listOf(null) + accounts,
                selected = account,
                optionLabel = { it?.let { a -> "${a.name} · ${Fmt.money(a.balance)}" } ?: "Don't link an account" },
                onSelect = { account = it },
            )
        }
        FinanceField(notes, { notes = it }, "Note (optional)")
    }
}

fun showDatePicker(context: Context, initialIso: String, onPick: (String) -> Unit) {
    val initial = runCatching { LocalDate.parse(initialIso) }.getOrDefault(LocalDate.now())
    DatePickerDialog(
        context,
        { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d).toString()) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    ).show()
}

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clickable { showDatePicker(context, value, onChange) },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(Fmt.prettyDate(value), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
