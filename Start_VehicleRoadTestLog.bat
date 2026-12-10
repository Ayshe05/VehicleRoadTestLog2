@echo off
cd /d "%~dp0"
if not exist "src\VehicleRoadTestLog.java" (
  echo Put this launcher in the folder containing src and lib.
  pause
  exit /b 1
)
if not exist "lib\mssql-jdbc-*.jre11.jar" (
  echo Copy the Microsoft JDBC jre11 JAR into the lib folder.
  pause
  exit /b 1
)
java --class-path "lib/*" src/VehicleRoadTestLog.java
if errorlevel 1 pause
