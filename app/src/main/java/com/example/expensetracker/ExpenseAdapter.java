package com.example.expensetracker;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ExpenseAdapter extends ListAdapter<Expense, ExpenseAdapter.MyViewHolder> {

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM, yyyy", Locale.getDefault());
    private OnItemClickListener listener;
    
    // Updated colors for dark theme
    private final int incomeColor = Color.parseColor("#03DAC6"); // Teal/Green
    private final int expenseColor = Color.parseColor("#CF6679"); // Red/Pink
    private final int whiteColor = Color.parseColor("#FFFFFF");

    public interface OnItemClickListener {
        void onItemClick(Expense expense);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public ExpenseAdapter() {
        super(DIFF_CALLBACK);
    }

    private static final DiffUtil.ItemCallback<Expense> DIFF_CALLBACK = new DiffUtil.ItemCallback<Expense>() {
        @Override
        public boolean areItemsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
            return oldItem.getAmount() == newItem.getAmount() &&
                    oldItem.getTitle().equals(newItem.getTitle()) &&
                    oldItem.getCategory().equals(newItem.getCategory()) &&
                    oldItem.getDate() == newItem.getDate() &&
                    oldItem.isIncome() == newItem.isIncome();
        }
    };

    public Expense getExpenseAt(int position) {
        return getItem(position);
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        Expense expense = getItem(position);
        holder.category.setText(expense.getCategory());
        holder.note.setText(expense.getTitle());
        holder.date.setText(dateFormat.format(new Date(expense.getDate())));
        
        holder.amount.setTextColor(whiteColor);
        
        if (expense.isIncome()) {
            holder.amount.setText(String.format(Locale.getDefault(), "+ ₹ %.2f", expense.getAmount()));
            holder.indicator.setBackgroundColor(incomeColor);
        } else {
            holder.amount.setText(String.format(Locale.getDefault(), "- ₹ %.2f", expense.getAmount()));
            holder.indicator.setBackgroundColor(expenseColor);
        }
    }

    class MyViewHolder extends RecyclerView.ViewHolder {
        TextView category, note, amount, date;
        View indicator;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            category = itemView.findViewById(R.id.itemCategory);
            note = itemView.findViewById(R.id.itemNote);
            amount = itemView.findViewById(R.id.itemAmount);
            date = itemView.findViewById(R.id.itemDate);
            indicator = itemView.findViewById(R.id.indicator);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onItemClick(getItem(position));
                }
            });
        }
    }
}
