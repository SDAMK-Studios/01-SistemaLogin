package br.edu.conexao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexao {

    private static final String HOST = "localhost";
    private static final String PORTA = "3306";
    private static final String BANCO = "sdamk_db";
    private static final String PARAMS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza";

    private static final String URL_SERVIDOR = "jdbc:mysql://" + HOST + ":" + PORTA + "/" + PARAMS;
    private static final String URL_BANCO = "jdbc:mysql://" + HOST + ":" + PORTA + "/" + BANCO + PARAMS;

    private static final String USUARIO = "root";
    private static final String SENHA = "toor";

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL_BANCO, USUARIO, SENHA);
    }

    public static Connection conectarServidor() throws SQLException {
        return DriverManager.getConnection(URL_SERVIDOR, USUARIO, SENHA);
    }
}