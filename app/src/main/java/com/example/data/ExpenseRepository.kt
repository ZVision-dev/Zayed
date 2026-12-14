package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepository(private val dao: ExpenseDao) {
    fun observeExpensesForMonth(yearMonth: String): Flow<List<ExpenseEntity>> =
        dao.observeExpensesForMonth(yearMonth)

    fun observeBudgetForMonth(yearMonth: String): Flow<Double> =
        dao.observeBudgetForMonth(yearMonth).map { it?.budgetLimit ?: DEFAULT_MONTHLY_BUDGET }

    fun observeExpenseMonths(): Flow<List<String>> = dao.observeExpenseMonths()

    suspend fun addExpense(
        title: String,
        amount: Double,
        category: ExpenseCategory,
        note: String = "",
        createdAtMillis: Long,
        yearMonth: String,
        dayKey: String,
    ): Long {
        val resolvedTitle = title.trim().ifEmpty { category.fullLabel }
        return dao.insertExpense(
            ExpenseEntity(
                title = resolvedTitle,
                amount = amount,
                category = category.name,
                note = note.trim(),
                createdAtMillis = createdAtMillis,
                yearMonth = yearMonth,
                dayKey = dayKey,
            )
        )
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        dao.updateExpense(expense)
    }

    suspend fun deleteExpense(id: Long) {
        dao.deleteExpenseById(id)
    }

    suspend fun setMonthlyBudget(yearMonth: String, limit: Double) {
        dao.upsertBudget(MonthlyBudgetEntity(yearMonth = yearMonth, budgetLimit = limit))
    }

    companion object {
        const val DEFAULT_MONTHLY_BUDGET = 4000.0
    }
}
