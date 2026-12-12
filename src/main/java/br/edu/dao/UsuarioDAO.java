package br.edu.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Locale;

import br.edu.conexao.Conexao;
import br.edu.principal.Usuario;
import br.edu.util.HashUtil;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;

/**
 * DAO completo de usuarios da SDAMK Studios (V2).
 * Suporta:
 * - Autenticacao por login OU e-mail (SHA-256)
 * - Cadastro de novos usuarios com validacao de unicidade
 * - Recuperacao de senha com codigo de 6 digitos e expiracao
 * - Autenticacao / vinculo automatico com Google OAuth 2.0
 * - Atualizacao de perfil (nome de exibicao + foto 256x256 MEDIUMBLOB) e preferencias
 */
public class UsuarioDAO {

    private static final String SELECT_BASE =
            "SELECT id, login, senha_hash, nome, nome_exibicao, email, perfil, " +
            "foto_perfil, tema_preferido, sons_ativos, volume_sons, google_id " +
            "FROM usuarios ";

    /**
     * Autentica usando nome de usuario OU e-mail + senha em SHA-256.
     */
    public Usuario autenticar(String loginOuEmail, String senhaDigitada) {
        if (loginOuEmail == null || loginOuEmail.isBlank() || senhaDigitada == null || senhaDigitada.isEmpty()) {
            return null;
        }

        String identificador = loginOuEmail.trim();
        String hashDigitado = HashUtil.gerarHash(senhaDigitada);

        String sql = SELECT_BASE +
                "WHERE (LOWER(login) = LOWER(?) OR LOWER(email) = LOWER(?)) " +
                "AND senha_hash IS NOT NULL AND senha_hash = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, identificador);
            stmt.setString(2, identificador);
            stmt.setString(3, hashDigitado);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Usuario u = mapearUsuario(rs);
                    System.out.println("[LOGIN] Autenticado no MySQL: id=" + u.getId()
                            + " | login=" + u.getLogin()
                            + " | perfil=" + u.getPerfil());
                    return u;
                }
            }

            System.out.println("[LOGIN] Falha de autenticacao para: " + identificador);
            return null;

        } catch (SQLException e) {
            System.err.println("[LOGIN] Erro ao consultar MySQL: " + e.getMessage());
            throw new RuntimeException("Erro ao conectar com o banco de dados.", e);
        }
    }

    public Usuario buscarPorId(int id) {
        String sql = SELECT_BASE + "WHERE id = ?";
        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar usuario por ID.", e);
        }
    }

    public Usuario buscarPorLogin(String login) {
        if (login == null || login.isBlank()) {
            return null;
        }
        String sql = SELECT_BASE + "WHERE LOWER(login) = LOWER(?)";
        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, login.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar usuario por login.", e);
        }
    }

    public Usuario buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String sql = SELECT_BASE + "WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar usuario por e-mail.", e);
        }
    }

    public Usuario buscarPorGoogleId(String googleId) {
        if (googleId == null || googleId.isBlank()) {
            return null;
        }
        String sql = SELECT_BASE + "WHERE google_id = ?";
        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, googleId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar usuario por Google ID.", e);
        }
    }

    public boolean existeLogin(String login) {
        return buscarPorLogin(login) != null;
    }

    public boolean existeEmail(String email) {
        return buscarPorEmail(email) != null;
    }

    /**
     * Cadastra um novo usuario local com senha em SHA-256.
     * Lanca IllegalArgumentException com mensagem amigavel em caso de duplicidade/validacao.
     */
    public Usuario cadastrar(String nomeCompleto, String login, String email, String senhaPura) {
        String nomeLimpo = nomeCompleto == null ? "" : nomeCompleto.trim();
        String loginLimpo = login == null ? "" : login.trim();
        String emailLimpo = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        if (nomeLimpo.length() < 2) {
            throw new IllegalArgumentException("Informe seu nome completo (minimo 2 caracteres).");
        }
        if (loginLimpo.length() < 3 || loginLimpo.contains(" ")) {
            throw new IllegalArgumentException("O nome de usuario deve ter pelo menos 3 caracteres e sem espacos.");
        }
        if (!emailLimpo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Informe um endereco de e-mail valido.");
        }
        if (senhaPura == null || senhaPura.length() < 4) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 4 caracteres.");
        }
        if (existeLogin(loginLimpo)) {
            throw new IllegalArgumentException("Este nome de usuario ja esta em uso.");
        }
        if (existeEmail(emailLimpo)) {
            throw new IllegalArgumentException("Este e-mail ja esta cadastrado em outra conta.");
        }

        String temaInicial = TemaUtil.getTemaAtual().getCodigo();
        boolean sonsIniciais = SomUtil.isSonsAtivos();
        double volumeInicial = SomUtil.getVolume();
        String hash = HashUtil.gerarHash(senhaPura);

        String sql = "INSERT INTO usuarios " +
                "(login, senha_hash, nome, nome_exibicao, email, perfil, tema_preferido, sons_ativos, volume_sons) " +
                "VALUES (?, ?, ?, ?, ?, 'JOGADOR', ?, ?, ?)";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, loginLimpo);
            stmt.setString(2, hash);
            stmt.setString(3, nomeLimpo);
            stmt.setString(4, nomeLimpo);
            stmt.setString(5, emailLimpo);
            stmt.setString(6, temaInicial);
            stmt.setBoolean(7, sonsIniciais);
            stmt.setDouble(8, volumeInicial);

            stmt.executeUpdate();

            int novoId = -1;
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    novoId = keys.getInt(1);
                }
            }

            System.out.println("[CADASTRO] Novo usuario criado: id=" + novoId + " | login=" + loginLimpo);
            return buscarPorId(novoId);

        } catch (SQLException e) {
            System.err.println("[CADASTRO] Erro ao cadastrar usuario: " + e.getMessage());
            throw new RuntimeException("Nao foi possivel concluir o cadastro no banco de dados.", e);
        }
    }

    /**
     * Busca usuario existente por google_id ou e-mail; se nao existir, cria automaticamente
     * importando nome, e-mail e foto de perfil do Google.
     */
    public Usuario autenticarOuCriarComGoogle(String googleId, String email, String nome, byte[] fotoPerfil) {
        if (googleId == null || googleId.isBlank() || email == null || email.isBlank()) {
            throw new IllegalArgumentException("Dados retornados pelo Google estao incompletos.");
        }

        String emailLimpo = email.trim().toLowerCase(Locale.ROOT);
        String nomeLimpo = (nome != null && !nome.isBlank()) ? nome.trim() : emailLimpo.split("@")[0];

        // 1) Ja existe conta vinculada a este google_id?
        Usuario existente = buscarPorGoogleId(googleId);
        if (existente != null) {
            if (!existente.temFotoPerfil() && fotoPerfil != null && fotoPerfil.length > 0) {
                atualizarFotoSeVazia(existente.getId(), fotoPerfil);
                existente.setFotoPerfil(fotoPerfil);
            }
            return existente;
        }

        // 2) Ja existe conta local com o mesmo e-mail? Vincula o google_id sem apagar a senha local!
        Usuario porEmail = buscarPorEmail(emailLimpo);
        if (porEmail != null) {
            vincularGoogleNaConta(porEmail.getId(), googleId, !porEmail.temFotoPerfil() ? fotoPerfil : null);
            return buscarPorId(porEmail.getId());
        }

        // 3) Cria nova conta automaticamente (senha_hash = NULL ate definir senha local)
        String loginUnico = gerarLoginUnico(emailLimpo, nomeLimpo);
        String temaInicial = TemaUtil.getTemaAtual().getCodigo();
        boolean sonsIniciais = SomUtil.isSonsAtivos();
        double volumeInicial = SomUtil.getVolume();

        String sql = "INSERT INTO usuarios " +
                "(login, senha_hash, nome, nome_exibicao, email, perfil, foto_perfil, " +
                "tema_preferido, sons_ativos, volume_sons, google_id) " +
                "VALUES (?, NULL, ?, ?, ?, 'JOGADOR', ?, ?, ?, ?, ?)";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, loginUnico);
            stmt.setString(2, nomeLimpo);
            stmt.setString(3, nomeLimpo);
            stmt.setString(4, emailLimpo);
            if (fotoPerfil != null && fotoPerfil.length > 0) {
                stmt.setBytes(5, fotoPerfil);
            } else {
                stmt.setNull(5, Types.LONGVARBINARY);
            }
            stmt.setString(6, temaInicial);
            stmt.setBoolean(7, sonsIniciais);
            stmt.setDouble(8, volumeInicial);
            stmt.setString(9, googleId.trim());

            stmt.executeUpdate();

            int novoId = -1;
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    novoId = keys.getInt(1);
                }
            }

            System.out.println("[GOOGLE-AUTH] Nova conta criada via Google: id=" + novoId + " | login=" + loginUnico);
            return buscarPorId(novoId);

        } catch (SQLException e) {
            System.err.println("[GOOGLE-AUTH] Erro ao criar conta Google: " + e.getMessage());
            throw new RuntimeException("Erro ao registrar conta Google no banco de dados.", e);
        }
    }

    /**
     * Salva o codigo numerico de recuperacao de 6 digitos e sua data de expiracao.
     */
    public boolean salvarCodigoRecuperacao(String email, String codigo, int validadeMinutos) {
        String sql = "UPDATE usuarios SET codigo_recuperacao = ?, expiracao_codigo = ? " +
                "WHERE LOWER(email) = LOWER(?)";

        LocalDateTime expiracao = LocalDateTime.now().plusMinutes(validadeMinutos);

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, codigo.trim());
            stmt.setTimestamp(2, Timestamp.valueOf(expiracao));
            stmt.setString(3, email.trim());

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[RECUPERACAO] Erro ao salvar codigo: " + e.getMessage());
            throw new RuntimeException("Erro ao salvar codigo de recuperacao no banco.", e);
        }
    }

    /**
     * Verifica se o codigo informado confere e ainda esta dentro do prazo de validade.
     */
    public boolean validarCodigoRecuperacao(String email, String codigo) {
        if (email == null || email.isBlank() || codigo == null || codigo.isBlank()) {
            return false;
        }

        String sql = "SELECT codigo_recuperacao, expiracao_codigo FROM usuarios WHERE LOWER(email) = LOWER(?)";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email.trim());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String codigoBanco = rs.getString("codigo_recuperacao");
                    Timestamp expiracaoTs = rs.getTimestamp("expiracao_codigo");

                    if (codigoBanco == null || expiracaoTs == null) {
                        return false;
                    }
                    boolean codigoIgual = codigoBanco.trim().equals(codigo.trim());
                    boolean aindaValido = LocalDateTime.now().isBefore(expiracaoTs.toLocalDateTime());
                    return codigoIgual && aindaValido;
                }
            }
            return false;

        } catch (SQLException e) {
            System.err.println("[RECUPERACAO] Erro ao validar codigo: " + e.getMessage());
            throw new RuntimeException("Erro ao validar codigo de recuperacao.", e);
        }
    }

    /**
     * Valida o codigo de recuperacao, grava a nova senha em SHA-256 e invalida o codigo usado.
     */
    public boolean redefinirSenhaComCodigo(String email, String codigo, String novaSenha) {
        if (novaSenha == null || novaSenha.length() < 4) {
            throw new IllegalArgumentException("A nova senha deve ter pelo menos 4 caracteres.");
        }
        if (!validarCodigoRecuperacao(email, codigo)) {
            return false;
        }

        String sql = "UPDATE usuarios " +
                "SET senha_hash = ?, codigo_recuperacao = NULL, expiracao_codigo = NULL " +
                "WHERE LOWER(email) = LOWER(?)";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, HashUtil.gerarHash(novaSenha));
            stmt.setString(2, email.trim());

            int linhas = stmt.executeUpdate();
            if (linhas > 0) {
                System.out.println("[RECUPERACAO] Senha redefinida com sucesso para: " + email.trim());
                return true;
            }
            return false;

        } catch (SQLException e) {
            System.err.println("[RECUPERACAO] Erro ao redefinir senha: " + e.getMessage());
            throw new RuntimeException("Erro ao atualizar senha no banco de dados.", e);
        }
    }

    /**
     * Atualiza o Nome de Exibicao e, opcionalmente, a foto de perfil (256x256px) do usuario.
     */
    public boolean atualizarPerfil(int usuarioId, String novoNomeExibicao, byte[] novaFotoPerfil, boolean atualizarFoto) {
        if (usuarioId <= 0) {
            return false;
        }
        String nomeLimpo = (novoNomeExibicao == null) ? "" : novoNomeExibicao.trim();
        if (nomeLimpo.length() < 2) {
            throw new IllegalArgumentException("O nome de exibicao deve ter pelo menos 2 caracteres.");
        }

        String sql = atualizarFoto
                ? "UPDATE usuarios SET nome_exibicao = ?, foto_perfil = ? WHERE id = ?"
                : "UPDATE usuarios SET nome_exibicao = ? WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, nomeLimpo);
            if (atualizarFoto) {
                if (novaFotoPerfil != null && novaFotoPerfil.length > 0) {
                    stmt.setBytes(2, novaFotoPerfil);
                } else {
                    stmt.setNull(2, Types.LONGVARBINARY);
                }
                stmt.setInt(3, usuarioId);
            } else {
                stmt.setInt(2, usuarioId);
            }

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[PERFIL] Erro ao atualizar perfil: " + e.getMessage());
            throw new RuntimeException("Erro ao salvar alteracoes de perfil no banco.", e);
        }
    }

    /**
     * Atualiza preferencias de tema e som do usuario diretamente no MySQL.
     */
    public boolean atualizarPreferencias(int usuarioId, String temaPreferido, boolean sonsAtivos, double volumeSons) {
        if (usuarioId <= 0) {
            return false;
        }
        String sql = "UPDATE usuarios SET tema_preferido = ?, sons_ativos = ?, volume_sons = ? WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, temaPreferido);
            stmt.setBoolean(2, sonsAtivos);
            stmt.setDouble(3, volumeSons);
            stmt.setInt(4, usuarioId);

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[PREFS] Erro ao atualizar preferencias: " + e.getMessage());
            return false;
        }
    }

    private void vincularGoogleNaConta(int usuarioId, String googleId, byte[] fotoOpcional) {
        String sql = (fotoOpcional != null && fotoOpcional.length > 0)
                ? "UPDATE usuarios SET google_id = ?, foto_perfil = ? WHERE id = ?"
                : "UPDATE usuarios SET google_id = ? WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, googleId.trim());
            if (fotoOpcional != null && fotoOpcional.length > 0) {
                stmt.setBytes(2, fotoOpcional);
                stmt.setInt(3, usuarioId);
            } else {
                stmt.setInt(2, usuarioId);
            }
            stmt.executeUpdate();
            System.out.println("[GOOGLE-AUTH] Conta existente (id=" + usuarioId + ") vinculada ao Google.");
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao vincular conta Google.", e);
        }
    }

    private void atualizarFotoSeVazia(int usuarioId, byte[] fotoPerfil) {
        String sql = "UPDATE usuarios SET foto_perfil = ? WHERE id = ? AND foto_perfil IS NULL";
        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBytes(1, fotoPerfil);
            stmt.setInt(2, usuarioId);
            stmt.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private String gerarLoginUnico(String email, String nome) {
        String base = email.contains("@") ? email.substring(0, email.indexOf('@')) : nome;
        base = base.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._]", "");
        if (base.length() < 3) {
            base = "user_sdamk";
        }
        if (base.length() > 35) {
            base = base.substring(0, 35);
        }

        String candidato = base;
        int sufixo = 2;
        while (existeLogin(candidato)) {
            candidato = base + sufixo;
            sufixo++;
        }
        return candidato;
    }

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        String senhaHash = rs.getString("senha_hash");
        boolean sonsAtivos = rs.getObject("sons_ativos") != null ? rs.getBoolean("sons_ativos") : true;
        double volumeSons = rs.getObject("volume_sons") != null ? rs.getDouble("volume_sons") : 0.75;

        return new Usuario(
                rs.getInt("id"),
                rs.getString("login"),
                rs.getString("nome"),
                rs.getString("nome_exibicao"),
                rs.getString("email"),
                rs.getString("perfil"),
                rs.getBytes("foto_perfil"),
                rs.getString("tema_preferido"),
                sonsAtivos,
                volumeSons,
                rs.getString("google_id"),
                senhaHash != null && !senhaHash.isBlank()
        );
    }
}