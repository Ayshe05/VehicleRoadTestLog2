-- Run in SQL Server Management Studio using an account that can create a database.
USE master;
GO
IF DB_ID(N'VehicleRoadTestLog') IS NULL
    CREATE DATABASE VehicleRoadTestLog;
GO
USE VehicleRoadTestLog;
GO

-- Create and seed the table only on first setup.
IF OBJECT_ID(N'dbo.RoadTest', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.RoadTest (
        TestId INT IDENTITY(1, 1) NOT NULL PRIMARY KEY,
        VehicleModel NVARCHAR(80) NOT NULL
            CHECK (LEN(LTRIM(RTRIM(VehicleModel))) > 0),
        ModelYear SMALLINT NOT NULL CHECK (ModelYear BETWEEN 1886 AND 2100),
        WeightLb INT NOT NULL CHECK (WeightLb BETWEEN 1 AND 100000),
        FuelMpg DECIMAL(5, 2) NOT NULL CHECK (FuelMpg > 0)
    );

    INSERT dbo.RoadTest (VehicleModel, ModelYear, WeightLb, FuelMpg)
    VALUES (N'Lotus Europa', 1973, 1513, 30.40),
           (N'Toyota Corolla', 1973, 1835, 33.90),
           (N'Volvo 142E', 1973, 2780, 21.40);
END;
GO
