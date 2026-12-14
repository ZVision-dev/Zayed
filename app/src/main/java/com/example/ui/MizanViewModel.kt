package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.util.ArabicFormatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MizanTab {
    HOME,
    CALCULATOR,
    REPORTS,
}

enum class BudgetStatus {
    WITHIN_LIMIT,
    NEAR_LIMIT,
    OVER_BUDGET,
}

enum class FeedScope {
    TODAY,
    ALL_MONTH,
}

data class CategorySpendSummary(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val percentage: Float,
    val count: Int,
)

data class MizanUiState(
    val selectedYearMonth: String = ArabicFormatters.currentYearMonth(),
    val isCurrentMonth: Boolean = true,
    val monthlyBudget: Double = ExpenseRepository.DEFAULT_MONTHLY_BUDGET,
    val totalMonthSpent: Double = 0.0,
    val remainingBudget: Double = ExpenseRepository.DEFAULT_MONTHLY_BUDGET,
    val spentProgress: Float = 0f,
    val dailyAllowance: Double = 0.0,
    val budgetStatus: BudgetStatus = BudgetStatus.WITHIN_LIMIT,
    val todayTotal: Double = 0.0,
    val selectedFilterCategory: ExpenseCategory? = null,
    val feedScope: FeedScope = FeedScope.TODAY,
    val displayedExpenses: List<ExpenseEntity> = emptyList(),
    val allMonthExpenses: List<ExpenseEntity> = emptyList(),
    val categorySummaries: List<CategorySpendSummary> = emptyList(),
    val quickAmountInput: String = "",
    val quickTitleInput: String = "",
    val quickCategory: ExpenseCategory = ExpenseCategory.FOOD,
    val statusMessage: String? = null,
)

class MizanViewModel(
    private val repository: ExpenseRepository,
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(ArabicFormatters.currentYearMonth())
    private val filterCategoryFlow = MutableStateFlow<ExpenseCategory?>(null)
    private val feedScopeFlow = MutableStateFlow(FeedScope.TODAY)

    private data class QuickFormState(
        val amountText: String = "",
        val titleText: String = "",
        val category: ExpenseCategory = ExpenseCategory.FOOD,
        val statusMessage: String? = null,
    )

    private val quickFormFlow = MutableStateFlow(QuickFormState())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthExpensesFlow = selectedMonthFlow.flatMapLatest { ym ->
        repository.observeExpensesForMonth(ym)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthBudgetFlow = selectedMonthFlow.flatMapLatest { ym ->
        repository.observeBudgetForMonth(ym)
    }

    val uiState: StateFlow<MizanUiState> = combine(
        selectedMonthFlow,
        monthExpensesFlow,
        monthBudgetFlow,
        filterCategoryFlow,
        feedScopeFlow,
        quickFormFlow,
    ) { values ->
        val yearMonth = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val monthExpenses = values[1] as List<ExpenseEntity>
        val monthlyBudget = values[2] as Double
        val filterCategory = values[3] as ExpenseCategory?
        val feedScope = values[4] as FeedScope
        val quickForm = values[5] as QuickFormState

        val currentYm = ArabicFormatters.currentYearMonth()
        val isCurrentMonth = yearMonth == currentYm
        val todayKey = ArabicFormatters.currentDayKey()

        val totalSpent = monthExpenses.sumOf { it.amount }
        val remaining = monthlyBudget - totalSpent
        val rawProgress = if (monthlyBudget > 0.0) (totalSpent / monthlyBudget).toFloat() else 0f
        val clampedProgress = rawProgress.coerceIn(0f, 1f)
        val remainingDays = ArabicFormatters.remainingDaysInMonth(yearMonth)
        val dailyAllowance = if (remaining > 0.0) remaining / remainingDays else 0.0

        val status = when {
            remaining < 0.0 -> BudgetStatus.OVER_BUDGET
            rawProgress >= 0.8f -> BudgetStatus.NEAR_LIMIT
            else -> BudgetStatus.WITHIN_LIMIT
        }

        val todayExpenses = monthExpenses.filter { it.dayKey == todayKey }
        val todayTotal = todayExpenses.sumOf { it.amount }

        val effectiveScope = if (!isCurrentMonth) FeedScope.ALL_MONTH else feedScope
        val scopedExpenses = when (effectiveScope) {
            FeedScope.TODAY -> todayExpenses
            FeedScope.ALL_MONTH -> monthExpenses
        }

        val filteredExpenses = if (filterCategory == null) {
            scopedExpenses
        } else {
            scopedExpenses.filter { it.category == filterCategory.name }
        }

        val categorySummaries = ExpenseCategory.entries.mapNotNull { cat ->
            val items = monthExpenses.filter { it.category == cat.name }
            if (items.isEmpty()) {
                null
            } else {
                val sum = items.sumOf { it.amount }
                val pct = if (totalSpent > 0.0) (sum / totalSpent).toFloat() else 0f
                CategorySpendSummary(
                    category = cat,
                    totalAmount = sum,
                    percentage = pct,
                    count = items.size,
                )
            }
        }.sortedByDescending { it.totalAmount }

        MizanUiState(
            selectedYearMonth = yearMonth,
            isCurrentMonth = isCurrentMonth,
            monthlyBudget = monthlyBudget,
            totalMonthSpent = totalSpent,
            remainingBudget = remaining,
            spentProgress = clampedProgress,
            dailyAllowance = dailyAllowance,
            budgetStatus = status,
            todayTotal = todayTotal,
            selectedFilterCategory = filterCategory,
            feedScope = effectiveScope,
            displayedExpenses = filteredExpenses,
            allMonthExpenses = monthExpenses,
            categorySummaries = categorySummaries,
            quickAmountInput = quickForm.amountText,
            quickTitleInput = quickForm.titleText,
            quickCategory = quickForm.category,
            statusMessage = quickForm.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MizanUiState(),
    )

    fun onQuickAmountChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' }
        if (sanitized.count { it == '.' } <= 1) {
            quickFormFlow.update { it.copy(amountText = sanitized) }
        }
    }

    fun onQuickTitleChange(input: String) {
        quickFormFlow.update { it.copy(titleText = input) }
    }

    fun onQuickCategoryChange(category: ExpenseCategory) {
        quickFormFlow.update { it.copy(category = category) }
    }

    fun addQuickPreset(delta: Int) {
        quickFormFlow.update { current ->
            val existing = current.amountText.toDoubleOrNull() ?: 0.0
            val updated = existing + delta
            current.copy(amountText = ArabicFormatters.formatCompactAmount(updated).replace(",", ""))
        }
    }

    fun submitQuickExpense() {
        val current = quickFormFlow.value
        val amount = current.amountText.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            quickFormFlow.update { it.copy(statusMessage = "أدخل مبلغاً أكبر من صفر") }
            return
        }
        val selectedYm = selectedMonthFlow.value
        val nowMillis = System.currentTimeMillis()
        val currentYm = ArabicFormatters.currentYearMonth()
        val dayKey = if (selectedYm == currentYm) {
            ArabicFormatters.currentDayKey()
        } else {
            "$selectedYm-01"
        }

        viewModelScope.launch {
            repository.addExpense(
                title = current.titleText,
                amount = ArabicFormatters.roundToTwoDecimals(amount),
                category = current.category,
                createdAtMillis = nowMillis,
                yearMonth = selectedYm,
                dayKey = dayKey,
            )
            quickFormFlow.update {
                QuickFormState(
                    category = current.category,
                    statusMessage = "تم تسجيل المصروف (${ArabicFormatters.formatCurrency(amount)})",
                )
            }
        }
    }

    fun logExpenseDirectly(
        title: String,
        amount: Double,
        category: ExpenseCategory,
        note: String = "",
    ) {
        if (amount <= 0.0) return
        val selectedYm = selectedMonthFlow.value
        val currentYm = ArabicFormatters.currentYearMonth()
        val dayKey = if (selectedYm == currentYm) {
            ArabicFormatters.currentDayKey()
        } else {
            "$selectedYm-01"
        }
        viewModelScope.launch {
            repository.addExpense(
                title = title,
                amount = ArabicFormatters.roundToTwoDecimals(amount),
                category = category,
                note = note,
                createdAtMillis = System.currentTimeMillis(),
                yearMonth = selectedYm,
                dayKey = dayKey,
            )
            quickFormFlow.update {
                it.copy(statusMessage = "تم تسجيل ${ArabicFormatters.formatCurrency(amount)} في ${category.shortLabel}")
            }
        }
    }

    fun updateExpense(
        original: ExpenseEntity,
        newTitle: String,
        newAmount: Double,
        newCategory: ExpenseCategory,
        newNote: String,
    ) {
        if (newAmount <= 0.0) return
        viewModelScope.launch {
            repository.updateExpense(
                original.copy(
                    title = newTitle.trim().ifEmpty { newCategory.fullLabel },
                    amount = ArabicFormatters.roundToTwoDecimals(newAmount),
                    category = newCategory.name,
                    note = newNote.trim(),
                )
            )
            quickFormFlow.update { it.copy(statusMessage = "تم تحديث المصروف") }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense.id)
            quickFormFlow.update { it.copy(statusMessage = "تم حذف المصروف") }
        }
    }

    fun setFilterCategory(category: ExpenseCategory?) {
        filterCategoryFlow.value = category
    }

    fun setFeedScope(scope: FeedScope) {
        feedScopeFlow.value = scope
    }

    fun shiftMonth(delta: Int) {
        selectedMonthFlow.update { ArabicFormatters.shiftYearMonth(it, delta) }
    }

    fun selectYearMonth(yearMonth: String) {
        selectedMonthFlow.value = yearMonth
    }

    fun updateMonthlyBudget(newLimit: Double) {
        if (newLimit <= 0.0) return
        val ym = selectedMonthFlow.value
        viewModelScope.launch {
            repository.setMonthlyBudget(ym, ArabicFormatters.roundToTwoDecimals(newLimit))
            quickFormFlow.update { it.copy(statusMessage = "تم تحديث الميزانية الشهرية") }
        }
    }

    fun clearStatusMessage() {
        quickFormFlow.update { it.copy(statusMessage = null) }
    }

    class Factory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MizanViewModel(repository) as T
        }
    }
}
