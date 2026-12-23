package com.example.expensemanager.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.R
import com.example.expensemanager.model.Expense
import java.util.Locale

class ExpenseAdapter(
    private val expenses: List<Expense>,
    private val onEdit: (Expense) -> Unit,
    private val onDelete: (Expense) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    class ExpenseViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val tvDescription: TextView =
            view.findViewById(R.id.tvDescription)

        val tvAmount: TextView =
            view.findViewById(R.id.tvAmount)

        val tvCategory: TextView =
            view.findViewById(R.id.tvCategory)

        val tvDate: TextView =
            view.findViewById(R.id.tvDate)

        val btnEdit: Button =
            view.findViewById(R.id.btnEdit)

        val btnDelete: Button =
            view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ExpenseViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)

        return ExpenseViewHolder(view)
    }

    override fun getItemCount(): Int {
        return expenses.size
    }

    override fun onBindViewHolder(
        holder: ExpenseViewHolder,
        position: Int
    ) {
        val expense = expenses[position]

        holder.tvDescription.text = expense.description

        holder.tvAmount.text =
            String.format(Locale.US, "€%.2f", expense.amount)

        holder.tvCategory.text = expense.category.name
        holder.tvDate.text = expense.date.toString()

        holder.btnEdit.setOnClickListener {
            onEdit(expense)
        }

        holder.btnDelete.setOnClickListener {
            onDelete(expense)
        }
    }
}