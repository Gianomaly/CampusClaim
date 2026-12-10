package com.campusclaim;

import com.campusclaim.controller.DashboardController;
import com.campusclaim.manager.ItemManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Application entry point. The manager stays in memory while the app is running.
 */
public class Main extends Application {
    private static Stage primaryStage;
    private static final ItemManager ITEM_MANAGER = new ItemManager();

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("CampusClaim | Lost & Found");
        showLogin();
        primaryStage.show();
    }

    public static ItemManager getItemManager() {
        return ITEM_MANAGER;
    }

    public static void showLogin() throws IOException {
        Parent root = FXMLLoader.load(Main.class.getResource("/com/campusclaim/view/Login.fxml"));
        Scene scene = new Scene(root, 900, 620);
        scene.getStylesheets().add(Main.class.getResource("/com/campusclaim/style.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(760);
        primaryStage.setMinHeight(560);
        primaryStage.centerOnScreen();
    }

    public static void showDashboard(String staffName) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/com/campusclaim/view/Dashboard.fxml"));
        Parent root = loader.load();
        DashboardController controller = loader.getController();
        controller.setStaffName(staffName);

        Scene scene = new Scene(root, 1440, 900);
        scene.getStylesheets().add(Main.class.getResource("/com/campusclaim/style.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(720);
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}