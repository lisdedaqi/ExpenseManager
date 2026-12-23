package com.example.expensemanager

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.expensemanager.model.Category
import com.example.expensemanager.model.Expense
import com.example.expensemanager.repository.ExpenseRepository
import java.time.LocalDate
import android.widget.TextView

class AddExpenseActivity : AppCompatActivity() {

    private val repository = ExpenseRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_expense)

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

        val etDescription = findViewById<EditText>(R.id.etDescription)
        val etAmount = findViewById<EditText>(R.id.etAmount)
        val spCategory = findViewById<Spinner>(R.id.spCategory)
        val etDate = findViewById<EditText>(R.id.etDate)
        val btnSave = findViewById<Button>(R.id.btnSaveExpense)
        val btnCancel = findViewById<Button>(R.id.btnCancel)

        val categories = Category.values()

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spCategory.adapter = adapter

        etDate.setText(LocalDate.now().toString())
        val expenseId = intent.getStringExtra("expenseId")
        val isEditMode = expenseId != null

        if (isEditMode) {

            etDescription.setText(
                intent.getStringExtra("description")
            )

            etAmount.setText(
                intent.getDoubleExtra("amount", 0.0).toString()
            )

            etDate.setText(
                intent.getStringExtra("date")
            )

            val category = Category.valueOf(
                intent.getStringExtra("category") ?: "OTHER"
            )

            spCategory.setSelection(category.ordinal)

            btnSave.text = "Update Expense"

            findViewById<TextView>(R.id.tvTitle).text = "Edit Expense"
        }

        btnCancel.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {

            val description = etDescription.text.toString().trim()
            val amount = etAmount.text.toString()
                .replace(',', '.').toDoubleOrNull()

            val category = spCategory.selectedItem as Category

            if (description.isBlank()) {
                etDescription.error = "Enter a description"
                return@setOnClickListener
            }

            if (amount == null || !amount.isFinite() || amount <= 0) {
                etAmount.error = "Enter a valid positive amount"
                return@setOnClickListener
            }

            val date = try {
                LocalDate.parse(etDate.text.toString().trim())
            } catch (e: Exception) {
                etDate.error = "Use YYYY-MM-DD"
                return@setOnClickListener
            }

            val expense = Expense(
                id = expenseId ?: "",
                description = description,
                amount = amount,
                category = category,
                date = date
            )

            btnSave.isEnabled = false
            btnCancel.isEnabled = false

            val onSuccess: () -> Unit = {

                val message = if (isEditMode) {
                    "Expense updated successfully!"
                } else {
                    "Expense saved successfully!"
                }

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }

            val onFailure: (Exception) -> Unit = { exception ->

                btnSave.isEnabled = true
                btnCancel.isEnabled = true

                Toast.makeText(
                    this,
                    exception.message ?: "Operation failed",
                    Toast.LENGTH_LONG
                ).show()
            }

            if (isEditMode) {

                repository.updateExpense(
                    expense,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )

            } else {

                repository.addExpense(
                    expense,
                    onSuccess = { onSuccess() },
                    onFailure = onFailure
                )
            }
        }
    }
}