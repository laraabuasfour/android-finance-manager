package com.example.a1220075_1221484_courseproject.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class SettingsFragment extends Fragment {

    private RadioGroup themeGroup, periodGroup;
    private DataBaseHelper dataBaseHelper;
    private SharedPreferences prefs;
    private String userEmail;

    // Income category views
    private Spinner spinnerIncomeCategories;
    private TextInputEditText editIncomeCategoryName;
    private MaterialButton btnAddIncomeCategory, btnUpdateIncomeCategory, btnDeleteIncomeCategory;
    private List<String> incomeCategories;
    private String selectedIncomeCategory = null;

    // Expense category views
    private Spinner spinnerExpenseCategories;
    private TextInputEditText editExpenseCategoryName;
    private MaterialButton btnAddExpenseCategory, btnUpdateExpenseCategory, btnDeleteExpenseCategory;
    private List<String> expenseCategories;
    private String selectedExpenseCategory = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        // Initialize database helper
        dataBaseHelper = new DataBaseHelper(requireContext());

        // Theme and period views
        themeGroup = view.findViewById(R.id.theme_radio_group);
        periodGroup = view.findViewById(R.id.period_radio_group);

        // Income category views
        spinnerIncomeCategories = view.findViewById(R.id.spinner_income_categories);
        editIncomeCategoryName = view.findViewById(R.id.edit_income_category_name);
        btnAddIncomeCategory = view.findViewById(R.id.btn_add_income_category);
        btnUpdateIncomeCategory = view.findViewById(R.id.btn_update_income_category);
        btnDeleteIncomeCategory = view.findViewById(R.id.btn_delete_income_category);

        // Expense category views
        spinnerExpenseCategories = view.findViewById(R.id.spinner_expense_categories);
        editExpenseCategoryName = view.findViewById(R.id.edit_expense_category_name);
        btnAddExpenseCategory = view.findViewById(R.id.btn_add_expense_category);
        btnUpdateExpenseCategory = view.findViewById(R.id.btn_update_expense_category);
        btnDeleteExpenseCategory = view.findViewById(R.id.btn_delete_expense_category);

        prefs = requireActivity().getSharedPreferences("settings", Context.MODE_PRIVATE);

        SharedPreferences sessionPrefs = requireActivity().getSharedPreferences("session_pref", Context.MODE_PRIVATE);

        userEmail = sessionPrefs.getString("logged_in_email", "");

        loadSettings(userEmail);
        setupListeners(userEmail);

        // Setup category management
        setupIncomeCategories();
        setupExpenseCategories();

        return view;
    }

    private void loadSettings(String userEmail) {

        SharedPreferences prefs = requireActivity().getSharedPreferences("settings", Context.MODE_PRIVATE);
        String theme = prefs.getString(userEmail + "_theme", "light");
        String period = prefs.getString(userEmail + "_period", "monthly");

        themeGroup.check(
                theme.equals("dark") ? R.id.radio_dark : R.id.radio_light
        );

        switch (period) {
            case "daily":
                periodGroup.check(R.id.radio_daily);
                break;
            case "weekly":
                periodGroup.check(R.id.radio_weekly);
                break;
            default:
                periodGroup.check(R.id.radio_monthly);
        }
    }

    private void setupListeners(String userEmail) {

        SharedPreferences prefs = requireActivity().getSharedPreferences("settings", Context.MODE_PRIVATE);

        themeGroup.setOnCheckedChangeListener((group, checkedId) -> {

            String theme;

            if (checkedId == R.id.radio_dark) {
                theme = "dark";
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                theme = "light";
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }

            // Preserve existing period
            String period = prefs.getString(userEmail + "_period", "monthly");

            prefs.edit()
                    .putString(userEmail + "_theme", theme)
                    .putString(userEmail + "_period", period)
                    .apply();
        });

        periodGroup.setOnCheckedChangeListener((group, checkedId) -> {

            String period =
                    checkedId == R.id.radio_daily ? "daily" :
                            checkedId == R.id.radio_weekly ? "weekly" : "monthly";

            // Preserve existing theme
            String theme = prefs.getString(userEmail + "_theme", "light");

            prefs.edit()
                    .putString(userEmail + "_theme", theme)
                    .putString(userEmail + "_period", period)
                    .apply();
        });
    }

    // ==================== THEME-AWARE SPINNER ADAPTER ====================

    /**
     * Creates a theme-aware ArrayAdapter that works in both light and dark modes
     */
    private ArrayAdapter<String> createThemedSpinnerAdapter(List<String> items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                items
        ) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                // Use theme-aware text color
                textView.setTextColor(getResources().getColor(
                        resolveThemeColor(android.R.attr.textColorPrimary),
                        requireContext().getTheme()
                ));
                return view;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = (TextView) view;
                // Use theme-aware text color for dropdown
                textView.setTextColor(getResources().getColor(
                        resolveThemeColor(android.R.attr.textColorPrimary),
                        requireContext().getTheme()
                ));
                textView.setPadding(32, 24, 32, 24);
                return view;
            }
        };

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    /**
     * Resolves a theme attribute to its color resource ID
     */
    private int resolveThemeColor(int attr) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.resourceId;
    }

    // ==================== INCOME CATEGORIES ====================

    private void setupIncomeCategories() {
        loadIncomeCategories();

        spinnerIncomeCategories.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // Skip "Select a category..." placeholder
                    selectedIncomeCategory = incomeCategories.get(position);
                    editIncomeCategoryName.setText(selectedIncomeCategory);
                } else {
                    selectedIncomeCategory = null;
                    editIncomeCategoryName.setText("");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedIncomeCategory = null;
            }
        });

        btnAddIncomeCategory.setOnClickListener(v -> addIncomeCategory());
        btnUpdateIncomeCategory.setOnClickListener(v -> updateIncomeCategory());
        btnDeleteIncomeCategory.setOnClickListener(v -> deleteIncomeCategory());
    }

    private void loadIncomeCategories() {
        incomeCategories = new ArrayList<>();
        incomeCategories.add("Select a category..."); // Placeholder

        // Load categories from database based on logged-in user email
        List<String> dbCategories = dataBaseHelper.getIncomeCategories(userEmail);
        incomeCategories.addAll(dbCategories);

        ArrayAdapter<String> incomeAdapter = createThemedSpinnerAdapter(incomeCategories);
        spinnerIncomeCategories.setAdapter(incomeAdapter);
    }

    private void addIncomeCategory() {
        String categoryName = editIncomeCategoryName.getText() != null
                ? editIncomeCategoryName.getText().toString().trim() : "";

        if (categoryName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent adding "Other" as it's a reserved category
        if (categoryName.equals("Other")) {
            Toast.makeText(requireContext(), "'Other' is a reserved category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if category already exists
        if (incomeCategories.contains(categoryName)) {
            Toast.makeText(requireContext(), "Category already exists", Toast.LENGTH_SHORT).show();
            return;
        }

        // Add to database
        boolean success = dataBaseHelper.addIncomeCategory(userEmail, categoryName);

        if (success) {
            Toast.makeText(requireContext(), "Category added successfully", Toast.LENGTH_SHORT).show();
            editIncomeCategoryName.setText("");
            loadIncomeCategories();
            spinnerIncomeCategories.setSelection(0);
        } else {
            Toast.makeText(requireContext(), "Failed to add category", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateIncomeCategory() {
        if (selectedIncomeCategory == null || selectedIncomeCategory.equals("Select a category...")) {
            Toast.makeText(requireContext(), "Please select a category to update", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent renaming of "Other" category
        if (selectedIncomeCategory.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot rename the 'Other' category", Toast.LENGTH_SHORT).show();
            return;
        }

        String newName = editIncomeCategoryName.getText() != null
                ? editIncomeCategoryName.getText().toString().trim() : "";

        if (newName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a new category name", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newName.equals(selectedIncomeCategory)) {
            Toast.makeText(requireContext(), "New name is the same as the current name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent renaming to "Other"
        if (newName.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot use 'Other' as a category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Update in database
        boolean success = dataBaseHelper.updateIncomeCategory(userEmail, selectedIncomeCategory, newName);

        if (success) {
            Toast.makeText(requireContext(), "Category updated successfully", Toast.LENGTH_SHORT).show();
            editIncomeCategoryName.setText("");
            loadIncomeCategories();
            spinnerIncomeCategories.setSelection(0);
            selectedIncomeCategory = null;
        } else {
            Toast.makeText(requireContext(), "Failed to update category", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteIncomeCategory() {
        if (selectedIncomeCategory == null || selectedIncomeCategory.equals("Select a category...")) {
            Toast.makeText(requireContext(), "Please select a category to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent deletion of "Other" category
        if (selectedIncomeCategory.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot delete the 'Other' category", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get transaction count for warning
        int transactionCount = dataBaseHelper.getTransactionCountForCategory(
                userEmail, selectedIncomeCategory, "income");

        String message = "Are you sure you want to delete \"" + selectedIncomeCategory + "\"?";
        if (transactionCount > 0) {
            message += "\n\nWarning: This will also delete " + transactionCount + " transaction(s) using this category.";
        }

        // Show confirmation dialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Category")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean success = dataBaseHelper.deleteIncomeCategory(userEmail, selectedIncomeCategory);

                    if (success) {
                        Toast.makeText(requireContext(), "Category deleted successfully", Toast.LENGTH_SHORT).show();
                        editIncomeCategoryName.setText("");
                        loadIncomeCategories();
                        spinnerIncomeCategories.setSelection(0);
                        selectedIncomeCategory = null;
                    } else {
                        Toast.makeText(requireContext(), "Failed to delete category", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==================== EXPENSE CATEGORIES ====================

    private void setupExpenseCategories() {
        loadExpenseCategories();

        spinnerExpenseCategories.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // Skip "Select a category..." placeholder
                    selectedExpenseCategory = expenseCategories.get(position);
                    editExpenseCategoryName.setText(selectedExpenseCategory);
                } else {
                    selectedExpenseCategory = null;
                    editExpenseCategoryName.setText("");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedExpenseCategory = null;
            }
        });

        btnAddExpenseCategory.setOnClickListener(v -> addExpenseCategory());
        btnUpdateExpenseCategory.setOnClickListener(v -> updateExpenseCategory());
        btnDeleteExpenseCategory.setOnClickListener(v -> deleteExpenseCategory());
    }

    private void loadExpenseCategories() {
        expenseCategories = new ArrayList<>();
        expenseCategories.add("Select a category..."); // Placeholder

        // Load categories from database based on logged-in user email
        List<String> dbCategories = dataBaseHelper.getExpenseCategories(userEmail);
        expenseCategories.addAll(dbCategories);

        ArrayAdapter<String> expenseAdapter = createThemedSpinnerAdapter(expenseCategories);
        spinnerExpenseCategories.setAdapter(expenseAdapter);
    }

    private void addExpenseCategory() {
        String categoryName = editExpenseCategoryName.getText() != null
                ? editExpenseCategoryName.getText().toString().trim() : "";

        if (categoryName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent adding "Other" as it's a reserved category
        if (categoryName.equals("Other")) {
            Toast.makeText(requireContext(), "'Other' is a reserved category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if category already exists
        if (expenseCategories.contains(categoryName)) {
            Toast.makeText(requireContext(), "Category already exists", Toast.LENGTH_SHORT).show();
            return;
        }

        // Add to database
        boolean success = dataBaseHelper.addExpenseCategory(userEmail, categoryName);

        if (success) {
            Toast.makeText(requireContext(), "Category added successfully", Toast.LENGTH_SHORT).show();
            editExpenseCategoryName.setText("");
            loadExpenseCategories();
            spinnerExpenseCategories.setSelection(0);
        } else {
            Toast.makeText(requireContext(), "Failed to add category", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateExpenseCategory() {
        if (selectedExpenseCategory == null || selectedExpenseCategory.equals("Select a category...")) {
            Toast.makeText(requireContext(), "Please select a category to update", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent renaming of "Other" category
        if (selectedExpenseCategory.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot rename the 'Other' category", Toast.LENGTH_SHORT).show();
            return;
        }

        String newName = editExpenseCategoryName.getText() != null
                ? editExpenseCategoryName.getText().toString().trim() : "";

        if (newName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a new category name", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newName.equals(selectedExpenseCategory)) {
            Toast.makeText(requireContext(), "New name is the same as the current name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent renaming to "Other"
        if (newName.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot use 'Other' as a category name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Update in database
        boolean success = dataBaseHelper.updateExpenseCategory(userEmail, selectedExpenseCategory, newName);

        if (success) {
            Toast.makeText(requireContext(), "Category updated successfully", Toast.LENGTH_SHORT).show();
            editExpenseCategoryName.setText("");
            loadExpenseCategories();
            spinnerExpenseCategories.setSelection(0);
            selectedExpenseCategory = null;
        } else {
            Toast.makeText(requireContext(), "Failed to update category", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteExpenseCategory() {
        if (selectedExpenseCategory == null || selectedExpenseCategory.equals("Select a category...")) {
            Toast.makeText(requireContext(), "Please select a category to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prevent deletion of "Other" category
        if (selectedExpenseCategory.equals("Other")) {
            Toast.makeText(requireContext(), "Cannot delete the 'Other' category", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get transaction count for warning
        int transactionCount = dataBaseHelper.getTransactionCountForCategory(
                userEmail, selectedExpenseCategory, "expense");

        String message = "Are you sure you want to delete \"" + selectedExpenseCategory + "\"?";
        if (transactionCount > 0) {
            message += "\n\nWarning: This will also delete " + transactionCount + " transaction(s) using this category.";
        }

        // Show confirmation dialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Category")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean success = dataBaseHelper.deleteExpenseCategory(userEmail, selectedExpenseCategory);

                    if (success) {
                        Toast.makeText(requireContext(), "Category deleted successfully", Toast.LENGTH_SHORT).show();
                        editExpenseCategoryName.setText("");
                        loadExpenseCategories();
                        spinnerExpenseCategories.setSelection(0);
                        selectedExpenseCategory = null;
                    } else {
                        Toast.makeText(requireContext(), "Failed to delete category", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}