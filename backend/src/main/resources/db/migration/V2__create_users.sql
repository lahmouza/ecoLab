-- Utilisateurs de l'application. "users" car "user" est un mot réservé de PostgreSQL.
CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,             -- hash BCrypt, jamais le mot de passe en clair
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'USER'))
);

-- Un email = un compte, sans tenir compte de la casse.
CREATE UNIQUE INDEX uk_users_email ON users (LOWER(email));
