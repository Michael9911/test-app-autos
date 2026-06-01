/**
    Una vez se tiene el contenedor se ingresa y se ejecuta este bloque de comandos para crear el usuario y claves
    docker exec -it sql_server_docker /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P 'Paswd123' -C

    Una vez dentro podemos ejecutar esto:
    CREATE DATABASE [PA_YA_MIDDLEWARE];
    GO
    USE [PA_YA_MIDDLEWARE];
    GO
    CREATE LOGIN [pa_ya_middleware] WITH PASSWORD = 'Ec]7>5-ZT}r5';
    GO
    CREATE USER [pa_ya_middleware] FOR LOGIN [pa_ya_middleware];
    GO
    ALTER ROLE [db_owner] ADD MEMBER [pa_ya_middleware];
    GO
 */


/**
    Para ejecutar esto yo use los siguiente comandos para DOCKER

    1. copiar el archivo
    docker cp /ruta-al-archivo en /resources/schema.sql sql_server_docker:/tmp/schema.sql
    2. ejecutarlo
    docker exec -it sql_server_docker /opt/mssql-tools18/bin/sqlcmd -S localhost -U pa_ya_middleware -P 'Ec]7>5-ZT}r5' -d PA_YA_MIDDLEWARE -i /tmp/schema.sql -C
 */

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'users')
BEGIN
CREATE TABLE users (
                       id         BIGINT IDENTITY(1,1) PRIMARY KEY,
                       username   VARCHAR(100) NOT NULL UNIQUE,
                       password   VARCHAR(255) NOT NULL,
                       roles      VARCHAR(255) NOT NULL DEFAULT 'ROLE_USER',
                       enabled    BIT NOT NULL DEFAULT 1,          -- 1 = TRUE, 0 = FALSE
                       created_at DATETIME2 NOT NULL DEFAULT GETDATE(),
                       updated_at DATETIME2 NOT NULL DEFAULT GETDATE()
);
END;
GO

IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'idx_users_username' AND object_id = OBJECT_ID('users'))
BEGIN
CREATE INDEX idx_users_username ON users(username);
END;
GO


IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'cars')
BEGIN
CREATE TABLE cars (
                      id          BIGINT IDENTITY(1,1) PRIMARY KEY,
                      brand       VARCHAR(100) NOT NULL,
                      model       VARCHAR(100) NOT NULL,
                      year        INT NOT NULL,
                      plate_number VARCHAR(20) NOT NULL UNIQUE,
                      color       VARCHAR(50) NULL,
                      user_id     BIGINT NOT NULL,
                      created_at  DATETIME2 NOT NULL DEFAULT GETDATE(),
                      CONSTRAINT fk_cars_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE NO ACTION
);
END;
GO

IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'idx_cars_user_id' AND object_id = OBJECT_ID('cars'))
BEGIN
CREATE INDEX idx_cars_user_id ON cars(user_id);
END;
GO

--Usar Bycrypt para cifrar una clave, dejarlo con Rounds en 12 y ese valor reemplazarlo aqui en password
-- para este usuario la clave es: paswd123
INSERT INTO users (username, password, roles) VALUES ('juanperez', '$2a$12$RQHrqPuFYJAxeFVrNue9a.tgcoSaYzNA6S6r9b28sBBU2SZyw00GC', 'ROLE_USER');

INSERT INTO cars (brand, model, year, plate_number, color, user_id) VALUES ('Toyota', 'Corolla', 2022, 'ABC-123', 'Rojo', 1);
GO
