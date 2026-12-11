package br.edu.principal;

import br.edu.dao.UsuarioDAO;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

public class Principal extends Application {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Sistema de Login - Pokémon");

        StackPane rootStack = new StackPane();
        Canvas fundoCanvas = new Canvas(820, 680);
        desenharFundoTematico(fundoCanvas);

        VBox conteudoCentral = new VBox(10);
        conteudoCentral.setAlignment(Pos.CENTER);
        conteudoCentral.setPadding(new Insets(25, 40, 25, 40));

        StackPane avatarBadge = criarAvatarTopo();

        Label lblTitulo = new Label("Login");
        lblTitulo.setStyle(
            "-fx-text-fill: #2e1065; " +
            "-fx-font-size: 40px; " +
            "-fx-font-weight: 900; " +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.95), 4, 0.8, 0, 0);"
        );

        Label lblSubtitulo = new Label("Bem-vindo! Faça login para continuar");
        lblSubtitulo.setStyle(
            "-fx-text-fill: #1e1b4b; " +
            "-fx-font-size: 15px; " +
            "-fx-font-weight: bold;"
        );

        VBox cardBox = new VBox(16);
        cardBox.setMaxWidth(520);
        cardBox.setPadding(new Insets(24, 28, 28, 28));
        cardBox.setStyle(
            "-fx-background-color: rgba(245, 240, 255, 0.88); " +
            "-fx-background-radius: 24px; " +
            "-fx-border-color: rgba(167, 139, 250, 0.65); " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 24px; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(46, 16, 101, 0.18), 20, 0, 0, 8);"
        );

        VBox grupoUsuario = criarGrupoCampo(
            "Usuário",
            criarIconeUsuario(14, Color.WHITE),
            criarIconeUsuario(18, Color.web("#6d28d9")),
            true,
            null,
            null
        );
        TextField txtUsuario = (TextField) grupoUsuario.getProperties().get("campoTexto");

        PasswordField txtSenha = new PasswordField();
        txtSenha.setPromptText("Digite sua senha");
        txtSenha.setStyle("-fx-background-color: transparent; -fx-text-fill: #1e1b4b; -fx-font-size: 15px; -fx-padding: 0;");
        HBox.setHgrow(txtSenha, Priority.ALWAYS);

        TextField txtSenhaVisivel = new TextField();
        txtSenhaVisivel.setPromptText("Digite sua senha");
        txtSenhaVisivel.setManaged(false);
        txtSenhaVisivel.setVisible(false);
        txtSenhaVisivel.setStyle("-fx-background-color: transparent; -fx-text-fill: #1e1b4b; -fx-font-size: 15px; -fx-padding: 0;");
        HBox.setHgrow(txtSenhaVisivel, Priority.ALWAYS);

        Button btnOlho = new Button("👁");
        btnOlho.setFocusTraversable(false);
        btnOlho.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-cursor: hand; " +
            "-fx-font-size: 16px; " +
            "-fx-text-fill: #4c1d95; " +
            "-fx-padding: 0 4 0 8;"
        );

        btnOlho.setOnAction(e -> {
            if (txtSenha.isVisible()) {
                txtSenhaVisivel.setText(txtSenha.getText());
                txtSenhaVisivel.setVisible(true);
                txtSenhaVisivel.setManaged(true);
                txtSenha.setVisible(false);
                txtSenha.setManaged(false);
                btnOlho.setText("🙈");
            } else {
                txtSenha.setText(txtSenhaVisivel.getText());
                txtSenha.setVisible(true);
                txtSenha.setManaged(true);
                txtSenhaVisivel.setVisible(false);
                txtSenhaVisivel.setManaged(false);
                btnOlho.setText("👁");
            }
        });

        txtSenha.textProperty().addListener((obs, oldVal, newVal) -> {
            if (txtSenha.isVisible()) txtSenhaVisivel.setText(newVal);
        });
        txtSenhaVisivel.textProperty().addListener((obs, oldVal, newVal) -> {
            if (txtSenhaVisivel.isVisible()) txtSenha.setText(newVal);
        });

        VBox grupoSenha = criarGrupoCampo(
            "Senha",
            criarIconeCadeado(14, Color.WHITE),
            criarIconeCadeado(18, Color.web("#6d28d9")),
            false,
            txtSenha,
            txtSenhaVisivel
        );
        HBox caixaSenha = (HBox) grupoSenha.getProperties().get("caixaInput");
        caixaSenha.getChildren().add(btnOlho);

        Button btnEntrar = new Button("Entrar");
        btnEntrar.setMaxWidth(Double.MAX_VALUE);
        btnEntrar.setDefaultButton(true);
        btnEntrar.setStyle(
            "-fx-background-color: linear-gradient(to right, #5b21b6, #6d28d9, #5b21b6); " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 16px; " +
            "-fx-background-radius: 14px; " +
            "-fx-border-color: #4c1d95; " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 14px; " +
            "-fx-padding: 13px; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(76, 29, 149, 0.35), 8, 0, 0, 4);"
        );

        Label lblMensagem = new Label();
        lblMensagem.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Runnable acaoEntrar = () -> {
            String senhaDigitada = txtSenha.isVisible() ? txtSenha.getText() : txtSenhaVisivel.getText();
            String usuarioDigitado = txtUsuario.getText().trim();

            if (usuarioDigitado.isEmpty() || senhaDigitada.isEmpty()) {
                lblMensagem.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-font-size: 14px;");
                lblMensagem.setText("Preencha usuário e senha!");
                return;
            }

            try {
                Usuario usuarioAutenticado = usuarioDAO.autenticar(usuarioDigitado, senhaDigitada);

                if (usuarioAutenticado != null) {
                    lblMensagem.setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold; -fx-font-size: 14px;");
                    lblMensagem.setText("Login realizado com sucesso!");
                    TelaMenu.mostrar(primaryStage, usuarioAutenticado);
                } else {
                    lblMensagem.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-font-size: 14px;");
                    lblMensagem.setText("Usuário ou senha inválidos!");
                }
            } catch (RuntimeException ex) {
                lblMensagem.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-font-size: 14px;");
                lblMensagem.setText("Erro ao conectar com o banco de dados!");
            }
        };

        btnEntrar.setOnAction(e -> acaoEntrar.run());
        txtUsuario.setOnAction(e -> acaoEntrar.run());
        txtSenha.setOnAction(e -> acaoEntrar.run());
        txtSenhaVisivel.setOnAction(e -> acaoEntrar.run());

        cardBox.getChildren().addAll(grupoUsuario, grupoSenha, btnEntrar);

        StackPane cardComEmblema = new StackPane();
        cardComEmblema.setAlignment(Pos.BOTTOM_CENTER);
        StackPane.setMargin(cardBox, new Insets(0, 0, 14, 0));
        cardComEmblema.getChildren().addAll(cardBox, criarEmblemaPokebola());

        conteudoCentral.getChildren().addAll(avatarBadge, lblTitulo, lblSubtitulo, cardComEmblema, lblMensagem);
        rootStack.getChildren().addAll(fundoCanvas, conteudoCentral);

        Scene scene = new Scene(rootStack, 820, 680);
        fundoCanvas.widthProperty().bind(scene.widthProperty());
        fundoCanvas.heightProperty().bind(scene.heightProperty());
        fundoCanvas.widthProperty().addListener((obs, o, n) -> desenharFundoTematico(fundoCanvas));
        fundoCanvas.heightProperty().addListener((obs, o, n) -> desenharFundoTematico(fundoCanvas));

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private VBox criarGrupoCampo(
            String tituloAba,
            SVGPath iconeAba,
            SVGPath iconeCampo,
            boolean isUsuario,
            PasswordField senhaField,
            TextField senhaVisivelField
    ) {
        VBox wrapper = new VBox(0);

        HBox aba = new HBox(8);
        aba.setAlignment(Pos.CENTER_LEFT);
        aba.setMaxWidth(155);
        aba.setPadding(new Insets(7, 18, 7, 14));
        aba.setStyle(
            "-fx-background-color: linear-gradient(to right, #4c1d95, #6d28d9); " +
            "-fx-background-radius: 14px 14px 0 0; " +
            "-fx-border-color: #5b21b6; " +
            "-fx-border-width: 1.5px 1.5px 0 1.5px; " +
            "-fx-border-radius: 14px 14px 0 0;"
        );

        Label lblAba = new Label(tituloAba);
        lblAba.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        aba.getChildren().addAll(iconeAba, lblAba);

        HBox caixaInput = new HBox(12);
        caixaInput.setAlignment(Pos.CENTER_LEFT);
        caixaInput.setPadding(new Insets(12, 16, 12, 16));
        caixaInput.setStyle(
            "-fx-background-color: white; " +
            "-fx-background-radius: 0 16px 16px 16px; " +
            "-fx-border-color: #5b21b6; " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 0 16px 16px 16px;"
        );

        caixaInput.getChildren().add(iconeCampo);

        if (isUsuario) {
            TextField txtUsuario = new TextField();
            txtUsuario.setPromptText("Digite seu usuário");
            txtUsuario.setStyle("-fx-background-color: transparent; -fx-text-fill: #1e1b4b; -fx-font-size: 15px; -fx-padding: 0;");
            HBox.setHgrow(txtUsuario, Priority.ALWAYS);
            caixaInput.getChildren().add(txtUsuario);
            wrapper.getProperties().put("campoTexto", txtUsuario);
        } else {
            caixaInput.getChildren().addAll(senhaField, senhaVisivelField);
        }

        wrapper.getProperties().put("caixaInput", caixaInput);
        wrapper.getChildren().addAll(aba, caixaInput);
        return wrapper;
    }

    private StackPane criarAvatarTopo() {
        StackPane badge = new StackPane();
        Circle externo = new Circle(38);
        externo.setFill(Color.web("#5b21b6"));
        externo.setStroke(Color.web("#c4b5fd"));
        externo.setStrokeWidth(3);
        externo.setEffect(new DropShadow(10, Color.rgb(76, 29, 149, 0.35)));

        SVGPath icone = criarIconeUsuario(28, Color.WHITE);
        badge.getChildren().addAll(externo, icone);
        return badge;
    }

    private StackPane criarEmblemaPokebola() {
        StackPane emblem = new StackPane();
        emblem.setPrefSize(34, 34);
        emblem.setMaxSize(34, 34);

        Circle bg = new Circle(16, Color.web("#f5f0ff"));
        bg.setStroke(Color.web("#4c1d95"));
        bg.setStrokeWidth(2.5);

        SVGPath pokebola = new SVGPath();
        pokebola.setContent("M16 3 A13 13 0 0 1 29 16 L19 16 A3 3 0 0 0 13 16 L3 16 A13 13 0 0 1 16 3 Z");
        pokebola.setFill(Color.web("#4c1d95"));

        Circle centro = new Circle(4, Color.web("#4c1d95"));
        Circle miolo = new Circle(1.8, Color.WHITE);

        emblem.getChildren().addAll(bg, pokebola, centro, miolo);
        return emblem;
    }

    private SVGPath criarIconeUsuario(double tamanho, Color cor) {
        SVGPath path = new SVGPath();
        path.setContent("M12 12c2.7 0 4.8-2.1 4.8-4.8S14.7 2.4 12 2.4 7.2 4.5 7.2 7.2 9.3 12 12 12zm0 2.4c-3.2 0-9.6 1.6-9.6 4.8v2.4h19.2v-2.4c0-3.2-6.4-4.8-9.6-4.8z");
        double escala = tamanho / 24.0;
        path.setScaleX(escala);
        path.setScaleY(escala);
        path.setFill(cor);
        return path;
    }

    private SVGPath criarIconeCadeado(double tamanho, Color cor) {
        SVGPath path = new SVGPath();
        path.setContent("M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm-6 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zm3.1-9H8.9V6c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2z");
        double escala = tamanho / 24.0;
        path.setScaleX(escala);
        path.setScaleY(escala);
        path.setFill(cor);
        return path;
    }

    private void desenharFundoTematico(Canvas canvas) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;

        GraphicsContext gc = canvas.getGraphicsContext2D();
        LinearGradient baseGrad = new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#f7f4ff")),
            new Stop(0.5, Color.web("#efe6ff")),
            new Stop(1, Color.web("#e3d2ff"))
        );
        gc.setFill(baseGrad);
        gc.fillRect(0, 0, w, h);

        desenharMarcaPokebola(gc, w * 0.90, h * 0.25, 130, Color.rgb(109, 40, 217, 0.22));
        desenharMarcaPokebola(gc, w * 0.23, h * 0.24, 34, Color.rgb(139, 92, 246, 0.22));
        desenharMarcaPokebola(gc, w * 0.93, h * 0.56, 36, Color.rgb(139, 92, 246, 0.22));
        desenharMarcaPokebola(gc, w * 0.03, h * 0.65, 95, Color.rgb(139, 92, 246, 0.20));
        desenharMarcaPokebola(gc, w * 0.07, h * 0.85, 28, Color.rgb(139, 92, 246, 0.20));

        gc.setFill(Color.web("#facc15"));
        gc.fillPolygon(
            new double[]{0, w * 0.26, w * 0.04, 0},
            new double[]{0, 0, h * 0.36, h * 0.43},
            4
        );

        gc.setFill(Color.web("#4c1d95"));
        gc.fillPolygon(
            new double[]{w * 0.14, w * 0.33, w * 0.11, 0, 0},
            new double[]{0, 0, h * 0.22, h * 0.35, h * 0.17},
            5
        );

        gc.setFill(Color.web("#4c1d95"));
        gc.fillPolygon(
            new double[]{w * 0.72, w, w, w * 0.52},
            new double[]{h, h * 0.66, h, h},
            4
        );

        gc.setFill(Color.web("#facc15"));
        gc.fillPolygon(
            new double[]{w * 0.83, w, w, w * 0.67},
            new double[]{h, h * 0.79, h * 0.84, h},
            4
        );
    }

    private void desenharMarcaPokebola(GraphicsContext gc, double cx, double cy, double r, Color cor) {
        gc.save();
        gc.setStroke(cor);
        gc.setLineWidth(Math.max(2, r * 0.11));
        gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
        gc.strokeLine(cx - r, cy, cx - r * 0.32, cy);
        gc.strokeLine(cx + r * 0.32, cy, cx + r, cy);
        gc.strokeOval(cx - r * 0.32, cy - r * 0.32, r * 0.64, r * 0.64);
        gc.restore();
    }
}