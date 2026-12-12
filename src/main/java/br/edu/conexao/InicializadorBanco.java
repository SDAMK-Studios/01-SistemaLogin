package br.edu.conexao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import br.edu.util.HashUtil;

/**
 * Inicializador e migrador automatico do schema sdamk_db (V2).
 * Totalmente idempotente e compativel com MySQL 8+ (local e nuvem).
 */
public class InicializadorBanco {

    private InicializadorBanco() {
    }

    public static void inicializar() {
        // 1) Estabelece a conexao inicial (detecta NUVEM ou fallback LOCAL)
        try (Connection connServ = Conexao.conectarServidor();
             Statement stmtServ = connServ.createStatement()) {

            if (!Conexao.isUsandoNuvem()) {
                String nomeBanco = Conexao.getNomeBancoAtivo();
                stmtServ.executeUpdate(
                    "CREATE DATABASE IF NOT EXISTS `" + nomeBanco + "` " +
                    "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
                );
            }
        } catch (SQLException e) {
            System.err.println("[DB] Erro ao conectar/criar banco de dados: " + e.getMessage());
            return;
        }

        // 2) Cria tabelas base (caso seja uma instalacao limpa) e aplica migracoes da V2
        try (Connection conn = Conexao.conectar();
             Statement stmt = conn.createStatement()) {

            // Tabela de usuarios (schema completo V2)
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS usuarios (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  login VARCHAR(50) NOT NULL UNIQUE," +
                "  senha_hash VARCHAR(255) NULL," +
                "  nome VARCHAR(100) NOT NULL," +
                "  nome_exibicao VARCHAR(100) NULL," +
                "  email VARCHAR(150) NULL," +
                "  perfil VARCHAR(30) DEFAULT 'JOGADOR'," +
                "  foto_perfil MEDIUMBLOB NULL," +
                "  tema_preferido VARCHAR(20) NOT NULL DEFAULT 'SDAMK'," +
                "  sons_ativos BOOLEAN NOT NULL DEFAULT TRUE," +
                "  volume_sons DOUBLE NOT NULL DEFAULT 0.75," +
                "  google_id VARCHAR(100) NULL," +
                "  codigo_recuperacao VARCHAR(10) NULL," +
                "  expiracao_codigo DATETIME NULL," +
                "  criado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  CONSTRAINT uq_usuarios_email UNIQUE (email)," +
                "  CONSTRAINT uq_usuarios_google_id UNIQUE (google_id)" +
                ")"
            );

            // Tabela de contatos da Agenda (V1 + V2)
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbContato (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  usuario_id INT NOT NULL DEFAULT 1," +
                "  nome VARCHAR(100) NOT NULL," +
                "  cel VARCHAR(30)," +
                "  email VARCHAR(120)," +
                "  CONSTRAINT fk_contato_usuario FOREIGN KEY (usuario_id) " +
                "    REFERENCES usuarios(id) ON DELETE CASCADE" +
                ")"
            );

            // Tabela de progresso do PokeIF (V1 completa com Wilson e Finais)
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS pokeif_progresso (" +
                "  usuario_id INT PRIMARY KEY," +
                "  inicial_escolhido BOOLEAN NOT NULL DEFAULT FALSE," +
                "  mapa_atual INT NOT NULL DEFAULT 1," +
                "  pos_x INT NOT NULL DEFAULT 0," +
                "  pos_y INT NOT NULL DEFAULT 0," +
                "  corredor_liberado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  chefe_igor_derrotado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  chefe_godtheus_derrotado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  chefe_tho_derrotado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  chefe_oger_derrotado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  pokebolas INT NOT NULL DEFAULT 5," +
                "  final_jogo VARCHAR(30) NOT NULL DEFAULT 'NENHUM'," +
                "  wilson_derrotado BOOLEAN NOT NULL DEFAULT FALSE," +
                "  atualizado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  CONSTRAINT fk_progresso_usuario FOREIGN KEY (usuario_id) " +
                "    REFERENCES usuarios(id) ON DELETE CASCADE" +
                ")"
            );

            // Tabela de equipe do PokeIF
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS pokeif_equipe (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  usuario_id INT NOT NULL," +
                "  slot INT NOT NULL," +
                "  nome_pokemon VARCHAR(60) NOT NULL," +
                "  nivel INT NOT NULL DEFAULT 5," +
                "  xp INT NOT NULL DEFAULT 0," +
                "  hp_atual INT NOT NULL DEFAULT 20," +
                "  hp_max INT NOT NULL DEFAULT 20," +
                "  CONSTRAINT uq_usuario_slot UNIQUE (usuario_id, slot)," +
                "  CONSTRAINT fk_equipe_usuario FOREIGN KEY (usuario_id) " +
                "    REFERENCES usuarios(id) ON DELETE CASCADE" +
                ")"
            );

            // 3) Migracao nao-destrutiva para bancos ja existentes da V1
            migrarTabelaUsuariosV2(conn, stmt);
            migrarTabelaPokeIfProgresso(conn, stmt);

            // 4) Garante conta padrao admin (senha 1234 em SHA-256) sem sobrescrever contas existentes
            String sqlAdmin =
                "INSERT IGNORE INTO usuarios (id, login, senha_hash, nome, nome_exibicao, email, perfil, tema_preferido, sons_ativos, volume_sons) " +
                "VALUES (1, 'admin', ?, 'Administrador', 'Administrador', 'admin@sdamk.com', 'ADMIN', 'SDAMK', TRUE, 0.75)";
            try (PreparedStatement ps = conn.prepareStatement(sqlAdmin)) {
                ps.setString(1, HashUtil.gerarHash("1234"));
                ps.executeUpdate();
            }

            // Garante nome_exibicao preenchido em contas antigas da V1
            stmt.executeUpdate(
                "UPDATE usuarios SET nome_exibicao = nome " +
                "WHERE nome_exibicao IS NULL OR TRIM(nome_exibicao) = ''"
            );

            System.out.println("[DB] Schema V2 verificado e pronto! Modo ativo: " + Conexao.getDescricaoConexaoAtiva());

        } catch (SQLException e) {
            System.err.println("[DB] Erro ao inicializar/migrar tabelas: " + e.getMessage());
        }
    }

    private static void migrarTabelaUsuariosV2(Connection conn, Statement stmt) throws SQLException {
        // Permite senha_hash NULL (para contas Google OAuth) e amplia tamanho para 255
        stmt.executeUpdate("ALTER TABLE usuarios MODIFY COLUMN senha_hash VARCHAR(255) NULL");
        // Amplia email para VARCHAR(150) NULL
        stmt.executeUpdate("ALTER TABLE usuarios MODIFY COLUMN email VARCHAR(150) NULL");

        // Converte emails vazios ("") em NULL para evitar conflito no indice UNIQUE
        stmt.executeUpdate("UPDATE usuarios SET email = NULL WHERE email IS NOT NULL AND TRIM(email) = ''");

        garantirColuna(conn, stmt, "usuarios", "nome_exibicao", "VARCHAR(100) NULL AFTER nome");
        garantirColuna(conn, stmt, "usuarios", "foto_perfil", "MEDIUMBLOB NULL AFTER perfil");
        garantirColuna(conn, stmt, "usuarios", "tema_preferido", "VARCHAR(20) NOT NULL DEFAULT 'SDAMK' AFTER foto_perfil");
        garantirColuna(conn, stmt, "usuarios", "sons_ativos", "BOOLEAN NOT NULL DEFAULT TRUE AFTER tema_preferido");
        garantirColuna(conn, stmt, "usuarios", "volume_sons", "DOUBLE NOT NULL DEFAULT 0.75 AFTER sons_ativos");
        garantirColuna(conn, stmt, "usuarios", "google_id", "VARCHAR(100) NULL AFTER volume_sons");
        garantirColuna(conn, stmt, "usuarios", "codigo_recuperacao", "VARCHAR(10) NULL AFTER google_id");
        garantirColuna(conn, stmt, "usuarios", "expiracao_codigo", "DATETIME NULL AFTER codigo_recuperacao");

        garantirIndiceUnico(conn, stmt, "usuarios", "uq_usuarios_email", "email");
        garantirIndiceUnico(conn, stmt, "usuarios", "uq_usuarios_google_id", "google_id");
    }

    private static void migrarTabelaPokeIfProgresso(Connection conn, Statement stmt) throws SQLException {
        garantirColuna(conn, stmt, "pokeif_progresso", "pokebolas", "INT NOT NULL DEFAULT 5");
        garantirColuna(conn, stmt, "pokeif_progresso", "final_jogo", "VARCHAR(30) NOT NULL DEFAULT 'NENHUM'");
        garantirColuna(conn, stmt, "pokeif_progresso", "wilson_derrotado", "BOOLEAN NOT NULL DEFAULT FALSE");
    }

    private static void garantirColuna(Connection conn, Statement stmt, String tabela, String coluna, String definicaoSql)
            throws SQLException {
        if (!colunaExiste(conn, tabela, coluna)) {
            stmt.executeUpdate("ALTER TABLE " + tabela + " ADD COLUMN " + coluna + " " + definicaoSql);
            System.out.println("[DB][MIGRACAO] Coluna adicionada: " + tabela + "." + coluna);
        }
    }

    private static boolean colunaExiste(Connection conn, String tabela, String coluna) throws SQLException {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                     "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = LOWER(?) AND LOWER(COLUMN_NAME) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tabela);
            ps.setString(2, coluna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void garantirIndiceUnico(Connection conn, Statement stmt, String tabela, String nomeIndice, String coluna)
            throws SQLException {
        if (!indiceExisteNaColuna(conn, tabela, nomeIndice, coluna)) {
            try {
                stmt.executeUpdate("ALTER TABLE " + tabela + " ADD CONSTRAINT " + nomeIndice + " UNIQUE (" + coluna + ")");
                System.out.println("[DB][MIGRACAO] Indice unico criado: " + nomeIndice + " em " + tabela + "(" + coluna + ")");
            } catch (SQLException e) {
                System.err.println("[DB][AVISO] Nao foi possivel criar indice unico " + nomeIndice + ": " + e.getMessage());
            }
        }
    }

    private static boolean indiceExisteNaColuna(Connection conn, String tabela, String nomeIndice, String coluna)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS " +
                     "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = LOWER(?) " +
                     "AND (LOWER(INDEX_NAME) = LOWER(?) OR (NON_UNIQUE = 0 AND LOWER(COLUMN_NAME) = LOWER(?)))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tabela);
            ps.setString(2, nomeIndice);
            ps.setString(3, coluna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}