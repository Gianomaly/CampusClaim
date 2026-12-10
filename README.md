# CampusClaim - Campus Lost & Found Management System

A beginner-friendly JavaFX desktop application for recording, searching, updating, and managing campus lost-and-found reports.

## Requirements

- JDK 21
- Apache Maven 3.9 or newer
- Internet connection on the first build so Maven can download JavaFX dependencies

## Run the application

From the repository root, run:

```bash
mvn clean javafx:run
```

You can also open this folder as an existing Maven project in IntelliJ IDEA and run the Maven goal `javafx:run`.

## Sample staff accounts

| Username | Password | Display name |
|---|---|---|
| admin | admin123 | Campus Administrator |
| staff1 | staff123 | Maria Santos |
| staff2 | staff123 | Juan Dela Cruz |

These are demonstration credentials. Replace them before using the application beyond a classroom demonstration.

## Data storage

All item records and staff accounts are stored in fixed-size Java arrays in memory. No database, external JSON/CSV file, or Java collection is used for application data. Records reset to the eight sample items whenever the application is restarted.

## Project structure

```
CampusClaim/
├── pom.xml
├── README.md
└── src/
    └── main/
        ├── java/
        │   ├── module-info.java
        │   └── com/campusclaim/
        │       ├── Main.java
        │       ├── controller/
        │       │   ├── LoginController.java
        │       │   └── DashboardController.java
        │       ├── manager/
        │       │   └── ItemManager.java
        │       └── model/
        │           ├── LostItem.java
        │           └── User.java
        └── resources/
            └── com/campusclaim/
                ├── style.css
                └── view/
                    ├── Login.fxml
                    └── Dashboard.fxml
```
