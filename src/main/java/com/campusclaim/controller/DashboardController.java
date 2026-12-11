package com.campusclaim.controller;

import com.campusclaim.Main;
import com.campusclaim.manager.ItemManager;
import com.campusclaim.model.LostItem;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** Coordinates dashboard controls, CRUD operations, filtering, and charts. */
public class DashboardController {
    private final ItemManager manager = Main.getItemManager();
    private final ObservableList<LostItem> tableItems = FXCollections.observableArrayList();

    @FXML private Label welcomeLabel;
    @FXML private Label totalItemsValue;
    @FXML private Label claimedItemsValue;
    @FXML private Label unclaimedItemsValue;
    @FXML private Label claimRateValue;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterCategoryCombo;
    @FXML private TableView<LostItem> itemsTable;
    @FXML private TableColumn<LostItem, String> idColumn;
    @FXML private TableColumn<LostItem, String> nameColumn;
    @FXML private TableColumn<LostItem, String> categoryColumn;
    @FXML private TableColumn<LostItem, String> locationColumn;
    @FXML private TableColumn<LostItem, String> dateColumn;
    @FXML private TableColumn<LostItem, String> statusColumn;

    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField locationField;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> statusCombo;

    @FXML private PieChart statusPieChart;
    @FXML private BarChart<String, Number> categoryBarChart;

    private final String[] categories = {
            "Electronics",
            "IDs & Documents",
            "Wallets & Bags",
            "Keys & Accessories",
            "Clothing & Accessories",
            "Books & School Supplies",
            "Bottles & Food Containers",
            "Jewelry & Watches",
            "Sports & Recreation",
            "Personal Care",
            "Umbrellas & Rain Gear",
            "Others"
    };

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("itemId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        locationColumn.setCellValueFactory(new PropertyValueFactory<>("locationFound"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("dateFound"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll("status-claimed", "status-unclaimed");
                if (empty || status == null) {
                    setText(null);
                } else {
                    setText(status);
                    getStyleClass().add(status.equalsIgnoreCase("Claimed")
                            ? "status-claimed" : "status-unclaimed");
                }
            }
        });

        categoryCombo.getItems().setAll(categories);
        statusCombo.getItems().setAll("Unclaimed", "Claimed");
        String[] filterOptions = new String[categories.length + 1];
        filterOptions[0] = "All Categories";
        System.arraycopy(categories, 0, filterOptions, 1, categories.length);
        filterCategoryCombo.getItems().setAll(filterOptions);
        filterCategoryCombo.setValue("All Categories");
        datePicker.setValue(LocalDate.now());

        itemsTable.setItems(tableItems);
        itemsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldItem, selectedItem) -> {
                    if (selectedItem != null) populateForm(selectedItem);
                });

        searchField.textProperty().addListener((observable, oldValue, newValue) -> refreshTable());
        filterCategoryCombo.setOnAction(event -> refreshTable());

        refreshTable();
        refreshCharts();
        refreshSummaryCards();
    }

    public void setStaffName(String staffName) {
        welcomeLabel.setText("Welcome, " + staffName);
    }

    private void populateForm(LostItem item) {
        idField.setText(item.getItemId());
        idField.setEditable(false); // IDs are the record key and cannot be changed while editing.
        nameField.setText(item.getItemName());
        categoryCombo.setValue(item.getCategory());
        locationField.setText(item.getLocationFound());
        try {
            datePicker.setValue(LocalDate.parse(item.getDateFound()));
        } catch (DateTimeParseException exception) {
            datePicker.setValue(null);
        }
        statusCombo.setValue(item.getStatus());
    }

    private void refreshTable() {
        LostItem[] results = manager.searchItems(searchField.getText(), filterCategoryCombo.getValue());
        tableItems.setAll(results);
    }

    private void refreshSummaryCards() {
        int total = manager.getItemCount();
        int claimed = manager.countByStatus("Claimed");
        int unclaimed = manager.countByStatus("Unclaimed");
        double claimRate = total == 0 ? 0 : (claimed * 100.0) / total;

        totalItemsValue.setText(String.valueOf(total));
        claimedItemsValue.setText(String.valueOf(claimed));
        unclaimedItemsValue.setText(String.valueOf(unclaimed));
        claimRateValue.setText(String.format("%.1f%%", claimRate));
    }

    private void refreshCharts() {
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                new PieChart.Data("Claimed", manager.countByStatus("Claimed")),
                new PieChart.Data("Unclaimed", manager.countByStatus("Unclaimed"))
        );
        statusPieChart.setData(pieData);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Reported Items");
        for (String category : categories) {
            series.getData().add(new XYChart.Data<>(category, manager.countByCategory(category)));
        }
        categoryBarChart.getData().setAll(series);
    }

    private boolean validateForm() {
        String id = idField.getText() == null ? "" : idField.getText().trim();
        if (id.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Item ID", "Please enter an item ID.");
            idField.requestFocus();
            return false;
        }

        if (!id.matches("(?i)CC-\\d{3}")) {
            showAlert(Alert.AlertType.WARNING, "Invalid Item ID",
                    "Use the format CC-001 (CC followed by a hyphen and three digits).");
            idField.requestFocus();
            return false;
        }

        if (nameField.getText() == null || nameField.getText().trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Item Name", "Please enter the item's name or description.");
            nameField.requestFocus();
            return false;
        }

        if (locationField.getText() == null || locationField.getText().trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Location", "Please enter where the item was found.");
            locationField.requestFocus();
            return false;
        }

        if (categoryCombo.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Category", "Please select an item category.");
            categoryCombo.requestFocus();
            return false;
        }

        if (datePicker.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Date", "Please select the date the item was found.");
            datePicker.requestFocus();
            return false;
        }

        if (datePicker.getValue().isAfter(LocalDate.now())) {
            showAlert(Alert.AlertType.WARNING, "Invalid Date",
                    "The date found cannot be in the future. Please select today or an earlier date.");
            datePicker.requestFocus();
            return false;
        }

        if (statusCombo.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Status", "Please select whether the item is claimed or unclaimed.");
            statusCombo.requestFocus();
            return false;
        }

        return true;
    }

    @FXML
    private void handleAdd() {
        if (!validateForm()) return;

        String id = idField.getText().trim().toUpperCase();
        if (manager.itemExists(id)) {
            showAlert(Alert.AlertType.WARNING, "Duplicate Item ID", "That item ID already exists. Please use a unique ID.");
            idField.requestFocus();
            return;
        }

        boolean added = manager.addItem(id, nameField.getText().trim(), categoryCombo.getValue(),
                locationField.getText().trim(), datePicker.getValue().toString(), statusCombo.getValue());
        if (!added) {
            showAlert(Alert.AlertType.ERROR, "Unable to Add Item", "The item array is full or the ID is already in use.");
            return;
        }
        refreshAfterChange();
        clearForm();
        showAlert(Alert.AlertType.INFORMATION, "Item Added", "The lost item was added successfully.");
    }

    @FXML
    private void handleUpdate() {
        if (!validateForm()) return;
        String id = idField.getText().trim();
        if (!manager.itemExists(id)) {
            showAlert(Alert.AlertType.WARNING, "Item Not Found", "Select an existing record before updating it.");
            return;
        }
        boolean updated = manager.updateItem(id, nameField.getText().trim(), categoryCombo.getValue(),
                locationField.getText().trim(), datePicker.getValue().toString(), statusCombo.getValue());
        if (updated) {
            refreshAfterChange();
            clearForm();
            showAlert(Alert.AlertType.INFORMATION, "Item Updated", "The item record was updated successfully.");
        }
    }

    @FXML
    private void handleDelete() {
        String id = idField.getText().trim();
        if (id.isEmpty() || !manager.itemExists(id)) {
            showAlert(Alert.AlertType.WARNING, "No Item Selected", "Select an item from the table before deleting.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Delete");
        confirmation.setHeaderText("Delete item " + id + "?");
        confirmation.setContentText("This action permanently removes the item from the current session.");
        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            manager.deleteItem(id);
            refreshAfterChange();
            clearForm();
        }
    }

    @FXML
    private void handleClear() {
        clearForm();
    }

    private void clearForm() {
        itemsTable.getSelectionModel().clearSelection();
        idField.clear();
        idField.setEditable(true);
        nameField.clear();
        categoryCombo.getSelectionModel().clearSelection();
        locationField.clear();
        datePicker.setValue(LocalDate.now());
        statusCombo.getSelectionModel().clearSelection();
    }

    private void refreshAfterChange() {
        refreshTable();
        refreshCharts();
        refreshSummaryCards();
    }

    @FXML
    private void handleLogout() {
        try {
            Main.showLogin();
        } catch (IOException exception) {
            showAlert(Alert.AlertType.ERROR, "Logout Error", "Unable to return to the login screen.");
            exception.printStackTrace();
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
