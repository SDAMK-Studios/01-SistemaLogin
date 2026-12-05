package br.edu.principal;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Principal extends Application {

    private Usuario usuarioAdmin = new Usuario("admin", "1234");

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Sistema de Login - Pokémon");

        // Painel principal com fundo em gradiente inspirado na sua paleta roxa/lilás
        VBox root = new VBox(15);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.setStyle(
            "-fx-background-color: linear-gradient(to bottom right, #3b0764, #7c3aed, #c084fc);"
        );

        // Título / Logotipo simulado
        Label lblTitulo = new Label("Login");
        lblTitulo.setStyle("-fx-text-fill: white; -fx-font-size: 32px; -fx-font-weight: bold;");

        Label lblSubtitulo = new Label("Bem-vindo! Faça login para continuar");
        lblSubtitulo.setStyle("-fx-text-fill: #e9d5ff; -fx-font-size: 14px;");

        // Caixa contenedora dos inputs (estilo card translúcido)
        VBox cardBox = new VBox(15);
        cardBox.setMaxWidth(360);
        cardBox.setPadding(new Insets(30));
        cardBox.setStyle(
            "-fx-background-color: rgba(255, 255, 255, 0.9); " +
            "-fx-background-radius: 20px; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.2), 15, 0, 0, 5);"
        );

        // Campo de Usuário
        VBox boxUsuario = new VBox(5);
        Label lblUsuario = new Label("Usuário");
        lblUsuario.setStyle("-fx-text-fill: #581c87; -fx-font-weight: bold;");
        
        TextField txtUsuario = new TextField();
        txtUsuario.setPromptText("Digite seu usuário");
        txtUsuario.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-radius: 8px; " +
            "-fx-background-radius: 8px; " +
            "-fx-padding: 10px;"
        );
        boxUsuario.getChildren().addAll(lblUsuario, txtUsuario);

        // Campo de Senha com o "Olhinho" funcional
        VBox boxSenha = new VBox(5);
        Label lblSenha = new Label("Senha");
        lblSenha.setStyle("-fx-text-fill: #581c87; -fx-font-weight: bold;");

        // StackPane para sobrepor o PasswordField, o TextField visível e o botão do olho
        StackPane senhaStack = new StackPane();
        senhaStack.setAlignment(Pos.CENTER_RIGHT);

        PasswordField txtSenha = new PasswordField();
        txtSenha.setPromptText("Digite sua senha");
        txtSenha.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-radius: 8px; " +
            "-fx-background-radius: 8px; " +
            "-fx-padding: 10px 40px 10px 10px;" // Espaço à direita para o botão
        );

        TextField txtSenhaVisivel = new TextField();
        txtSenhaVisivel.setPromptText("Digite sua senha");
        txtSenhaVisivel.setVisible(false);
        txtSenhaVisivel.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-radius: 8px; " +
            "-fx-background-radius: 8px; " +
            "-fx-padding: 10px 40px 10px 10px;"
        );

        // Botão do Olhinho para alternar a visibilidade da senha
        Button btnOlho = new Button("👁");
        btnOlho.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-cursor: hand; " +
            "-fx-font-size: 14px; " +
            "-fx-text-fill: #64748b;"
        );
        
        // Evento para alternar entre ver e ocultar a senha
        btnOlho.setOnAction(e -> {
            if (txtSenha.isVisible()) {
                txtSenhaVisivel.setText(txtSenha.getText());
                txtSenhaVisivel.setVisible(true);
                txtSenha.setVisible(false);
                btnOlho.setText("👁‍🗨"); // Ícone alternativo para senha visível
            } else {
                txtSenha.setText(txtSenhaVisivel.getText());
                txtSenha.setVisible(true);
                txtSenhaVisivel.setVisible(false);
                btnOlho.setText("👁");
            }
        });

        // Sincroniza o texto digitado entre os dois campos de senha
        txtSenha.textProperty().addListener((obs, oldVal, newVal) -> {
            if (txtSenha.isVisible()) txtSenhaVisivel.setText(newVal);
        });
        txtSenhaVisivel.textProperty().addListener((obs, oldVal, newVal) -> {
            if (txtSenhaVisivel.isVisible()) txtSenha.setText(newVal);
        });

        senhaStack.getChildren().addAll(txtSenha, txtSenhaVisivel, btnOlho);
        StackPane.setMargin(btnOlho, new Insets(0, 10, 0, 0));
        boxSenha.getChildren().addAll(lblSenha, senhaStack);

        // Botão Entrar
        Button btnEntrar = new Button("Entrar");
        btnEntrar.setMaxWidth(Double.MAX_VALUE);
        btnEntravPaddingSetup(btnEntrar); // Método auxiliar chamado com sucesso
        btnEntrar.setStyle(
            "-fx-background-color: #5b21b6; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-background-radius: 10px; " +
            "-fx-padding: 12px; " +
            "-fx-cursor: hand;"
        );

        // Rótulo de Feedback
        Label lblMensagem = new Label();
        lblMensagem.setStyle("-fx-font-weight: bold;");

        // Ação de Clique do Botão Entrar
        btnEntrar.setOnAction(e -> {
            // Pega o texto do campo ativo de senha
            String senhaDigitada = txtSenha.isVisible() ? txtSenha.getText() : txtSenhaVisivel.getText();
            String usuarioDigitado = txtUsuario.getText();

            if (usuarioAdmin.validar(usuarioDigitado, senhaDigitada)) {
                lblMensagem.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                lblMensagem.setText("Login realizado com sucesso!");
            } else {
                lblMensagem.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                lblMensagem.setText("Usuário ou senha inválidos!");
            }
        });

        cardBox.getChildren().addAll(boxUsuario, boxSenha, btnEntrar, lblMensagem);
        root.getChildren().addAll(lblTitulo, lblSubtitulo, cardBox);

        Scene scene = new Scene(root, 500, 600);
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    private void btnEntravPaddingSetup(Button btnEntrar) {
        // Método auxiliar para configurações extras do botão, se necessário
    }
}
