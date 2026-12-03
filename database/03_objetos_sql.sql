
   ===================================================================== */
USE BD_QueueFlow;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;   -- requerido por los índices filtrados al modificar tablas
GO

-- ---------------------------------------------------------------- Función
-- Duración en segundos (con milisegundos) entre dos instantes. Reutilizada por las vistas.
-- Devuelve NULL si falta alguno de los dos extremos (ej.: atención todavía en curso).
CREATE OR ALTER FUNCTION dbo.fn_SegundosEntre (@Inicio DATETIME2(3), @Fin DATETIME2(3))
RETURNS DECIMAL(12,3)
AS
BEGIN
    RETURN CASE WHEN @Inicio IS NULL OR @Fin IS NULL THEN NULL
                ELSE CAST(DATEDIFF_BIG(MILLISECOND, @Inicio, @Fin) / 1000.0 AS DECIMAL(12,3)) END;
END
GO

-- ---------------------------------------------------------------- Vista: turnos pendientes
CREATE OR ALTER VIEW dbo.vw_TurnosPendientes
AS
SELECT t.IdTurno, t.Codigo, t.IdServicio, s.Nombre AS Servicio, t.Tipo, t.FechaRegistro,
       dbo.fn_SegundosEntre(t.FechaRegistro, SYSDATETIME()) AS EsperaSegundos
FROM dbo.Turno AS t
INNER JOIN dbo.Servicio AS s ON s.IdServicio = t.IdServicio
WHERE t.Estado = 'EN_ESPERA';
GO

-- ---------------------------------------------------------------- Vista: historial de turnos
-- Una fila por turno con su atención (si existe) y la fecha de cancelación (si existe).
-- EsperaSegundos: atendidos = inicio - registro | cancelados = cancelación - registro | pendientes = ahora - registro
CREATE OR ALTER VIEW dbo.vw_HistorialTurnos
AS
SELECT t.IdTurno, t.Codigo, t.IdServicio, s.Nombre AS Servicio, t.Tipo, t.Estado, t.FechaRegistro,
       a.FechaInicio, a.FechaFin, hc.FechaCambio AS FechaCancelacion,
       v.IdVentanilla, v.Nombre AS Ventanilla,
       CASE WHEN a.FechaInicio IS NOT NULL THEN dbo.fn_SegundosEntre(t.FechaRegistro, a.FechaInicio)
            WHEN hc.FechaCambio IS NOT NULL THEN dbo.fn_SegundosEntre(t.FechaRegistro, hc.FechaCambio)
            WHEN t.Estado = 'EN_ESPERA'     THEN dbo.fn_SegundosEntre(t.FechaRegistro, SYSDATETIME())
       END AS EsperaSegundos,
       dbo.fn_SegundosEntre(a.FechaInicio, a.FechaFin) AS AtencionSegundos
FROM dbo.Turno AS t
INNER JOIN dbo.Servicio AS s ON s.IdServicio = t.IdServicio
LEFT JOIN dbo.Atencion  AS a ON a.IdTurno = t.IdTurno
LEFT JOIN dbo.Ventanilla AS v ON v.IdVentanilla = a.IdVentanilla
LEFT JOIN dbo.HistorialTurno AS hc ON hc.IdTurno = t.IdTurno AND hc.EstadoNuevo = 'CANCELADO';
GO

-- ---------------------------------------------------------------- Vista: estadísticas por servicio
CREATE OR ALTER VIEW dbo.vw_EstadisticasServicio
AS
SELECT s.IdServicio, s.Nombre AS Servicio, s.Activo,
       SUM(CASE WHEN h.Estado = 'EN_ESPERA'   THEN 1 ELSE 0 END) AS EnEspera,
       SUM(CASE WHEN h.Estado = 'EN_ATENCION' THEN 1 ELSE 0 END) AS EnAtencion,
       SUM(CASE WHEN h.Estado = 'FINALIZADO'  THEN 1 ELSE 0 END) AS Finalizados,
       SUM(CASE WHEN h.Estado = 'CANCELADO'   THEN 1 ELSE 0 END) AS Cancelados,
       COUNT(h.IdTurno) AS Total,
       AVG(CASE WHEN h.Estado = 'EN_ESPERA' THEN h.EsperaSegundos END)                      AS PromEsperaPendientesSeg,
       AVG(CASE WHEN h.Estado IN ('EN_ATENCION', 'FINALIZADO') THEN h.EsperaSegundos END)    AS PromEsperaAtendidosSeg,
       AVG(CASE WHEN h.Estado = 'CANCELADO' THEN h.EsperaSegundos END)                      AS PromEsperaCanceladosSeg,
       AVG(h.AtencionSegundos)                                                              AS PromAtencionSeg
FROM dbo.Servicio AS s
LEFT JOIN dbo.vw_HistorialTurnos AS h ON h.IdServicio = s.IdServicio
GROUP BY s.IdServicio, s.Nombre, s.Activo;
GO

-- ---------------------------------------------------------------- Procedimiento: registrar turno
-- Valida el servicio, inserta el turno y su registro inicial de historial en UNA transacción.
-- La fecha la entrega la aplicación (misma referencia temporal que usa el motor de priorización).
CREATE OR ALTER PROCEDURE dbo.sp_RegistrarTurno
    @IdServicio    INT,
    @Tipo          CHAR(1),
    @FechaRegistro DATETIME2(3),
    @IdUsuario     INT = NULL,
    @IdTurno       INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    BEGIN TRY
        BEGIN TRANSACTION;

        IF NOT EXISTS (SELECT 1 FROM dbo.Servicio WITH (UPDLOCK, HOLDLOCK)
                       WHERE IdServicio = @IdServicio AND Activo = 1)
            THROW 50010, N'El servicio no existe o está inactivo.', 1;

        INSERT INTO dbo.Turno (IdServicio, Tipo, Estado, FechaRegistro)
        VALUES (@IdServicio, @Tipo, 'EN_ESPERA', @FechaRegistro);

        SET @IdTurno = SCOPE_IDENTITY();

        INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario)
        VALUES (@IdTurno, NULL, 'EN_ESPERA', @FechaRegistro, @IdUsuario);

        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END
GO

-- ---------------------------------------------------------------- Procedimiento: historial filtrado
-- Cualquier parámetro en NULL significa "sin filtrar". @Hasta es EXCLUSIVO (fecha < @Hasta).
CREATE OR ALTER PROCEDURE dbo.sp_HistorialFiltrado
    @IdServicio INT          = NULL,
    @Estado     VARCHAR(12)  = NULL,
    @Desde      DATETIME2(3) = NULL,
    @Hasta      DATETIME2(3) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT h.IdTurno, h.Codigo, h.IdServicio, h.Servicio, h.Tipo, h.Estado, h.FechaRegistro,
           h.FechaInicio, h.FechaFin, h.FechaCancelacion, h.IdVentanilla, h.Ventanilla,
           h.EsperaSegundos, h.AtencionSegundos
    FROM dbo.vw_HistorialTurnos AS h
    WHERE (@IdServicio IS NULL OR h.IdServicio = @IdServicio)
      AND (@Estado     IS NULL OR h.Estado = @Estado)
      AND (@Desde      IS NULL OR h.FechaRegistro >= @Desde)
      AND (@Hasta      IS NULL OR h.FechaRegistro <  @Hasta)
    ORDER BY h.FechaRegistro DESC, h.IdTurno DESC;
END
GO

-- ---------------------------------------------------------------- Trigger: coherencia entre tablas
-- Reglas que involucran TRES tablas (Atencion, Turno, Ventanilla) y que una restricción CHECK/FK no puede
-- expresar sin duplicar columnas (lo que rompería la 3FN):
--   * 50001: el servicio del turno debe ser el de la ventanilla (invariante 7).
--   * 50003: la atención no puede iniciar antes del registro del turno (invariante 13).
--   * 50002: no se puede asignar una atención nueva a una ventanilla inactiva.
-- Java ya valida estas reglas con mensajes claros; el trigger es la última barrera de integridad
-- (defensa en profundidad). NO escribe historial: eso lo hace solo Java, para no duplicar registros.
CREATE OR ALTER TRIGGER dbo.trg_Atencion_Validar
ON dbo.Atencion
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (SELECT 1 FROM inserted AS i
               INNER JOIN dbo.Turno AS t ON t.IdTurno = i.IdTurno
               INNER JOIN dbo.Ventanilla AS v ON v.IdVentanilla = i.IdVentanilla
               WHERE t.IdServicio <> v.IdServicio)
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50001, N'El servicio del turno no coincide con el servicio de la ventanilla.', 1;
    END;

    IF EXISTS (SELECT 1 FROM inserted AS i
               INNER JOIN dbo.Turno AS t ON t.IdTurno = i.IdTurno
               WHERE i.FechaInicio < t.FechaRegistro)
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50003, N'La atención no puede iniciar antes del registro del turno.', 1;
    END;

    IF EXISTS (SELECT 1 FROM inserted AS i
               INNER JOIN dbo.Ventanilla AS v ON v.IdVentanilla = i.IdVentanilla
               WHERE v.Activo = 0
                 AND NOT EXISTS (SELECT 1 FROM deleted AS d WHERE d.IdAtencion = i.IdAtencion))
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50002, N'La ventanilla está inactiva y no puede atender turnos.', 1;
    END;
END
GO
PRINT N'Objetos SQL de QueueFlow listos.';
GO
