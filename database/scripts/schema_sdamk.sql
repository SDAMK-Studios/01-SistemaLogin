-- ==========================================================
-- BANCO DE DADOS UNICO - SDAMK STUDIOS (V1.0)
-- Modulos: 01-SistemaLogin | 02-AgendaContatos | 03-PokeIf
-- ==========================================================

CREATE DATABASE IF NOT EXISTS sdamk_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sdamk_db;

-- ----------------------------------------------------------
-- 1. TABELA DE USUARIOS (01-SistemaLogin)
-- ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    login VARCHAR(50) NOT NULL UNIQUE,
    senha_hash VARCHAR(64) NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(120),
    perfil VARCHAR(30) DEFAULT 'JOGADOR',
    criado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Usuario inicial temporario da V1: admin / 1234 (salvo em SHA-256)
INSERT IGNORE INTO usuarios (id, login, senha_hash, nome, email, perfil)
VALUES (1, 'admin', SHA2('1234', 256), 'Administrador', 'admin@sdamk.com', 'ADMIN');

-- ----------------------------------------------------------
-- 2. TABELA DE CONTATOS (02-AgendaContatos)
-- Privacidade por usuario via usuario_id (FK)
-- ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS tbContato (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL DEFAULT 1,
    nome VARCHAR(100) NOT NULL,
    cel VARCHAR(30),
    email VARCHAR(120),
    CONSTRAINT fk_contato_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
        ON DELETE CASCADE
);

-- ----------------------------------------------------------
-- 3. TABELA DE PROGRESSO DO JOGO (03-PokeIf)
-- ----------------------------------------------------------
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
    CONSTRAINT fk_progresso_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
        ON DELETE CASCADE
);

-- ----------------------------------------------------------
-- 4. TABELA DA EQUIPE POKEMON (03-PokeIf)
-- ----------------------------------------------------------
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
    CONSTRAINT fk_equipe_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
        ON DELETE CASCADE
);