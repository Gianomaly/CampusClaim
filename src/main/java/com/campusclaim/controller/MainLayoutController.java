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
    @FXML private void showDashboard() {
        setActiveNavigation(dashboardNav);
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

    @FXML private void showItems() {
        setActiveNavigation(itemsNav);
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

    @FXML private void showClaims() {
        setActiveNavigation(claimsNav);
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

    /** Builds an interactive analytics page. Every visual and export follows the active filters. */
    @FXML private void showReports() {
        setActiveNavigation(reportsNav);

        VBox page=pageContainer();
        page.setFillWidth(true);
        page.setMaxWidth(Double.MAX_VALUE);

        HBox heading=new HBox(14);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox headingText=new VBox(5,new Label("Campus Performance"),
            new Label("Explore item activity, claim outcomes and category trends."));
        headingText.getChildren().get(0).getStyleClass().add("section-title");
        headingText.getChildren().get(1).getStyleClass().add("helper-text");
        HBox.setHgrow(headingText,Priority.ALWAYS);
        Button export=new Button("↓  Export CSV");
        export.getStyleClass().add("primary-button");

        ComboBox<String> categoryFilter=new ComboBox<>();
        categoryFilter.getItems().setAll("All Categories");
        categoryFilter.getItems().addAll(categories);
        categoryFilter.setValue("All Categories");
        categoryFilter.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> statusFilter=new ComboBox<>();
        statusFilter.getItems().setAll("All Statuses","Claimed","Unclaimed");
        statusFilter.setValue("All Statuses");
        statusFilter.setMaxWidth(Double.MAX_VALUE);

        DatePicker fromDate=new DatePicker();
        fromDate.setPromptText("From date");
        fromDate.setMaxWidth(Double.MAX_VALUE);
        DatePicker toDate=new DatePicker();
        toDate.setPromptText("To date");
        toDate.setMaxWidth(Double.MAX_VALUE);

        Button reset=new Button("Reset Filters");
        reset.getStyleClass().add("secondary-button");
        FlowPane filters=new FlowPane(12,12,
            filterField("CATEGORY",categoryFilter),
            filterField("STATUS",statusFilter),
            filterField("FROM DATE",fromDate),
            filterField("TO DATE",toDate),reset);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setMaxWidth(Double.MAX_VALUE);
        filters.getStyleClass().add("report-filter-bar");

        HBox metrics=new HBox(14);
        metrics.setAlignment(Pos.CENTER);
        metrics.setMaxWidth(Double.MAX_VALUE);
        metrics.getStyleClass().add("report-metrics");

        HBox charts=new HBox(16);
        charts.setAlignment(Pos.TOP_CENTER);
        charts.setFillHeight(true);
        charts.setMaxWidth(Double.MAX_VALUE);
        charts.getStyleClass().add("report-charts");

        VBox categoriesCard=new VBox();
        categoriesCard.setMaxWidth(Double.MAX_VALUE);
        Label resultCount=new Label();
        resultCount.getStyleClass().add("helper-text");

        Runnable refresh=()->{
            if(fromDate.getValue()!=null&&toDate.getValue()!=null&&fromDate.getValue().isAfter(toDate.getValue())) {
                resultCount.setText("Invalid date range: the start date must be on or before the end date.");
                metrics.getChildren().clear();
                charts.getChildren().clear();
                categoriesCard.getChildren().clear();
                export.setDisable(true);
                return;
            }

            LostItem[] filtered=filterReportItems(categoryFilter.getValue(),statusFilter.getValue(),
                fromDate.getValue(),toDate.getValue());
            metrics.getChildren().setAll(reportMetricCards(filtered).getChildren());
            charts.getChildren().setAll(statusChartCard(filtered),categoryChartCard(filtered));
            categoriesCard.getChildren().setAll(categorySummaryCard(filtered));
            resultCount.setText("Showing "+filtered.length+" of "+manager.getItemCount()+" item records");
            export.setDisable(filtered.length==0);
        };

        export.setOnAction(e->{
            if(fromDate.getValue()!=null&&toDate.getValue()!=null&&fromDate.getValue().isAfter(toDate.getValue())) {
                alert(Alert.AlertType.WARNING,"Invalid Date Range","The start date must be on or before the end date.");
                return;
            }
            exportReport(filterReportItems(categoryFilter.getValue(),statusFilter.getValue(),
                fromDate.getValue(),toDate.getValue()));
        });
        categoryFilter.setOnAction(e->refresh.run());
        statusFilter.setOnAction(e->refresh.run());
        fromDate.setOnAction(e->refresh.run());
        toDate.setOnAction(e->refresh.run());
        reset.setOnAction(e->{
            categoryFilter.setValue("All Categories");
            statusFilter.setValue("All Statuses");
            fromDate.setValue(null);
            toDate.setValue(null);
            refresh.run();
        });

        heading.getChildren().addAll(headingText,export);
        page.getChildren().addAll(heading,filters,resultCount,metrics,charts,categoriesCard);
        refresh.run();

        ScrollPane scroll=new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("report-scroll");
        showPage("Reports & Analytics","Interactive performance insights and downloadable reports",scroll);
    }

    private VBox filterField(String title,Node control) {
        VBox field=new VBox(5,new Label(title),control);
        field.getStyleClass().add("report-filter-field");
        HBox.setHgrow(field,Priority.ALWAYS);
        field.setMinWidth(125);
        return field;
    }

    private LostItem[] filterReportItems(String category,String status,LocalDate from,LocalDate to) {
        LostItem[] all=manager.getAllItems();
        int count=0;
        for(LostItem item:all) if(matchesReportFilters(item,category,status,from,to)) count++;
        LostItem[] result=new LostItem[count];
        int index=0;
        for(LostItem item:all) if(matchesReportFilters(item,category,status,from,to)) result[index++]=item;
        return result;
    }

    private boolean matchesReportFilters(LostItem item,String category,String status,LocalDate from,LocalDate to) {
        if(category!=null&&!category.equals("All Categories")&&!category.equals(item.getCategory())) return false;
        if(status!=null&&!status.equals("All Statuses")&&!status.equalsIgnoreCase(item.getStatus())) return false;
        try {
            LocalDate found=LocalDate.parse(item.getDateFound());
            if(from!=null&&found.isBefore(from)) return false;
            if(to!=null&&found.isAfter(to)) return false;
        } catch(Exception ignored) {
            if(from!=null||to!=null) return false;
        }
        return true;
    }

    private HBox reportMetricCards(LostItem[] items) {
        int claimed=0;
        for(LostItem item:items) if("Claimed".equalsIgnoreCase(item.getStatus())) claimed++;
        int unclaimed=items.length-claimed;
        double rate=items.length==0?0:claimed*100.0/items.length;

        HBox cards=new HBox(14);
        cards.setAlignment(Pos.CENTER);
        cards.setMaxWidth(Double.MAX_VALUE);
        String[][] values={
            {"MATCHING REPORTS",String.valueOf(items.length),"metric-blue"},
            {"CLAIMED",String.valueOf(claimed),"metric-green"},
            {"AWAITING CLAIM",String.valueOf(unclaimed),"metric-amber"},
            {"CLAIM RATE",String.format(java.util.Locale.US,"%.1f%%",rate),"metric-purple"}
        };
        for(String[] value:values) {
            VBox card=metric(value[0],value[1],value[2]);
            card.setMinWidth(0);
            card.setPrefWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card,Priority.ALWAYS);
            cards.getChildren().add(card);
        }
        return cards;
    }

    /** Exports exactly the records currently represented by the report filters. */
    private void exportReport(LostItem[] reportItems) {
        FileChooser chooser=new FileChooser();
        chooser.setTitle("Save CampusClaim Report");
        chooser.setInitialFileName("CampusClaim-Report-"+LocalDate.now()+".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Report (*.csv)","*.csv"));
        java.io.File file=chooser.showSaveDialog(contentArea.getScene().getWindow());
        if(file==null) return;
        if(!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            file=new java.io.File(file.getParentFile(),file.getName()+".csv");
        }

        StringBuilder csv=new StringBuilder();
        csv.append("CAMPUSCLAIM REPORT\r\n");
        csv.append("Generated On,").append(csvValue(LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a")))).append("\r\n\r\n");
        int claimed=0;
        for(LostItem item:reportItems) if("Claimed".equalsIgnoreCase(item.getStatus())) claimed++;
        csv.append("SUMMARY\r\nMetric,Value\r\n");
        csv.append("Matching Reports,").append(reportItems.length).append("\r\n");
        csv.append("Claimed Items,").append(claimed).append("\r\n");
        csv.append("Unclaimed Items,").append(reportItems.length-claimed).append("\r\n");
        csv.append("Claim Rate,").append(String.format(java.util.Locale.US,"%.1f%%",
            reportItems.length==0?0:claimed*100.0/reportItems.length)).append("\r\n\r\n");
        csv.append("CATEGORY BREAKDOWN\r\nCategory,Item Count\r\n");
        for(String category:categories) {
            int count=0;
            for(LostItem item:reportItems) if(category.equals(item.getCategory())) count++;
            csv.append(csvValue(category)).append(",").append(count).append("\r\n");
        }
        csv.append("\r\nITEM REGISTER\r\n");
        csv.append("Item ID,Item Name,Category,Location Found,Date Found,Status,Claimed By,Claimed At\r\n");
        for(LostItem item:reportItems) {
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
            Files.writeString(file.toPath(),"\uFEFF"+csv,StandardCharsets.UTF_8);
            alert(Alert.AlertType.INFORMATION,"Report Exported","Your filtered CampusClaim report was saved successfully.");
        } catch(IOException ex) {
            alert(Alert.AlertType.ERROR,"Export Failed","The report could not be saved. Check the selected folder and try again.");
        }
    }

    private String csvValue(String value) {
        String safe=value==null?"":value;
        return "\""+safe.replace("\"","\"\"")+"\"";
    }

    private VBox categorySummaryCard(LostItem[] items) {
        VBox card=new VBox(14);
        card.getStyleClass().add("page-card");
        card.setMaxWidth(Double.MAX_VALUE);

        Label heading=new Label("Category Breakdown");
        heading.getStyleClass().add("card-heading");
        Label description=new Label("All registered item categories and the number of matching reports in each.");
        description.getStyleClass().add("helper-text");

        FlowPane grid=new FlowPane(12,12);
        grid.setAlignment(Pos.TOP_LEFT);
        grid.setMaxWidth(Double.MAX_VALUE);
        for(String category:categories) {
            int count=0;
            for(LostItem item:items) if(category.equals(item.getCategory())) count++;
            Label categoryName=new Label(category);
            categoryName.getStyleClass().add("category-name");
            categoryName.setWrapText(true);
            Label categoryCount=new Label(count+" "+(count==1?"item":"items"));
            categoryCount.getStyleClass().add("category-count");
            VBox tile=new VBox(7,categoryName,categoryCount);
            tile.getStyleClass().add("category-summary-tile");
            tile.setMinWidth(175);
            tile.setPrefWidth(205);
            tile.setMaxWidth(250);
            grid.getChildren().add(tile);
        }
        card.getChildren().addAll(heading,description,grid);
        return card;
    }

    private VBox statusChartCard(LostItem[] items) {
        int claimed=0;
        for(LostItem item:items) if("Claimed".equalsIgnoreCase(item.getStatus())) claimed++;
        int unclaimed=items.length-claimed;
        double claimedPercent=items.length==0?0:claimed*100.0/items.length;
        double unclaimedPercent=items.length==0?0:unclaimed*100.0/items.length;

        PieChart chart=new PieChart();
        if(claimed>0) chart.getData().add(new PieChart.Data(
            String.format(java.util.Locale.US,"Claimed: %d (%.1f%%)",claimed,claimedPercent),claimed));
        if(unclaimed>0) chart.getData().add(new PieChart.Data(
            String.format(java.util.Locale.US,"Awaiting Claim: %d (%.1f%%)",unclaimed,unclaimedPercent),unclaimed));
        if(items.length==0) {
            chart.getData().add(new PieChart.Data("No matching reports",1));
        }
        chart.setTitle("Claim Outcomes");
        chart.setLabelsVisible(true);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setMinSize(360,360);
        chart.setPrefSize(760,420);
        chart.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);
        chart.setStartAngle(90);
        chart.setClockwise(true);

        VBox card=new VBox(10,new Label("Claim Status"),chart);
        styleChartCard(card);
        card.setMinHeight(440);
        VBox.setVgrow(chart,Priority.ALWAYS);
        return card;
    }

    private VBox categoryChartCard(LostItem[] items) {
        NumberAxis x=new NumberAxis();
        x.setLabel("Number of Reports");
        x.setForceZeroInRange(true);
        x.setMinorTickVisible(false);
        x.setTickUnit(1);
        CategoryAxis y=new CategoryAxis();
        y.setLabel("Item Category");
        y.setTickLabelGap(8);

        BarChart<Number,String> chart=new BarChart<>(x,y);
        chart.setTitle("Reports by Category");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(8);
        chart.setBarGap(2);
        chart.setMinSize(420,500);
        chart.setPrefSize(620,560);
        chart.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);

        XYChart.Series<Number,String> series=new XYChart.Series<>();
        series.setName("Number of Reports");
        for(String category:categories) {
            int count=0;
            for(LostItem item:items) if(category.equals(item.getCategory())) count++;
            series.getData().add(new XYChart.Data<>(count,category));
        }
        chart.getData().add(series);

        // Show the exact value at the end of every bar, including zero-count categories.
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);
        chart.setAlternativeRowFillVisible(false);
        chart.setAlternativeColumnFillVisible(false);
        chart.getXAxis().setTickLabelFormatter(new NumberAxis.DefaultFormatter(x) {
            @Override public String toString(Number value) {
                return value==null ? "" : String.valueOf(value.intValue());
            }
        });
        chart.getData().get(0).getData().forEach(data ->
            data.nodeProperty().addListener((obs,oldNode,newNode)->{
                if(newNode!=null) {
                    StackPane bar=(StackPane)newNode;
                    Tooltip.install(bar,new Tooltip(data.getYValue()+": "+data.getXValue().intValue()+" reports"));
                    Label valueLabel=new Label(String.valueOf(data.getXValue().intValue()));
                    valueLabel.getStyleClass().add("bar-value-label");
                    valueLabel.setMouseTransparent(true);
                    bar.getChildren().add(valueLabel);
                    StackPane.setAlignment(valueLabel,Pos.CENTER_RIGHT);
                    valueLabel.setTranslateX(28);
                }
            }));

        VBox card=new VBox(10,new Label("Category Activity"),chart);
        styleChartCard(card);
        card.setMinWidth(0);
        card.setPrefWidth(0);
        HBox.setHgrow(card,Priority.ALWAYS);
        card.setMinHeight(560);
        VBox.setVgrow(chart,Priority.ALWAYS);
        return card;
    }

    private void styleChartCard(VBox card) {
        card.getStyleClass().add("page-card");
        card.getChildren().get(0).getStyleClass().add("card-heading");
        card.getChildren().get(0).getStyleClass().add("report-chart-heading");
        card.setMinWidth(0);
        card.setPrefWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card,Priority.ALWAYS);
    }

    @FXML private void showSettings() {
        setActiveNavigation(settingsNav);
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