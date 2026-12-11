package br.edu.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import br.edu.conexao.Conexao;
import br.edu.principal.Usuario;
import br.edu.util.HashUtil;

public class UsuarioDAO {

    public Usuario autenticar(String loginDigitado, String senhaDigitada) {
        String sql = "SELECT id, login, nome, email, perfil " +
                     "FROM usuarios " +
                     "WHERE login = ? AND senha_hash = ?";

        String hashDigitado = HashUtil.gerarHash(senhaDigitada);

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, loginDigitado.trim());
            stmt.setString(2, hashDigitado);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Usuario u = new Usuario(
                        rs.getInt("id"),
                        rs.getString("login"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("perfil")
                    );
                    System.out.println("[LOGIN] Autenticado no MySQL: id=" + u.getId()
                            + " | login=" + u.getLogin()
                            + " | perfil=" + u.getPerfil());
                    return u;
                }
            }

            System.out.println("[LOGIN] Falha de autenticacao para login: " + loginDigitado);
            return null;

        } catch (SQLException e) {
            System.err.println("[LOGIN] Erro ao consultar MySQL: " + e.getMessage());
            throw new RuntimeException("Erro ao conectar com o banco de dados.", e);
        }
    }
}