
package com.example.expensemanager.repository

import com.example.expensemanager.model.Expense
import com.example.expensemanager.model.Category
import com.example.expensemanager.model.Budget
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.YearMonth

class ExpenseRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun addExpense(
        expense: Expense,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val data = hashMapOf<String, Any>(
            "description" to expense.description,
            "amount" to expense.amount,
            "category" to expense.category.name,
            "date" to expense.date.toString()
        )

        db.collection("users")
            .document(userId)
            .collection("expenses")
            .add(data)
            .addOnSuccessListener {
                onSuccess(it.id)
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    fun getExpenses(
        onSuccess: (List<Expense>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        db.collection("users")
            .document(userId)
            .collection("expenses")
            .get()
            .addOnSuccessListener { result ->

                val expenses = try {
                    result.documents.map { document ->
                        Expense(
                            id = document.id,
                            description = requireNotNull(
                                document.getString("description")
                            ),
                            amount = requireNotNull(
                                document.getDouble("amount")
                            ),
                            category = Category.valueOf(
                                requireNotNull(
                                    document.getString("category")
                                )
                            ),
                            date = LocalDate.parse(
                                requireNotNull(
                                    document.getString("date")
                                )
                            )
                        )
                    }
                } catch (e: Exception) {
                    onFailure(e)
                    return@addOnSuccessListener
                }

                onSuccess(expenses)
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    fun deleteExpense(
        expenseId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        db.collection("users")
            .document(userId)
            .collection("expenses")
            .document(expenseId)
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    fun updateExpense(
        expense: Expense,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        if (expense.id.isBlank()) {
            onFailure(Exception("Invalid expense ID"))
            return
        }

        val data = hashMapOf<String, Any>(
            "description" to expense.description,
            "amount" to expense.amount,
            "category" to expense.category.name,
            "date" to expense.date.toString()
        )

        db.collection("users")
            .document(userId)
            .collection("expenses")
            .document(expense.id)
            .update(data)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    fun setBudget(
        budget: Budget,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        if (!budget.limit.isFinite() || budget.limit <= 0) {
            onFailure(Exception("Invalid budget"))
            return
        }

        val budgetId = YearMonth.of(
            budget.year,
            budget.month
        ).toString()

        val data = hashMapOf<String, Any>(
            "month" to budget.month,
            "year" to budget.year,
            "limit" to budget.limit
        )

        db.collection("users")
            .document(userId)
            .collection("budgets")
            .document(budgetId)
            .set(data)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    fun getBudget(
        month: Int,
        year: Int,
        onSuccess: (Budget?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val budgetId = YearMonth.of(year, month).toString()

        db.collection("users")
            .document(userId)
            .collection("budgets")
            .document(budgetId)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) {
                    onSuccess(null)
                    return@addOnSuccessListener
                }

                val limit = document.getDouble("limit")

                if (limit == null) {
                    onFailure(Exception("Invalid budget data"))
                    return@addOnSuccessListener
                }

                onSuccess(
                    Budget(
                        month = month,
                        year = year,
                        limit = limit
                    )
                )
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }
}
