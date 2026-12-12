package br.edu.principal;

import br.edu.conexao.InicializadorBanco;
import br.edu.dao.UsuarioDAO;
import br.edu.servico.EmailRecuperacaoService;
import br.edu.servico.EmailRecuperacaoService.ResultadoEnvio;
import br.edu.servico.GoogleAuthService;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Tela de Login V2 da SDAMK Studios.
 * Contem:
 * - Autenticacao por Usuario ou E-mail (MySQL + SHA-256)
 * - Cadastro de Novo Usuario
 * - Recuperacao de Senha com codigo de 6 digitos via Gmail SMTP
 * - Login com Google (OAuth 2.0 Desktop)
 * - Configuracoes (5 Temas CSS + Volume/Mudo MP3)
 */
public class Principal extends Application {

    private static boolean bancoInicializado = false;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final EmailRecuperacaoService emailService = new EmailRecuperacaoService(usuarioDAO);
    private final GoogleAuthService googleAuthService = new GoogleAuthService(usuarioDAO);

    private TextField txtIdentificador;
    private CampoSenha campoSenha;
    private Label lblMensagem;
    private Button btnEntrar;
    private Button btnGoogle;
    private Button btnCancelarGoogle;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        TemaUtil.recarregarDoPreferences();
        SomUtil.preCarregar();
        garantirBancoInicializado();

        primaryStage.setTitle("SDAMK Studios - Acesso ao Sistema");
        primaryStage.setMinWidth(520);
        primaryStage.setMinHeight(640);
        TemaUtil.aplicarIcone(primaryStage);

        primaryStage.setOnCloseRequest(e -> googleAuthService.cancelarLoginPendente());

        BorderPane root = new BorderPane();
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(18, 24, 18, 24));

        // --- Barra Superior ---
        HBox barraTopo = new HBox(10);
        barraTopo.setAlignment(Pos.CENTER_LEFT);

        Label badgeVersao = new Label("SDAMK Studios • V2.0");
        badgeVersao.getStyleClass().add("badge-accent");

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        Button btnConfig = new Button("⚙  Configurações");
        btnConfig.getStyleClass().add("btn-secondary");
        SomUtil.anexarSomBotao(btnConfig);
        btnConfig.setOnAction(e -> ModalConfiguracoes.mostrar(primaryStage, null, null));

        barraTopo.getChildren().addAll(badgeVersao, espaco, btnConfig);
        root.setTop(barraTopo);

        // --- Card Central de Login ---
        VBox cardLogin = new VBox(14);
        cardLogin.getStyleClass().add("login-card");
        cardLogin.setAlignment(Pos.CENTER);
        cardLogin.setMaxWidth(430);
        cardLogin.setPadding(new Insets(28, 34, 26, 34));

        // Logo oficial iconeSDAMK.jpg
        StackPane logoWrap = criarLogoCentral();

        Label lblTitulo = new Label("Bem-vindo de volta");
        lblTitulo.getStyleClass().add("title-main");

        Label lblSubtitulo = new Label("Acesse Agenda de Contatos e PokéIF com uma única conta");
        lblSubtitulo.getStyleClass().add("subtitle");
        lblSubtitulo.setWrapText(true);
        lblSubtitulo.setAlignment(Pos.CENTER);

        // Campo Usuario ou E-mail
        VBox grupoUsuario = new VBox(5);
        Label lblUser = new Label("Usuário ou E-mail");
        lblUser.getStyleClass().add("label-field");

        txtIdentificador = new TextField();
        txtIdentificador.setPromptText("Ex.: admin ou seuemail@gmail.com");
        SomUtil.anexarSomDigitacao(txtIdentificador);
        grupoUsuario.getChildren().addAll(lblUser, txtIdentificador);

        // Campo Senha com botao exibir/ocultar
        VBox grupoSenha = new VBox(5);
        HBox linhaLabelSenha = new HBox();
        linhaLabelSenha.setAlignment(Pos.CENTER_LEFT);

        Label lblPass = new Label("Senha");
        lblPass.getStyleClass().add("label-field");

        Region espacoSenha = new Region();
        HBox.setHgrow(espacoSenha, Priority.ALWAYS);

        Hyperlink linkEsqueci = new Hyperlink("Esqueci minha senha?");
        SomUtil.anexarSomBotao(linkEsqueci);
        linkEsqueci.setOnAction(e -> abrirModalRecuperacaoSenha(primaryStage));

        linhaLabelSenha.getChildren().addAll(lblPass, espacoSenha, linkEsqueci);

        campoSenha = new CampoSenha("Digite sua senha");
        grupoSenha.getChildren().addAll(linhaLabelSenha, campoSenha.getContainer());

        // Mensagem de status/erro
        lblMensagem = new Label();
        lblMensagem.setWrapText(true);
        lblMensagem.setMaxWidth(360);
        lblMensagem.setAlignment(Pos.CENTER);
        lblMensagem.setMinHeight(18);

        // Botao Entrar
        btnEntrar = new Button("Entrar");
        btnEntrar.getStyleClass().add("btn-primary");
        btnEntrar.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnEntrar);
        btnEntrar.setOnAction(e -> realizarLoginLocal(primaryStage));

        // Atalho Enter nos campos
        txtIdentificador.setOnAction(e -> campoSenha.focar());
        campoSenha.setOnEnter(() -> realizarLoginLocal(primaryStage));

        // Divisor "ou continue com"
        HBox divisor = new HBox(10);
        divisor.setAlignment(Pos.CENTER);
        Separator sepEsq = new Separator();
        Separator sepDir = new Separator();
        HBox.setHgrow(sepEsq, Priority.ALWAYS);
        HBox.setHgrow(sepDir, Priority.ALWAYS);
        Label lblOu = new Label("ou continue com");
        lblOu.getStyleClass().add("label-muted");
        divisor.getChildren().addAll(sepEsq, lblOu, sepDir);

        // Botao Entrar com Google
        HBox boxGoogle = new HBox(8);
        boxGoogle.setAlignment(Pos.CENTER);

        btnGoogle = new Button("G   Entrar com Google");
        btnGoogle.getStyleClass().add("btn-google");
        btnGoogle.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnGoogle, Priority.ALWAYS);
        SomUtil.anexarSomBotao(btnGoogle);
        btnGoogle.setOnAction(e -> realizarLoginGoogle(primaryStage));

        btnCancelarGoogle = new Button("Cancelar");
        btnCancelarGoogle.getStyleClass().add("btn-danger");
        btnCancelarGoogle.setVisible(false);
        btnCancelarGoogle.setManaged(false);
        SomUtil.anexarSomBotao(btnCancelarGoogle);
        btnCancelarGoogle.setOnAction(e -> {
            SomUtil.tocarAtencao();
            googleAuthService.cancelarLoginPendente();
        });

        boxGoogle.getChildren().addAll(btnGoogle, btnCancelarGoogle);

        // Rodape do Card: Criar conta
        HBox linhaCadastro = new HBox(4);
        linhaCadastro.setAlignment(Pos.CENTER);

        Label lblNovo = new Label("Ainda não tem conta?");
        lblNovo.getStyleClass().add("label-muted");

        Hyperlink linkCadastrar = new Hyperlink("Criar nova conta");
        SomUtil.anexarSomBotao(linkCadastrar);
        linkCadastrar.setOnAction(e -> abrirModalCadastro(primaryStage));

        linhaCadastro.getChildren().addAll(lblNovo, linkCadastrar);

        cardLogin.getChildren().addAll(
                logoWrap,
                lblTitulo,
                lblSubtitulo,
                grupoUsuario,
                grupoSenha,
                lblMensagem,
                btnEntrar,
                divisor,
                boxGoogle,
                linhaCadastro
        );

        StackPane centro = new StackPane(cardLogin);
        centro.setPadding(new Insets(14, 0, 14, 0));
        root.setCenter(centro);

        // --- Rodape da janela ---
        Label lblRodape = new Label("SDAMK Studios © 2026 • MySQL Híbrido + JavaFX 21");
        lblRodape.getStyleClass().add("label-muted");
        HBox barraRodape = new HBox(lblRodape);
        barraRodape.setAlignment(Pos.CENTER);
        root.setBottom(barraRodape);

        Scene scene = new Scene(root, 620, 720);
        TemaUtil.aplicarTema(scene);

        primaryStage.setScene(scene);
        primaryStage.show();

        Platform.runLater(() -> txtIdentificador.requestFocus());
    }

    private void garantirBancoInicializado() {
        if (bancoInicializado) {
            return;
        }
        try {
            InicializadorBanco.inicializar();
            bancoInicializado = true;
        } catch (Exception e) {
            System.err.println("[LOGIN] Aviso ao inicializar banco na abertura: " + e.getMessage());
        }
    }

    private StackPane criarLogoCentral() {
        StackPane wrap = new StackPane();
        wrap.setMinSize(82, 82);
        wrap.setPrefSize(82, 82);
        wrap.setMaxSize(82, 82);
        wrap.getStyleClass().add("avatar-ring");

        Image logo = TemaUtil.carregarIconeSdamk();
        if (logo != null) {
            ImageView iv = new ImageView(logo);
            iv.setFitWidth(74);
            iv.setFitHeight(74);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);
            iv.setClip(new Circle(37, 37, 37));
            wrap.getChildren().add(iv);
        } else {
            Label fallback = new Label("SD");
            fallback.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
            wrap.getChildren().add(fallback);
        }
        return wrap;
    }

    private void realizarLoginLocal(Stage stage) {
        String identificador = txtIdentificador.getText() == null ? "" : txtIdentificador.getText().trim();
        String senha = campoSenha.getTexto();

        if (identificador.isEmpty() || senha.isEmpty()) {
            SomUtil.tocarErro();
            exibirMensagem("Preencha usuário/e-mail e senha para entrar.", "mensagem-erro");
            return;
        }

        definirCarregando(true, "Autenticando...");

        Thread worker = new Thread(() -> {
            try {
                if (!bancoInicializado) {
                    InicializadorBanco.inicializar();
                    bancoInicializado = true;
                }

                Usuario autenticado = usuarioDAO.autenticar(identificador, senha);
                if (autenticado != null) {
                    TemaUtil.carregarPreferenciasDoBanco(autenticado.getId());
                }

                Platform.runLater(() -> {
                    definirCarregando(false, null);
                    if (autenticado != null) {
                        TelaMenu.mostrar(stage, autenticado);
                    } else {
                        SomUtil.tocarErro();
                        exibirMensagem("Usuário/e-mail ou senha incorretos.", "mensagem-erro");
                        campoSenha.limpar();
                        campoSenha.focar();
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    definirCarregando(false, null);
                    SomUtil.tocarErro();
                    exibirMensagem("Erro ao conectar no banco de dados: " + ex.getMessage(), "mensagem-erro");
                });
            }
        }, "sdamk-login-local");
        worker.setDaemon(true);
        worker.start();
    }

    private void realizarLoginGoogle(Stage stage) {
        definirCarregando(true, "Abrindo navegador para login com o Google...");
        btnCancelarGoogle.setVisible(true);
        btnCancelarGoogle.setManaged(true);

        Thread worker = new Thread(() -> {
            try {
                if (!bancoInicializado) {
                    InicializadorBanco.inicializar();
                    bancoInicializado = true;
                }

                Usuario autenticado = googleAuthService.autenticarComGoogle();
                if (autenticado != null) {
                    TemaUtil.carregarPreferenciasDoBanco(autenticado.getId());
                }

                Platform.runLater(() -> {
                    btnCancelarGoogle.setVisible(false);
                    btnCancelarGoogle.setManaged(false);
                    definirCarregando(false, null);
                    if (autenticado != null) {
                        TelaMenu.mostrar(stage, autenticado);
                    } else {
                        SomUtil.tocarErro();
                        exibirMensagem("Não foi possível concluir o login com o Google.", "mensagem-erro");
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    btnCancelarGoogle.setVisible(false);
                    btnCancelarGoogle.setManaged(false);
                    definirCarregando(false, null);
                    SomUtil.tocarErro();
                    String msg = (ex.getCause() != null && ex.getCause().getMessage() != null)
                            ? ex.getCause().getMessage()
                            : ex.getMessage();
                    exibirMensagem(msg != null ? msg : "Falha no login com Google.", "mensagem-erro");
                });
            }
        }, "sdamk-login-google");
        worker.setDaemon(true);
        worker.start();
    }

    private void abrirModalCadastro(Stage owner) {
        Stage modal = new Stage();
        modal.setTitle("Criar Nova Conta - SDAMK Studios");
        modal.initOwner(owner);
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setResizable(false);
        TemaUtil.aplicarIcone(modal);

        VBox root = new VBox(12);
        root.getStyleClass().add("app-root");
        root.setPadding(new Insets(24, 28, 24, 28));

        Label titulo = new Label("Criar Nova Conta");
        titulo.getStyleClass().add("title-main");
        Label sub = new Label("Sua conta funciona no Login, Agenda de Contatos e PokéIF.");
        sub.getStyleClass().add("subtitle");
        sub.setWrapText(true);

        TextField txtNome = new TextField();
        txtNome.setPromptText("Ex.: Kalleo Coelho");
        SomUtil.anexarSomDigitacao(txtNome);

        TextField txtLogin = new TextField();
        txtLogin.setPromptText("Ex.: kalleo.dev (sem espaços)");
        SomUtil.anexarSomDigitacao(txtLogin);

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Ex.: seuemail@gmail.com");
        SomUtil.anexarSomDigitacao(txtEmail);

        CampoSenha passNova = new CampoSenha("Mínimo 4 caracteres");
        CampoSenha passConfirmar = new CampoSenha("Repita a senha");

        Label lblFeedback = new Label();
        lblFeedback.setWrapText(true);
        lblFeedback.setMinHeight(20);

        Button btnCriar = new Button("Criar Conta");
        btnCriar.getStyleClass().add("btn-primary");
        btnCriar.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnCriar);

        Button btnVoltar = new Button("Cancelar");
        btnVoltar.getStyleClass().add("btn-ghost");
        SomUtil.anexarSomBotao(btnVoltar);
        btnVoltar.setOnAction(e -> modal.close());

        Runnable acaoCadastrar = () -> {
            String nome = txtNome.getText() == null ? "" : txtNome.getText().trim();
            String login = txtLogin.getText() == null ? "" : txtLogin.getText().trim();
            String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
            String s1 = passNova.getTexto();
            String s2 = passConfirmar.getTexto();

            if (nome.isEmpty() || login.isEmpty() || email.isEmpty() || s1.isEmpty() || s2.isEmpty()) {
                SomUtil.tocarErro();
                lblFeedback.getStyleClass().setAll("mensagem-erro");
                lblFeedback.setText("Preencha todos os campos obrigatórios.");
                return;
            }
            if (!s1.equals(s2)) {
                SomUtil.tocarErro();
                lblFeedback.getStyleClass().setAll("mensagem-erro");
                lblFeedback.setText("As senhas digitadas não coincidem.");
                return;
            }

            btnCriar.setDisable(true);
            lblFeedback.getStyleClass().setAll("mensagem-info");
            lblFeedback.setText("Criando sua conta...");

            Thread worker = new Thread(() -> {
                try {
                    Usuario criado = usuarioDAO.cadastrar(nome, login, email, s1);
                    Platform.runLater(() -> {
                        btnCriar.setDisable(false);
                        modal.close();
                        if (criado != null) {
                            txtIdentificador.setText(criado.getLogin());
                            campoSenha.limpar();
                            exibirMensagem("Conta criada com sucesso! Bem-vindo, " + criado.getNomeExibicao() + "!", "mensagem-sucesso");
                            TelaMenu.mostrar(owner, criado);
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        btnCriar.setDisable(false);
                        SomUtil.tocarErro();
                        lblFeedback.getStyleClass().setAll("mensagem-erro");
                        lblFeedback.setText(ex.getMessage());
                    });
                }
            }, "sdamk-cadastro");
            worker.setDaemon(true);
            worker.start();
        };

        btnCriar.setOnAction(e -> acaoCadastrar.run());
        passConfirmar.setOnEnter(acaoCadastrar);

        HBox botoes = new HBox(10, btnVoltar, btnCriar);
        HBox.setHgrow(btnCriar, Priority.ALWAYS);
        botoes.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(
                titulo, sub,
                criarGrupoCampo("Nome Completo", txtNome),
                criarGrupoCampo("Nome de Usuário", txtLogin),
                criarGrupoCampo("E-mail", txtEmail),
                criarGrupoCampo("Senha", passNova.getContainer()),
                criarGrupoCampo("Confirmar Senha", passConfirmar.getContainer()),
                lblFeedback,
                botoes
        );

        Scene scene = new Scene(root, 440, 560);
        TemaUtil.aplicarTema(scene);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private void abrirModalRecuperacaoSenha(Stage owner) {
        Stage modal = new Stage();
        modal.setTitle("Recuperar Senha - SDAMK Studios");
        modal.initOwner(owner);
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setResizable(false);
        TemaUtil.aplicarIcone(modal);

        VBox root = new VBox(12);
        root.getStyleClass().add("app-root");
        root.setPadding(new Insets(24, 28, 24, 28));

        Label titulo = new Label("Recuperar Senha");
        titulo.getStyleClass().add("title-main");
        Label sub = new Label("Enviaremos um código de 6 dígitos para o e-mail cadastrado.");
        sub.getStyleClass().add("subtitle");
        sub.setWrapText(true);

        // Passo 1: E-mail + enviar codigo
        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Digite o e-mail da sua conta");
        SomUtil.anexarSomDigitacao(txtEmail);

        Button btnEnviarCodigo = new Button("Enviar Código por E-mail");
        btnEnviarCodigo.getStyleClass().add("btn-secondary");
        btnEnviarCodigo.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnEnviarCodigo);

        Separator sep = new Separator();

        // Passo 2: Codigo + Nova senha
        TextField txtCodigo = new TextField();
        txtCodigo.setPromptText("Código de 6 dígitos (ex.: 482910)");
        SomUtil.anexarSomDigitacao(txtCodigo);

        CampoSenha passNova = new CampoSenha("Nova senha (mín. 4 caracteres)");
        CampoSenha passConfirmar = new CampoSenha("Confirmar nova senha");

        Label lblFeedback = new Label();
        lblFeedback.setWrapText(true);
        lblFeedback.setMinHeight(24);

        Button btnRedefinir = new Button("Redefinir Senha");
        btnRedefinir.getStyleClass().add("btn-primary");
        btnRedefinir.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnRedefinir);

        Button btnFechar = new Button("Cancelar");
        btnFechar.getStyleClass().add("btn-ghost");
        SomUtil.anexarSomBotao(btnFechar);
        btnFechar.setOnAction(e -> modal.close());

        btnEnviarCodigo.setOnAction(e -> {
            String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
            if (email.isEmpty()) {
                SomUtil.tocarErro();
                lblFeedback.getStyleClass().setAll("mensagem-erro");
                lblFeedback.setText("Informe o e-mail cadastrado.");
                return;
            }

            btnEnviarCodigo.setDisable(true);
            lblFeedback.getStyleClass().setAll("mensagem-info");
            lblFeedback.setText("Enviando código via Gmail SMTP...");

            Thread worker = new Thread(() -> {
                ResultadoEnvio res = emailService.enviarCodigoRecuperacao(email);
                Platform.runLater(() -> {
                    btnEnviarCodigo.setDisable(false);
                    if (res.sucesso()) {
                        lblFeedback.getStyleClass().setAll("mensagem-sucesso");
                        lblFeedback.setText(res.mensagem());
                        txtCodigo.requestFocus();
                    } else {
                        SomUtil.tocarErro();
                        lblFeedback.getStyleClass().setAll("mensagem-erro");
                        lblFeedback.setText(res.mensagem());
                    }
                });
            }, "sdamk-smtp-recuperacao");
            worker.setDaemon(true);
            worker.start();
        });

        Runnable acaoRedefinir = () -> {
            String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
            String codigo = txtCodigo.getText() == null ? "" : txtCodigo.getText().trim();
            String s1 = passNova.getTexto();
            String s2 = passConfirmar.getTexto();

            if (email.isEmpty() || codigo.isEmpty() || s1.isEmpty() || s2.isEmpty()) {
                SomUtil.tocarErro();
                lblFeedback.getStyleClass().setAll("mensagem-erro");
                lblFeedback.setText("Preencha o e-mail, o código recebido e a nova senha.");
                return;
            }
            if (!s1.equals(s2)) {
                SomUtil.tocarErro();
                lblFeedback.getStyleClass().setAll("mensagem-erro");
                lblFeedback.setText("As novas senhas não coincidem.");
                return;
            }

            btnRedefinir.setDisable(true);
            lblFeedback.getStyleClass().setAll("mensagem-info");
            lblFeedback.setText("Validando código e atualizando senha...");

            Thread worker = new Thread(() -> {
                try {
                    boolean atualizado = usuarioDAO.redefinirSenhaComCodigo(email, codigo, s1);
                    Platform.runLater(() -> {
                        btnRedefinir.setDisable(false);
                        if (atualizado) {
                            modal.close();
                            txtIdentificador.setText(email);
                            campoSenha.limpar();
                            exibirMensagem("Senha redefinida com sucesso! Entre com sua nova senha.", "mensagem-sucesso");
                        } else {
                            SomUtil.tocarErro();
                            lblFeedback.getStyleClass().setAll("mensagem-erro");
                            lblFeedback.setText("Código inválido ou expirado. Solicite um novo código.");
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        btnRedefinir.setDisable(false);
                        SomUtil.tocarErro();
                        lblFeedback.getStyleClass().setAll("mensagem-erro");
                        lblFeedback.setText(ex.getMessage());
                    });
                }
            }, "sdamk-redefinir-senha");
            worker.setDaemon(true);
            worker.start();
        };

        btnRedefinir.setOnAction(e -> acaoRedefinir.run());
        passConfirmar.setOnEnter(acaoRedefinir);

        HBox botoes = new HBox(10, btnFechar, btnRedefinir);
        HBox.setHgrow(btnRedefinir, Priority.ALWAYS);
        botoes.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(
                titulo, sub,
                criarGrupoCampo("E-mail Cadastrado", txtEmail),
                btnEnviarCodigo,
                sep,
                criarGrupoCampo("Código de 6 Dígitos", txtCodigo),
                criarGrupoCampo("Nova Senha", passNova.getContainer()),
                criarGrupoCampo("Confirmar Nova Senha", passConfirmar.getContainer()),
                lblFeedback,
                botoes
        );

        Scene scene = new Scene(root, 440, 580);
        TemaUtil.aplicarTema(scene);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private VBox criarGrupoCampo(String rotulo, javafx.scene.Node campo) {
        VBox box = new VBox(4);
        Label lbl = new Label(rotulo);
        lbl.getStyleClass().add("label-field");
        box.getChildren().addAll(lbl, campo);
        return box;
    }

    private void definirCarregando(boolean carregando, String mensagem) {
        btnEntrar.setDisable(carregando);
        btnGoogle.setDisable(carregando);
        txtIdentificador.setDisable(carregando);
        campoSenha.setDisable(carregando);
        if (mensagem != null) {
            exibirMensagem(mensagem, "mensagem-info");
        }
    }

    private void exibirMensagem(String texto, String classeCss) {
        lblMensagem.getStyleClass().setAll(classeCss);
        lblMensagem.setText(texto);
    }

    /**
     * Componente auxiliar de campo de senha com botao de exibir/ocultar sincronizado.
     */
    private static final class CampoSenha {
        private final HBox container;
        private final PasswordField passwordField;
        private final TextField textField;
        private final Button btnOlho;
        private boolean visivel = false;

        CampoSenha(String prompt) {
            passwordField = new PasswordField();
            passwordField.setPromptText(prompt);
            SomUtil.anexarSomDigitacao(passwordField);

            textField = new TextField();
            textField.setPromptText(prompt);
            textField.setVisible(false);
            textField.setManaged(false);
            SomUtil.anexarSomDigitacao(textField);

            textField.textProperty().bindBidirectional(passwordField.textProperty());

            StackPane pilha = new StackPane(passwordField, textField);
            HBox.setHgrow(pilha, Priority.ALWAYS);

            btnOlho = new Button("👁");
            btnOlho.getStyleClass().add("btn-icon");
            btnOlho.setFocusTraversable(false);
            SomUtil.anexarSomBotao(btnOlho);
            btnOlho.setOnAction(e -> alternarVisibilidade());

            container = new HBox(8, pilha, btnOlho);
            container.setAlignment(Pos.CENTER_LEFT);
        }

        private void alternarVisibilidade() {
            visivel = !visivel;
            textField.setVisible(visivel);
            textField.setManaged(visivel);
            passwordField.setVisible(!visivel);
            passwordField.setManaged(!visivel);
            btnOlho.setText(visivel ? "🙈" : "👁");
            if (visivel) {
                textField.requestFocus();
                textField.positionCaret(textField.getText().length());
            } else {
                passwordField.requestFocus();
                passwordField.positionCaret(passwordField.getText().length());
            }
        }

        HBox getContainer() {
            return container;
        }

        String getTexto() {
            String t = passwordField.getText();
            return t == null ? "" : t;
        }

        void limpar() {
            passwordField.clear();
        }

        void focar() {
            if (visivel) {
                textField.requestFocus();
            } else {
                passwordField.requestFocus();
            }
        }

        void setDisable(boolean desabilitado) {
            passwordField.setDisable(desabilitado);
            textField.setDisable(desabilitado);
            btnOlho.setDisable(desabilitado);
        }

        void setOnEnter(Runnable acao) {
            passwordField.setOnAction(e -> acao.run());
            textField.setOnAction(e -> acao.run());
        }
    }
}