
package com.example.expensemanager

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.expensemanager.model.Budget
import com.example.expensemanager.model.Category
import com.example.expensemanager.repository.ExpenseRepository
import com.google.firebase.auth.FirebaseAuth
import java.time.LocalDate
import java.util.Locale

class DashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val repository = ExpenseRepository()

    private var currentBudget: Budget? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        auth = FirebaseAuth.getInstance()

        val user = auth.currentUser

        if (user == null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)

        tvWelcome.text = "Welcome, ${user.email}"

        findViewById<Button>(R.id.btnAddExpense)
            .setOnClickListener {
                startActivity(
                    Intent(this, AddExpenseActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnViewExpenses)
            .setOnClickListener {
                startActivity(
                    Intent(this, ViewExpensesActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnSetBudget)
            .setOnClickListener {
                showBudgetDialog()
            }

        findViewById<Button>(R.id.btnStatistics)
            .setOnClickListener {
                showStatistics()
            }

        findViewById<Button>(R.id.btnLogout)
            .setOnClickListener {
                auth.signOut()

                startActivity(
                    Intent(this, MainActivity::class.java)
                )

                finish()
            }
    }

    override fun onResume() {
        super.onResume()

        if (auth.currentUser != null) {
            loadMonthlyExpenses()
        }
    }

    private fun formatMoney(amount: Double): String {
        return String.format(Locale.US, "€%.2f", amount)
    }

    private fun loadMonthlyExpenses() {

        val tvTotal = findViewById<TextView>(
            R.id.tvTotalExpenses
        )

        val tvRemaining = findViewById<TextView>(
            R.id.tvRemainingBudget
        )

        tvTotal.text = "Loading..."
        tvRemaining.text = "Loading budget..."

        val today = LocalDate.now()

        repository.getExpenses(
            onSuccess = { expenses ->

                val total = expenses.filter {
                    it.date.month == today.month &&
                            it.date.year == today.year
                }.sumOf {
                    it.amount
                }

                tvTotal.text = formatMoney(total)

                repository.getBudget(
                    month = today.monthValue,
                    year = today.year,

                    onSuccess = { budget ->

                        currentBudget = budget

                        if (budget == null) {
                            tvRemaining.text = "No budget set"
                        } else {

                            val remaining = budget.limit - total

                            tvRemaining.text = if (remaining >= 0) {
                                "Budget: ${formatMoney(budget.limit)}\n" +
                                        "Remaining: ${formatMoney(remaining)}"
                            } else {
                                "Budget: ${formatMoney(budget.limit)}\n" +
                                        "Over budget by ${formatMoney(-remaining)}"
                            }
                        }
                    },

                    onFailure = {
                        tvRemaining.text = "Failed to load budget"
                    }
                )
            },

            onFailure = {
                tvTotal.text = "Failed to load"
                tvRemaining.text = "Budget unavailable"
            }
        )
    }

    private fun showBudgetDialog() {

        val today = LocalDate.now()

        val input = EditText(this)

        input.hint = "Enter monthly budget (€)"

        input.inputType =
            InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL

        val budget = currentBudget

        if (budget != null &&
            budget.month == today.monthValue &&
            budget.year == today.year
        ) {
            input.setText(budget.limit.toString())
        }

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL

        val padding = (24 * resources.displayMetrics.density).toInt()

        container.setPadding(padding, 0, padding, 0)
        container.addView(input)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Set Monthly Budget")
            .setMessage("${today.month} ${today.year}")
            .setView(container)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        val saveButton = dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        )

        saveButton.setOnClickListener {

            val amount = input.text.toString()
                .replace(',', '.')
                .toDoubleOrNull()

            if (amount == null ||
                !amount.isFinite() ||
                amount <= 0
            ) {
                input.error = "Enter a valid positive amount"
                return@setOnClickListener
            }

            val newBudget = Budget(
                month = today.monthValue,
                year = today.year,
                limit = amount
            )

            saveButton.isEnabled = false

            repository.setBudget(
                budget = newBudget,

                onSuccess = {

                    currentBudget = newBudget

                    Toast.makeText(
                        this,
                        "Budget saved successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()

                    loadMonthlyExpenses()
                },

                onFailure = { exception ->

                    saveButton.isEnabled = true

                    Toast.makeText(
                        this,
                        exception.message ?: "Failed to save budget",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    private fun showStatistics() {

        val today = LocalDate.now()

        repository.getExpenses(
            onSuccess = { expenses ->

                val monthlyExpenses = expenses.filter {
                    it.date.month == today.month &&
                            it.date.year == today.year
                }

                val total = monthlyExpenses.sumOf {
                    it.amount
                }

                val categoryTotals = Category.values()
                    .associateWith { category ->

                        monthlyExpenses.filter {
                            it.category == category
                        }.sumOf {
                            it.amount
                        }
                    }

                val highestCategory = categoryTotals
                    .filterValues { it > 0 }
                    .maxByOrNull { it.value }

                val report = StringBuilder()

                report.append(
                    "${today.month} ${today.year}\n\n"
                )

                report.append(
                    "Total expenses: ${formatMoney(total)}\n"
                )

                report.append(
                    "Number of expenses: ${monthlyExpenses.size}\n\n"
                )

                report.append("Spending by category:\n\n")

                categoryTotals.forEach { (category, amount) ->

                    val percentage = if (total > 0) {
                        amount / total * 100
                    } else {
                        0.0
                    }

                    report.append(
                        "${category.name}: ${formatMoney(amount)}"
                    )

                    report.append(
                        String.format(
                            Locale.US,
                            " (%.1f%%)\n",
                            percentage
                        )
                    )
                }

                if (highestCategory != null) {

                    report.append("\nHighest spending category:\n")

                    report.append(
                        "${highestCategory.key.name}: " +
                                formatMoney(highestCategory.value)
                    )
                }

                AlertDialog.Builder(this)
                    .setTitle("Monthly Statistics")
                    .setMessage(report.toString())
                    .setPositiveButton("Close", null)
                    .show()
            },

            onFailure = { exception ->

                Toast.makeText(
                    this,
                    exception.message ?: "Failed to load statistics",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}
