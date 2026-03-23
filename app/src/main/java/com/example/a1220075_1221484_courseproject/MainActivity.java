package com.example.a1220075_1221484_courseproject;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavInflater;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.example.a1220075_1221484_courseproject.databinding.ActivityMainBinding;
import com.google.android.material.navigation.NavigationView;

public class MainActivity extends AppCompatActivity {

    private AppBarConfiguration mAppBarConfiguration;
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.appBarMain.toolbar);

        DrawerLayout drawer = binding.drawerLayout;
        NavigationView navigationView = binding.navView;

        mAppBarConfiguration = new AppBarConfiguration.Builder(
                R.id.nav_home,
                R.id.nav_income,
                R.id.nav_expenses,
                R.id.nav_budget_goals,
                R.id.nav_settings,
                R.id.nav_profile
        ).setOpenableLayout(drawer).build();

        NavController navController =
                Navigation.findNavController(this, R.id.nav_host_fragment_content_main);

        // Decide start destination ONLY once
        if (savedInstanceState == null) {
            SharedPreferences sessionPrefs = getSharedPreferences("session_pref", MODE_PRIVATE);
            String email = sessionPrefs.getString("logged_in_email", null);
            boolean rememberMe = sessionPrefs.getBoolean("remember_me", false);

            DataBaseHelper dataBaseHelper = new DataBaseHelper(this);
            boolean userExists = (email != null && dataBaseHelper.getUserByEmail(email) != null);

            int startDestination;
            if (userExists && rememberMe) {
                startDestination = R.id.nav_home;
                // Apply theme only if user is logged in
                applyUserTheme();
            } else {
                // If email was present but user does not exist, clear the bad session
                if (email != null && !userExists) {
                    sessionPrefs.edit().clear().apply();
                }
                startDestination = R.id.nav_login;
                applyDefaultTheme();
            }

            NavInflater inflater = navController.getNavInflater();
            NavGraph navGraph = inflater.inflate(R.navigation.mobile_navigation);
            navGraph.setStartDestination(startDestination);
            navController.setGraph(navGraph);
        }

        // Navigate to login if trying to access settings without being logged in
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            if (destination.getId() == R.id.nav_settings) {
                SharedPreferences sessionPrefs = getSharedPreferences("session_pref", MODE_PRIVATE);
                String email = sessionPrefs.getString("logged_in_email", null);
                if (email == null) {
                    controller.navigate(R.id.nav_login);
                }
            }
        });

        NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
        NavigationUI.setupWithNavController(navigationView, navController);
    }

    private void applyUserTheme() {

        SharedPreferences sessionPrefs = getSharedPreferences("session_pref", MODE_PRIVATE);
        SharedPreferences settingsPrefs = getSharedPreferences("settings", MODE_PRIVATE);

        String userEmail = sessionPrefs.getString("logged_in_email", null);

        if (userEmail == null) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            return;
        }

        // If first login, initialize defaults
        if (!settingsPrefs.contains(userEmail + "_theme")) {
            settingsPrefs.edit()
                    .putString(userEmail + "_theme", "light")
                    .putString(userEmail + "_period", "monthly")
                    .apply();
        }

        String theme = settingsPrefs.getString(userEmail + "_theme", "light");

        if (theme.equals("dark")) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    public void applyDefaultTheme(){
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        return true;
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController =
                Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }
}
