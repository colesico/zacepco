# Zacepco Server: Deployment and First Start

## Prerequisites

- JDK 25
- Maven
- A checkout of this repository

## Deploy the Server

1. Build the application:

   ```bash
   mvn -f app-server/pom.xml clean package
   ```

   The runnable JAR is created at `app-server/modules/main/target/zacepco-app.jar`, with its runtime libraries in `app-server/modules/main/target/lib`.

2. Start the server as a standalone Java application:

   ```bash
   java -jar app-server/modules/main/target/zacepco-app.jar
   ```

   The server listens on `http://localhost:8080`.

   By default the application uses `./db/zacepco.db` for the SQLite database and `./storage` for files. You can override them with:

   ```bash
   java -DjdbcUrl=jdbc:sqlite:/path/to/zacepco.db \
        -DstoragePath=/path/to/storage \
        -jar app-server/modules/main/target/zacepco-app.jar
   ```

## Initial Setup

1. **Create the default administrator.** Open `/identity` in the browser:

   ```text
   http://localhost:8080/identity
   ```

   On the first visit, the server creates the default administrator account `admin` with password `admin`.

2. **Log in.** Open `/identity/login` and sign in with `admin` / `admin`.

3. **Change the default password.** Open `/identity/password` and set a new administrator password.

4. **Upload scenario files.** Sign in as the administrator and open `/casework/script/add` (also available from the “Scenarios” section). Upload the scenario ZIP files there. Only an administrator can add scenarios; the PnP PDF is generated and stored automatically after upload.
