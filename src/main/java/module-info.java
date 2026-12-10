module com.campusclaim {
    requires javafx.base;
    requires javafx.controls;
    requires javafx.fxml;

    exports com.campusclaim;
    exports com.campusclaim.model;

    // FXML creates controllers reflectively.
    opens com.campusclaim.controller to javafx.fxml;

    // PropertyValueFactory reads model getters reflectively.
    opens com.campusclaim.model to javafx.base;
}