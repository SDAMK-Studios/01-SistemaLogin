package br.edu.principal;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

public class TelaMenu {

    // Sobrecarga mantida por compatibilidade
    public static void mostrar(Stage stage, String nomeUsuario) {
        Usuario temp = new Usuario(1, nomeUsuario, nomeUsuario, "", "JOGADOR");
        mostrar(stage, temp);
    }

    // Exibe a tela de menu principal na mesma janela (Stage) do sistema
    public static void mostrar(Stage stage, Usuario usuarioLogado) {
        stage.setTitle("Menu Principal - Sistema Pokémon");

        String nomeExibicao = (usuarioLogado != null && usuarioLogado.getLogin() != null)
                ? usuarioLogado.getLogin()
                : "Treinador";

        StackPane rootStack = new StackPane();
        Canvas fundoCanvas = new Canvas(820, 680);
        desenharFundoTematico(fundoCanvas);

        VBox conteudo = new VBox(22);
        conteudo.setAlignment(Pos.CENTER);
        conteudo.setPadding(new Insets(30, 40, 30, 40));

        StackPane topoBadge = criarBadgeTopo();

        Label lblTitulo = new Label("Olá, " + nomeExibicao + "!");
        lblTitulo.setStyle(
            "-fx-text-fill: #2e1065; " +
            "-fx-font-size: 36px; " +
            "-fx-font-weight: 900; " +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.95), 4, 0.8, 0, 0);"
        );

        VBox painelMenu = new VBox(22);
        painelMenu.setAlignment(Pos.CENTER);
        painelMenu.setMaxWidth(540);
        painelMenu.setPadding(new Insets(28));
        painelMenu.setStyle(
            "-fx-background-color: rgba(245, 240, 255, 0.88); " +
            "-fx-background-radius: 24px; " +
            "-fx-border-color: rgba(167, 139, 250, 0.65); " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 24px; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(46, 16, 101, 0.18), 20, 0, 0, 8);"
        );

        HBox containerApps = new HBox(22);
        containerApps.setAlignment(Pos.CENTER);

        VBox cardApp1 = criarCardApp("📇", "Agenda", "Agenda de contatos");
        cardApp1.setOnMouseClicked(e -> {
            int idUsuario = (usuarioLogado != null) ? usuarioLogado.getId() : 1;
            mostrarAviso("Agenda", "Abrindo a Agenda de contatos (Usuário ID: " + idUsuario + ")...");
        });

        VBox cardApp2 = criarCardApp("🎮", "PokéIF", "Jogo PokéIF");
        cardApp2.setOnMouseClicked(e -> {
            int idUsuario = (usuarioLogado != null) ? usuarioLogado.getId() : 1;
            mostrarAviso("PokéIF", "Abrindo o jogo PokéIF (Usuário ID: " + idUsuario + ")...");
        });

        containerApps.getChildren().addAll(cardApp1, cardApp2);

        Button btnSair = new Button("Sair da conta");
        btnSair.setStyle(
            "-fx-background-color: linear-gradient(to right, #5b21b6, #6d28d9, #5b21b6); " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-background-radius: 14px; " +
            "-fx-border-color: #4c1d95; " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 14px; " +
            "-fx-padding: 11px 28px; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(76, 29, 149, 0.3), 8, 0, 0, 3);"
        );
        btnSair.setOnAction(e -> {
            new Principal().start(stage);
        });

        painelMenu.getChildren().addAll(containerApps, btnSair);

        StackPane painelComEmblema = new StackPane();
        painelComEmblema.setAlignment(Pos.BOTTOM_CENTER);
        StackPane.setMargin(painelMenu, new Insets(0, 0, 14, 0));
        painelComEmblema.getChildren().addAll(painelMenu, criarEmblemaPokebola());

        conteudo.getChildren().addAll(topoBadge, lblTitulo, painelComEmblema);
        rootStack.getChildren().addAll(fundoCanvas, conteudo);

        Scene scene = new Scene(rootStack, 820, 680);

        fundoCanvas.widthProperty().bind(scene.widthProperty());
        fundoCanvas.heightProperty().bind(scene.heightProperty());
        fundoCanvas.widthProperty().addListener((obs, o, n) -> desenharFundoTematico(fundoCanvas));
        fundoCanvas.heightProperty().addListener((obs, o, n) -> desenharFundoTematico(fundoCanvas));

        stage.setScene(scene);
    }

    private static VBox criarCardApp(String icone, String titulo, String descricao) {
        VBox card = new VBox(8);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(200, 185);
        card.setPadding(new Insets(20));

        Label lblAba = new Label(titulo.toUpperCase());
        lblAba.setStyle(
            "-fx-background-color: linear-gradient(to right, #4c1d95, #6d28d9); " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 11px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 3px 12px; " +
            "-fx-background-radius: 999px;"
        );

        Label lblIcone = new Label(icone);
        lblIcone.setStyle("-fx-font-size: 38px;");

        Label lblNome = new Label(titulo);
        lblNome.setStyle("-fx-text-fill: #2e1065; -fx-font-size: 19px; -fx-font-weight: bold;");

        Label lblDesc = new Label(descricao);
        lblDesc.setStyle("-fx-text-fill: #5b21b6; -fx-font-size: 12px; -fx-font-weight: bold;");

        String estiloNormal =
            "-fx-background-color: white; " +
            "-fx-background-radius: 18px; " +
            "-fx-border-color: #5b21b6; " +
            "-fx-border-width: 1.5px; " +
            "-fx-border-radius: 18px; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(76, 29, 149, 0.15), 12, 0, 0, 4); " +
            "-fx-cursor: hand;";

        String estiloHover =
            "-fx-background-color: #faf5ff; " +
            "-fx-background-radius: 18px; " +
            "-fx-border-color: #eab308; " +
            "-fx-border-width: 2px; " +
            "-fx-border-radius: 18px; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(76, 29, 149, 0.32), 18, 0, 0, 7); " +
            "-fx-scale-x: 1.04; -fx-scale-y: 1.04; " +
            "-fx-cursor: hand;";

        card.setStyle(estiloNormal);
        card.setOnMouseEntered(e -> card.setStyle(estiloHover));
        card.setOnMouseExited(e -> card.setStyle(estiloNormal));

        card.getChildren().addAll(lblAba, lblIcone, lblNome, lblDesc);
        return card;
    }

    private static StackPane criarBadgeTopo() {
        StackPane badge = new StackPane();
        Circle externo = new Circle(38);
        externo.setFill(Color.web("#5b21b6"));
        externo.setStroke(Color.web("#c4b5fd"));
        externo.setStrokeWidth(3);
        externo.setEffect(new DropShadow(10, Color.rgb(76, 29, 149, 0.35)));

        SVGPath iconeUsuario = new SVGPath();
        iconeUsuario.setContent(
            "M12 12c2.7 0 4.8-2.1 4.8-4.8S14.7 2.4 12 2.4 7.2 4.5 7.2 7.2 9.3 12 12 12zm0 2.4c-3.2 0-9.6 1.6-9.6 4.8v2.4h19.2v-2.4c0-3.2-6.4-4.8-9.6-4.8z"
        );
        double escala = 28.0 / 24.0;
        iconeUsuario.setScaleX(escala);
        iconeUsuario.setScaleY(escala);
        iconeUsuario.setFill(Color.WHITE);

        badge.getChildren().addAll(externo, iconeUsuario);
        return badge;
    }

    private static StackPane criarEmblemaPokebola() {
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

    private static void desenharFundoTematico(Canvas canvas) {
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

    private static void desenharMarcaPokebola(GraphicsContext gc, double cx, double cy, double r, Color cor) {
        gc.save();
        gc.setStroke(cor);
        gc.setLineWidth(Math.max(2, r * 0.11));
        gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
        gc.strokeLine(cx - r, cy, cx - r * 0.32, cy);
        gc.strokeLine(cx + r * 0.32, cy, cx + r, cy);
        gc.strokeOval(cx - r * 0.32, cy - r * 0.32, r * 0.64, r * 0.64);
        gc.restore();
    }

    private static void mostrarAviso(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}