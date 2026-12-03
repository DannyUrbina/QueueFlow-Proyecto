
GO
IF DB_ID(N'BD_QueueFlow') IS NULL
BEGIN
    CREATE DATABASE BD_QueueFlow;
    PRINT N'Base de datos BD_QueueFlow creada.';
END
ELSE
    PRINT N'BD_QueueFlow ya existe. No se modificó nada.';
GO
