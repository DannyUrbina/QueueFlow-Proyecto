
USE BD_QueueFlow;
GO
SET NOCOUNT ON;
DECLARE @IdMat INT = (SELECT IdServicio FROM dbo.Servicio WHERE Nombre = N'Matrícula');
DECLARE @IdFin INT = (SELECT IdServicio FROM dbo.Servicio WHERE Nombre = N'Finanzas');
DECLARE @V1 INT = (SELECT IdVentanilla FROM dbo.Ventanilla WHERE Nombre = N'Ventanilla 1');
DECLARE @V3 INT = (SELECT IdVentanilla FROM dbo.Ventanilla WHERE Nombre = N'Ventanilla 3');
DECLARE @V4 INT = (SELECT IdVentanilla FROM dbo.Ventanilla WHERE Nombre = N'Ventanilla 4');   -- ocupada en el escenario base
DECLARE @V5 INT = (SELECT IdVentanilla FROM dbo.Ventanilla WHERE Nombre = N'Ventanilla 5');   -- inactiva
DECLARE @TMat INT = (SELECT TOP 1 IdTurno FROM dbo.Turno WHERE IdServicio = @IdMat AND Estado = 'EN_ESPERA' ORDER BY IdTurno);
DECLARE @TFin INT = (SELECT TOP 1 IdTurno FROM dbo.Turno WHERE IdServicio = @IdFin AND Estado = 'EN_ESPERA' ORDER BY IdTurno);
DECLARE @TFinalizado INT = (SELECT TOP 1 IdTurno FROM dbo.Turno WHERE Estado = 'FINALIZADO' ORDER BY IdTurno);
DECLARE @VdelFinalizado INT = (SELECT IdVentanilla FROM dbo.Atencion WHERE IdTurno = @TFinalizado);

PRINT N'--- Operaciones que DEBEN SER RECHAZADAS ---';

-- T01 Nombre de servicio duplicado (UNIQUE)
BEGIN TRY
    BEGIN TRANSACTION; INSERT INTO dbo.Servicio (Nombre) VALUES (N'Finanzas'); ROLLBACK;
    PRINT N'T01 FALLO: se aceptó un servicio duplicado';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T01 OK  servicio duplicado rechazado: ' + ERROR_MESSAGE();
END CATCH

-- T02 Tipo de turno inválido (CHECK)
BEGIN TRY
    BEGIN TRANSACTION; INSERT INTO dbo.Turno (IdServicio, Tipo) VALUES (@IdMat, 'X'); ROLLBACK;
    PRINT N'T02 FALLO: se aceptó un tipo inválido';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T02 OK  tipo de turno inválido rechazado';
END CATCH

-- T03 Estado inválido (CHECK)
BEGIN TRY
    BEGIN TRANSACTION; INSERT INTO dbo.Turno (IdServicio, Tipo, Estado) VALUES (@IdMat, 'N', 'PAUSADO'); ROLLBACK;
    PRINT N'T03 FALLO: se aceptó un estado inválido';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T03 OK  estado inválido rechazado';
END CATCH

-- T04 Turno de un servicio inexistente (FOREIGN KEY)
BEGIN TRY
    BEGIN TRANSACTION; INSERT INTO dbo.Turno (IdServicio, Tipo) VALUES (99999, 'N'); ROLLBACK;
    PRINT N'T04 FALLO: se aceptó un servicio inexistente';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T04 OK  servicio inexistente rechazado (integridad referencial)';
END CATCH

-- T05 Fecha de fin anterior al inicio (CHECK cronológico)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio, FechaFin)
    VALUES (@TMat, @V1, SYSDATETIME(), DATEADD(MINUTE, -5, SYSDATETIME()));
    ROLLBACK;
    PRINT N'T05 FALLO: se aceptó fin < inicio';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T05 OK  fecha de fin anterior al inicio rechazada';
END CATCH

-- T06 Segunda atención activa en una ventanilla ocupada (índice único filtrado)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (@TFin, @V4, SYSDATETIME());
    ROLLBACK;
    PRINT N'T06 FALLO: se aceptaron dos atenciones activas en la misma ventanilla';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T06 OK  ventanilla ocupada rechazada: ' + ERROR_MESSAGE();
END CATCH

-- T07 Servicio del turno distinto al de la ventanilla (trigger 50001)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (@TMat, @V3, SYSDATETIME());
    ROLLBACK;
    PRINT N'T07 FALLO: se aceptó un servicio incompatible';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T07 OK  servicio incompatible rechazado: ' + ERROR_MESSAGE();
END CATCH

-- T08 Ventanilla inactiva (trigger 50002)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (@TFin, @V5, SYSDATETIME());
    ROLLBACK;
    PRINT N'T08 FALLO: se aceptó una ventanilla inactiva';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T08 OK  ventanilla inactiva rechazada: ' + ERROR_MESSAGE();
END CATCH

-- T09 Atención que inicia antes del registro del turno (trigger 50003)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (@TMat, @V1, DATEADD(DAY, -1, SYSDATETIME()));
    ROLLBACK;
    PRINT N'T09 FALLO: se aceptó una atención anterior al registro';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T09 OK  atención anterior al registro rechazada: ' + ERROR_MESSAGE();
END CATCH

-- T10 Segunda atención para el mismo turno (UNIQUE)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio, FechaFin)
    VALUES (@TFinalizado, @VdelFinalizado, SYSDATETIME(), SYSDATETIME());
    ROLLBACK;
    PRINT N'T10 FALLO: un turno obtuvo dos atenciones';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T10 OK  segunda atención del mismo turno rechazada';
END CATCH

-- T11 Transición de estado inválida en el historial (CHECK)
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo) VALUES (@TMat, 'EN_ESPERA', 'FINALIZADO');
    ROLLBACK;
    PRINT N'T11 FALLO: se aceptó EN_ESPERA -> FINALIZADO';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T11 OK  transición inválida rechazada';
END CATCH

-- T12 Registrar turno en un servicio inexistente mediante el procedimiento (THROW 50010)
BEGIN TRY
    DECLARE @IdX INT, @Fx DATETIME2(3) = SYSDATETIME();
    EXEC dbo.sp_RegistrarTurno 99999, 'N', @Fx, NULL, @IdX OUTPUT;
    PRINT N'T12 FALLO: el procedimiento aceptó un servicio inexistente';
END TRY
BEGIN CATCH
    PRINT N'T12 OK  sp_RegistrarTurno rechazó: ' + ERROR_MESSAGE();
END CATCH

PRINT N'--- Atomicidad (rollback de una operación múltiple) ---';

-- T13 Si falla un paso, se revierte TODO: el turno debe seguir EN_ESPERA
BEGIN TRY
    BEGIN TRANSACTION;
    UPDATE dbo.Turno SET Estado = 'EN_ATENCION' WHERE IdTurno = @TMat;                    -- paso 1 (correcto)
    INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (@TMat, @V3, SYSDATETIME());  -- paso 2 (falla: incompatible)
    COMMIT;
    PRINT N'T13 FALLO: el paso inválido no abortó la operación';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    IF (SELECT Estado FROM dbo.Turno WHERE IdTurno = @TMat) = 'EN_ESPERA'
        PRINT N'T13 OK  rollback correcto: el turno sigue EN_ESPERA';
    ELSE
        PRINT N'T13 FALLO: el estado quedó modificado';
END CATCH

PRINT N'--- Operaciones que DEBEN FUNCIONAR ---';

-- T14 Registrar turno con el procedimiento: crea turno + historial; luego se revierte para no dejar datos
BEGIN TRY
    DECLARE @IdNuevo INT, @Fn DATETIME2(3) = SYSDATETIME();
    BEGIN TRANSACTION;
    EXEC dbo.sp_RegistrarTurno @IdMat, 'P', @Fn, NULL, @IdNuevo OUTPUT;
    IF EXISTS (SELECT 1 FROM dbo.Turno WHERE IdTurno = @IdNuevo AND Estado = 'EN_ESPERA' AND Codigo LIKE 'P-%')
       AND EXISTS (SELECT 1 FROM dbo.HistorialTurno WHERE IdTurno = @IdNuevo AND EstadoAnterior IS NULL AND EstadoNuevo = 'EN_ESPERA')
        PRINT N'T14 OK  sp_RegistrarTurno creó el turno y su historial (se revierte para no dejar datos)';
    ELSE
        PRINT N'T14 FALLO: faltan registros';
    ROLLBACK;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    PRINT N'T14 FALLO: ' + ERROR_MESSAGE();
END CATCH

-- T15 La ventanilla ocupada se deduce de las atenciones sin fecha de fin
IF EXISTS (SELECT 1 FROM dbo.Atencion WHERE IdVentanilla = @V4 AND FechaFin IS NULL)
    PRINT N'T15 OK  Ventanilla 4 figura como ocupada (atención sin FechaFin)';
ELSE
    PRINT N'T15 INFO: Ventanilla 4 está libre (el escenario base ya cambió; no es un error)';
GO

PRINT N'--- Consultas de demostración (vistas, procedimiento, JOIN) ---';
SELECT * FROM dbo.vw_TurnosPendientes ORDER BY IdServicio, FechaRegistro;
SELECT * FROM dbo.vw_EstadisticasServicio;
EXEC dbo.sp_HistorialFiltrado @IdServicio = NULL, @Estado = 'FINALIZADO', @Desde = NULL, @Hasta = NULL;

-- Ventanillas con su servicio y su turno actual (JOIN + LEFT JOIN)
SELECT v.Nombre AS Ventanilla, s.Nombre AS Servicio, v.Activo,
       CASE WHEN a.IdAtencion IS NULL THEN N'LIBRE' ELSE N'OCUPADA' END AS Estado, t.Codigo AS TurnoActual
FROM dbo.Ventanilla AS v
INNER JOIN dbo.Servicio AS s ON s.IdServicio = v.IdServicio
LEFT JOIN dbo.Atencion AS a ON a.IdVentanilla = v.IdVentanilla AND a.FechaFin IS NULL
LEFT JOIN dbo.Turno AS t ON t.IdTurno = a.IdTurno
ORDER BY v.IdVentanilla;
GO
