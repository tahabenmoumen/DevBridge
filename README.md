# DevBridge

A JavaFX desktop application connecting developers and companies through project and internship opportunities.

## Features

- Developer and company accounts, offers, and application tracking.
- Recommendations using TF-IDF, cosine similarity, and a logistic-regression model when sufficient accepted and rejected applications are available.
- Local CV analysis and compatibility explanations.
- Java RMI service layer and PostgreSQL persistence with Jakarta Persistence/Hibernate.

## Requirements

- Java 21
- Maven 3.9+
- PostgreSQL

## Run locally

Create an empty local PostgreSQL database named `devbridge_db` and a local database role with permission to create tables in that database. Use your own database credentials. Hibernate creates/updates the schema automatically. Existing database records, exported CVs and demo user accounts are not included.

Set the database settings in your local terminal. For example, on PowerShell:

```powershell
$env:DEVBRIDGE_DB_URL = "jdbc:postgresql://localhost:5432/devbridge_db"
$env:DEVBRIDGE_DB_USER = "your_local_db_user"
$env:DEVBRIDGE_DB_PASSWORD = Read-Host "Local PostgreSQL password"
```

Or in Bash:

```bash
export DEVBRIDGE_DB_URL=jdbc:postgresql://localhost:5432/devbridge_db
export DEVBRIDGE_DB_USER=your_local_db_user
read -rsp "Local PostgreSQL password: " DEVBRIDGE_DB_PASSWORD; echo
export DEVBRIDGE_DB_PASSWORD
```

Run the unit tests:

```bash
mvn test
```

Start the local RMI server (port 1099):

```bash
mvn -q exec:java -Dexec.mainClass=com.devbridge.remote.DevBridgeRmiServer
```

In another terminal with the same database environment settings, start the JavaFX application:

```bash
mvn javafx:run
```

Create your own developer and company accounts to try the recommendation workflow.

This project is intended for local development and demonstration, not for exposing the RMI service to the Internet.
