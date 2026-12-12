-- ============================================================================
-- SDAMK Studios - Schema Oficial V2 (sdamk_db)
-- Compativel com MySQL 8.0+ (Local e Nuvem)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS sdamk_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sdamk_db;

CREATE TABLE IF NOT EXISTS usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    login VARCHAR(50) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NULL,
    nome VARCHAR(100) NOT NULL,
    nome_exibicao VARCHAR(100) NULL,
    email VARCHAR(150) NULL,
    perfil VARCHAR(30) DEFAULT 'JOGADOR',
    foto_perfil MEDIUMBLOB NULL,
    tema_preferido VARCHAR(20) NOT NULL DEFAULT 'SDAMK',
    sons_ativos BOOLEAN NOT NULL DEFAULT TRUE,
    volume_sons DOUBLE NOT NULL DEFAULT 0.75,
    google_id VARCHAR(100) NULL,
    codigo_recuperacao VARCHAR(10) NULL,
    expiracao_codigo DATETIME NULL,
    criado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_usuarios_email UNIQUE (email),
    CONSTRAINT uq_usuarios_google_id UNIQUE (google_id)
);

CREATE TABLE IF NOT EXISTS tbContato (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL DEFAULT 1,
    nome VARCHAR(100) NOT NULL,
    cel VARCHAR(30),
    email VARCHAR(120),
    CONSTRAINT fk_contato_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS pokeif_progresso (
    usuario_id INT PRIMARY KEY,
    inicial_escolhido BOOLEAN NOT NULL DEFAULT FALSE,
    mapa_atual INT NOT NULL DEFAULT 1,
    pos_x INT NOT NULL DEFAULT 0,
    pos_y INT NOT NULL DEFAULT 0,
    corredor_liberado BOOLEAN NOT NULL DEFAULT FALSE,
    chefe_igor_derrotado BOOLEAN NOT NULL DEFAULT FALSE,
    chefe_godtheus_derrotado BOOLEAN NOT NULL DEFAULT FALSE,
    chefe_tho_derrotado BOOLEAN NOT NULL DEFAULT FALSE,
    chefe_oger_derrotado BOOLEAN NOT NULL DEFAULT FALSE,
    pokebolas INT NOT NULL DEFAULT 5,
    final_jogo VARCHAR(30) NOT NULL DEFAULT 'NENHUM',
    wilson_derrotado BOOLEAN NOT NULL DEFAULT FALSE,
    atualizado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_progresso_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS pokeif_equipe (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    slot INT NOT NULL,
    nome_pokemon VARCHAR(60) NOT NULL,
    nivel INT NOT NULL DEFAULT 5,
    xp INT NOT NULL DEFAULT 0,
    hp_atual INT NOT NULL DEFAULT 20,
    hp_max INT NOT NULL DEFAULT 20,
    CONSTRAINT uq_usuario_slot UNIQUE (usuario_id, slot),
    CONSTRAINT fk_equipe_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);

-- Conta administrativa padrao (senha: 1234 em SHA-256)
INSERT IGNORE INTO usuarios (id, login, senha_hash, nome, nome_exibicao, email, perfil, tema_preferido, sons_ativos, volume_sons)
VALUES (
    1,
    'admin',
    '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4',
    'Administrador',
    'Administrador',
    'admin@sdamk.com',
    'ADMIN',
    'SDAMK',
    TRUE,
    0.75
);