package com.example.expensetracker;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExpenseViewModel extends AndroidViewModel {

    private final ExpenseDao expenseDao;
    private final ExecutorService executorService;
    private final MutableLiveData<String> sortOrder = new MutableLiveData<>("DATE_DESC");
    private final MutableLiveData<Pair<Long, Long>> dateFilter = new MutableLiveData<>();
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");

    public ExpenseViewModel(@NonNull Application application) {
        super(application);
        expenseDao = AppDatabase.getInstance(application).expenseDao();
        executorService = Executors.newFixedThreadPool(4); // Use a small pool for better performance
    }

    public LiveData<List<Expense>> getExpenses() {
        return Transformations.switchMap(sortOrder, order -> {
            switch (order) {
                case "DATE_ASC":
                    return expenseDao.getAllExpensesDateOldest();
                case "AMOUNT_DESC":
                    return expenseDao.getAllExpensesAmountHigh();
                case "AMOUNT_ASC":
                    return expenseDao.getAllExpensesAmountLow();
                default:
                    return expenseDao.getAllExpenses();
            }
        });
    }
    
    // Optimized search that returns LiveData
    public LiveData<List<Expense>> getFilteredExpenses() {
        return Transformations.switchMap(searchQuery, query -> {
            if (query == null || query.isEmpty()) {
                return getExpenses();
            }
            return expenseDao.searchExpenses("%" + query + "%");
        });
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }

    public void setSortOrder(String order) {
        sortOrder.setValue(order);
    }

    public LiveData<Double> getTotalIncome() {
        return expenseDao.getTotalIncome();
    }

    public LiveData<Double> getTotalExpense() {
        return expenseDao.getTotalExpense();
    }

    public LiveData<Double> getTotalBalance() {
        return expenseDao.getTotalBalance();
    }

    public LiveData<List<CategoryTotal>> getCategoryTotals() {
        return expenseDao.getCategoryTotals();
    }

    public void insert(Expense expense) {
        executorService.execute(() -> expenseDao.insert(expense));
    }

    public void update(Expense expense) {
        executorService.execute(() -> expenseDao.update(expense));
    }

    public void delete(Expense expense) {
        executorService.execute(() -> expenseDao.delete(expense));
    }
    
    private static class Pair<A, B> {
        public final A first;
        public final B second;
        public Pair(A first, B second) {
            this.first = first;
            this.second = second;
        }
    }
}
