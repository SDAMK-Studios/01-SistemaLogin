package br.edu.principal;

import br.edu.servico.ContaPerfilService;
import br.edu.servico.ContaPerfilService.ResultadoOperacao;
import br.edu.servico.EmailRecuperacaoService;
import br.edu.servico.EmailRecuperacaoService.ResultadoEnvio;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Modal de Recuperacao de Senha via Gmail SMTP (codigo numerico de 6 digitos).
 */
public final class ModalRecuperarSenha {

    private ModalRecuperarSenha() {
    }

    public static void exibir(Window owner, String emailInicial) {
        EmailRecuperacaoService emailService = new EmailRecuperacaoService();
        ContaPerfilService contaService = new ContaPerfilService();

        Stage modal = new Stage();
        modal.setTitle("Recuperar Senha - SDAMK Studios");
        modal.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            modal.initOwner(owner);
        }
        modal.setResizable(false);
        TemaUtil.aplicarIcone(modal);

        VBox card = new VBox(14);
        card.getStyleClass().add("modal-card");
        card.setPadding(new Insets(26, 28, 24, 28));
        card.setMaxWidth(440);

        Label lblBadge = new Label("RECUPERAÇÃO VIA E-MAIL");
        lblBadge.getStyleClass().add("badge-accent");

        Label lblTitulo = new Label("Esqueci minha senha");
        lblTitulo.getStyleClass().add("title-main");

        Label lblSub = new Label("Enviaremos um código de 6 dígitos para o e-mail cadastrado na sua conta.");
        lblSub.getStyleClass().add("subtitle");
        lblSub.setWrapText(true);

        // --- PASSO 1: Solicitar codigo ---
        Label lblEmail = new Label("E-mail cadastrado");
        lblEmail.getStyleClass().add("label-field");

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Ex.: voce@gmail.com");
        if (emailInicial != null && emailInicial.contains("@")) {
            txtEmail.setText(emailInicial.trim());
        }
        SomUtil.anexarSomDigitacao(txtEmail);

        Button btnEnviarCodigo = new Button("Enviar código de 6 dígitos");
        btnEnviarCodigo.getStyleClass().add("btn-primary");
        btnEnviarCodigo.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnEnviarCodigo);

        VBox secaoPasso1 = new VBox(8, lblEmail, txtEmail, btnEnviarCodigo);

        // --- PASSO 2: Validar codigo + Nova senha ---
        Label lblPasso2 = new Label("Já recebeu o código? Redefina sua senha abaixo:");
        lblPasso2.getStyleClass().add("title-section");

        Label lblCodigo = new Label("Código de 6 dígitos");
        lblCodigo.getStyleClass().add("label-field");
        TextField txtCodigo = new TextField();
        txtCodigo.setPromptText("000000");
        SomUtil.anexarSomDigitacao(txtCodigo);

        // Aceita apenas digitos ate 6 caracteres
        txtCodigo.textProperty().addListener((obs, antigo, novo) -> {
            String apenasDigitos = novo.replaceAll("[^0-9]", "");
            if (apenasDigitos.length() > 6) {
                apenasDigitos = apenasDigitos.substring(0, 6);
            }
            if (!apenasDigitos.equals(novo)) {
                txtCodigo.setText(apenasDigitos);
            }
        });

        Label lblNovaSenha = new Label("Nova Senha");
        lblNovaSenha.getStyleClass().add("label-field");
        PasswordField pwdNovaSenha = new PasswordField();
        pwdNovaSenha.setPromptText("Mínimo 4 caracteres");
        SomUtil.anexarSomDigitacao(pwdNovaSenha);

        Label lblConfirmar = new Label("Confirmar Nova Senha");
        lblConfirmar.getStyleClass().add("label-field");
        PasswordField pwdConfirmar = new PasswordField();
        pwdConfirmar.setPromptText("Repita a nova senha");
        SomUtil.anexarSomDigitacao(pwdConfirmar);

        Button btnRedefinir = new Button("Redefinir Senha");
        btnRedefinir.getStyleClass().add("btn-primary");
        btnRedefinir.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnRedefinir, Priority.ALWAYS);
        SomUtil.anexarSomBotao(btnRedefinir);

        Button btnFechar = new Button("Fechar");
        btnFechar.getStyleClass().add("btn-secondary");
        SomUtil.anexarSomBotao(btnFechar);
        btnFechar.setOnAction(e -> modal.close());

        HBox barraBotoes = new HBox(10, btnFechar, btnRedefinir);

        VBox secaoPasso2 = new VBox(8,
            new Separator(),
            lblPasso2,
            lblCodigo, txtCodigo,
            lblNovaSenha, pwdNovaSenha,
            lblConfirmar, pwdConfirmar,
            barraBotoes
        );

        Label lblFeedback = new Label("");
        lblFeedback.setWrapText(true);
        lblFeedback.setVisible(false);
        lblFeedback.setManaged(false);

        // Evento: Enviar codigo via Gmail SMTP (background)
        btnEnviarCodigo.setOnAction(e -> {
            String email = txtEmail.getText();
            if (email == null || email.isBlank()) {
                SomUtil.tocarErro();
                exibirFeedback(lblFeedback, "Digite o e-mail cadastrado antes de enviar.", "mensagem-erro");
                return;
            }

            btnEnviarCodigo.setDisable(true);
            btnEnviarCodigo.setText("Enviando e-mail...");
            exibirFeedback(lblFeedback, "Conectando ao servidor SMTP do Gmail...", "mensagem-info");

            Task<ResultadoEnvio> task = new Task<>() {
                @Override
                protected ResultadoEnvio call() {
                    return emailService.enviarCodigoRecuperacao(email);
                }
            };

            task.setOnSucceeded(ev -> {
                ResultadoEnvio res = task.getValue();
                btnEnviarCodigo.setDisable(false);
                btnEnviarCodigo.setText("Reenviar código");

                if (res.sucesso()) {
                    exibirFeedback(lblFeedback, res.mensagem(), "mensagem-sucesso");
                    txtCodigo.requestFocus();
                } else {
                    SomUtil.tocarErro();
                    exibirFeedback(lblFeedback, res.mensagem(), "mensagem-erro");
                }
            });

            task.setOnFailed(ev -> {
                btnEnviarCodigo.setDisable(false);
                btnEnviarCodigo.setText("Enviar código de 6 dígitos");
                SomUtil.tocarErro();
                exibirFeedback(lblFeedback, "Falha inesperada ao enviar e-mail.", "mensagem-erro");
            });

            Thread t = new Thread(task, "sdamk-smtp-recuperacao");
            t.setDaemon(true);
            t.start();
        });

        // Evento: Validar codigo e atualizar senha no MySQL (background)
        btnRedefinir.setOnAction(e -> {
            String email = txtEmail.getText();
            String codigo = txtCodigo.getText();
            String novaSenha = pwdNovaSenha.getText();
            String confirmar = pwdConfirmar.getText();

            btnRedefinir.setDisable(true);
            exibirFeedback(lblFeedback, "Validando código e atualizando senha...", "mensagem-info");

            Task<ResultadoOperacao> task = new Task<>() {
                @Override
                protected ResultadoOperacao call() {
                    return contaService.redefinirSenhaComCodigo(email, codigo, novaSenha, confirmar);
                }
            };

            task.setOnSucceeded(ev -> {
                ResultadoOperacao res = task.getValue();
                btnRedefinir.setDisable(false);

                if (res.sucesso()) {
                    exibirFeedback(lblFeedback, res.mensagem(), "mensagem-sucesso");
                    btnRedefinir.setDisable(true);
                    btnEnviarCodigo.setDisable(true);
                    btnFechar.setText("Voltar ao Login");
                } else {
                    SomUtil.tocarErro();
                    exibirFeedback(lblFeedback, res.mensagem(), "mensagem-erro");
                }
            });

            task.setOnFailed(ev -> {
                btnRedefinir.setDisable(false);
                SomUtil.tocarErro();
                exibirFeedback(lblFeedback, "Erro inesperado ao redefinir senha.", "mensagem-erro");
            });

            Thread t = new Thread(task, "sdamk-redefinir-senha");
            t.setDaemon(true);
            t.start();
        });

        card.getChildren().addAll(lblBadge, lblTitulo, lblSub, secaoPasso1, lblFeedback, secaoPasso2);

        StackPane container = new StackPane(card);
        container.getStyleClass().add("login-root");
        container.setPadding(new Insets(18));

        ScrollPane scroll = new ScrollPane(container);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Scene scene = new Scene(scroll, 490, 620);
        TemaUtil.aplicarTema(scene);

        modal.setScene(scene);
        modal.showAndWait();
    }

    private static void exibirFeedback(Label lbl, String texto, String classeCss) {
        lbl.getStyleClass().removeAll("mensagem-erro", "mensagem-sucesso", "mensagem-info");
        lbl.getStyleClass().add(classeCss);
        lbl.setText(texto);
        lbl.setVisible(true);
        lbl.setManaged(true);
    }
}