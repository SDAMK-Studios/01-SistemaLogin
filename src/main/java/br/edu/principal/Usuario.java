package br.edu.principal;

public class Usuario {
    private String login;
    private String senha;

    // Construtor para inicializar o login e a senha do usuário
    public Usuario(String login, String senha) {
        this.login = login;
        this.senha = senha;
    }

    // Método que verifica se os dados digitados conferem com o cadastro
    public boolean validar(String loginDigitado, String senhaDigitada) {
        return this.login.equals(loginDigitado) && this.senha.equals(senhaDigitada);
    }
}