package br.edu.principal;

public class Usuario {

    private int id;
    private String login;
    private String senha;
    private String nome;
    private String email;
    private String perfil;

    // Construtor completo (usado ao carregar do MySQL)
    public Usuario(int id, String login, String nome, String email, String perfil) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.email = email;
        this.perfil = perfil;
    }

    // Construtor mantido por compatibilidade com a versao anterior
    public Usuario(String login, String senha) {
        this.login = login;
        this.senha = senha;
    }

    public boolean validar(String loginDigitado, String senhaDigitada) {
        return this.login != null && this.senha != null
                && this.login.equals(loginDigitado)
                && this.senha.equals(senhaDigitada);
    }

    public int getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getPerfil() {
        return perfil;
    }
}