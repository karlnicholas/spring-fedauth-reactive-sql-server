-- One-time Azure SQL setup for Entra service principal authentication.
-- Connect to the target Azure SQL database as the Microsoft Entra Administrator
-- (a SQL login admin cannot execute FROM EXTERNAL PROVIDER) and replace
-- <app-display-name> with your Entra application registration display name.

IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'<app-display-name>')
BEGIN
    CREATE USER [<app-display-name>] FROM EXTERNAL PROVIDER;
END
GO

IF IS_ROLEMEMBER(N'db_owner', N'<app-display-name>') <> 1
BEGIN
    ALTER ROLE db_owner ADD MEMBER [<app-display-name>];
END
GO

-- Optional: the application also creates dbo.demoreactive on startup when app.schema.init=true.
IF OBJECT_ID(N'dbo.demoreactive', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.demoreactive (
        id INT IDENTITY(1, 1) NOT NULL CONSTRAINT pk_demoreactive PRIMARY KEY,
        note VARCHAR(255) NOT NULL
    );
END
GO
