package br.edu.principal;

import javafx.application.Application;

public class Main {
    public static void main(String[] args) {
        // Ponto de entrada padrão da aplicação JavaFX
        // O launch inicia a classe Principal que estende Application
    	br.edu.conexao.InicializadorBanco.inicializar();
        Application.launch(Principal.class, args);
    }
}