package com.campusclaim.controller;

import com.campusclaim.Main;
import com.campusclaim.manager.ItemManager;
import com.campusclaim.model.LostItem;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.stage.FileChooser;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Controls the persistent navigation shell and its application pages. */
public class MainLayoutController {
    private final ItemManager manager = Main.getItemManager();
    private final String[] categories = {"Electronics","IDs & Documents","Wallets & Bags","Keys & Accessories",
        "Clothing & Accessories","Books & School Supplies","Bottles & Food Containers",
        "Jewelry & Watches","Sports & Recreation","Personal Care","Umbrellas & Rain Gear","Others"};
    private static final DateTimeFormatter CLAIM_TIME = DateTimeFormatter.ofPattern("MMM dd, yyyy • hh:mm a");
    @FXML private StackPane contentArea;
    @FXML private Label pageTitle, pageSubtitle, welcomeLabel;
    @FXML private Button dashboardNav, itemsNav, claimsNav, reportsNav, settingsNav;
    private String staffName = "Staff";
    private TextField idField, nameField, locationField, itemSearch;
    private ComboBox<String> categoryCombo, statusCombo;
    private DatePicker datePicker;
    private TableView<LostItem> itemsTable;

    @FXML private void initialize() { showDashboard(); }
    public void setStaffName(String name) {
        staffName=name;
        welcomeLabel.setText("Welcome, "+name);
        if(contentArea!=null) showDashboard();
    }

    private void showPage(String title,String subtitle,Node content) {
        pageTitle.setText(title); pageSubtitle.setText(subtitle);
        contentArea.getChildren().setAll(content); contentArea.setPadding(new Insets(22,26,24,26));
    }
    private VBox pageContainer() { VBox box=new VBox(18); box.getStyleClass().add("page-stack"); return box; }

    /** Keeps every sidebar destination visually consistent and marks only the current page. */
    private void setActiveNavigation(Button activeButton) {
        Button[] navigation={dashboardNav,itemsNav,claimsNav,reportsNav,settingsNav};
        for(Button button:navigation) {
            if(button==null) continue;
            button.getStyleClass().remove("nav-active");
        }
        if(activeButton!=null&&!activeButton.getStyleClass().contains("nav-active")) {
            activeButton.getStyleClass().add("nav-active");
        }
    }

    /** Dashboard is an operational landing page, not a duplicate analytics report. */
    @FXML private void showDashboard() {\n        setActiveNavigation(dashboardNav);
        VBox page=pageContainer();
        VBox welcome=new VBox(7);
        welcome.getStyleClass().add("welcome-banner");
        Label greeting=new Label("Good day, "+staffName+"!");
        greeting.getStyleClass().add("welcome-banner-title");
        Label message=new Label("Here is the current activity at your campus Lost & Found office.");
        message.getStyleClass().add("welcome-banner-text");
        welcome.getChildren().addAll(greeting,message);
        page.getChildren().addAll(welcome,summaryCards());


        VBox recent=recentItemsCard();
        VBox.setVgrow(recent,Priority.ALWAYS);
        page.getChildren().add(recent);
        showPage("Dashboard","Daily operations and recent campus activity",page);
    }

    @FXML private void showItems() {\n        setActiveNavigation(itemsNav);
        VBox page=pageContainer(); HBox heading=new HBox(12); heading.setAlignment(Pos.CENTER_LEFT);
        Label title=new Label("Reported Items"); title.getStyleClass().add("section-title");
        itemSearch=new TextField(); itemSearch.setPromptText("Search by ID, name, category, location or date...");
        itemSearch.getStyleClass().add("input-field"); HBox.setHgrow(itemSearch,Priority.ALWAYS);
        itemSearch.textProperty().addListener((obs,oldValue,newValue)->refreshItemsTable());
        heading.getChildren().addAll(title,itemSearch); page.getChildren().add(heading);
        itemsTable=createItemsTable();
        itemsTable.getSelectionModel().selectedItemProperty().addListener((obs,oldItem,selectedItem)->{
            if(selectedItem!=null) loadSelectedItem(selectedItem);
        });
        VBox.setVgrow(itemsTable,Priority.ALWAYS);
        HBox body=new HBox(18,itemsTable,itemForm()); HBox.setHgrow(itemsTable,Priority.ALWAYS);
        page.getChildren().add(body); refreshItemsTable();
        showPage("Lost & Found Items","Add, search, update and manage reported belongings",page);
    }

    @FXML private void showClaims() {\n        setActiveNavigation(claimsNav);
        VBox page=pageContainer();
        page.getChildren().add(section("Claim Register","Every claim is recorded with the claimant's name and the exact date and time."));
        ComboBox<String> filter=new ComboBox<>();
        filter.getItems().setAll("All Items","Awaiting Claim","Claimed");
        filter.setValue("All Items");
        TableView<LostItem> table=createClaimTable();
        table.setItems(FXCollections.observableArrayList(manager.getAllItems()));
        filter.setOnAction(e->refreshClaimTable(table,filter.getValue()));
        Label hint=new Label("Select an unclaimed item, then record the person receiving it.");
        hint.getStyleClass().add("helper-text");
        Button markClaimed=new Button("Record Claim");
        markClaimed.getStyleClass().add("primary-button");
        markClaimed.setOnAction(e->recordClaim(table));
        HBox controls=new HBox(12,new Label("Filter:"),filter,markClaimed);
        controls.setAlignment(Pos.CENTER_LEFT);
        page.getChildren().addAll(controls,hint,table);
        VBox.setVgrow(table,Priority.ALWAYS);
        showPage("Claim Management","Record and review item handovers",page);
    }

    private void refreshClaimTable(TableView<LostItem> table,String filter) {
        var rows=FXCollections.<LostItem>observableArrayList();
        for(LostItem item:manager.getAllItems()) {
            if(filter.equals("All Items")
                ||(filter.equals("Awaiting Claim")&&item.getStatus().equalsIgnoreCase("Unclaimed"))
                ||(filter.equals("Claimed")&&item.getStatus().equalsIgnoreCase("Claimed"))) rows.add(item);
        }
        table.setItems(rows);
    }

    private TableView<LostItem> createClaimTable() {
        TableView<LostItem> table=createItemsTable();
        table.getColumns().add(column("Claimed By","claimedBy"));
        table.getColumns().add(column("Claimed At","claimedAt"));
        return table;
    }

    private void recordClaim(TableView<LostItem> table) {
        LostItem selected=table.getSelectionModel().getSelectedItem();
        if(selected==null) {
            alert(Alert.AlertType.WARNING,"No Item Selected","Select an item from the claim register first.");
            return;
        }
        if(selected.getStatus().equalsIgnoreCase("Claimed")) {
            alert(Alert.AlertType.INFORMATION,"Already Claimed","This item has already been marked as claimed.");
            return;
        }
        TextInputDialog dialog=new TextInputDialog();
        dialog.setTitle("Record Item Claim");
        dialog.setHeaderText("Who is claiming \"" + selected.getItemName() + "\"?");
        dialog.setContentText("Claimant's full name:");
        Optional<String> result=dialog.showAndWait();
        if(result.isEmpty()) return;
        String claimant=result.get().trim();
        if(claimant.isEmpty()) {
            alert(Alert.AlertType.WARNING,"Name Required","Enter the claimant's full name to record this claim.");
            return;
        }
        String timestamp=LocalDateTime.now().format(CLAIM_TIME);
        if(manager.recordClaim(selected.getItemId(),claimant,timestamp)) {
            refreshClaimTable(table,"All Items");
            alert(Alert.AlertType.INFORMATION,"Claim Recorded",
                "The item has been marked as claimed.\nClaimant: "+claimant+"\nDate and time: "+timestamp);
        } else {
            alert(Alert.AlertType.ERROR,"Unable to Record Claim","The item could not be updated. Please refresh and try again.");
        }
    }

    /** Analytics is reserved for visual and category-based analysis. */
    @FXML private void showReports() {\n        setActiveNavigation(reportsNav);
        VBox page=pageContainer();
        HBox heading=new HBox(14);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox headingText=new VBox(5, new Label("Performance Overview"),
            new Label("Review claim outcomes, reported categories and item records."));
        headingText.getChildren().get(0).getStyleClass().add("section-title");
        headingText.getChildren().get(1).getStyleClass().add("helper-text");
        HBox.setHgrow(headingText,Priority.ALWAYS);
        Button export=new Button("Download Report (CSV)");
        export.getStyleClass().add("primary-button");
        export.setOnAction(e->exportReport());
        heading.getChildren().addAll(headingText,export);
        page.getChildren().addAll(heading,summaryCards());
        HBox charts=new HBox(18,statusChartCard(),categoryChartCard());
        charts.setAlignment(Pos.TOP_LEFT);
        page.getChildren().addAll(charts,categorySummaryCard());
        ScrollPane scroll=new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("report-scroll");
        showPage("Reports & Analytics","Visual reports and downloadable item records",scroll);
    }

    /** Exports a spreadsheet-friendly CSV report using the records in the current session. */
    private void exportReport() {
        FileChooser chooser=new FileChooser();
        chooser.setTitle("Save CampusClaim Report");
        chooser.setInitialFileName("CampusClaim-Report-"+LocalDate.now()+".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Report (*.csv)","*.csv"));
        java.io.File file=chooser.showSaveDialog(contentArea.getScene().getWindow());
        if(file==null) return;

        StringBuilder csv=new StringBuilder();
        csv.append("CAMPUSCLAIM REPORT\r\n");
        csv.append("Generated On,").append(csvValue(LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a")))).append("\r\n\r\n");
        csv.append("SUMMARY\r\nMetric,Value\r\n");
        int total=manager.getItemCount(),claimed=manager.countByStatus("Claimed");
        csv.append("Total Reported,").append(total).append("\r\n");
        csv.append("Claimed Items,").append(claimed).append("\r\n");
        csv.append("Unclaimed Items,").append(manager.countByStatus("Unclaimed")).append("\r\n");
        csv.append("Claim Rate,").append(String.format(java.util.Locale.US,"%.1f%%",total==0?0:claimed*100.0/total)).append("\r\n\r\n");
        csv.append("CATEGORY BREAKDOWN\r\nCategory,Item Count\r\n");
        for(String category:categories) {
            csv.append(csvValue(category)).append(",").append(manager.countByCategory(category)).append("\r\n");
        }
        csv.append("\r\nITEM REGISTER\r\n");
        csv.append("Item ID,Item Name,Category,Location Found,Date Found,Status,Claimed By,Claimed At\r\n");
        for(LostItem item:manager.getAllItems()) {
            csv.append(csvValue(item.getItemId())).append(",")
                .append(csvValue(item.getItemName())).append(",")
                .append(csvValue(item.getCategory())).append(",")
                .append(csvValue(item.getLocationFound())).append(",")
                .append(csvValue(item.getDateFound())).append(",")
                .append(csvValue(item.getStatus())).append(",")
                .append(csvValue(item.getClaimedBy())).append(",")
                .append(csvValue(item.getClaimedAt())).append("\r\n");
        }
        try {
            Files.writeString(Path.of(file.toURI()),"\uFEFF"+csv,StandardCharsets.UTF_8);
            alert(Alert.AlertType.INFORMATION,"Report Downloaded","Your CampusClaim report was saved successfully.");
        } catch(IOException ex) {
            alert(Alert.AlertType.ERROR,"Export Failed","The report could not be saved. Please choose another location.");
        }
    }

    private String csvValue(String value) {
        String safe=value==null?"":value;
        return "\""+safe.replace("\"","\"\"")+"\"";
    }

    private VBox categorySummaryCard() {
        VBox card=new VBox(10); card.getStyleClass().add("page-card");
        Label heading=new Label("Category Totals"); heading.getStyleClass().add("card-heading");
        GridPane grid=new GridPane(); grid.setHgap(18); grid.setVgap(12);
        for(int i=0;i<categories.length;i++) {
            int count=manager.countByCategory(categories[i]);
            VBox categoryCard=new VBox(5,new Label(categories[i]),new Label(String.valueOf(count)+" items"));
            categoryCard.getStyleClass().add("category-summary-tile");
            categoryCard.getChildren().get(1).getStyleClass().add("category-count");
            grid.add(categoryCard,i%3,i/3);
            GridPane.setHgrow(categoryCard,Priority.ALWAYS);
        }
        card.getChildren().addAll(heading,grid);
        return card;
    }

    @FXML private void showSettings() {\n        setActiveNavigation(settingsNav);
        VBox page=pageContainer(),card=new VBox(14); card.getStyleClass().add("page-card");
        Label heading=new Label("Application Information"); heading.getStyleClass().add("section-title");
        Label app=new Label("CampusClaim Desktop Edition"); app.getStyleClass().add("settings-app-name");
        Label description=new Label("A campus lost and found management system designed to help staff record, locate and return misplaced belongings.");
        description.setWrapText(true);
        Label note=new Label("Records are kept during the current application session. Closing the application resets the sample data.");
        note.setWrapText(true); note.getStyleClass().add("settings-note");
        card.getChildren().addAll(heading,app,description,new Separator(),new Label("Version: 1.0"),
            new Label("Storage: In-memory fixed-size arrays (up to 100 item records)"),
            new Label("Signed in as: "+staffName),note);
        page.getChildren().add(card); showPage("Settings","Application details and current session information",page);
    }

    @FXML private void handleLogout() {
        try { Main.showLogin(); } catch(IOException ex) { alert(Alert.AlertType.ERROR,"Logout Error","Unable to return to the login screen."); }
    }

    private HBox summaryCards() {
        HBox cards=new HBox(14);
        int total=manager.getItemCount(),claimed=manager.countByStatus("Claimed");
        cards.getChildren().addAll(metric("TOTAL REPORTED",String.valueOf(total),"metric-blue"),
            metric("CLAIMED ITEMS",String.valueOf(claimed),"metric-green"),
            metric("UNCLAIMED ITEMS",String.valueOf(manager.countByStatus("Unclaimed")),"metric-amber"),
            metric("CLAIM RATE",String.format("%.1f%%",total==0?0:claimed*100.0/total),"metric-purple"));
        return cards;
    }
    private VBox metric(String title,String value,String accent) {
        VBox card=new VBox(8,new Label(title),new Label(value)); card.getStyleClass().addAll("metric-card",accent);
        card.getChildren().get(0).getStyleClass().add("metric-label");
        card.getChildren().get(1).getStyleClass().add("metric-value"); HBox.setHgrow(card,Priority.ALWAYS); return card;
    }
    private VBox infoTile(String title,String value,String style) {
        VBox tile=new VBox(5,new Label(title),new Label(value)); tile.getStyleClass().addAll("activity-tile",style);
        tile.getChildren().get(0).getStyleClass().add("activity-label");
        tile.getChildren().get(1).getStyleClass().add("activity-value");
        HBox.setHgrow(tile,Priority.ALWAYS); return tile;
    }
    private Label section(String title,String subtitle) {
        Label label=new Label(title+"\n"+subtitle); label.getStyleClass().add("section-title"); return label;
    }
    private VBox statusChartCard() {
        PieChart chart=new PieChart(FXCollections.observableArrayList(
            new PieChart.Data("Claimed ("+manager.countByStatus("Claimed")+")",manager.countByStatus("Claimed")),
            new PieChart.Data("Unclaimed ("+manager.countByStatus("Unclaimed")+")",manager.countByStatus("Unclaimed"))));
        chart.setTitle("Claimed vs. Unclaimed");
        chart.setLabelsVisible(true);
        chart.setLegendVisible(true);
        chart.setMinHeight(330);
        chart.setPrefHeight(360);
        VBox card=new VBox(8,new Label("Claim Status"),chart);
        styleChartCard(card);
        VBox.setVgrow(chart,Priority.ALWAYS);
        return card;
    }
    private VBox categoryChartCard() {
        NumberAxis x=new NumberAxis(); x.setForceZeroInRange(true); x.setTickUnit(1);
        CategoryAxis y=new CategoryAxis();
        y.setCategories(FXCollections.observableArrayList(categories));
        BarChart<Number,String> chart=new BarChart<>(x,y);
        chart.setTitle("Items by Category");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(8);
        XYChart.Series<Number,String> series=new XYChart.Series<>();
        for(String category:categories) {
            series.getData().add(new XYChart.Data<>(manager.countByCategory(category),category));
        }
        chart.getData().add(series);
        chart.setMinHeight(390);
        chart.setPrefHeight(420);
        VBox card=new VBox(8,new Label("Category Breakdown"),chart);
        styleChartCard(card);
        VBox.setVgrow(chart,Priority.ALWAYS);
        return card;
    }
    private void styleChartCard(VBox card) {
        card.getStyleClass().add("page-card"); card.getChildren().get(0).getStyleClass().add("card-heading");
        HBox.setHgrow(card,Priority.ALWAYS);
    }
    private VBox recentItemsCard() {
        VBox card=new VBox(8); card.getStyleClass().add("page-card");
        Label heading=new Label("Recently Reported Items"); heading.getStyleClass().add("card-heading");
        TableView<LostItem> table=createItemsTable(); table.setPrefHeight(245);
        table.setItems(FXCollections.observableArrayList(manager.getAllItems()));
        card.getChildren().addAll(heading,table); return card;
    }
    private TableView<LostItem> createItemsTable() {
        TableView<LostItem> table=new TableView<>(); table.getStyleClass().add("items-table");
        table.getColumns().addAll(column("ID","itemId"),column("Item Name","itemName"),
            column("Category","category"),column("Location Found","locationFound"),
            column("Date Found","dateFound"),column("Status","status"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No item records found."));
        return table;
    }
    private TableColumn<LostItem,String> column(String title,String property) {
        TableColumn<LostItem,String> col=new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property)); return col;
    }
    private VBox itemForm() {
        VBox form=new VBox(8); form.setPrefWidth(280); form.setMinWidth(255); form.getStyleClass().add("page-card");
        Label heading=new Label("Item Details"); heading.getStyleClass().add("card-heading");
        idField=field("Automatically assigned");
        idField.setEditable(false);
        idField.setText(manager.getNextItemId());
        nameField=field("Item name or description");
        categoryCombo=new ComboBox<>(); categoryCombo.getItems().setAll(categories); categoryCombo.setPromptText("Select category"); categoryCombo.setMaxWidth(Double.MAX_VALUE);
        locationField=field("Where was it found?"); datePicker=new DatePicker(LocalDate.now()); datePicker.setMaxWidth(Double.MAX_VALUE);
        statusCombo=new ComboBox<>(); statusCombo.getItems().setAll("Unclaimed","Claimed"); statusCombo.setPromptText("Select status"); statusCombo.setMaxWidth(Double.MAX_VALUE);
        form.getChildren().addAll(heading,fieldLabel("Item ID"),idField,fieldLabel("Item Name"),nameField,
            fieldLabel("Category"),categoryCombo,fieldLabel("Location Found"),locationField,fieldLabel("Date Found"),datePicker,
            fieldLabel("Status"),statusCombo,action("Add Item","primary-button",this::addItem),
            action("Update Selected","secondary-button",this::updateItem),action("Delete Selected","danger-button",this::deleteItem),
            action("Clear Form","text-button",this::clearForm));
        return form;
    }
    private TextField field(String prompt) { TextField f=new TextField(); f.setPromptText(prompt); f.getStyleClass().add("input-field"); return f; }
    private Label fieldLabel(String text) { Label l=new Label(text); l.getStyleClass().add("field-label"); return l; }
    private Button action(String text,String style,Runnable task) {
        Button b=new Button(text); b.getStyleClass().add(style); b.setMaxWidth(Double.MAX_VALUE); b.setOnAction(e->task.run()); return b;
    }
    private void loadSelectedItem(LostItem item) {
        idField.setText(item.getItemId()); idField.setEditable(false); nameField.setText(item.getItemName());
        categoryCombo.setValue(item.getCategory()); locationField.setText(item.getLocationFound());
        try { datePicker.setValue(LocalDate.parse(item.getDateFound())); } catch(Exception ex) { datePicker.setValue(null); }
        statusCombo.setValue(item.getStatus());
    }
    private void refreshItemsTable() {
        if(itemsTable==null)return;
        itemsTable.setItems(FXCollections.observableArrayList(manager.searchItems(itemSearch.getText(),"All Categories")));
    }
    private boolean validateForm() {
        if(nameField.getText().trim().isEmpty()||locationField.getText().trim().isEmpty()
            ||categoryCombo.getValue()==null||datePicker.getValue()==null||statusCombo.getValue()==null) {
            alert(Alert.AlertType.WARNING,"Incomplete Details","Complete all item details before saving."); return false;
        }
        if(datePicker.getValue().isAfter(LocalDate.now())) { alert(Alert.AlertType.WARNING,"Invalid Date","The found date cannot be in the future."); return false; }
        return true;
    }
    private void addItem() {
        if(!validateForm())return;
        String id=manager.getNextItemId();
        if(id.isEmpty()||!manager.addItem(id,nameField.getText().trim(),categoryCombo.getValue(),locationField.getText().trim(),datePicker.getValue().toString(),statusCombo.getValue())) {
            alert(Alert.AlertType.WARNING,"Unable to Add","The 100-record limit has been reached or no item ID is available."); return;
        }
        refreshItemsTable(); clearForm();
        alert(Alert.AlertType.INFORMATION,"Item Added","The item was added successfully.\nAutomatically assigned ID: "+id);
    }
    private void updateItem() {
        if(!validateForm())return;
        String id=idField.getText().trim();
        LostItem existing=findItem(id);
        if(existing==null) { alert(Alert.AlertType.WARNING,"Item Not Found","Select an existing item before updating."); return; }
        String claimant=existing.getClaimedBy(), claimedAt=existing.getClaimedAt();
        if(statusCombo.getValue().equals("Claimed")&&!existing.getStatus().equalsIgnoreCase("Claimed")) {
            TextInputDialog dialog=new TextInputDialog(); dialog.setTitle("Record Claim");
            dialog.setHeaderText("Enter the full name of the person claiming this item.");
            dialog.setContentText("Claimant's name:");
            Optional<String> result=dialog.showAndWait();
            if(result.isEmpty()||result.get().trim().isEmpty()) return;
            claimant=result.get().trim(); claimedAt=LocalDateTime.now().format(CLAIM_TIME);
        }
        if(statusCombo.getValue().equals("Unclaimed")) { claimant=null; claimedAt=null; }
        if(!manager.updateItem(id,nameField.getText().trim(),categoryCombo.getValue(),locationField.getText().trim(),
            datePicker.getValue().toString(),statusCombo.getValue(),claimant,claimedAt)) {
            alert(Alert.AlertType.WARNING,"Update Failed","The item record could not be updated."); return;
        }
        refreshItemsTable(); clearForm(); alert(Alert.AlertType.INFORMATION,"Updated","The item record was updated.");
    }
    private LostItem findItem(String id) {
        for(LostItem item:manager.getAllItems()) if(item.getItemId().equalsIgnoreCase(id)) return item;
        return null;
    }
    private void deleteItem() {
        String id=idField.getText()==null?"":idField.getText().trim();
        if(id.isEmpty()||!manager.itemExists(id)) { alert(Alert.AlertType.WARNING,"No Item Selected","Select an item from the table first."); return; }
        Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Delete item "+id+"?",ButtonType.OK,ButtonType.CANCEL);
        Optional<ButtonType> result=confirm.showAndWait();
        if(result.isPresent()&&result.get()==ButtonType.OK) { manager.deleteItem(id); refreshItemsTable(); clearForm(); }
    }
    private void clearForm() {
        if(idField==null)return; idField.setText(manager.getNextItemId()); idField.setEditable(false); nameField.clear();
        categoryCombo.getSelectionModel().clearSelection(); locationField.clear(); datePicker.setValue(LocalDate.now());
        statusCombo.getSelectionModel().clearSelection();
        if(itemsTable!=null)itemsTable.getSelectionModel().clearSelection();
    }
    private void alert(Alert.AlertType type,String title,String message) {
        Alert a=new Alert(type); a.setTitle(title); a.setHeaderText(null); a.setContentText(message); a.showAndWait();
    }
}