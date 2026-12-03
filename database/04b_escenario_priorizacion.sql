
USE BD_QueueFlow;
GO
SET NOCOUNT ON;
DECLARE @IdServ INT  = (SELECT IdServicio FROM dbo.Servicio WHERE Nombre = N'Matrícula');
DECLARE @IdOper INT  = (SELECT IdUsuario FROM dbo.Usuario WHERE NombreUsuario = N'operador1');
DECLARE @Ahora  DATETIME2(3) = SYSDATETIME();
DECLARE @F DATETIME2(3), @Id INT;

SET @F = DATEADD(MINUTE, -20, @Ahora);
EXEC dbo.sp_RegistrarTurno @IdServ, 'N', @F, @IdOper, @Id OUTPUT;  PRINT N'Turno normal (20 min) creado, IdTurno = ' + CAST(@Id AS NVARCHAR(10));
SET @F = DATEADD(MINUTE, -5, @Ahora);
EXEC dbo.sp_RegistrarTurno @IdServ, 'P', @F, @IdOper, @Id OUTPUT;  PRINT N'Turno preferencial (5 min) creado, IdTurno = ' + CAST(@Id AS NVARCHAR(10));
SET @F = DATEADD(MINUTE, -3, @Ahora);
EXEC dbo.sp_RegistrarTurno @IdServ, 'N', @F, @IdOper, @Id OUTPUT;  PRINT N'Turno normal (3 min) creado, IdTurno = ' + CAST(@Id AS NVARCHAR(10));
GO
SELECT Codigo, Tipo, FechaRegistro, EsperaSegundos FROM dbo.vw_TurnosPendientes
WHERE Servicio = N'Matrícula' ORDER BY FechaRegistro;
GO
