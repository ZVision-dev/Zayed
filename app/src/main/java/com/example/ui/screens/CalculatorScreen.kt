package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExpenseCategory
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.MizanMonoLarge
import com.example.ui.theme.MizanMonoMedium
import com.example.util.ArabicFormatters
import kotlin.math.abs

@Composable
fun CalculatorScreen(
    onLogExpense: (title: String, amount: Double, category: ExpenseCategory, note: String) -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateHome)

    var expression by remember { mutableStateOf("0") }
    var splitCount by remember { mutableIntStateOf(1) }
    var includeVat by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var expenseTitle by remember { mutableStateOf("") }

    val rawEvaluated = remember(expression) { evaluateExpression(expression) }
    val withVat = remember(rawEvaluated, includeVat) {
        if (rawEvaluated == null) null
        else if (includeVat) rawEvaluated * 1.15 else rawEvaluated
    }
    val finalPerPerson = remember(withVat, splitCount) {
        withVat?.let { ArabicFormatters.roundToTwoDecimals(it / splitCount.coerceAtLeast(1)) }
    }

    fun appendToken(token: String) {
        val operators = setOf("+", "-", "×", "÷")
        expression = when {
            token in operators -> {
                if (expression.isEmpty() || expression == "0") {
                    if (token == "-") "-" else "0$token"
                } else if (expression.last().toString() in operators) {
                    expression.dropLast(1) + token
                } else {
                    expression + token
                }
            }
            token == "." -> {
                val lastSegment = expression.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                if (lastSegment.contains('.')) expression
                else if (lastSegment.isEmpty()) "${expression}0."
                else "$expression."
            }
            token == "00" -> {
                if (expression == "0") "0" else "${expression}00"
            }
            else -> {
                if (expression == "0") token else expression + token
            }
        }
    }

    fun applyPercent() {
        val value = evaluateExpression(expression) ?: return
        val pct = ArabicFormatters.roundToTwoDecimals(value / 100.0)
        expression = formatPlainNumber(pct)
    }

    fun backspace() {
        expression = if (expression.length <= 1) "0" else expression.dropLast(1)
    }

    fun clearAll() {
        expression = "0"
        splitCount = 1
        includeVat = false
    }

    fun commitEquals() {
        val res = evaluateExpression(expression) ?: return
        expression = formatPlainNumber(ArabicFormatters.roundToTwoDecimals(res))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.calculator_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.calculator_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Display Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = expression,
                        style = MizanMonoMedium.copy(fontSize = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_expression_text"),
                    )

                    Text(
                        text = finalPerPerson?.let { ArabicFormatters.formatCurrency(it) } ?: "خطأ",
                        style = MizanMonoLarge.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_result_text"),
                    )
                }

                if (includeVat || splitCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (includeVat) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Text(
                                    text = "شامل ضريبة 15%",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (splitCount > 1) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f),
                                contentColor = MaterialTheme.colorScheme.tertiary,
                            ) {
                                Text(
                                    text = "حصة الفرد (من $splitCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // VAT & Bill Split Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = includeVat,
                onClick = { includeVat = !includeVat },
                label = { Text(stringResource(R.string.vat_15_label)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("calc_vat_chip"),
            )

            listOf(1 to "بدون تقسيم", 2 to "÷ 2", 3 to "÷ 3", 4 to "÷ 4", 5 to "÷ 5").forEach { (count, label) ->
                FilterChip(
                    selected = splitCount == count,
                    onClick = { splitCount = count },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
        }

        // Keypad Grid (wrapped in LTR so numbers 7-8-9 and operators follow standard calculator layout)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val rows = listOf(
                    listOf(CalcKey.Action("C", KeyRole.CLEAR), CalcKey.Backspace, CalcKey.Action("%", KeyRole.OP), CalcKey.Action("÷", KeyRole.OP)),
                    listOf(CalcKey.Digit("7"), CalcKey.Digit("8"), CalcKey.Digit("9"), CalcKey.Action("×", KeyRole.OP)),
                    listOf(CalcKey.Digit("4"), CalcKey.Digit("5"), CalcKey.Digit("6"), CalcKey.Action("-", KeyRole.OP)),
                    listOf(CalcKey.Digit("1"), CalcKey.Digit("2"), CalcKey.Digit("3"), CalcKey.Action("+", KeyRole.OP)),
                    listOf(CalcKey.Digit("00"), CalcKey.Digit("0"), CalcKey.Digit("."), CalcKey.Action("=", KeyRole.EQUALS)),
                )

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { key ->
                            CalculatorKeyButton(
                                key = key,
                                onClick = {
                                    when (key) {
                                        is CalcKey.Digit -> appendToken(key.label)
                                        CalcKey.Backspace -> backspace()
                                        is CalcKey.Action -> when (key.label) {
                                            "C" -> clearAll()
                                            "%" -> applyPercent()
                                            "=" -> commitEquals()
                                            else -> appendToken(key.label)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Direct Log-as-Expense Bar
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpenseCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.shortLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = expenseTitle,
                        onValueChange = { expenseTitle = it },
                        placeholder = {
                            Text(
                                text = "وصف المصروف (اختياري)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        modifier = Modifier.weight(1f),
                    )

                    val canLog = finalPerPerson != null && finalPerPerson > 0.0
                    Button(
                        onClick = {
                            val amountToLog = finalPerPerson ?: return@Button
                            if (amountToLog <= 0.0) return@Button
                            val noteParts = buildList {
                                if (includeVat) add("شامل ضريبة 15%")
                                if (splitCount > 1) add("مقسم على $splitCount")
                            }.joinToString(" • ")
                            onLogExpense(
                                expenseTitle.ifBlank { selectedCategory.fullLabel },
                                amountToLog,
                                selectedCategory,
                                noteParts,
                            )
                            expenseTitle = ""
                            clearAll()
                        },
                        enabled = canLog,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("calc_log_expense_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.log_as_expense),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

private enum class KeyRole {
    DIGIT,
    OP,
    CLEAR,
    EQUALS,
}

private sealed interface CalcKey {
    data class Digit(val label: String) : CalcKey
    data class Action(val label: String, val role: KeyRole) : CalcKey
    data object Backspace : CalcKey
}

@Composable
private fun CalculatorKeyButton(
    key: CalcKey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val role = when (key) {
        is CalcKey.Digit -> KeyRole.DIGIT
        CalcKey.Backspace -> KeyRole.OP
        is CalcKey.Action -> key.role
    }

    val containerColor = when (role) {
        KeyRole.DIGIT -> MaterialTheme.colorScheme.surfaceContainerLowest
        KeyRole.OP -> MaterialTheme.colorScheme.secondaryContainer
        KeyRole.CLEAR -> MaterialTheme.colorScheme.errorContainer
        KeyRole.EQUALS -> MaterialTheme.colorScheme.primary
    }

    val contentColor = when (role) {
        KeyRole.DIGIT -> MaterialTheme.colorScheme.onSurface
        KeyRole.OP -> MaterialTheme.colorScheme.onSecondaryContainer
        KeyRole.CLEAR -> MaterialTheme.colorScheme.onErrorContainer
        KeyRole.EQUALS -> MaterialTheme.colorScheme.onPrimary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        border = if (role == KeyRole.DIGIT) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        modifier = modifier
            .height(54.dp)
            .testTag(
                when (key) {
                    is CalcKey.Digit -> "calc_key_${key.label}"
                    is CalcKey.Action -> "calc_key_${key.label}"
                    CalcKey.Backspace -> "calc_key_backspace"
                }
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (key) {
                CalcKey.Backspace -> Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    modifier = Modifier.size(20.dp),
                )
                is CalcKey.Digit -> Text(
                    text = key.label,
                    fontFamily = IbmPlexMono,
                    fontSize = 20.sp,
                )
                is CalcKey.Action -> Text(
                    text = key.label,
                    fontFamily = IbmPlexMono,
                    fontSize = 20.sp,
                )
            }
        }
    }
}

internal fun evaluateExpression(raw: String): Double? {
    val cleaned = raw.trim().trimEnd('+', '-', '×', '÷', '.')
    if (cleaned.isEmpty()) return 0.0
    return try {
        val tokens = mutableListOf<String>()
        var index = 0
        while (index < cleaned.length) {
            val ch = cleaned[index]
            if (ch == '+' || ch == '×' || ch == '÷' || (ch == '-' && tokens.isNotEmpty() && tokens.last() !in listOf("+", "-", "×", "÷"))) {
                tokens.add(ch.toString())
                index++
            } else {
                val start = index
                if (ch == '-') index++
                while (index < cleaned.length && (cleaned[index].isDigit() || cleaned[index] == '.')) {
                    index++
                }
                val numToken = cleaned.substring(start, index)
                if (numToken.isEmpty() || numToken == "-") return null
                tokens.add(numToken)
            }
        }
        if (tokens.isEmpty()) return 0.0

        // First pass: × and ÷
        val reduced = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if ((t == "×" || t == "÷") && reduced.isNotEmpty() && i + 1 < tokens.size) {
                val left = reduced.removeAt(reduced.lastIndex).toDoubleOrNull() ?: return null
                val right = tokens[i + 1].toDoubleOrNull() ?: return null
                val result = if (t == "×") {
                    left * right
                } else {
                    if (abs(right) < 1e-9) return null
                    left / right
                }
                reduced.add(result.toString())
                i += 2
            } else {
                reduced.add(t)
                i++
            }
        }

        // Second pass: + and -
        var acc = reduced.firstOrNull()?.toDoubleOrNull() ?: return null
        var j = 1
        while (j + 1 < reduced.size) {
            val op = reduced[j]
            val rhs = reduced[j + 1].toDoubleOrNull() ?: return null
            acc = if (op == "+") acc + rhs else acc - rhs
            j += 2
        }
        acc
    } catch (_: Exception) {
        null
    }
}

private fun formatPlainNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString().trimEnd('0').trimEnd('.')
    }
}
