package com.example.expensetracker;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    void insert(Expense expense);

    @Update
    void update(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    LiveData<List<Expense>> getAllExpenses();

    @Query("SELECT * FROM expenses ORDER BY date ASC")
    LiveData<List<Expense>> getAllExpensesDateOldest();

    @Query("SELECT * FROM expenses ORDER BY amount DESC")
    LiveData<List<Expense>> getAllExpensesAmountHigh();

    @Query("SELECT * FROM expenses ORDER BY amount ASC")
    LiveData<List<Expense>> getAllExpensesAmountLow();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE isIncome = 1")
    LiveData<Double> getTotalIncome();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE isIncome = 0")
    LiveData<Double> getTotalExpense();

    @Query("SELECT (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE isIncome = 1) - (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE isIncome = 0)")
    LiveData<Double> getTotalBalance();

    @Query("SELECT category, SUM(amount) as totalAmount FROM expenses WHERE isIncome = 0 GROUP BY category")
    LiveData<List<CategoryTotal>> getCategoryTotals();

    @Query("SELECT * FROM expenses WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
    LiveData<List<Expense>> getExpensesByDateRange(long startDate, long endDate);

    @Query("SELECT * FROM expenses WHERE (title LIKE :query OR category LIKE :query) ORDER BY date DESC")
    LiveData<List<Expense>> searchExpenses(String query);
}
