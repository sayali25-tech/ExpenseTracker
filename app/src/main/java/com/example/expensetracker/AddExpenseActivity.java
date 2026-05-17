package com.example.expensetracker;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "com.example.expensetracker.EXTRA_ID";
    public static final String EXTRA_TITLE = "com.example.expensetracker.EXTRA_TITLE";
    public static final String EXTRA_AMOUNT = "com.example.expensetracker.EXTRA_AMOUNT";
    public static final String EXTRA_CATEGORY = "com.example.expensetracker.EXTRA_CATEGORY";
    public static final String EXTRA_DATE = "com.example.expensetracker.EXTRA_DATE";
    public static final String EXTRA_IS_INCOME = "com.example.expensetracker.EXTRA_IS_INCOME";

    private EditText amountInput, noteInput, dateInput;
    private AutoCompleteTextView categoryAutoComplete;
    private Button saveBtn;
    private MaterialButtonToggleGroup toggleGroup;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Calendar calendar = Calendar.getInstance();
    private long selectedDate = System.currentTimeMillis();
    private int expenseId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        amountInput = findViewById(R.id.amountInput);
        noteInput = findViewById(R.id.noteInput);
        dateInput = findViewById(R.id.dateInput);
        categoryAutoComplete = findViewById(R.id.categoryAutoComplete);
        saveBtn = findViewById(R.id.saveExpenseBtn);
        toggleGroup = findViewById(R.id.toggleGroup);

        String[] categories = {"Food", "Transport", "Shopping", "Rent", "Salary", "Investment", "Health", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, categories);
        categoryAutoComplete.setAdapter(categoryAdapter);

        if (getIntent().hasExtra(EXTRA_ID)) {
            setTitle("Edit Transaction");
            expenseId = getIntent().getIntExtra(EXTRA_ID, -1);
            noteInput.setText(getIntent().getStringExtra(EXTRA_TITLE));
            amountInput.setText(String.valueOf(getIntent().getDoubleExtra(EXTRA_AMOUNT, 0.0)));
            categoryAutoComplete.setText(getIntent().getStringExtra(EXTRA_CATEGORY), false);
            selectedDate = getIntent().getLongExtra(EXTRA_DATE, System.currentTimeMillis());
            calendar.setTimeInMillis(selectedDate);
            if (getIntent().getBooleanExtra(EXTRA_IS_INCOME, false)) {
                toggleGroup.check(R.id.btnIncome);
            } else {
                toggleGroup.check(R.id.btnExpense);
            }
        } else {
            setTitle("Add Transaction");
        }

        updateDateLabel();
        dateInput.setOnClickListener(v -> showDatePicker());

        saveBtn.setOnClickListener(v -> saveTransaction());
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            selectedDate = calendar.getTimeInMillis();
            updateDateLabel();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateLabel() {
        String myFormat = "dd/MM/yyyy";
        SimpleDateFormat sdf = new SimpleDateFormat(myFormat, Locale.getDefault());
        dateInput.setText(sdf.format(calendar.getTime()));
    }

    private void saveTransaction() {
        String amountStr = amountInput.getText().toString().trim();
        String note = noteInput.getText().toString().trim();
        String category = categoryAutoComplete.getText().toString();
        boolean isIncome = toggleGroup.getCheckedButtonId() == R.id.btnIncome;

        if (amountStr.isEmpty()) {
            amountInput.setError("Enter amount");
            return;
        }

        if (category.isEmpty()) {
            categoryAutoComplete.setError("Select category");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            amountInput.setError("Invalid amount");
            return;
        }

        Expense expense = new Expense(note, amount, category, selectedDate, isIncome);
        if (expenseId != -1) {
            expense.setId(expenseId);
        }

        executorService.execute(() -> {
            if (expenseId == -1) {
                AppDatabase.getInstance(AddExpenseActivity.this).expenseDao().insert(expense);
            } else {
                AppDatabase.getInstance(AddExpenseActivity.this).expenseDao().update(expense);
            }
            runOnUiThread(() -> {
                Toast.makeText(AddExpenseActivity.this, "Transaction Saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
