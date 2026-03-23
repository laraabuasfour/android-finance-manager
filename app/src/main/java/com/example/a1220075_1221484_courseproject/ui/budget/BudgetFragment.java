package com.example.a1220075_1221484_courseproject.ui.budget;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BudgetFragment extends Fragment {

    private DataBaseHelper dataBaseHelper;
    private String userEmail;

    // Period selection
    private Spinner spinnerMonth, spinnerYear;
    private int selectedMonth, selectedYear;

    // Budget setting
    private Spinner spinnerBudgetCategory;
    private TextInputEditText editBudgetAmount;
    private RadioGroup radioGroupAlert;
    private MaterialButton btnSaveBudget, btnDeleteBudget;

    // Budget progress
    private LinearLayout budgetListContainer;
    private TextView tvBudgetSummary, tvNoBudgets;

    // Alerts
    private CardView cardAlerts;
    private LinearLayout alertsContainer;

    // Data
    private List<CategoryItem> expenseCategories;
    private int selectedCategoryId = -1;
    private String selectedCategoryName = null;

    // Alert threshold preferences key
    private static final String PREF_ALERT_THRESHOLD = "alert_threshold_";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_budget, container, false);

        dataBaseHelper = new DataBaseHelper(requireContext());

        // Get logged-in user email
        SharedPreferences sessionPrefs = requireActivity()
                .getSharedPreferences("session_pref", Context.MODE_PRIVATE);
        userEmail = sessionPrefs.getString("logged_in_email", "");

        initViews(view);
        setupMonthYearSpinners();
        setupCategorySpinner();
        setupListeners();
        loadBudgets();

        return view;
    }

    private void initViews(View view) {
        // Period selection
        spinnerMonth = view.findViewById(R.id.spinner_month);
        spinnerYear = view.findViewById(R.id.spinner_year);

        // Budget setting
        spinnerBudgetCategory = view.findViewById(R.id.spinner_budget_category);
        editBudgetAmount = view.findViewById(R.id.edit_budget_amount);
        radioGroupAlert = view.findViewById(R.id.radio_group_alert);
        btnSaveBudget = view.findViewById(R.id.btn_save_budget);
        btnDeleteBudget = view.findViewById(R.id.btn_delete_budget);

        // Budget progress
        budgetListContainer = view.findViewById(R.id.budget_list_container);
        tvBudgetSummary = view.findViewById(R.id.tv_budget_summary);
        tvNoBudgets = view.findViewById(R.id.tv_no_budgets);

        // Alerts
        cardAlerts = view.findViewById(R.id.card_alerts);
        alertsContainer = view.findViewById(R.id.alerts_container);
    }

    private void setupMonthYearSpinners() {
        // Month spinner
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};

        ArrayAdapter<String> monthAdapter = createThemedSpinnerAdapter(
                new ArrayList<>(java.util.Arrays.asList(months)));
        spinnerMonth.setAdapter(monthAdapter);

        // Year spinner (current year - 2 to current year + 2)
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        List<String> years = new ArrayList<>();
        for (int i = currentYear - 2; i <= currentYear + 2; i++) {
            years.add(String.valueOf(i));
        }

        ArrayAdapter<String> yearAdapter = createThemedSpinnerAdapter(years);
        spinnerYear.setAdapter(yearAdapter);

        // Set current month and year as default
        selectedMonth = Calendar.getInstance().get(Calendar.MONTH) + 1; // 1-based
        selectedYear = currentYear;

        spinnerMonth.setSelection(selectedMonth - 1);
        spinnerYear.setSelection(2); // Current year is at index 2

        // Listeners
        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = position + 1;
                loadBudgets();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedYear = Integer.parseInt(parent.getItemAtPosition(position).toString());
                loadBudgets();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupCategorySpinner() {
        loadExpenseCategories();

        spinnerBudgetCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    CategoryItem item = expenseCategories.get(position);
                    selectedCategoryId = item.id;
                    selectedCategoryName = item.name;

                    // Load existing budget for this category if exists
                    loadExistingBudget();
                } else {
                    selectedCategoryId = -1;
                    selectedCategoryName = null;
                    editBudgetAmount.setText("");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategoryId = -1;
                selectedCategoryName = null;
            }
        });
    }

    private void loadExpenseCategories() {
        expenseCategories = new ArrayList<>();
        expenseCategories.add(new CategoryItem(-1, "Select a category..."));

        Cursor cursor = dataBaseHelper.getExpenseCategoriesCursor(userEmail);
        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("_id"));
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                expenseCategories.add(new CategoryItem(id, name));
            } while (cursor.moveToNext());
            cursor.close();
        }

        List<String> categoryNames = new ArrayList<>();
        for (CategoryItem item : expenseCategories) {
            categoryNames.add(item.name);
        }

        ArrayAdapter<String> adapter = createThemedSpinnerAdapter(categoryNames);
        spinnerBudgetCategory.setAdapter(adapter);
    }

    private void loadExistingBudget() {
        if (selectedCategoryId == -1) return;

        double existingLimit = dataBaseHelper.getBudgetLimit(
                userEmail, selectedCategoryId, selectedMonth, selectedYear);

        if (existingLimit > 0) {
            editBudgetAmount.setText(String.valueOf(existingLimit));
        } else {
            editBudgetAmount.setText("");
        }

        // Load alert threshold preference
        SharedPreferences prefs = requireActivity()
                .getSharedPreferences("settings", Context.MODE_PRIVATE);
        int threshold = prefs.getInt(
                PREF_ALERT_THRESHOLD + userEmail + "_" + selectedCategoryId, 90);

        switch (threshold) {
            case 50:
                radioGroupAlert.check(R.id.radio_50_percent);
                break;
            case 75:
                radioGroupAlert.check(R.id.radio_75_percent);
                break;
            default:
                radioGroupAlert.check(R.id.radio_90_percent);
        }
    }

    private void setupListeners() {
        btnSaveBudget.setOnClickListener(v -> saveBudget());
        btnDeleteBudget.setOnClickListener(v -> deleteBudget());
    }

    private void saveBudget() {
        if (selectedCategoryId == -1) {
            Toast.makeText(requireContext(), "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        String amountStr = editBudgetAmount.getText() != null
                ? editBudgetAmount.getText().toString().trim() : "";

        if (amountStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a budget amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                Toast.makeText(requireContext(), "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get selected alert threshold
        int threshold = 90;
        int checkedId = radioGroupAlert.getCheckedRadioButtonId();
        if (checkedId == R.id.radio_50_percent) {
            threshold = 50;
        } else if (checkedId == R.id.radio_75_percent) {
            threshold = 75;
        }

        // Save budget
        long result = dataBaseHelper.upsertBudget(
                userEmail, selectedCategoryId, amount, selectedMonth, selectedYear);

        if (result != -1) {
            // Save alert threshold preference
            SharedPreferences prefs = requireActivity()
                    .getSharedPreferences("settings", Context.MODE_PRIVATE);
            prefs.edit()
                    .putInt(PREF_ALERT_THRESHOLD + userEmail + "_" + selectedCategoryId, threshold)
                    .apply();

            Toast.makeText(requireContext(), "Budget saved successfully", Toast.LENGTH_SHORT).show();

            // Reset form
            spinnerBudgetCategory.setSelection(0);
            editBudgetAmount.setText("");

            // Reload budgets
            loadBudgets();
        } else {
            Toast.makeText(requireContext(), "Failed to save budget", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteBudget() {
        if (selectedCategoryId == -1) {
            Toast.makeText(requireContext(), "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if budget exists
        double existingLimit = dataBaseHelper.getBudgetLimit(
                userEmail, selectedCategoryId, selectedMonth, selectedYear);

        if (existingLimit <= 0) {
            Toast.makeText(requireContext(), "No budget exists for this category", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Budget")
                .setMessage("Are you sure you want to delete the budget for \"" +
                        selectedCategoryName + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Get budget ID and delete
                    Cursor cursor = dataBaseHelper.getBudgetsForMonth(
                            userEmail, selectedMonth, selectedYear);

                    if (cursor != null && cursor.moveToFirst()) {
                        do {
                            int catId = cursor.getInt(
                                    cursor.getColumnIndexOrThrow("category_id"));
                            if (catId == selectedCategoryId) {
                                int budgetId = cursor.getInt(
                                        cursor.getColumnIndexOrThrow("_id"));
                                dataBaseHelper.deleteBudget(userEmail, budgetId);
                                break;
                            }
                        } while (cursor.moveToNext());
                        cursor.close();
                    }

                    Toast.makeText(requireContext(), "Budget deleted", Toast.LENGTH_SHORT).show();

                    // Reset form
                    spinnerBudgetCategory.setSelection(0);
                    editBudgetAmount.setText("");

                    // Reload budgets
                    loadBudgets();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadBudgets() {
        budgetListContainer.removeAllViews();
        alertsContainer.removeAllViews();

        List<String> alerts = new ArrayList<>();

        Cursor cursor = dataBaseHelper.getBudgetsForMonth(userEmail, selectedMonth, selectedYear);

        if (cursor == null || cursor.getCount() == 0) {
            tvNoBudgets.setVisibility(View.VISIBLE);
            tvBudgetSummary.setText("No budgets set for this period");
            cardAlerts.setVisibility(View.GONE);
            if (cursor != null) cursor.close();
            return;
        }

        tvNoBudgets.setVisibility(View.GONE);

        double totalBudget = 0;
        double totalSpent = 0;
        int budgetCount = 0;

        SharedPreferences prefs = requireActivity()
                .getSharedPreferences("settings", Context.MODE_PRIVATE);

        while (cursor.moveToNext()) {
            int categoryId = cursor.getInt(cursor.getColumnIndexOrThrow("category_id"));
            String categoryName = cursor.getString(cursor.getColumnIndexOrThrow("category_name"));
            double limitAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("limit_amount"));

            double spent = dataBaseHelper.getSpentForCategoryMonth(
                    userEmail, categoryId, selectedMonth, selectedYear);

            totalBudget += limitAmount;
            totalSpent += spent;
            budgetCount++;

            // Get alert threshold for this category
            int threshold = prefs.getInt(
                    PREF_ALERT_THRESHOLD + userEmail + "_" + categoryId, 90);

            // Check for alerts
            double percentSpent = (spent / limitAmount) * 100;
            if (percentSpent >= threshold) {
                String alertMsg;
                if (percentSpent >= 100) {
                    alertMsg = categoryName + ": Budget exceeded! ($" +
                            String.format("%.2f", spent) + " / $" +
                            String.format("%.2f", limitAmount) + ")";
                } else {
                    alertMsg = categoryName + ": " + String.format("%.0f", percentSpent) +
                            "% of budget used ($" + String.format("%.2f", spent) +
                            " / $" + String.format("%.2f", limitAmount) + ")";
                }
                alerts.add(alertMsg);
            }

            // Add budget item view
            View budgetItemView = createBudgetItemView(
                    categoryName, limitAmount, spent, percentSpent);
            budgetListContainer.addView(budgetItemView);
        }
        cursor.close();

        // Update summary
        double remaining = totalBudget - totalSpent;
        tvBudgetSummary.setText(String.format(
                "%d budget(s) • Total: $%.2f • Spent: $%.2f • Remaining: $%.2f",
                budgetCount, totalBudget, totalSpent, remaining));

        // Show alerts if any
        if (!alerts.isEmpty()) {
            cardAlerts.setVisibility(View.VISIBLE);
            for (String alert : alerts) {
                TextView alertView = new TextView(requireContext());
                alertView.setText("• " + alert);
                alertView.setTextSize(14);
                alertView.setTextColor(Color.parseColor("#E65100"));
                alertView.setPadding(0, 4, 0, 4);
                alertsContainer.addView(alertView);
            }
        } else {
            cardAlerts.setVisibility(View.GONE);
        }
    }

    private View createBudgetItemView(String categoryName, double limit,
                                      double spent, double percentSpent) {
        // Container
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, 12, 0, 12);

        // Category name and amounts row
        LinearLayout topRow = new LinearLayout(requireContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvCategory = new TextView(requireContext());
        tvCategory.setText(categoryName);
        tvCategory.setTextSize(16);
        tvCategory.setTextColor(resolveThemeColorValue(android.R.attr.textColorPrimary));
        tvCategory.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvAmounts = new TextView(requireContext());
        tvAmounts.setText(String.format("$%.2f / $%.2f", spent, limit));
        tvAmounts.setTextSize(14);
        tvAmounts.setTextColor(resolveThemeColorValue(android.R.attr.textColorSecondary));

        topRow.addView(tvCategory);
        topRow.addView(tvAmounts);

        // Progress bar
        ProgressBar progressBar = new ProgressBar(requireContext(),
                null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24);
        progressParams.topMargin = 8;
        progressBar.setLayoutParams(progressParams);
        progressBar.setMax(100);
        progressBar.setProgress((int) Math.min(percentSpent, 100));

        // Color based on percentage
        int progressColor;
        if (percentSpent >= 100) {
            progressColor = Color.parseColor("#D32F2F"); // Red
        } else if (percentSpent >= 75) {
            progressColor = Color.parseColor("#FF9800"); // Orange
        } else if (percentSpent >= 50) {
            progressColor = Color.parseColor("#FFC107"); // Yellow
        } else {
            progressColor = Color.parseColor("#4CAF50"); // Green
        }
        progressBar.getProgressDrawable().setColorFilter(
                progressColor, android.graphics.PorterDuff.Mode.SRC_IN);

        // Percentage and remaining row
        LinearLayout bottomRow = new LinearLayout(requireContext());
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bottomParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bottomParams.topMargin = 4;
        bottomRow.setLayoutParams(bottomParams);

        TextView tvPercent = new TextView(requireContext());
        tvPercent.setText(String.format("%.0f%% used", percentSpent));
        tvPercent.setTextSize(12);
        tvPercent.setTextColor(progressColor);
        tvPercent.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        double remaining = limit - spent;
        TextView tvRemaining = new TextView(requireContext());
        if (remaining >= 0) {
            tvRemaining.setText(String.format("$%.2f remaining", remaining));
            tvRemaining.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            tvRemaining.setText(String.format("$%.2f over budget", Math.abs(remaining)));
            tvRemaining.setTextColor(Color.parseColor("#D32F2F"));
        }
        tvRemaining.setTextSize(12);

        bottomRow.addView(tvPercent);
        bottomRow.addView(tvRemaining);

        container.addView(topRow);
        container.addView(progressBar);
        container.addView(bottomRow);

        // Divider
        View divider = new View(requireContext());
        divider.setBackgroundColor(Color.parseColor("#E0E0E0"));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        dividerParams.topMargin = 12;
        divider.setLayoutParams(dividerParams);
        container.addView(divider);

        return container;
    }

    /**
     * Creates a spinner adapter with visible text in both light and dark modes
     */
    private ArrayAdapter<String> createThemedSpinnerAdapter(List<String> items) {
        // Use custom layout with explicit text color
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                R.layout.spinner_item,
                new ArrayList<>(items)
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        return adapter;
    }

    /**
     * Gets the appropriate text color for spinner (always dark since background is white)
     */
    private int getSpinnerTextColor() {
        // Always use dark text since spinner background is white
        return Color.parseColor("#212121");
    }

    /**
     * Resolves a theme attribute to its actual color value
     */
    private int resolveThemeColorValue(int attr) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(attr, typedValue, true);

        if (typedValue.resourceId != 0) {
            return androidx.core.content.ContextCompat.getColor(requireContext(), typedValue.resourceId);
        }
        return typedValue.data;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh categories in case they were updated in settings
        loadExpenseCategories();
        // Refresh budget progress to show latest spending data
        loadBudgets();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            // Fragment is now visible, refresh data
            loadExpenseCategories();
            loadBudgets();
        }
    }

    /**
     * Helper class to hold category data
     */
    private static class CategoryItem {
        int id;
        String name;

        CategoryItem(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }
}