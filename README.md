# Vehicle Road Test Log

Programming Principles coursework by Ayshe Paleva (faculty number 23180143).
The Swing desktop application manages road test records in one Microsoft SQL Server table.

## Set up the database

1. Start a SQL Server instance. In SQL Server Management Studio (SSMS), connect with an account that can create databases and execute `database/setup.sql`. The script creates the database and one table with three starter records.
2. Use a SQL Server login mapped to a user in `VehicleRoadTestLog` with SELECT, INSERT, UPDATE and DELETE permission on `dbo.RoadTest`. If you are setting up your own server for class, it must allow SQL Server authentication. Use the username and password for that server in the app.
3. For a local instance, make sure TCP/IP is enabled and check its port. The app defaults to `localhost:1433`. If your instance uses another port, edit the address in the connection dialog. After changing TCP/IP settings, restart the SQL Server service.

## Run the application

Install a JDK (Java 17 or newer) and get the [Microsoft JDBC Driver for SQL Server](https://learn.microsoft.com/en-us/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server). Copy the driver's `jre11` JAR into the project's `lib` directory. From a terminal opened in the project directory, run:

```text
java --class-path "lib/*" src/VehicleRoadTestLog.java
```

This command uses Java source-file mode. In an IDE, you can instead add the same JAR as a library and run the `main` method in `VehicleRoadTestLog.java`.

Click **Connect** and enter the JDBC URL and your SQL Server login. The default URL is:

```text
jdbc:sqlserver://localhost:1433;databaseName=VehicleRoadTestLog;encrypt=true
```

For a local classroom test instance using a self-signed certificate, you can append `;trustServerCertificate=true` to that URL. For a hosted or shared server, use its administrator-provided hostname and trusted certificate settings.

## Demonstration

1. Connect and show the three starter records in the table (SELECT).
2. Open **Road tests → Add road test** and enter `Mazda RX4`, `1973`, `2620` and `21.0` (INSERT). The refreshed table shows the new row.
3. Select the new row, choose **Edit selected** and change the MPG to `21.5` (UPDATE).
4. Select that row again, choose **Delete selected** and confirm (DELETE).
5. Use **Refresh** to show the current records. Close and reopen the application if you want to show that records persist in SQL Server.

## How the code works

- `VehicleRoadTestLog` builds the Swing window, menus and record dialogs. An action listener runs when the user chooses a command.
- `RoadTest` represents one row, and `TestTableModel` provides the rows to the read-only, sortable `JTable`. When a row is selected after sorting, the application converts the on-screen row index to the model index.
- `Database` uses JDBC. SELECT uses `executeQuery()` to read a `ResultSet`. INSERT, UPDATE and DELETE use `executeUpdate()` to count affected rows. A prepared statement uses parameters for values, and try-with-resources closes SQL objects.
- SQL Server generates the primary key. UPDATE and DELETE identify a single row by this ID, even if several rows have the same model name.
- A `SwingWorker` runs each database call outside the Swing event thread, allowing the window to repaint while waiting for the server.

For GitHub submission, use the university account required by the professor. Upload the contents of this folder, including the SQL script and README. Enter database credentials in the application and keep them out of the repository.
