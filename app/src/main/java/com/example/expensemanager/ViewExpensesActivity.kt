
package com.example.expensemanager

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.adapter.ExpenseAdapter
import com.example.expensemanager.model.Category
import com.example.expensemanager.model.Expense
import com.example.expensemanager.repository.ExpenseRepository
import java.time.LocalDate
import java.util.Locale

class ViewExpensesActivity : AppCompatActivity() {

    private val repository = ExpenseRepository()

    private lateinit var rvExpenses: RecyclerView
    private lateinit var tvExpenseTotal: TextView
    private lateinit var tvFilterSummary: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var btnFilter: Button
    private lateinit var btnResetFilter: Button

    private var allExpenses: List<Expense> = emptyList()

    private var selectedCategory: Category? = null
    private var startDate: LocalDate? = null
    private var endDate: LocalDate? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_view_expenses)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val padding =
                (16 * resources.displayMetrics.density).toInt()

            v.setPadding(
                systemBars.left + padding,
                systemBars.top + padding,
                systemBars.right + padding,
                systemBars.bottom + padding
            )

            insets
        }

        rvExpenses = findViewById(R.id.rvExpenses)
        tvExpenseTotal = findViewById(R.id.tvExpenseTotal)
        tvFilterSummary = findViewById(R.id.tvFilterSummary)
        tvEmpty = findViewById(R.id.tvEmpty)
        btnFilter = findViewById(R.id.btnFilter)
        btnResetFilter = findViewById(R.id.btnResetFilter)

        rvExpenses.layoutManager = LinearLayoutManager(this)

        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        btnFilter.setOnClickListener {
            showFilterDialog()
        }

        btnResetFilter.setOnClickListener {
            resetFilters()
        }

        selectedCategory = savedInstanceState
            ?.getString("selectedCategory")
            ?.let { Category.valueOf(it) }

        startDate = savedInstanceState
            ?.getString("startDate")
            ?.let { LocalDate.parse(it) }

        endDate = savedInstanceState
            ?.getString("endDate")
            ?.let { LocalDate.parse(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(
            "selectedCategory",
            selectedCategory?.name
        )
        outState.putString("startDate", startDate?.toString())
        outState.putString("endDate", endDate?.toString())

        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        loadExpenses()
    }

    private fun loadExpenses() {

        tvExpenseTotal.text = "Loading..."
        btnFilter.isEnabled = false
        btnResetFilter.isEnabled = false

        repository.getExpenses(

            onSuccess = { expenses ->

                if (!isFinishing && !isDestroyed) {

                    allExpenses = expenses

                    btnFilter.isEnabled = true
                    btnResetFilter.isEnabled = true

                    applyFilters()
                }
            },

            onFailure = { exception ->

                if (!isFinishing && !isDestroyed) {

                    allExpenses = emptyList()
                    rvExpenses.adapter = null
                    tvEmpty.visibility = View.GONE

                    tvExpenseTotal.text = "Failed to load expenses"

                    Toast.makeText(
                        this,
                        exception.message ?: "Unknown error",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun applyFilters() {

        val filteredExpenses = allExpenses.filter { expense ->

            val matchesCategory =
                selectedCategory == null ||
                        expense.category == selectedCategory

            val matchesStartDate =
                startDate?.let {
                    !expense.date.isBefore(it)
                } ?: true

            val matchesEndDate =
                endDate?.let {
                    !expense.date.isAfter(it)
                } ?: true

            matchesCategory &&
                    matchesStartDate &&
                    matchesEndDate

        }.sortedByDescending {
            it.date
        }

        displayExpenses(filteredExpenses)

        updateFilterSummary(filteredExpenses.size)
    }

    private fun displayExpenses(expenses: List<Expense>) {

        val total = expenses.sumOf {
            it.amount
        }

        tvExpenseTotal.text = String.format(
            Locale.US,
            "Total: €%.2f",
            total
        )

        tvEmpty.visibility = if (expenses.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }

        rvExpenses.adapter = ExpenseAdapter(

            expenses = expenses,

            onEdit = { expense ->
                editExpense(expense)
            },

            onDelete = { expense ->
                confirmDelete(expense)
            }
        )
    }

    private fun updateFilterSummary(count: Int) {

        val categoryText =
            selectedCategory?.name ?: "All categories"

        val fromText =
            startDate?.toString() ?: "Any"

        val toText =
            endDate?.toString() ?: "Any"

        tvFilterSummary.text =
            "$count of ${allExpenses.size} expenses\n" +
                    "Category: $categoryText\n" +
                    "From: $fromText | To: $toText"
    }

    private fun showFilterDialog() {

        val container = LinearLayout(this)

        container.orientation = LinearLayout.VERTICAL

        val padding =
            (24 * resources.displayMetrics.density).toInt()

        container.setPadding(padding, padding, padding, 0)

        val categoryLabel = TextView(this)
        categoryLabel.text = "Category"

        val categorySpinner = Spinner(this)

        val categories = Category.values()

        val categoryNames =
            listOf("All categories") +
                    categories.map { it.name }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categoryNames
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        categorySpinner.adapter = adapter

        categorySpinner.setSelection(
            selectedCategory?.let {
                it.ordinal + 1
            } ?: 0
        )

        val startLabel = TextView(this)
        startLabel.text = "Starting date"

        val etStartDate = EditText(this)
        etStartDate.hint = "YYYY-MM-DD (optional)"
        etStartDate.setSingleLine(true)
        etStartDate.setText(startDate?.toString() ?: "")

        val endLabel = TextView(this)
        endLabel.text = "Ending date"

        val etEndDate = EditText(this)
        etEndDate.hint = "YYYY-MM-DD (optional)"
        etEndDate.setSingleLine(true)
        etEndDate.setText(endDate?.toString() ?: "")

        container.addView(categoryLabel)
        container.addView(categorySpinner)

        container.addView(startLabel)
        container.addView(etStartDate)

        container.addView(endLabel)
        container.addView(etEndDate)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Filter Expenses")
            .setView(container)
            .setPositiveButton("Apply", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val startText =
                    etStartDate.text.toString().trim()

                val endText =
                    etEndDate.text.toString().trim()

                val newStartDate = try {

                    if (startText.isBlank()) {
                        null
                    } else {
                        LocalDate.parse(startText)
                    }

                } catch (e: Exception) {

                    etStartDate.error = "Use YYYY-MM-DD"
                    return@setOnClickListener
                }

                val newEndDate = try {

                    if (endText.isBlank()) {
                        null
                    } else {
                        LocalDate.parse(endText)
                    }

                } catch (e: Exception) {

                    etEndDate.error = "Use YYYY-MM-DD"
                    return@setOnClickListener
                }

                if (newStartDate != null &&
                    newEndDate != null &&
                    newStartDate.isAfter(newEndDate)
                ) {
                    etEndDate.error =
                        "End date must not be before start date"

                    return@setOnClickListener
                }

                selectedCategory =
                    if (categorySpinner.selectedItemPosition == 0) {
                        null
                    } else {
                        categories[
                            categorySpinner.selectedItemPosition - 1
                        ]
                    }

                startDate = newStartDate
                endDate = newEndDate

                applyFilters()

                dialog.dismiss()
            }
    }

    private fun resetFilters() {

        selectedCategory = null
        startDate = null
        endDate = null

        applyFilters()
    }

    private fun editExpense(expense: Expense) {

        val intent = Intent(
            this,
            AddExpenseActivity::class.java
        )

        intent.putExtra("expenseId", expense.id)
        intent.putExtra("description", expense.description)
        intent.putExtra("amount", expense.amount)
        intent.putExtra("category", expense.category.name)
        intent.putExtra("date", expense.date.toString())

        startActivity(intent)
    }

    private fun confirmDelete(expense: Expense) {

        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage(
                "Are you sure you want to delete ${expense.description}?"
            )
            .setPositiveButton("Delete") { _, _ ->

                repository.deleteExpense(

                    expenseId = expense.id,

                    onSuccess = {

                        Toast.makeText(
                            this,
                            "Expense deleted successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadExpenses()
                    },

                    onFailure = { exception ->

                        Toast.makeText(
                            this,
                            exception.message ?: "Deletion failed",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
