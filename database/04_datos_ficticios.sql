
USE BD_QueueFlow;
GO
SET NOCOUNT ON;
GO
IF EXISTS (SELECT 1 FROM dbo.Servicio)
BEGIN
    PRINT N'dbo.Servicio ya contiene datos. No se insertó nada.';
END
ELSE
BEGIN
    BEGIN TRY
        BEGIN TRANSACTION;

        -- Servicios
        INSERT INTO dbo.Servicio (Nombre, Activo) VALUES
            (N'Matrícula', 1), (N'Registro académico', 1), (N'Finanzas', 1);

        -- Ventanillas (la 5 está inactiva a propósito, para probar su rechazo)
        INSERT INTO dbo.Ventanilla (IdServicio, Nombre, Activo)
        SELECT s.IdServicio, v.Nombre, v.Activo
        FROM (VALUES (N'Matrícula', N'Ventanilla 1', 1), (N'Matrícula', N'Ventanilla 2', 1),
                     (N'Registro académico', N'Ventanilla 3', 1),
                     (N'Finanzas', N'Ventanilla 4', 1), (N'Finanzas', N'Ventanilla 5', 0))
             AS v (Servicio, Nombre, Activo)
        INNER JOIN dbo.Servicio AS s ON s.Nombre = v.Servicio;

        -- Cuentas ficticias de QueueFlow
        -- Cuentas ficticias de demostraci?n (clave indicada en el comentario)
        -- admin / Admin#2026
        INSERT INTO dbo.Usuario (NombreUsuario, NombreCompleto, Rol, Iteraciones, Salt, HashClave, Activo)
        VALUES (N'admin', N'Administrador Demo', 'ADMINISTRADOR', 210000, 0x0DCD6AF4D30EAF44160699C95343F0B7, 0xBDAF2E55E8855E66FE2D2A472147A5F465E392846C1299604781B996EA36A5FB, 1);
        -- operador1 / Oper#2026
        INSERT INTO dbo.Usuario (NombreUsuario, NombreCompleto, Rol, Iteraciones, Salt, HashClave, Activo)
        VALUES (N'operador1', N'Operador Demo Uno', 'OPERADOR', 210000, 0xDD209D6EF1544646172E5C1D5B669E75, 0x86975DFA725910F3E991103A0B43C4AE99E1B5EB6CA3E65473FD25EDD51D5CB1, 1);

        DECLARE @IdOper INT = (SELECT IdUsuario FROM dbo.Usuario WHERE NombreUsuario = N'operador1');
        DECLARE @Ahora  DATETIME2(3) = SYSDATETIME();

        -- Escenario: tiempos en MINUTOS respecto de @Ahora (negativo = en el pasado)
        DECLARE @Semilla TABLE (
            Servicio NVARCHAR(60), Tipo CHAR(1), Estado VARCHAR(12),
            MinReg INT, MinIni INT NULL, MinFin INT NULL, MinCancel INT NULL, Ventanilla NVARCHAR(60) NULL,
            FechaRegistro DATETIME2(3) NULL, FechaInicio DATETIME2(3) NULL,
            FechaFin DATETIME2(3) NULL, FechaCancel DATETIME2(3) NULL);

        INSERT INTO @Semilla (Servicio, Tipo, Estado, MinReg, MinIni, MinFin, MinCancel, Ventanilla) VALUES
            -- Finalizados
            (N'Matrícula',          'N', 'FINALIZADO', -200, -190, -183, NULL, N'Ventanilla 1'),
            (N'Matrícula',          'P', 'FINALIZADO', -195, -183, -178, NULL, N'Ventanilla 1'),
            (N'Matrícula',          'N', 'FINALIZADO', -150, -140, -131, NULL, N'Ventanilla 2'),
            (N'Registro académico', 'N', 'FINALIZADO', -180, -170, -160, NULL, N'Ventanilla 3'),
            (N'Registro académico', 'P', 'FINALIZADO', -120, -118, -112, NULL, N'Ventanilla 3'),
            (N'Finanzas',           'N', 'FINALIZADO', -100,  -90,  -80, NULL, N'Ventanilla 4'),
            (N'Finanzas',           'N', 'FINALIZADO',  -60,  -45,  -38, NULL, N'Ventanilla 4'),
            -- Cancelados
            (N'Matrícula',          'N', 'CANCELADO',   -90, NULL, NULL,  -70, NULL),
            (N'Finanzas',           'P', 'CANCELADO',   -50, NULL, NULL,  -47, NULL),
            -- En atención (Ventanilla 4 queda OCUPADA)
            (N'Finanzas',           'N', 'EN_ATENCION', -30,  -6, NULL, NULL, N'Ventanilla 4'),
            -- En espera (el normal de -25 min ya superó el umbral de 15 min: está promovido)
            (N'Matrícula',          'N', 'EN_ESPERA',   -25, NULL, NULL, NULL, NULL),
            (N'Matrícula',          'P', 'EN_ESPERA',   -10, NULL, NULL, NULL, NULL),
            (N'Matrícula',          'N', 'EN_ESPERA',    -7, NULL, NULL, NULL, NULL),
            (N'Matrícula',          'N', 'EN_ESPERA',    -2, NULL, NULL, NULL, NULL),
            (N'Registro académico', 'N', 'EN_ESPERA',    -3, NULL, NULL, NULL, NULL),
            (N'Registro académico', 'P', 'EN_ESPERA',    -1, NULL, NULL, NULL, NULL),
            (N'Finanzas',           'N', 'EN_ESPERA',    -4, NULL, NULL, NULL, NULL),
            (N'Finanzas',           'P', 'EN_ESPERA',   -12, NULL, NULL, NULL, NULL);

        UPDATE @Semilla SET FechaRegistro = DATEADD(MINUTE, MinReg, @Ahora),
                            FechaInicio   = DATEADD(MINUTE, MinIni, @Ahora),
                            FechaFin      = DATEADD(MINUTE, MinFin, @Ahora),
                            FechaCancel   = DATEADD(MINUTE, MinCancel, @Ahora);

        -- Turnos (en orden cronológico: los identificadores más bajos son los más antiguos)
        INSERT INTO dbo.Turno (IdServicio, Tipo, Estado, FechaRegistro)
        SELECT s.IdServicio, x.Tipo, x.Estado, x.FechaRegistro
        FROM @Semilla AS x INNER JOIN dbo.Servicio AS s ON s.Nombre = x.Servicio
        ORDER BY x.FechaRegistro;

        -- Atenciones (iniciadas y finalizadas)
        INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio, FechaFin)
        SELECT t.IdTurno, v.IdVentanilla, x.FechaInicio, x.FechaFin
        FROM @Semilla AS x
        INNER JOIN dbo.Turno AS t ON t.FechaRegistro = x.FechaRegistro
        INNER JOIN dbo.Ventanilla AS v ON v.Nombre = x.Ventanilla
        WHERE x.FechaInicio IS NOT NULL;

        -- Historial: una fila por cada transición ocurrida
        INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario)
        SELECT t.IdTurno, NULL, 'EN_ESPERA', x.FechaRegistro, @IdOper
        FROM @Semilla AS x INNER JOIN dbo.Turno AS t ON t.FechaRegistro = x.FechaRegistro;

        INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario)
        SELECT t.IdTurno, 'EN_ESPERA', 'EN_ATENCION', x.FechaInicio, @IdOper
        FROM @Semilla AS x INNER JOIN dbo.Turno AS t ON t.FechaRegistro = x.FechaRegistro
        WHERE x.FechaInicio IS NOT NULL;

        INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario)
        SELECT t.IdTurno, 'EN_ATENCION', 'FINALIZADO', x.FechaFin, @IdOper
        FROM @Semilla AS x INNER JOIN dbo.Turno AS t ON t.FechaRegistro = x.FechaRegistro
        WHERE x.FechaFin IS NOT NULL;

        INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario)
        SELECT t.IdTurno, 'EN_ESPERA', 'CANCELADO', x.FechaCancel, @IdOper
        FROM @Semilla AS x INNER JOIN dbo.Turno AS t ON t.FechaRegistro = x.FechaRegistro
        WHERE x.FechaCancel IS NOT NULL;

        COMMIT TRANSACTION;
        PRINT N'Datos ficticios insertados correctamente.';
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        PRINT N'ERROR al insertar datos ficticios: ' + ERROR_MESSAGE();
        THROW;
    END CATCH
END
GO
