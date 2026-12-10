package com.campusclaim.controller;

import com.campusclaim.Main;
import com.campusclaim.model.User;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/** Handles staff authentication and navigation to the dashboard. */
public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void initialize() {
        errorLabel.setText("");
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password.");
            return;
        }

        User user = Main.getItemManager().authenticate(username, password);
        if (user == null) {
            errorLabel.setText("Invalid username or password. Please try again.");
            passwordField.clear();
            return;
        }

        try {
            Main.showDashboard(user.getStaffName());
        } catch (IOException exception) {
            errorLabel.setText("Unable to open the dashboard. Please restart the application.");
            exception.printStackTrace();
        }
    }
}