package br.edu.servico;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

import br.edu.conexao.Conexao;
import br.edu.principal.Usuario;
import br.edu.util.HashUtil;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;

/**
 * Servico de operacoes de conta e perfil da SDAMK Studios (V2):
 * - Cadastro de novos usuarios com validacoes e SHA-256
 * - Validacao de codigo e redefinicao de senha
 * - Atualizacao de nome de exibicao e foto de perfil (MEDIUMBLOB)
 * - Recarga completa do usuario logado a partir do MySQL
 */
public class ContaPerfilService {

    public record ResultadoOperacao(boolean sucesso, String mensagem) {
    }

    private static final Pattern REGEX_LOGIN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");
    private static final Pattern REGEX_EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /**
     * Cadastra um novo usuario local no sdamk_db com validacao completa e senha em SHA-256.
     */
    public ResultadoOperacao cadastrarUsuario(String nomeCompleto, String login, String email,
                                              String senha, String confirmarSenha) {
        String nomeLimpo = limpar(nomeCompleto);
        String loginLimpo = limpar(login);
        String emailLimpo = limpar(email).toLowerCase();

        if (nomeLimpo.length() < 2) {
            return new ResultadoOperacao(false, "Informe seu nome completo (minimo 2 caracteres).");
        }
        if (!REGEX_LOGIN.matcher(loginLimpo).matches()) {
            return new ResultadoOperacao(false,
                    "Usuario invalido: use de 3 a 50 caracteres (letras, numeros, '.', '_' ou '-'), sem espacos.");
        }
        if (!REGEX_EMAIL.matcher(emailLimpo).matches()) {
            return new ResultadoOperacao(false, "Informe um endereco de e-mail valido.");
        }
        if (senha == null || senha.length() < 4) {
            return new ResultadoOperacao(false, "A senha deve ter pelo menos 4 caracteres.");
        }
        if (!senha.equals(confirmarSenha)) {
            return new ResultadoOperacao(false, "As senhas digitadas nao coincidem.");
        }

        try (Connection conn = Conexao.conectar()) {
            if (existeValor(conn, "SELECT 1 FROM usuarios WHERE LOWER(login) = LOWER(?)", loginLimpo)) {
                return new ResultadoOperacao(false, "Este nome de usuario ja esta em uso. Escolha outro.");
            }
            if (existeValor(conn, "SELECT 1 FROM usuarios WHERE LOWER(email) = LOWER(?)", emailLimpo)) {
                return new ResultadoOperacao(false, "Ja existe uma conta cadastrada com este e-mail.");
            }

            String sqlInsert =
                "INSERT INTO usuarios " +
                "(login, senha_hash, nome, nome_exibicao, email, perfil, tema_preferido, sons_ativos, volume_sons) " +
                "VALUES (?, ?, ?, ?, ?, 'JOGADOR', ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                ps.setString(1, loginLimpo);
                ps.setString(2, HashUtil.gerarHash(senha));
                ps.setString(3, nomeLimpo);
                ps.setString(4, nomeLimpo);
                ps.setString(5, emailLimpo);
                ps.setString(6, TemaUtil.getTemaAtual().getCodigo());
                ps.setBoolean(7, SomUtil.isSonsAtivos());
                ps.setDouble(8, SomUtil.getVolume());
                ps.executeUpdate();
            }

            System.out.println("[CADASTRO] Nova conta criada com sucesso: login=" + loginLimpo);
            return new ResultadoOperacao(true, "Conta criada com sucesso! Voce ja pode fazer login.");

        } catch (SQLException e) {
            System.err.println("[CADASTRO] Erro ao cadastrar usuario: " + e.getMessage());
            return new ResultadoOperacao(false, "Erro ao salvar no banco de dados: " + e.getMessage());
        }
    }

    /**
     * Valida o codigo numerico de 6 digitos + prazo de expiracao e atualiza a senha (SHA-256).
     */
    public ResultadoOperacao redefinirSenhaComCodigo(String emailDigitado, String codigoDigitado,
                                                     String novaSenha, String confirmarSenha) {
        String emailLimpo = limpar(emailDigitado).toLowerCase();
        String codigoLimpo = limpar(codigoDigitado);

        if (emailLimpo.isEmpty()) {
            return new ResultadoOperacao(false, "Informe o e-mail da conta.");
        }
        if (codigoLimpo.length() != 6 || !codigoLimpo.matches("\\d{6}")) {
            return new ResultadoOperacao(false, "Digite o codigo numerico de 6 digitos recebido por e-mail.");
        }
        if (novaSenha == null || novaSenha.length() < 4) {
            return new ResultadoOperacao(false, "A nova senha deve ter pelo menos 4 caracteres.");
        }
        if (!novaSenha.equals(confirmarSenha)) {
            return new ResultadoOperacao(false, "A confirmacao da nova senha nao confere.");
        }

        String sqlBusca =
            "SELECT id, codigo_recuperacao, expiracao_codigo " +
            "FROM usuarios WHERE LOWER(email) = LOWER(?)";

        try (Connection conn = Conexao.conectar();
             PreparedStatement psBusca = conn.prepareStatement(sqlBusca)) {

            psBusca.setString(1, emailLimpo);

            try (ResultSet rs = psBusca.executeQuery()) {
                if (!rs.next()) {
                    return new ResultadoOperacao(false, "Nenhuma conta encontrada com este e-mail.");
                }

                int usuarioId = rs.getInt("id");
                String codigoBanco = rs.getString("codigo_recuperacao");
                Timestamp expiracao = rs.getTimestamp("expiracao_codigo");

                if (codigoBanco == null || codigoBanco.isBlank() || !codigoBanco.trim().equals(codigoLimpo)) {
                    return new ResultadoOperacao(false, "Codigo invalido. Verifique o numero enviado ao seu e-mail.");
                }

                if (expiracao == null || expiracao.toLocalDateTime().isBefore(LocalDateTime.now())) {
                    return new ResultadoOperacao(false, "Este codigo expirou. Solicite um novo codigo.");
                }

                String sqlUpdate =
                    "UPDATE usuarios SET senha_hash = ?, codigo_recuperacao = NULL, expiracao_codigo = NULL " +
                    "WHERE id = ?";

                try (PreparedStatement psUp = conn.prepareStatement(sqlUpdate)) {
                    psUp.setString(1, HashUtil.gerarHash(novaSenha));
                    psUp.setInt(2, usuarioId);
                    psUp.executeUpdate();
                }

                System.out.println("[RECUPERACAO] Senha redefinida com sucesso para usuarioId=" + usuarioId);
                return new ResultadoOperacao(true, "Senha atualizada com sucesso! Voce ja pode entrar com a nova senha.");
            }

        } catch (SQLException e) {
            System.err.println("[RECUPERACAO] Erro ao redefinir senha: " + e.getMessage());
            return new ResultadoOperacao(false, "Erro ao atualizar senha no banco: " + e.getMessage());
        }
    }

    /**
     * Atualiza o nome de exibicao e a foto de perfil (256x256px PNG em MEDIUMBLOB) no MySQL.
     */
    public ResultadoOperacao atualizarPerfil(int usuarioId, String novoNomeExibicao, byte[] novaFotoPerfil) {
        if (usuarioId <= 0) {
            return new ResultadoOperacao(false, "Usuario invalido.");
        }

        String nomeLimpo = limpar(novoNomeExibicao);
        if (nomeLimpo.length() < 2) {
            return new ResultadoOperacao(false, "O nome de exibicao deve ter pelo menos 2 caracteres.");
        }
        if (nomeLimpo.length() > 100) {
            nomeLimpo = nomeLimpo.substring(0, 100);
        }

        String sql = "UPDATE usuarios SET nome_exibicao = ?, foto_perfil = ? WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nomeLimpo);
            if (novaFotoPerfil != null && novaFotoPerfil.length > 0) {
                ps.setBytes(2, novaFotoPerfil);
            } else {
                ps.setNull(2, Types.LONGVARBINARY);
            }
            ps.setInt(3, usuarioId);

            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                System.out.println("[PERFIL] Perfil atualizado no MySQL (usuarioId=" + usuarioId + ")");
                return new ResultadoOperacao(true, "Perfil salvo com sucesso!");
            }
            return new ResultadoOperacao(false, "Usuario nao encontrado no banco de dados.");

        } catch (SQLException e) {
            System.err.println("[PERFIL] Erro ao atualizar perfil: " + e.getMessage());
            return new ResultadoOperacao(false, "Erro ao salvar perfil no banco: " + e.getMessage());
        }
    }

    /**
     * Recarrega todos os dados atualizados do usuario a partir do MySQL
     * (util quando o usuario edita foto/nome/tema na Agenda e volta para o Menu).
     */
    public Usuario buscarPorId(int usuarioId) {
        if (usuarioId <= 0) {
            return null;
        }

        String sql =
            "SELECT id, login, nome, nome_exibicao, email, perfil, foto_perfil, " +
            "tema_preferido, sons_ativos, volume_sons, google_id, senha_hash " +
            "FROM usuarios WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuarioId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String senhaHash = rs.getString("senha_hash");
                    boolean possuiSenha = senhaHash != null && !senhaHash.isBlank();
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
                        possuiSenha
                    );
                }
            }
        } catch (SQLException e) {
            System.err.println("[PERFIL] Aviso ao recarregar usuario do MySQL: " + e.getMessage());
        }
        return null;
    }

    private boolean existeValor(Connection conn, String sql, String valor) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String limpar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}