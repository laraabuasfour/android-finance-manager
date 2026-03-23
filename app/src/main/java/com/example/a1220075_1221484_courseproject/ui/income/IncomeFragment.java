package com.example.a1220075_1221484_courseproject.ui.income;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;

public class IncomeFragment extends Fragment {

    private DataBaseHelper db;

    // SharedPreferences keys for session management
    private static final String PREF_SESSION = "session_pref";
    private static final String KEY_EMAIL = "logged_in_email";

    private String userEmail;

    // UI elements
    private EditText edtAmount, edtDate, edtDesc;
    private Spinner spCategory;
    private Button btnAdd;
    private ListView listIncome;

    // Adapters
    private SimpleCursorAdapter incomeAdapter;
    private SimpleCursorAdapter catAdapter;
    
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View root = inflater.inflate(R.layout.fragment_income, container, false);

        db = new DataBaseHelper(requireContext());

        // Get logged-in user email from SharedPreferences
        userEmail = requireContext()
                .getSharedPreferences(PREF_SESSION, Context.MODE_PRIVATE)
                .getString(KEY_EMAIL, null);

        // If user not logged in then go to login screen
        if (userEmail == null) {
            NavHostFragment.findNavController(this).navigate(R.id.nav_login);
            return root;
        }

        // Ensure default categories exist
//        db.ensureDefaultCategories(userEmail);

        // Bind UI elements
        edtAmount = root.findViewById(R.id.edtIncomeAmount);
        edtDate = root.findViewById(R.id.edtIncomeDate);
        edtDesc = root.findViewById(R.id.edtIncomeDescription);
        spCategory = root.findViewById(R.id.spinnerIncomeCategory);
        btnAdd = root.findViewById(R.id.btnAddIncome);
        listIncome = root.findViewById(R.id.listIncome);

        // Load spinner and list data
        setupCategorySpinner();
        setupIncomeList();

        // Add new income transaction
        btnAdd.setOnClickListener(v -> addIncome());

        return root;
    }

    // ===================== CATEGORY SPINNER =====================
    // Load income categories for this user into spinner
    private void setupCategorySpinner() {
        Cursor catCursor = db.getIncomeCategoriesCursor(userEmail);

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

    // ===================== INCOME LIST =====================
    // Load income transactions and show Edit/Delete buttons
    private void setupIncomeList() {
        Cursor cursor = db.getAllIncome(userEmail);

        incomeAdapter = new SimpleCursorAdapter(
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

        // Custom binding for buttons and amount formatting
        incomeAdapter.setViewBinder((view, c, columnIndex) -> {

            // Read transaction data from cursor
            int transactionId = c.getInt(c.getColumnIndexOrThrow("_id"));
            double amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
            String date = c.getString(c.getColumnIndexOrThrow("date"));
            String desc = c.getString(c.getColumnIndexOrThrow("description"));
            int categoryId = c.getInt(c.getColumnIndexOrThrow("category_id"));

            // Show formatted amount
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
                            .setTitle("Delete Income")
                            .setMessage("Delete this income transaction?")
                            .setPositiveButton("Yes", (d, w) -> {
                                // pass email
                                db.deleteIncome(userEmail, transactionId);
                                reloadIncome();
                            })
                            .setNegativeButton("No", null)
                            .show();
                });
                return true;
            }

            return false;
        });

        listIncome.setAdapter(incomeAdapter);
    }

    // Refresh list after add/edit/delete
    private void reloadIncome() {
        Cursor newCursor = db.getAllIncome(userEmail);
        Cursor old = incomeAdapter.swapCursor(newCursor);
        if (old != null) old.close();
    }

    // ===================== ADD INCOME =====================
    private void addIncome() {
        String amountStr = edtAmount.getText().toString().trim();
        String dateStr = edtDate.getText().toString().trim();
        String descStr = edtDesc.getText().toString().trim();
        int categoryId = getSelectedCategoryId(spCategory);

        if (!validateInputs(amountStr, dateStr, categoryId)) return;

        double amount = Double.parseDouble(amountStr);
        db.insertIncome(userEmail, categoryId, amount, dateStr, descStr);

        // Clear inputs
        edtAmount.setText("");
        edtDate.setText("");
        edtDesc.setText("");

        reloadIncome();
        Toast.makeText(requireContext(), "Income added", Toast.LENGTH_SHORT).show();
    }

    // Input validation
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
                    "No income categories. Add in Settings.",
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
    private void showEditDialog(int transactionId, double oldAmount, String oldDate,
                                String oldDesc, int oldCategoryId) {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_edit_income, null, false);

        EditText edtEditAmount = dialogView.findViewById(R.id.edtEditIncomeAmount);
        EditText edtEditDate = dialogView.findViewById(R.id.edtEditIncomeDate);
        EditText edtEditDesc = dialogView.findViewById(R.id.edtEditIncomeDescription);
        Spinner spEditCat = dialogView.findViewById(R.id.spinnerEditIncomeCategory);

        // Fill old values
        edtEditAmount.setText(String.valueOf(oldAmount));
        edtEditDate.setText(oldDate);
        edtEditDesc.setText(oldDesc == null ? "" : oldDesc);

        // Load categories
        Cursor catCursor = db.getIncomeCategoriesCursor(userEmail);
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

        // Pre select the old category
        setSpinnerToCategoryId(spEditCat, oldCategoryId);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Edit Income")
                .setView(dialogView)
                .setPositiveButton("Save", null) // prevent auto-dismiss if invalid
                .setNegativeButton("Cancel", (d, which) -> {
                    if (catCursor != null) catCursor.close();
                })
                .create();

        dialog.setOnShowListener(dlg -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {

                // Read new values
                String amountStr = edtEditAmount.getText().toString().trim();
                String dateStr = edtEditDate.getText().toString().trim();
                String descStr = edtEditDesc.getText().toString().trim();
                int newCatId = getSelectedCategoryId(spEditCat);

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

                // Update record in DB
                // pass email + new DB signature
                db.updateIncome(userEmail, transactionId, newCatId, amount, dateStr, descStr);

                // Refresh list
                reloadIncome();
                Toast.makeText(requireContext(), "Updated", Toast.LENGTH_SHORT).show();

                if (catCursor != null) catCursor.close();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    // Set spinner selection by category_id
    private void setSpinnerToCategoryId(Spinner spinner, int categoryId) {
        for (int i = 0; i < spinner.getCount(); i++) {
            Cursor item = (Cursor) spinner.getItemAtPosition(i);
            if (item.getInt(item.getColumnIndexOrThrow("_id")) == categoryId) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (incomeAdapter != null && incomeAdapter.getCursor() != null)
            incomeAdapter.getCursor().close();
        if (catAdapter != null && catAdapter.getCursor() != null)
            catAdapter.getCursor().close();
    }
}
