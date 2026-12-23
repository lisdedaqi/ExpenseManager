package com.example.expensemanager.model

import java.time.LocalDate

data class Expense(
    val id: String,
    var description: String,
    var amount: Double,
    var category: Category,
    var date: LocalDate
)