package com.example.a1220075_1221484_courseproject.ui.login;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import android.util.Patterns;

import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.example.a1220075_1221484_courseproject.database.User;

public class LoginFragment extends Fragment {

    private LinearLayout loginBox, signupBox;
    private Button btnLoginTab, btnSignupTab;
    private DataBaseHelper databaseHelper;
    private NavController navController;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        databaseHelper = new DataBaseHelper(getActivity()); // Use getActivity() for the context
        navController = Navigation.findNavController(view);

        btnLoginTab = view.findViewById(R.id.btnLoginTab);
        btnSignupTab = view.findViewById(R.id.btnSignupTab);

        loginBox = view.findViewById(R.id.loginBox);
        signupBox = view.findViewById(R.id.signupBox);

        // Default view
        showLogin(view);

        btnLoginTab.setOnClickListener(v -> showLogin(view));
        btnSignupTab.setOnClickListener(v -> showSignup(view));
    }

    private void showLogin(View view) {
        loginBox.setVisibility(View.VISIBLE);
        signupBox.setVisibility(View.GONE);

        // clear edit fields from previous input
        EditText loginEmail = view.findViewById(R.id.login_email);
        EditText loginPassword = view.findViewById(R.id.login_password);
        loginEmail.setText("");
        loginPassword.setText("");

        authenticateLogin(view);
    }

    private void showSignup(View view) {
        loginBox.setVisibility(View.GONE);
        signupBox.setVisibility(View.VISIBLE);

        // clear edit fields from previous input
        EditText signupEmail = view.findViewById(R.id.signup_email);
        EditText firstName = view.findViewById(R.id.signup_firstname);
        EditText lastName = view.findViewById(R.id.signup_lastname);
        EditText signupPassword = view.findViewById(R.id.signup_password);
        EditText confirmPassword = view.findViewById(R.id.signup_confirm_password);

        signupEmail.setText("");
        firstName.setText("");
        lastName.setText("");
        signupPassword.setText("");
        confirmPassword.setText("");

        registerSignup(view);
    }

    private void authenticateLogin(View view){
        // Find Views
        Button loginButton = view.findViewById(R.id.login_button);
        EditText loginEmail = view.findViewById(R.id.login_email);
        EditText loginPassword = view.findViewById(R.id.login_password);
        CheckBox rememberMeCheckBox = view.findViewById(R.id.checkBox);

        loginButton.setOnClickListener(v -> {
            String email = loginEmail.getText().toString().trim();
            String password = loginPassword.getText().toString().trim();

            // Validate the input
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(getActivity(), "Please enter both username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check the user credentials against the database
            if (databaseHelper.checkUser(email, password) != -1) {
                // Success
                // Save logged-in user session
                SharedPreferences prefs = requireActivity().getSharedPreferences("session_pref", Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("logged_in_email", email);
                // Save remember-me choice
                editor.putBoolean("remember_me", rememberMeCheckBox.isChecked());

                SharedPreferences settingsPrefs = requireActivity().getSharedPreferences("settings", Context.MODE_PRIVATE);

                // If first time login → create default settings and default "Other" category
                if (!settingsPrefs.contains(email + "_theme")) {
                    settingsPrefs.edit()
                            .putString(email + "_theme", "light")
                            .putString(email + "_period", "monthly")
                            .apply();

                    // Add default "Other" category for both income and expense
                    ensureOtherCategoryExists(email);
                }

                // Load theme
                String theme = settingsPrefs.getString(email + "_theme", "light");

                if (theme.equals("dark")) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                }

                editor.apply();

                Toast.makeText(getActivity(), "Login successful!", Toast.LENGTH_SHORT).show();
                navigateToHome();
            } else {
                // Failure
                Toast.makeText(getActivity(), "Login failed. Invalid username or password.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void ensureOtherCategoryExists(String email) {
        // Add "Other" for income if it doesn't exist
        if (!databaseHelper.categoryExists(email, "Other", "income")) {
            databaseHelper.addIncomeCategory(email, "Other");
        }

        // Add "Other" for expense if it doesn't exist
        if (!databaseHelper.categoryExists(email, "Other", "expense")) {
            databaseHelper.addExpenseCategory(email, "Other");
        }
    }

    private void registerSignup(View view) {

        Button signUpButton = view.findViewById(R.id.signup_button);
        EditText emailET = view.findViewById(R.id.signup_email);
        EditText firstNameET = view.findViewById(R.id.signup_firstname);
        EditText lastNameET = view.findViewById(R.id.signup_lastname);
        EditText passwordET = view.findViewById(R.id.signup_password);
        EditText confirmPasswordET = view.findViewById(R.id.signup_confirm_password);

        signUpButton.setOnClickListener(v -> {

            // Reset previous errors
            emailET.setError(null);
            firstNameET.setError(null);
            lastNameET.setError(null);
            passwordET.setError(null);
            confirmPasswordET.setError(null);

            String email = emailET.getText().toString().trim();
            String firstName = firstNameET.getText().toString().trim();
            String lastName = lastNameET.getText().toString().trim();
            String password = passwordET.getText().toString();
            String confirmPassword = confirmPasswordET.getText().toString();

            boolean valid = true;

            // Email validation
            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailET.setError("Enter a valid email address");
                valid = false;
            }

            // First name validation
            if (firstName.length() < 3 || firstName.length() > 10) {
                firstNameET.setError("First name must be 3–10 characters");
                valid = false;
            }

            // Last name validation
            if (lastName.length() < 3 || lastName.length() > 10) {
                lastNameET.setError("Last name must be 3–10 characters");
                valid = false;
            }

            // Password validation
            if (!isValidPassword(password)) {
                passwordET.setError(
                        "6–12 chars, 1 uppercase, 1 lowercase, 1 number"
                );
                valid = false;
            }

            // Confirm password validation
            if (!password.equals(confirmPassword)) {
                confirmPasswordET.setError("Passwords do not match");
                valid = false;
            }

            // Stop if validation failed
            if (!valid) {
                Toast.makeText(getActivity(),
                        "Please fix the highlighted fields",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Insert user
            User newUser = new User(email, firstName, lastName, password);
            long result = databaseHelper.insertUser(newUser);

            if (result != -1) {
                // User created successfully - add default "Other" categories
                databaseHelper.addIncomeCategory(email, "Other");
                databaseHelper.addExpenseCategory(email, "Other");

                Toast.makeText(getActivity(), "Sign up successful!", Toast.LENGTH_SHORT).show();

                loginBox.setVisibility(View.VISIBLE);
                signupBox.setVisibility(View.GONE);
                authenticateLogin(view);
            } else {
                emailET.setError("Email already exists");
                Toast.makeText(getActivity(),
                        "Sign up failed, an account with this email already exists!",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isValidPassword(String password) {

        if (password.length() < 6 || password.length() > 12)
            return false;

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }

        return hasUpper && hasLower && hasDigit;
    }

    private void navigateToHome() {
        navController.navigate(R.id.nav_home);
    }

}