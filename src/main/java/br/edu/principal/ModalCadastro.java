package br.edu.principal;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import br.edu.servico.ContaPerfilService;
import br.edu.servico.ContaPerfilService.ResultadoOperacao;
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
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Modal de Cadastro de Novo Usuario da SDAMK Studios (V2).
 */
public final class ModalCadastro {

    private ModalCadastro() {
    }

    /**
     * Exibe o modal de cadastro e retorna o login recem-criado caso o cadastro seja concluido.
     */
    public static Optional<String> exibir(Window owner) {
        AtomicReference<String> loginCriado = new AtomicReference<>(null);
        ContaPerfilService contaService = new ContaPerfilService();

        Stage modal = new Stage();
        modal.setTitle("Criar Conta - SDAMK Studios");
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

        Label lblBadge = new Label("NOVA CONTA");
        lblBadge.getStyleClass().add("badge-accent");

        Label lblTitulo = new Label("Criar conta na SDAMK Studios");
        lblTitulo.getStyleClass().add("title-main");

        Label lblSubtitulo = new Label("Preencha os dados abaixo para acessar a Agenda e o PokéIF.");
        lblSubtitulo.getStyleClass().add("subtitle");
        lblSubtitulo.setWrapText(true);

        VBox header = new VBox(6, lblBadge, lblTitulo, lblSubtitulo);
        header.setAlignment(Pos.CENTER_LEFT);

        // Campos
        TextField txtNome = new TextField();
        txtNome.setPromptText("Ex.: Kalleo Coelho");
        SomUtil.anexarSomDigitacao(txtNome);

        TextField txtLogin = new TextField();
        txtLogin.setPromptText("Ex.: kalleo.sdamk (sem espaços)");
        SomUtil.anexarSomDigitacao(txtLogin);

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Ex.: voce@gmail.com");
        SomUtil.anexarSomDigitacao(txtEmail);

        PasswordField pwdSenha = new PasswordField();
        pwdSenha.setPromptText("Mínimo 4 caracteres");
        TextField txtSenhaVisivel = new TextField();
        txtSenhaVisivel.setPromptText("Mínimo 4 caracteres");
        HBox boxSenha = criarCampoSenhaComOlho(pwdSenha, txtSenhaVisivel);

        PasswordField pwdConfirmar = new PasswordField();
        pwdConfirmar.setPromptText("Repita a senha");
        TextField txtConfirmarVisivel = new TextField();
        txtConfirmarVisivel.setPromptText("Repita a senha");
        HBox boxConfirmar = criarCampoSenhaComOlho(pwdConfirmar, txtConfirmarVisivel);

        VBox form = new VBox(10,
            criarGrupoCampo("Nome Completo", txtNome),
            criarGrupoCampo("Nome de Usuário", txtLogin),
            criarGrupoCampo("E-mail", txtEmail),
            criarGrupoCampo("Senha", boxSenha),
            criarGrupoCampo("Confirmar Senha", boxConfirmar)
        );

        Label lblFeedback = new Label("");
        lblFeedback.setWrapText(true);
        lblFeedback.setVisible(false);
        lblFeedback.setManaged(false);

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().add("btn-secondary");
        SomUtil.anexarSomBotao(btnCancelar);
        btnCancelar.setOnAction(e -> modal.close());

        Button btnCriar = new Button("Criar Conta");
        btnCriar.getStyleClass().add("btn-primary");
        btnCriar.setDefaultButton(true);
        HBox.setHgrow(btnCriar, Priority.ALWAYS);
        btnCriar.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnCriar);

        HBox botoes = new HBox(10, btnCancelar, btnCriar);
        botoes.setAlignment(Pos.CENTER_RIGHT);

        Runnable acaoCadastrar = () -> {
            String nome = txtNome.getText();
            String login = txtLogin.getText();
            String email = txtEmail.getText();
            String senha = pwdSenha.getText();
            String confirmar = pwdConfirmar.getText();

            exibirFeedback(lblFeedback, "Validando e salvando conta...", "mensagem-info");
            btnCriar.setDisable(true);
            btnCancelar.setDisable(true);

            Task<ResultadoOperacao> task = new Task<>() {
                @Override
                protected ResultadoOperacao call() {
                    return contaService.cadastrarUsuario(nome, login, email, senha, confirmar);
                }
            };

            task.setOnSucceeded(ev -> {
                ResultadoOperacao res = task.getValue();
                btnCriar.setDisable(false);
                btnCancelar.setDisable(false);

                if (res.sucesso()) {
                    loginCriado.set(login.trim());
                    modal.close();
                } else {
                    SomUtil.tocarErro();
                    exibirFeedback(lblFeedback, res.mensagem(), "mensagem-erro");
                }
            });

            task.setOnFailed(ev -> {
                btnCriar.setDisable(false);
                btnCancelar.setDisable(false);
                SomUtil.tocarErro();
                exibirFeedback(lblFeedback, "Erro inesperado ao cadastrar conta.", "mensagem-erro");
            });

            Thread t = new Thread(task, "sdamk-cadastro-usuario");
            t.setDaemon(true);
            t.start();
        };

        btnCriar.setOnAction(e -> acaoCadastrar.run());

        card.getChildren().addAll(header, form, lblFeedback, botoes);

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

        return Optional.ofNullable(loginCriado.get());
    }

    private static VBox criarGrupoCampo(String rotulo, javafx.scene.Node campo) {
        Label lbl = new Label(rotulo);
        lbl.getStyleClass().add("label-field");
        return new VBox(5, lbl, campo);
    }

    private static HBox criarCampoSenhaComOlho(PasswordField pwd, TextField txtVisivel) {
        txtVisivel.textProperty().bindBidirectional(pwd.textProperty());
        txtVisivel.setVisible(false);
        txtVisivel.setManaged(false);

        SomUtil.anexarSomDigitacao(pwd);
        SomUtil.anexarSomDigitacao(txtVisivel);

        StackPane pilha = new StackPane(pwd, txtVisivel);
        HBox.setHgrow(pilha, Priority.ALWAYS);

        ToggleButton btnOlho = new ToggleButton("👁");
        btnOlho.getStyleClass().add("btn-icon");
        btnOlho.setFocusTraversable(false);
        SomUtil.anexarSomBotao(btnOlho);

        btnOlho.selectedProperty().addListener((obs, antigo, mostrar) -> {
            txtVisivel.setVisible(mostrar);
            txtVisivel.setManaged(mostrar);
            pwd.setVisible(!mostrar);
            pwd.setManaged(!mostrar);
            btnOlho.setText(mostrar ? "🙈" : "👁");
            if (mostrar) {
                txtVisivel.requestFocus();
                txtVisivel.positionCaret(txtVisivel.getText().length());
            } else {
                pwd.requestFocus();
                pwd.positionCaret(pwd.getText().length());
            }
        });

        HBox box = new HBox(8, pilha, btnOlho);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static void exibirFeedback(Label lbl, String texto, String classeCss) {
        lbl.getStyleClass().removeAll("mensagem-erro", "mensagem-sucesso", "mensagem-info");
        lbl.getStyleClass().add(classeCss);
        lbl.setText(texto);
        lbl.setVisible(true);
        lbl.setManaged(true);
    }
}