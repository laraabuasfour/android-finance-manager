package com.example.a1220075_1221484_courseproject.ui.expenses;

import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;

import java.util.Calendar;

public class ExpensesFragment extends Fragment {

    private DataBaseHelper db;

    // SharedPreferences keys for session management (logged-in user)
    private static final String PREF_SESSION = "session_pref";
    private static final String KEY_EMAIL = "logged_in_email";

    // Notification constants
    private static final String CHANNEL_ID = "budget_alerts";
    private static final String CHANNEL_NAME = "Budget Alerts";
    private static final int NOTIFICATION_ID_BASE = 1000;

    // Alert threshold preference key
    private static final String PREF_ALERT_THRESHOLD = "alert_threshold_";

    private String userEmail;

    // UI elements
    private EditText edtAmount, edtDate, edtDesc;
    private Spinner spCategory;
    private Button btnAdd;
    private ListView listExpenses;

    // CursorAdapters for list and category spinner
    private SimpleCursorAdapter expenseAdapter;
    private SimpleCursorAdapter catAdapter;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View root = inflater.inflate(R.layout.fragment_expenses, container, false);

        db = new DataBaseHelper(requireContext());

        // Read logged in email from SharedPreferences
        userEmail = requireContext()
                .getSharedPreferences(PREF_SESSION, Context.MODE_PRIVATE)
                .getString(KEY_EMAIL, null);

        // If no session found redirect user to login screen
        if (userEmail == null) {
            NavHostFragment.findNavController(this).navigate(R.id.nav_login);
            return root;
        }

        // Create notification channel for budget alerts
        createNotificationChannel();

        // Bind UI components
        edtAmount = root.findViewById(R.id.edtExpenseAmount);
        edtDate = root.findViewById(R.id.edtExpenseDate);
        edtDesc = root.findViewById(R.id.edtExpenseDescription);
        spCategory = root.findViewById(R.id.spinnerExpenseCategory);
        btnAdd = root.findViewById(R.id.btnAddExpense);
        listExpenses = root.findViewById(R.id.listExpenses);

        // Setup spinner and list
        setupCategorySpinner();
        setupExpensesList();

        // Add new expense transaction
        btnAdd.setOnClickListener(v -> addExpense());

        return root;
    }

    // ===================== NOTIFICATION CHANNEL =====================
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications for budget limit alerts");

            NotificationManager notificationManager =
                    requireContext().getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    // ===================== CATEGORY SPINNER =====================
    // Load expense categories for this user into spinner
    private void setupCategorySpinner() {
        Cursor catCursor = db.getExpenseCategoriesCursor(userEmail);

        catAdapter = new SimpleCursorAdapter(
                requireContext(),
                R.layout.spinner_item,
                catCursor,
                new String[]{"name"},
                new int[]{android.R.id.text1},
                0
        );
        catAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCategory.setAdapter(catAdapter);
    }

    // Get selected category_id from spinner
    private int getSelectedCategoryId(Spinner sp) {
        Cursor c = (Cursor) sp.getSelectedItem();
        if (c == null) return -1;
        return c.getInt(c.getColumnIndexOrThrow("_id"));
    }

    // ===================== EXPENSE LIST =====================
    // Load expense transactions and show Edit/Delete buttons in each row
    private void setupExpensesList() {
        Cursor cursor = db.getAllExpenses(userEmail);

        expenseAdapter = new SimpleCursorAdapter(
                requireContext(),
                R.layout.row_transaction,
                cursor,
                // Bind text fields + dummy binding for buttons
                new String[]{"amount", "category_name", "date", "description", "_id", "_id"},
                new int[]{
                        R.id.txtRowAmount,
                        R.id.txtRowCategory,
                        R.id.txtRowDate,
                        R.id.txtRowDesc,
                        R.id.btnEdit,
                        R.id.btnDelete
                },
                0
        );

        // Custom binding: format amount + handle Edit/Delete buttons
        expenseAdapter.setViewBinder((view, c, columnIndex) -> {

            // Read transaction data from cursor (used for buttons)
            int transactionId = c.getInt(c.getColumnIndexOrThrow("_id"));
            double amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
            String date = c.getString(c.getColumnIndexOrThrow("date"));
            String desc = c.getString(c.getColumnIndexOrThrow("description"));
            int categoryId = c.getInt(c.getColumnIndexOrThrow("category_id"));

            // Format amount text
            if (view.getId() == R.id.txtRowAmount) {
                ((TextView) view).setText("Amount: " + amount);
                return true;
            }

            // Make sure the Edit button keeps its text and works
            if (view.getId() == R.id.btnEdit) {
                ((Button) view).setText("Edit");
                view.setOnClickListener(v ->
                        showEditDialog(transactionId, amount, date, desc, categoryId)
                );
                return true;
            }

            // Make sure the Delete button keeps its text and works
            if (view.getId() == R.id.btnDelete) {
                ((Button) view).setText("Delete");
                view.setOnClickListener(v -> {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Delete Expense")
                            .setMessage("Delete this expense transaction?")
                            .setPositiveButton("Yes", (d, w) -> {
                                // pass email
                                db.deleteExpense(userEmail, transactionId);
                                reloadExpenses();
                            })
                            .setNegativeButton("No", null)
                            .show();
                });
                return true;
            }

            return false;
        });

        listExpenses.setAdapter(expenseAdapter);
    }

    // Refresh list after add/edit/delete
    private void reloadExpenses() {
        Cursor newCursor = db.getAllExpenses(userEmail);
        Cursor old = expenseAdapter.swapCursor(newCursor);
        if (old != null) old.close();
    }

    // ===================== ADD EXPENSE =====================
    // Insert new expense after validating inputs
    private void addExpense() {
        String amountStr = edtAmount.getText().toString().trim();
        String dateStr = edtDate.getText().toString().trim();
        String descStr = edtDesc.getText().toString().trim();
        int categoryId = getSelectedCategoryId(spCategory);
        String categoryName = getSelectedCategoryName(spCategory);

        if (!validateInputs(amountStr, dateStr, categoryId)) return;

        double amount = Double.parseDouble(amountStr);
        db.insertExpense(userEmail, categoryId, amount, dateStr, descStr);

        // Check budget and show alert/notification if needed
        checkBudgetAndNotify(categoryId, categoryName, dateStr);

        // Clear inputs
        edtAmount.setText("");
        edtDate.setText("");
        edtDesc.setText("");

        reloadExpenses();
        Toast.makeText(requireContext(), "Expense added", Toast.LENGTH_SHORT).show();
    }

    // ===================== BUDGET CHECK & NOTIFICATION =====================
    private void checkBudgetAndNotify(int categoryId, String categoryName, String dateStr) {
        // Parse month and year from the expense date
        int month, year;
        try {
            String[] parts = dateStr.split("-");
            year = Integer.parseInt(parts[0]);
            month = Integer.parseInt(parts[1]);
        } catch (Exception e) {
            // If date parsing fails, use current month/year
            Calendar cal = Calendar.getInstance();
            month = cal.get(Calendar.MONTH) + 1;
            year = cal.get(Calendar.YEAR);
        }

        // Get budget limit for this category
        double budgetLimit = db.getBudgetLimit(userEmail, categoryId, month, year);

        // If no budget set, return
        if (budgetLimit <= 0) return;

        // Get total spent for this category in this month
        double totalSpent = db.getSpentForCategoryMonth(userEmail, categoryId, month, year);

        // Calculate percentage spent
        double percentSpent = (totalSpent / budgetLimit) * 100;

        // Get user's alert threshold preference (default 90%)
        SharedPreferences prefs = requireContext()
                .getSharedPreferences("settings", Context.MODE_PRIVATE);
        int alertThreshold = prefs.getInt(
                PREF_ALERT_THRESHOLD + userEmail + "_" + categoryId, 90);

        // Check if threshold exceeded
        if (percentSpent >= alertThreshold) {
            String title;
            String message;
            double remaining = budgetLimit - totalSpent;

            if (percentSpent >= 100) {
                // Budget exceeded
                title = "⚠️ Budget Exceeded!";
                message = String.format(
                        "You've exceeded your %s budget!\nSpent: $%.2f / $%.2f (%.0f%%)\nOver by: $%.2f",
                        categoryName, totalSpent, budgetLimit, percentSpent, Math.abs(remaining)
                );
                // Show dialog alert
                showBudgetExceededDialog(categoryName, totalSpent, budgetLimit, percentSpent);
            } else {
                // Approaching limit - threshold reached
                title = "⚠️ Budget Alert";
                message = String.format(
                        "You've used %.0f%% of your %s budget.\nSpent: $%.2f / $%.2f\nRemaining: $%.2f",
                        percentSpent, categoryName, totalSpent, budgetLimit, remaining
                );
                // Show dialog alert for threshold reached
                showBudgetThresholdDialog(categoryName, totalSpent, budgetLimit, percentSpent, remaining, alertThreshold);
            }

            // Show notification for both cases
            showBudgetNotification(title, message, categoryId);
        }
    }

    private void showBudgetThresholdDialog(String categoryName, double spent,
                                           double limit, double percent,
                                           double remaining, int threshold) {
        new AlertDialog.Builder(requireContext())
                .setTitle("⚠️ Budget Alert")
                .setMessage(String.format(
                        "You've reached %d%% of your budget for %s!\n\n" +
                                "Budget: $%.2f\n" +
                                "Spent: $%.2f (%.0f%%)\n" +
                                "Remaining: $%.2f\n\n" +
                                "Consider reducing spending in this category.",
                        threshold, categoryName, limit, spent, percent, remaining
                ))
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showBudgetExceededDialog(String categoryName, double spent,
                                          double limit, double percent) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Budget Exceeded!")
                .setMessage(String.format(
                        "Warning: You've exceeded your budget for %s!\n\n" +
                                "Budget: $%.2f\n" +
                                "Spent: $%.2f\n" +
                                "Over by: $%.2f (%.0f%%)",
                        categoryName, limit, spent, spent - limit, percent
                ))
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showBudgetNotification(String title, String message, int categoryId) {
        try {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(
                    requireContext(), CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);

            NotificationManagerCompat notificationManager =
                    NotificationManagerCompat.from(requireContext());

            // Use category ID to create unique notification ID
            int notificationId = NOTIFICATION_ID_BASE + categoryId;

            // Check for notification permission (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (requireContext().checkSelfPermission(
                        android.Manifest.permission.POST_NOTIFICATIONS)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    notificationManager.notify(notificationId, builder.build());
                }
            } else {
                notificationManager.notify(notificationId, builder.build());
            }
        } catch (SecurityException e) {
            // Notification permission not granted, just show toast instead
            Toast.makeText(requireContext(), title + "\n" + message, Toast.LENGTH_LONG).show();
        }
    }

    // Basic validation for amount, date format, and category selection
    private boolean validateInputs(String amountStr, String dateStr, int categoryId) {
        boolean ok = true;

        if (TextUtils.isEmpty(amountStr)) {
            edtAmount.setError("Required");
            ok = false;
        }

        if (TextUtils.isEmpty(dateStr)) {
            edtDate.setError("Required (yyyy-MM-dd)");
            ok = false;
        } else if (!dateStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
            edtDate.setError("Use yyyy-MM-dd");
            ok = false;
        }

        if (categoryId == -1) {
            Toast.makeText(requireContext(),
                    "No expense categories. Add in Settings.",
                    Toast.LENGTH_LONG).show();
            ok = false;
        }

        if (ok) {
            try {
                double a = Double.parseDouble(amountStr);
                if (a <= 0) {
                    edtAmount.setError("Amount must be > 0");
                    ok = false;
                }
            } catch (Exception e) {
                edtAmount.setError("Invalid number");
                ok = false;
            }
        }

        return ok;
    }

    // ===================== EDIT DIALOG =====================
    // Show edit dialog to update an existing expense transaction
    private void showEditDialog(int transactionId, double oldAmount, String oldDate,
                                String oldDesc, int oldCategoryId) {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_edit_expense, null, false);

        EditText edtEditAmount = dialogView.findViewById(R.id.edtEditExpenseAmount);
        EditText edtEditDate = dialogView.findViewById(R.id.edtEditExpenseDate);
        EditText edtEditDesc = dialogView.findViewById(R.id.edtEditExpenseDescription);
        Spinner spEditCat = dialogView.findViewById(R.id.spinnerEditExpenseCategory);

        // Fill old values
        edtEditAmount.setText(String.valueOf(oldAmount));
        edtEditDate.setText(oldDate);
        edtEditDesc.setText(oldDesc == null ? "" : oldDesc);

        // Load categories for edit spinner
        Cursor catCursor = db.getExpenseCategoriesCursor(userEmail);
        SimpleCursorAdapter editCatAdapter = new SimpleCursorAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                catCursor,
                new String[]{"name"},
                new int[]{android.R.id.text1},
                0
        );
        editCatAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEditCat.setAdapter(editCatAdapter);

        // Pre select old category
        setSpinnerToCategoryId(spEditCat, oldCategoryId);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Edit Expense")
                .setView(dialogView)
                .setPositiveButton("Save", null) // we override to prevent auto-dismiss on validation fail
                .setNegativeButton("Cancel", (d, w) -> {
                    // Close cursor to prevent memory leak
                    if (catCursor != null) catCursor.close();
                })
                .create();

        dialog.setOnShowListener(dlg -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String amountStr = edtEditAmount.getText().toString().trim();
                String dateStr = edtEditDate.getText().toString().trim();
                String descStr = edtEditDesc.getText().toString().trim();
                int newCatId = getSelectedCategoryId(spEditCat);
                String newCatName = getSelectedCategoryName(spEditCat);

                // Simple validation for edit values
                if (!amountStr.matches("\\d+(\\.\\d+)?")) {
                    Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!dateStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    Toast.makeText(requireContext(), "Invalid date (yyyy-MM-dd)", Toast.LENGTH_SHORT).show();
                    return;
                }

                double amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    Toast.makeText(requireContext(), "Amount must be > 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                // pass email + new DB signature
                db.updateExpense(userEmail, transactionId, newCatId, amount, dateStr, descStr);

                // Check budget after update
                checkBudgetAndNotify(newCatId, newCatName, dateStr);

                reloadExpenses();
                Toast.makeText(requireContext(), "Updated", Toast.LENGTH_SHORT).show();

                // Close cursor + dismiss
                if (catCursor != null) catCursor.close();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    // Get category name from edit dialog spinner
    private String getSelectedCategoryName(Spinner sp) {
        Cursor c = (Cursor) sp.getSelectedItem();
        if (c == null) return "";
        return c.getString(c.getColumnIndexOrThrow("name"));
    }

    // Set spinner selection to a specific category_id
    private void setSpinnerToCategoryId(Spinner spinner, int categoryId) {
        for (int i = 0; i < spinner.getCount(); i++) {
            Cursor item = (Cursor) spinner.getItemAtPosition(i);
            int id = item.getInt(item.getColumnIndexOrThrow("_id"));
            if (id == categoryId) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Close cursors to prevent memory leaks
        if (expenseAdapter != null && expenseAdapter.getCursor() != null)
            expenseAdapter.getCursor().close();
        if (catAdapter != null && catAdapter.getCursor() != null)
            catAdapter.getCursor().close();
    }
}