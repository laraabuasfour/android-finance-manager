package com.example.a1220075_1221484_courseproject.ui.home;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private DataBaseHelper db;
    private String userEmail;

    // UI elements
    private Spinner spPeriod;
    private LinearLayout customRangeBox;
    private MaterialButton btnStartDate, btnEndDate, btnApply;
    private TextView txtTotalIncome, txtTotalExpense, txtBalance;
    private PieChart pieChart;
    private BarChart barChart;

    // Date range
    private String startDate, endDate;
    private Calendar calStart, calEnd;

    // Period options
    private static final String[] PERIODS = {"Daily", "Weekly", "Monthly", "Custom"};

    // Colors for charts
    private int textColor;
    private int backgroundColor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View root = inflater.inflate(R.layout.fragment_home, container, false);

        db = new DataBaseHelper(requireContext());

        // Get logged in user
        SharedPreferences sessionPrefs = requireContext()
                .getSharedPreferences("session_pref", Context.MODE_PRIVATE);
        userEmail = sessionPrefs.getString("logged_in_email", null);

        if (userEmail == null) {
            NavHostFragment.findNavController(this).navigate(R.id.nav_login);
            return root;
        }

        // Determine theme colors
        setupThemeColors();

        // Initialize views
        initViews(root);

        // Setup period spinner
        setupPeriodSpinner();

        // Setup date pickers
        setupDatePickers();

        // Apply button
        btnApply.setOnClickListener(v -> loadData());

        // Load user's default period preference
        loadDefaultPeriod();

        return root;
    }

    private void setupThemeColors() {
        // Check if dark mode is enabled
        int nightModeFlags = requireContext().getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;

        if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {
            // Dark mode
            textColor = Color.WHITE;
            backgroundColor = Color.TRANSPARENT;
        } else {
            // Light mode
            textColor = Color.parseColor("#212121");
            backgroundColor = Color.TRANSPARENT;
        }
    }

    private void initViews(View root) {
        spPeriod = root.findViewById(R.id.spPeriod);
        customRangeBox = root.findViewById(R.id.customRangeBox);
        btnStartDate = root.findViewById(R.id.btnStartDate);
        btnEndDate = root.findViewById(R.id.btnEndDate);
        btnApply = root.findViewById(R.id.btnApply);
        txtTotalIncome = root.findViewById(R.id.txtTotalIncome);
        txtTotalExpense = root.findViewById(R.id.txtTotalExpense);
        txtBalance = root.findViewById(R.id.txtBalance);
        pieChart = root.findViewById(R.id.pieIncomeExpense);
        barChart = root.findViewById(R.id.barExpensesByCategory);

        // Initialize calendars
        calStart = Calendar.getInstance();
        calEnd = Calendar.getInstance();
    }

    private void setupPeriodSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                requireContext(),
                R.layout.spinner_item,
                PERIODS
        ) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(Color.BLACK);
                }
                return view;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(Color.BLACK);
                    ((TextView) view).setBackgroundColor(Color.WHITE);
                }
                return view;
            }
        };
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spPeriod.setAdapter(adapter);

        spPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Force text color on selection
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(Color.BLACK);
                }

                if (position == 3) { // Custom
                    customRangeBox.setVisibility(View.VISIBLE);
                } else {
                    customRangeBox.setVisibility(View.GONE);
                    calculateDateRange(position);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadDefaultPeriod() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences("settings", Context.MODE_PRIVATE);
        String period = prefs.getString(userEmail + "_period", "monthly");

        int position = 2; // Default to monthly
        switch (period) {
            case "daily":
                position = 0;
                break;
            case "weekly":
                position = 1;
                break;
            case "monthly":
                position = 2;
                break;
        }

        spPeriod.setSelection(position);
        calculateDateRange(position);
        loadData();
    }

    private void calculateDateRange(int periodIndex) {
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        endDate = sdf.format(cal.getTime());

        switch (periodIndex) {
            case 0: // Daily
                startDate = endDate;
                break;
            case 1: // Weekly
                cal.add(Calendar.DAY_OF_YEAR, -7);
                startDate = sdf.format(cal.getTime());
                break;
            case 2: // Monthly
                cal.add(Calendar.MONTH, -1);
                startDate = sdf.format(cal.getTime());
                break;
        }
    }

    private void setupDatePickers() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        btnStartDate.setOnClickListener(v -> {
            DatePickerDialog dpd = new DatePickerDialog(requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        calStart.set(year, month, dayOfMonth);
                        startDate = sdf.format(calStart.getTime());
                        btnStartDate.setText(startDate);
                    },
                    calStart.get(Calendar.YEAR),
                    calStart.get(Calendar.MONTH),
                    calStart.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });

        btnEndDate.setOnClickListener(v -> {
            DatePickerDialog dpd = new DatePickerDialog(requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        calEnd.set(year, month, dayOfMonth);
                        endDate = sdf.format(calEnd.getTime());
                        btnEndDate.setText(endDate);
                    },
                    calEnd.get(Calendar.YEAR),
                    calEnd.get(Calendar.MONTH),
                    calEnd.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });
    }

    private void loadData() {
        if (startDate == null || endDate == null) {
            calculateDateRange(spPeriod.getSelectedItemPosition());
        }

        // Get totals
        double totalIncome = db.getTotalBetween(userEmail, "income", startDate, endDate);
        double totalExpense = db.getTotalBetween(userEmail, "expense", startDate, endDate);
        double balance = totalIncome - totalExpense;

        // Update text views
        txtTotalIncome.setText(String.format(Locale.US, "$%.2f", totalIncome));
        txtTotalExpense.setText(String.format(Locale.US, "$%.2f", totalExpense));
        txtBalance.setText(String.format(Locale.US, "$%.2f", balance));

        // Update balance color based on value
        if (balance >= 0) {
            txtBalance.setTextColor(Color.parseColor("#4CAF50")); // Green
        } else {
            txtBalance.setTextColor(Color.parseColor("#F44336")); // Red
        }

        // Update charts
        setupPieChart(totalIncome, totalExpense);
        setupBarChart();
    }

    private void setupPieChart(double income, double expense) {
        List<PieEntry> entries = new ArrayList<>();

        if (income > 0) {
            entries.add(new PieEntry((float) income, "Income"));
        }
        if (expense > 0) {
            entries.add(new PieEntry((float) expense, "Expenses"));
        }

        if (entries.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText("No data for selected period");
            pieChart.setNoDataTextColor(textColor);
            pieChart.invalidate();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");

        // Set colors
        List<Integer> colors = new ArrayList<>();
        colors.add(Color.parseColor("#4CAF50")); // Green for income
        colors.add(Color.parseColor("#F44336")); // Red for expenses
        dataSet.setColors(colors);

        // Configure data set
        dataSet.setValueTextSize(14f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueFormatter(new PercentFormatter(pieChart));
        dataSet.setSliceSpace(3f);

        PieData data = new PieData(dataSet);

        // Configure chart
        pieChart.setData(data);
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(backgroundColor);
        pieChart.setHoleRadius(40f);
        pieChart.setTransparentCircleRadius(45f);
        pieChart.setTransparentCircleColor(backgroundColor);
        pieChart.setTransparentCircleAlpha(50);

        // Center text
        pieChart.setDrawCenterText(true);
        pieChart.setCenterText("Income\nvs\nExpenses");
        pieChart.setCenterTextSize(14f);
        pieChart.setCenterTextColor(textColor);

        // Legend
        Legend legend = pieChart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(textColor);
        legend.setTextSize(12f);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);

        // Entry labels
        pieChart.setEntryLabelColor(Color.WHITE);
        pieChart.setEntryLabelTextSize(12f);

        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart() {
        Cursor cursor = db.getCategoryTotalsBetween(userEmail, "expense", startDate, endDate);

        if (cursor == null || cursor.getCount() == 0) {
            barChart.clear();
            barChart.setNoDataText("No expense data for selected period");
            barChart.setNoDataTextColor(textColor);
            barChart.invalidate();
            if (cursor != null) cursor.close();
            return;
        }

        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int index = 0;

        while (cursor.moveToNext()) {
            String categoryName = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            float total = cursor.getFloat(cursor.getColumnIndexOrThrow("total"));

            entries.add(new BarEntry(index, total));
            labels.add(categoryName);
            index++;
        }
        cursor.close();

        if (entries.isEmpty()) {
            barChart.clear();
            barChart.setNoDataText("No expense data for selected period");
            barChart.setNoDataTextColor(textColor);
            barChart.invalidate();
            return;
        }

        BarDataSet dataSet = new BarDataSet(entries, "Expenses by Category");

        // Set colors - use a variety of colors
        List<Integer> colors = new ArrayList<>();
        colors.add(Color.parseColor("#F44336")); // Red
        colors.add(Color.parseColor("#E91E63")); // Pink
        colors.add(Color.parseColor("#9C27B0")); // Purple
        colors.add(Color.parseColor("#673AB7")); // Deep Purple
        colors.add(Color.parseColor("#3F51B5")); // Indigo
        colors.add(Color.parseColor("#2196F3")); // Blue
        colors.add(Color.parseColor("#03A9F4")); // Light Blue
        colors.add(Color.parseColor("#00BCD4")); // Cyan
        colors.add(Color.parseColor("#009688")); // Teal
        colors.add(Color.parseColor("#FF9800")); // Orange
        dataSet.setColors(colors);

        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(textColor);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.6f);

        // Configure chart
        barChart.setData(data);
        barChart.getDescription().setEnabled(false);
        barChart.setFitBars(true);
        barChart.setDrawGridBackground(false);

        // X-Axis
        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(-45f);

        // Y-Axis Left
        YAxis leftAxis = barChart.getAxisLeft();
        leftAxis.setTextColor(textColor);
        leftAxis.setGridColor(Color.parseColor("#E0E0E0"));
        leftAxis.setAxisMinimum(0f);

        // Y-Axis Right - disable
        barChart.getAxisRight().setEnabled(false);

        // Legend
        Legend legend = barChart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(textColor);
        legend.setTextSize(12f);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);

        barChart.animateY(1000);
        barChart.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh theme colors in case theme changed
        setupThemeColors();
        // Reload data
        if (userEmail != null) {
            loadData();
        }
    }
}