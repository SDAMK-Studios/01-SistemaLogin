package br.edu.principal;

/**
 * Modelo completo de Usuario da SDAMK Studios (V2).
 * Mantem construtores e metodos da V1 para compatibilidade durante a migracao.
 */
public class Usuario {

    private int id;
    private String login;
    private String senha; // Mantido apenas para compatibilidade com o construtor legado da V1
    private String nome;
    private String nomeExibicao;
    private String email;
    private String perfil;
    private byte[] fotoPerfil;
    private String temaPreferido = "SDAMK";
    private boolean sonsAtivos = true;
    private double volumeSons = 0.75;
    private String googleId;
    private boolean possuiSenhaLocal = true;

    // Construtor completo V2 (usado ao carregar do MySQL)
    public Usuario(int id, String login, String nome, String nomeExibicao, String email,
                   String perfil, byte[] fotoPerfil, String temaPreferido,
                   boolean sonsAtivos, double volumeSons, String googleId,
                   boolean possuiSenhaLocal) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.nomeExibicao = (nomeExibicao != null && !nomeExibicao.isBlank()) ? nomeExibicao : nome;
        this.email = email;
        this.perfil = (perfil != null && !perfil.isBlank()) ? perfil : "JOGADOR";
        this.fotoPerfil = fotoPerfil;
        this.temaPreferido = (temaPreferido != null && !temaPreferido.isBlank()) ? temaPreferido : "SDAMK";
        this.sonsAtivos = sonsAtivos;
        this.volumeSons = volumeSons;
        this.googleId = googleId;
        this.possuiSenhaLocal = possuiSenhaLocal;
    }

    // Construtor V1 mantido por compatibilidade
    public Usuario(int id, String login, String nome, String email, String perfil) {
        this(id, login, nome, nome, email, perfil, null, "SDAMK", true, 0.75, null, true);
    }

    // Construtor legado mantido por compatibilidade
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

    public void setId(int id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getNomeExibicao() {
        if (nomeExibicao != null && !nomeExibicao.isBlank()) {
            return nomeExibicao;
        }
        if (nome != null && !nome.isBlank()) {
            return nome;
        }
        return login != null ? login : "Usuario";
    }

    public void setNomeExibicao(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPerfil() {
        return perfil;
    }

    public void setPerfil(String perfil) {
        this.perfil = perfil;
    }

    public byte[] getFotoPerfil() {
        return fotoPerfil;
    }

    public void setFotoPerfil(byte[] fotoPerfil) {
        this.fotoPerfil = fotoPerfil;
    }

    public boolean temFotoPerfil() {
        return fotoPerfil != null && fotoPerfil.length > 0;
    }

    public String getTemaPreferido() {
        return temaPreferido;
    }

    public void setTemaPreferido(String temaPreferido) {
        this.temaPreferido = temaPreferido;
    }

    public boolean isSonsAtivos() {
        return sonsAtivos;
    }

    public void setSonsAtivos(boolean sonsAtivos) {
        this.sonsAtivos = sonsAtivos;
    }

    public double getVolumeSons() {
        return volumeSons;
    }

    public void setVolumeSons(double volumeSons) {
        this.volumeSons = volumeSons;
    }

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
    }

    public boolean isContaGoogleVinculada() {
        return googleId != null && !googleId.isBlank();
    }

    public boolean isPossuiSenhaLocal() {
        return possuiSenhaLocal;
    }

    public void setPossuiSenhaLocal(boolean possuiSenhaLocal) {
        this.possuiSenhaLocal = possuiSenhaLocal;
    }
}