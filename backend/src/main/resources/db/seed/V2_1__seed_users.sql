-- Comptes de démo (profil dev uniquement).
--   admin@ecolab.dev / Admin123!   (ADMIN)
--   user@ecolab.dev  / User1234!   (USER)
-- pgcrypto calcule un hash BCrypt ($2a$...) compatible avec Spring Security ;
-- le préfixe {bcrypt} indique l'algorithme au DelegatingPasswordEncoder.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (email, password_hash, full_name, role) VALUES
('admin@ecolab.dev', '{bcrypt}' || crypt('Admin123!', gen_salt('bf', 10)), 'Admin EcoLab',     'ADMIN'),
('user@ecolab.dev',  '{bcrypt}' || crypt('User1234!', gen_salt('bf', 10)), 'Utilisateur Démo', 'USER');
