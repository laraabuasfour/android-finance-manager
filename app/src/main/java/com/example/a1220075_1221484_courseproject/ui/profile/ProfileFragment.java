package com.example.a1220075_1221484_courseproject.ui.profile;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.example.a1220075_1221484_courseproject.MainActivity;
import com.example.a1220075_1221484_courseproject.R;
import com.example.a1220075_1221484_courseproject.database.DataBaseHelper;
import com.example.a1220075_1221484_courseproject.database.User;

public class ProfileFragment extends Fragment {

    private EditText emailET, firstNameET, lastNameET, passwordET;
    private Button btnUpdate, btnLogout;

    private DataBaseHelper db;
    private String loggedUserEmail;
    private NavController navController;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        db = new DataBaseHelper(requireContext());
        navController = Navigation.findNavController(view);

        emailET = view.findViewById(R.id.profile_email);
        firstNameET = view.findViewById(R.id.profile_firstname);
        lastNameET = view.findViewById(R.id.profile_lastname);
        passwordET = view.findViewById(R.id.profile_password);
        btnUpdate = view.findViewById(R.id.btnUpdateProfile);
        btnLogout = view.findViewById(R.id.btnLogout);

        loadUserData();

        btnUpdate.setOnClickListener(v -> updateProfile());
        btnLogout.setOnClickListener(v -> logout());
    }

    private void loadUserData() {
        SharedPreferences prefs =
                requireActivity().getSharedPreferences("session_pref", Context.MODE_PRIVATE);
        loggedUserEmail = prefs.getString("logged_in_email", null);

        if (loggedUserEmail == null) {
            Toast.makeText(getActivity(), "Session expired", Toast.LENGTH_SHORT).show();
            navController.navigate(R.id.action_profileFragment_to_loginFragment);
            return;
        }

        User user = db.getUserByEmail(loggedUserEmail);
        if (user != null) {
            emailET.setText(user.getEmail());
            firstNameET.setText(user.getFirstName());
            lastNameET.setText(user.getLastName());
            passwordET.setText(user.getPassword());
        }
    }

    private void updateProfile() {

        String firstName = firstNameET.getText().toString().trim();
        String lastName = lastNameET.getText().toString().trim();
        String password = passwordET.getText().toString();

        if (firstName.length() < 3 || lastName.length() < 3) {
            Toast.makeText(getActivity(),
                    "First and last name must be at least 3 characters",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        long success = db.updateUser(
                loggedUserEmail,
                firstName,
                lastName,
                password
        );

        if (success != -1) {
            Toast.makeText(getActivity(),
                    "Profile updated successfully",
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(getActivity(),
                    "Update failed",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void logout() {
        SharedPreferences prefs = requireActivity().getSharedPreferences("session_pref", Context.MODE_PRIVATE);
        prefs.edit().clear().apply();

        Toast.makeText(getActivity(), "Logout successful", Toast.LENGTH_SHORT).show();
        navController.navigate(R.id.action_profileFragment_to_loginFragment);
        // apply default theme
        ((MainActivity) requireActivity()).applyDefaultTheme();
    }
}
