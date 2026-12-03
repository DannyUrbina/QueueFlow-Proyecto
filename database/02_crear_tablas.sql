
USE BD_QueueFlow;
GO

-- ---------------------------------------------------------------- Servicio
IF OBJECT_ID(N'dbo.Servicio', N'U') IS NULL
CREATE TABLE dbo.Servicio (
    IdServicio  INT IDENTITY(1,1)  NOT NULL,
    Nombre      NVARCHAR(60)       NOT NULL,
    Activo      BIT                NOT NULL CONSTRAINT DF_Servicio_Activo DEFAULT (1),
    CONSTRAINT PK_Servicio        PRIMARY KEY (IdServicio),
    CONSTRAINT UQ_Servicio_Nombre UNIQUE (Nombre),
    CONSTRAINT CK_Servicio_Nombre CHECK (LEN(LTRIM(RTRIM(Nombre))) > 0)
);
GO

-- ---------------------------------------------------------------- Ventanilla
IF OBJECT_ID(N'dbo.Ventanilla', N'U') IS NULL
CREATE TABLE dbo.Ventanilla (
    IdVentanilla INT IDENTITY(1,1) NOT NULL,
    IdServicio   INT               NOT NULL,
    Nombre       NVARCHAR(60)      NOT NULL,
    Activo       BIT               NOT NULL CONSTRAINT DF_Ventanilla_Activo DEFAULT (1),
    CONSTRAINT PK_Ventanilla          PRIMARY KEY (IdVentanilla),
    CONSTRAINT UQ_Ventanilla_Nombre   UNIQUE (Nombre),
    CONSTRAINT FK_Ventanilla_Servicio FOREIGN KEY (IdServicio) REFERENCES dbo.Servicio (IdServicio),
    CONSTRAINT CK_Ventanilla_Nombre   CHECK (LEN(LTRIM(RTRIM(Nombre))) > 0)
);
GO

-- ---------------------------------------------------------------- Usuario (autenticación de QueueFlow)
-- Credenciales de la APLICACIÓN. No tienen relación con el login de SQL Server que usa JDBC.
IF OBJECT_ID(N'dbo.Usuario', N'U') IS NULL
CREATE TABLE dbo.Usuario (
    IdUsuario      INT IDENTITY(1,1) NOT NULL,
    NombreUsuario  NVARCHAR(30)      NOT NULL,
    NombreCompleto NVARCHAR(80)      NOT NULL,
    Rol            VARCHAR(15)       NOT NULL,
    Iteraciones    INT               NOT NULL,   -- factor de trabajo de PBKDF2WithHmacSHA256
    Salt           VARBINARY(16)     NOT NULL,   -- sal aleatoria individual
    HashClave      VARBINARY(32)     NOT NULL,   -- hash de la contraseña (nunca texto plano)
    Activo         BIT               NOT NULL CONSTRAINT DF_Usuario_Activo DEFAULT (1),
    CONSTRAINT PK_Usuario        PRIMARY KEY (IdUsuario),
    CONSTRAINT UQ_Usuario_Nombre UNIQUE (NombreUsuario),
    CONSTRAINT CK_Usuario_Rol    CHECK (Rol IN ('ADMINISTRADOR', 'OPERADOR')),
    CONSTRAINT CK_Usuario_Iter   CHECK (Iteraciones >= 10000)
);
GO

-- ---------------------------------------------------------------- Turno
IF OBJECT_ID(N'dbo.Turno', N'U') IS NULL
CREATE TABLE dbo.Turno (
    IdTurno       INT IDENTITY(1,1) NOT NULL,       -- identificador único generado por el motor (no COUNT + 1)
    IdServicio    INT               NOT NULL,
    Tipo          CHAR(1)           NOT NULL,       -- N = Normal, P = Preferencial (tipo ORIGINAL, nunca cambia)
    Estado        VARCHAR(12)       NOT NULL CONSTRAINT DF_Turno_Estado DEFAULT ('EN_ESPERA'),
    FechaRegistro DATETIME2(3)      NOT NULL CONSTRAINT DF_Turno_Fecha  DEFAULT (SYSDATETIME()),
    -- Código visible derivado del identificador: N-00001, P-00002 ...
    Codigo AS (Tipo + '-' + CASE WHEN IdTurno < 100000
                                 THEN RIGHT('00000' + CAST(IdTurno AS VARCHAR(10)), 5)
                                 ELSE CAST(IdTurno AS VARCHAR(10)) END) PERSISTED,
    CONSTRAINT PK_Turno          PRIMARY KEY (IdTurno),
    CONSTRAINT FK_Turno_Servicio FOREIGN KEY (IdServicio) REFERENCES dbo.Servicio (IdServicio),
    CONSTRAINT CK_Turno_Tipo     CHECK (Tipo IN ('N', 'P')),
    CONSTRAINT CK_Turno_Estado   CHECK (Estado IN ('EN_ESPERA', 'EN_ATENCION', 'FINALIZADO', 'CANCELADO'))
);
GO
-- Acelera la consulta de la cola: turnos EN_ESPERA de un servicio.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Turno_Servicio_Estado' AND object_id = OBJECT_ID(N'dbo.Turno'))
    CREATE INDEX IX_Turno_Servicio_Estado ON dbo.Turno (IdServicio, Estado) INCLUDE (Tipo, FechaRegistro);
GO

-- ---------------------------------------------------------------- Atencion
IF OBJECT_ID(N'dbo.Atencion', N'U') IS NULL
CREATE TABLE dbo.Atencion (
    IdAtencion   INT IDENTITY(1,1) NOT NULL,
    IdTurno      INT               NOT NULL,
    IdVentanilla INT               NOT NULL,
    FechaInicio  DATETIME2(3)      NOT NULL,
    FechaFin     DATETIME2(3)      NULL,            -- NULL = atención en curso
    CONSTRAINT PK_Atencion            PRIMARY KEY (IdAtencion),
    CONSTRAINT UQ_Atencion_Turno      UNIQUE (IdTurno),     -- invariante 6: un turno, como máximo una atención
    CONSTRAINT FK_Atencion_Turno      FOREIGN KEY (IdTurno)      REFERENCES dbo.Turno (IdTurno),
    CONSTRAINT FK_Atencion_Ventanilla FOREIGN KEY (IdVentanilla) REFERENCES dbo.Ventanilla (IdVentanilla),
    CONSTRAINT CK_Atencion_Cronologia CHECK (FechaFin IS NULL OR FechaFin >= FechaInicio)
);
GO
-- Invariante 5: una ventanilla tiene como máximo UNA atención activa (índice único filtrado).
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'UX_Atencion_VentanillaActiva' AND object_id = OBJECT_ID(N'dbo.Atencion'))
    CREATE UNIQUE INDEX UX_Atencion_VentanillaActiva ON dbo.Atencion (IdVentanilla) WHERE FechaFin IS NULL;
GO

-- ---------------------------------------------------------------- HistorialTurno
IF OBJECT_ID(N'dbo.HistorialTurno', N'U') IS NULL
CREATE TABLE dbo.HistorialTurno (
    IdHistorial    INT IDENTITY(1,1) NOT NULL,
    IdTurno        INT               NOT NULL,
    EstadoAnterior VARCHAR(12)       NULL,          -- NULL en el registro inicial del turno
    EstadoNuevo    VARCHAR(12)       NOT NULL,
    FechaCambio    DATETIME2(3)      NOT NULL CONSTRAINT DF_Historial_Fecha DEFAULT (SYSDATETIME()),
    IdUsuario      INT               NULL,          -- quién realizó el cambio
    CONSTRAINT PK_HistorialTurno         PRIMARY KEY (IdHistorial),
    CONSTRAINT FK_Historial_Turno        FOREIGN KEY (IdTurno)   REFERENCES dbo.Turno (IdTurno),
    CONSTRAINT FK_Historial_Usuario      FOREIGN KEY (IdUsuario) REFERENCES dbo.Usuario (IdUsuario),
    -- Cada estado se alcanza una sola vez por turno.
    CONSTRAINT UQ_Historial_Turno_Estado UNIQUE (IdTurno, EstadoNuevo),
    -- La base de datos también protege la máquina de estados: solo transiciones permitidas.
    CONSTRAINT CK_Historial_Transicion CHECK (
           (EstadoAnterior IS NULL            AND EstadoNuevo = 'EN_ESPERA')
        OR (EstadoAnterior = 'EN_ESPERA'      AND EstadoNuevo IN ('EN_ATENCION', 'CANCELADO'))
        OR (EstadoAnterior = 'EN_ATENCION'    AND EstadoNuevo = 'FINALIZADO'))
);
GO
PRINT N'Tablas de QueueFlow listas.';
GO
