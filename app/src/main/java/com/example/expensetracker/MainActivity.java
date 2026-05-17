package com.example.expensetracker;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.util.Pair;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ExpenseAdapter adapter;
    private ExpenseViewModel viewModel;
    private TextView balanceTextView, incomeTextView, expenseTextView;
    private EditText searchEditText;
    private PieChart pieChart;
    private List<Expense> currentExpenses;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recyclerView);
        balanceTextView = findViewById(R.id.totalBalance);
        incomeTextView = findViewById(R.id.totalIncome);
        expenseTextView = findViewById(R.id.totalExpense);
        searchEditText = findViewById(R.id.searchEditText);
        pieChart = findViewById(R.id.pieChart);

        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        adapter = new ExpenseAdapter();
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);

        viewModel.getFilteredExpenses().observe(this, expenses -> {
            currentExpenses = expenses;
            adapter.submitList(expenses);
        });

        viewModel.getTotalBalance().observe(this, balance -> 
                balanceTextView.setText(String.format(Locale.getDefault(), "₹ %.2f", balance)));
        
        viewModel.getTotalIncome().observe(this, income -> 
                incomeTextView.setText(String.format(Locale.getDefault(), "₹ %.2f", income)));
        
        viewModel.getTotalExpense().observe(this, expense -> 
                expenseTextView.setText(String.format(Locale.getDefault(), "₹ %.2f", expense)));

        viewModel.getCategoryTotals().observe(this, this::updatePieChart);

        adapter.setOnItemClickListener(expense -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            intent.putExtra(AddExpenseActivity.EXTRA_ID, expense.getId());
            intent.putExtra(AddExpenseActivity.EXTRA_TITLE, expense.getTitle());
            intent.putExtra(AddExpenseActivity.EXTRA_AMOUNT, expense.getAmount());
            intent.putExtra(AddExpenseActivity.EXTRA_CATEGORY, expense.getCategory());
            intent.putExtra(AddExpenseActivity.EXTRA_DATE, expense.getDate());
            intent.putExtra(AddExpenseActivity.EXTRA_IS_INCOME, expense.isIncome());
            startActivity(intent);
        });

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                Expense expense = adapter.getExpenseAt(viewHolder.getAdapterPosition());
                viewModel.delete(expense);
                Toast.makeText(MainActivity.this, "Transaction deleted", Toast.LENGTH_SHORT).show();
            }
        }).attachToRecyclerView(recyclerView);

        findViewById(R.id.filterBtn).setOnClickListener(v -> showDateRangePicker());
        findViewById(R.id.pdfBtn).setOnClickListener(v -> generatePdf());

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.addBtn).setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            startActivity(intent);
        });
        
        setupPieChart();
    }

    private void setupPieChart() {
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawEntryLabels(false);
        
        Legend legend = pieChart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(Color.WHITE);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        
        pieChart.setHoleRadius(60f);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setCenterText("Summary");
        pieChart.setCenterTextColor(Color.WHITE);
        pieChart.setCenterTextSize(16f);
        pieChart.setTouchEnabled(false);
        pieChart.setNoDataText("No data available");
        pieChart.setNoDataTextColor(Color.WHITE);
    }

    private void updatePieChart(List<CategoryTotal> categoryTotals) {
        if (categoryTotals == null || categoryTotals.isEmpty()) {
            pieChart.clear();
            return;
        }
        List<PieEntry> entries = new ArrayList<>();
        for (CategoryTotal total : categoryTotals) {
            entries.add(new PieEntry((float) total.getTotalAmount(), total.getCategory()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.animateY(800);
        pieChart.invalidate();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.sort_date_newest) {
            viewModel.setSortOrder("DATE_DESC");
            return true;
        } else if (id == R.id.sort_date_oldest) {
            viewModel.setSortOrder("DATE_ASC");
            return true;
        } else if (id == R.id.sort_amount_high) {
            viewModel.setSortOrder("AMOUNT_DESC");
            return true;
        } else if (id == R.id.sort_amount_low) {
            viewModel.setSortOrder("AMOUNT_ASC");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDateRangePicker() {
        MaterialDatePicker<Pair<Long, Long>> dateRangePicker =
                MaterialDatePicker.Builder.dateRangePicker()
                        .setTitleText("Select Date Range")
                        .build();

        dateRangePicker.addOnPositiveButtonClickListener(selection -> {
            if (selection.first != null && selection.second != null) {
                Toast.makeText(this, "Filtering...", Toast.LENGTH_SHORT).show();
            }
        });

        dateRangePicker.show(getSupportFragmentManager(), "DATE_RANGE_PICKER");
    }

    private void generatePdf() {
        if (currentExpenses == null || currentExpenses.isEmpty()) {
            Toast.makeText(this, "No data to export", Toast.LENGTH_SHORT).show();
            return;
        }

        executorService.execute(() -> {
            PdfDocument pdfDocument = new PdfDocument();
            Paint paint = new Paint();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = pdfDocument.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            paint.setTextSize(20f);
            paint.setFakeBoldText(true);
            canvas.drawText("Expense Tracker Report", 180, 50, paint);

            paint.setTextSize(12f);
            paint.setFakeBoldText(false);
            int y = 100;
            
            canvas.drawText("Date", 50, y, paint);
            canvas.drawText("Category", 150, y, paint);
            canvas.drawText("Note", 300, y, paint);
            canvas.drawText("Amount", 500, y, paint);
            
            y += 20;
            canvas.drawLine(50, y, 550, y, paint);
            y += 30;

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

            for (Expense expense : currentExpenses) {
                if (y > 800) {
                    pdfDocument.finishPage(page);
                    page = pdfDocument.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = 50;
                }
                canvas.drawText(sdf.format(new Date(expense.getDate())), 50, y, paint);
                canvas.drawText(expense.getCategory(), 150, y, paint);
                canvas.drawText(expense.getTitle(), 300, y, paint);
                String prefix = expense.isIncome() ? "+" : "-";
                canvas.drawText(prefix + "₹ " + String.format("%.2f", expense.getAmount()), 500, y, paint);
                y += 25;
            }

            pdfDocument.finishPage(page);

            String fileName = "ExpenseReport_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()) + ".pdf";
            
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                    contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ExpenseTracker");

                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                    if (uri != null) {
                        OutputStream outputStream = getContentResolver().openOutputStream(uri);
                        if (outputStream != null) {
                            pdfDocument.writeTo(outputStream);
                            outputStream.close();
                            runOnUiThread(() -> Toast.makeText(this, "PDF saved to Downloads/ExpenseTracker", Toast.LENGTH_LONG).show());
                        }
                    }
                } else {
                    File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    File folder = new File(downloadsDir, "ExpenseTracker");
                    if (!folder.exists()) folder.mkdirs();
                    File file = new File(folder, fileName);
                    pdfDocument.writeTo(new FileOutputStream(file));
                    runOnUiThread(() -> Toast.makeText(this, "PDF saved to " + file.getAbsolutePath(), Toast.LENGTH_LONG).show());
                }
            } catch (IOException e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Failed to generate PDF", Toast.LENGTH_SHORT).show());
            } finally {
                pdfDocument.close();
            }
        });
    }
}
