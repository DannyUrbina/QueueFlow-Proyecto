
USE master;
GO
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = N'queueflow_app')
    CREATE LOGIN queueflow_app WITH PASSWORD = N'CambieEstaClave#2026', CHECK_POLICY = ON;
GO
USE BD_QueueFlow;
GO
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'queueflow_app')
    CREATE USER queueflow_app FOR LOGIN queueflow_app;
GO
ALTER ROLE db_datareader ADD MEMBER queueflow_app;   -- leer tablas y vistas
ALTER ROLE db_datawriter ADD MEMBER queueflow_app;   -- insertar / actualizar (no DDL, no DROP)
GRANT EXECUTE ON SCHEMA::dbo TO queueflow_app;       -- ejecutar procedimientos y funciones
GO
PRINT N'Usuario de aplicación queueflow_app listo.';
GO
