package br.edu.principal;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import br.edu.dao.UsuarioDAO;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

/**
 * Menu Principal V2 da SDAMK Studios.
 * - Exibe avatar circular (foto do MySQL ou iniciais) e saudacao personalizada.
 * - Aplica os 5 temas CSS e efeitos sonoros sincronizados.
 * - Recarrega tema/som/perfil automaticamente ao voltar da Agenda de Contatos.
 * - Abre 02-AgendaContatos (JavaFX) e 03-PokeIf (injetando mysql-connector-j no classpath).
 */
public class TelaMenu {

    // Sobrecarga mantida por compatibilidade com chamadas legadas da V1
    public static void mostrar(Stage stage, String nomeUsuario) {
        Usuario fallback = new Usuario(1, nomeUsuario, nomeUsuario, "", "JOGADOR");
        mostrar(stage, fallback);
    }

    public static void mostrar(Stage stage, Usuario usuarioInicial) {
        final Usuario[] usuarioAtual = new Usuario[] { usuarioInicial };
        final UsuarioDAO usuarioDAO = new UsuarioDAO();

        stage.setTitle("Menu Principal - SDAMK Studios");
        TemaUtil.aplicarIcone(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("menu-root");

        // --- Barra Superior ---
        HBox header = new HBox(12);
        header.getStyleClass().add("header-bar");
        header.setAlignment(Pos.CENTER_LEFT);

        Image logo = TemaUtil.carregarIconeSdamk();
        if (logo != null) {
            ImageView ivLogo = new ImageView(logo);
            ivLogo.setFitWidth(34);
            ivLogo.setFitHeight(34);
            ivLogo.setPreserveRatio(false);
            ivLogo.setSmooth(true);
            ivLogo.setClip(new Circle(17, 17, 17));
            header.getChildren().add(ivLogo);
        }

        Label lblMarca = new Label("SDAMK Studios");
        lblMarca.getStyleClass().add("title-section");

        Label badgeV2 = new Label("V2.0");
        badgeV2.getStyleClass().add("badge-accent");

        Region espacoHeader = new Region();
        HBox.setHgrow(espacoHeader, Priority.ALWAYS);

        Button btnConfig = new Button("⚙  Configurações & Perfil");
        btnConfig.getStyleClass().add("btn-secondary");
        SomUtil.anexarSomBotao(btnConfig);

        Button btnSair = new Button("Sair");
        btnSair.getStyleClass().add("btn-danger");
        SomUtil.anexarSomBotao(btnSair);

        header.getChildren().addAll(lblMarca, badgeV2, espacoHeader, btnConfig, btnSair);
        root.setTop(header);

        // --- Conteudo Central ---
        VBox centro = new VBox(24);
        centro.setAlignment(Pos.CENTER);
        centro.setPadding(new Insets(26, 36, 26, 36));

        // Bloco de boas-vindas com Avatar Circular
        HBox blocoUsuario = new HBox(18);
        blocoUsuario.getStyleClass().add("card");
        blocoUsuario.setAlignment(Pos.CENTER_LEFT);
        blocoUsuario.setMaxWidth(640);
        blocoUsuario.setPadding(new Insets(20, 26, 20, 26));

        StackPane avatarWrap = ModalConfiguracoes.criarAvatarCircular(
                usuarioAtual[0].getFotoPerfil(),
                usuarioAtual[0].getNomeExibicao(),
                82
        );

        VBox infoUsuario = new VBox(5);
        Label lblSaudacao = new Label("Olá, " + usuarioAtual[0].getNomeExibicao() + "!");
        lblSaudacao.getStyleClass().add("title-main");

        Label lblDetalhes = new Label(montarSubtituloUsuario(usuarioAtual[0]));
        lblDetalhes.getStyleClass().add("subtitle");

        HBox badgesLinha = new HBox(8);
        badgesLinha.setAlignment(Pos.CENTER_LEFT);
        Label badgePerfil = new Label(usuarioAtual[0].getPerfil());
        badgePerfil.getStyleClass().add("badge-accent");
        badgesLinha.getChildren().add(badgePerfil);

        if (usuarioAtual[0].isContaGoogleVinculada()) {
            Label badgeGoogle = new Label("Google conectado");
            badgeGoogle.getStyleClass().add("badge-status");
            badgesLinha.getChildren().add(badgeGoogle);
        }

        infoUsuario.getChildren().addAll(lblSaudacao, lblDetalhes, badgesLinha);
        blocoUsuario.getChildren().addAll(avatarWrap, infoUsuario);

        // Cards dos Aplicativos
        HBox cardsBox = new HBox(22);
        cardsBox.setAlignment(Pos.CENTER);
        cardsBox.setMaxWidth(640);

        VBox cardAgenda = criarCardModulo(
                "📇",
                "Agenda de Contatos",
                "Gerencie seus contatos privados, sincronizados com seu perfil e tema.",
                "Abrir Agenda",
                () -> abrirAgenda(usuarioAtual[0].getId())
        );

        VBox cardPokeIf = criarCardModulo(
                "🎮",
                "PokéIF (RPG 2D)",
                "Continue sua campanha no IF com salvamento automático no MySQL.",
                "Jogar PokéIF",
                () -> abrirPokeIf(usuarioAtual[0].getId())
        );

        HBox.setHgrow(cardAgenda, Priority.ALWAYS);
        HBox.setHgrow(cardPokeIf, Priority.ALWAYS);
        cardsBox.getChildren().addAll(cardAgenda, cardPokeIf);

        centro.getChildren().addAll(blocoUsuario, cardsBox);
        root.setCenter(centro);

        // --- Rodape ---
        Label lblRodape = new Label("Escolha um módulo para começar • Preferências sincronizadas em tempo real");
        lblRodape.getStyleClass().add("label-muted");
        HBox footer = new HBox(lblRodape);
        footer.getStyleClass().add("footer-bar");
        footer.setAlignment(Pos.CENTER);
        root.setBottom(footer);

        // --- Acoes ---
        Runnable atualizarCabecalhoUsuario = () -> {
            Usuario u = usuarioAtual[0];
            lblSaudacao.setText("Olá, " + u.getNomeExibicao() + "!");
            lblDetalhes.setText(montarSubtituloUsuario(u));
            ModalConfiguracoes.atualizarAvatarContainer(avatarWrap, u.getFotoPerfil(), u.getNomeExibicao(), 82);
        };

        btnConfig.setOnAction(e -> ModalConfiguracoes.mostrar(stage, usuarioAtual[0], atualizado -> {
            usuarioAtual[0] = atualizado;
            atualizarCabecalhoUsuario.run();
        }));

        btnSair.setOnAction(e -> {
            SomUtil.tocarAtencao();
            new Principal().start(stage);
        });

        // Ao voltar para a janela do Menu (ex.: depois de mudar tema/foto na Agenda), sincroniza tudo
        stage.focusedProperty().addListener((obs, estavaFocada, estaFocada) -> {
            if (estaFocada && stage.getScene() != null && stage.getScene().getRoot() == root) {
                TemaUtil.recarregarDoPreferences();
                int id = usuarioAtual[0].getId();
                if (id > 0) {
                    Thread sync = new Thread(() -> {
                        try {
                            Usuario atualizado = usuarioDAO.buscarPorId(id);
                            if (atualizado != null) {
                                TemaUtil.carregarPreferenciasDoBanco(id);
                                Platform.runLater(() -> {
                                    usuarioAtual[0] = atualizado;
                                    atualizarCabecalhoUsuario.run();
                                });
                            }
                        } catch (Exception ignored) {
                        }
                    }, "sdamk-menu-sync");
                    sync.setDaemon(true);
                    sync.start();
                }
            }
        });

        Scene scene = new Scene(root, 840, 640);
        TemaUtil.aplicarTema(scene);
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    private static VBox criarCardModulo(String icone, String titulo, String descricao, String textoBotao, Runnable acao) {
        VBox card = new VBox(12);
        card.getStyleClass().add("menu-card");
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(300);
        card.setMinHeight(240);

        Label lblIcone = new Label(icone);
        lblIcone.setStyle("-fx-font-size: 42px;");

        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("title-section");

        Label lblDesc = new Label(descricao);
        lblDesc.getStyleClass().add("subtitle");
        lblDesc.setWrapText(true);
        lblDesc.setAlignment(Pos.CENTER);
        lblDesc.setStyle("-fx-text-alignment: center;");

        Region espaco = new Region();
        VBox.setVgrow(espaco, Priority.ALWAYS);

        Button btnAbrir = new Button(textoBotao);
        btnAbrir.getStyleClass().add("btn-primary");
        btnAbrir.setMaxWidth(Double.MAX_VALUE);
        SomUtil.anexarSomBotao(btnAbrir);
        btnAbrir.setOnAction(e -> acao.run());

        card.setOnMouseClicked(e -> {
            if (e.getTarget() != btnAbrir) {
                SomUtil.tocarClique();
                acao.run();
            }
        });

        card.getChildren().addAll(lblIcone, lblTitulo, lblDesc, espaco, btnAbrir);
        return card;
    }

    private static String montarSubtituloUsuario(Usuario u) {
        StringBuilder sb = new StringBuilder("@").append(u.getLogin());
        if (u.getEmail() != null && !u.getEmail().isBlank()) {
            sb.append("  •  ").append(u.getEmail());
        }
        return sb.toString();
    }

    // =========================================================================
    // LANCAMENTO DOS MODULOS (02-AgendaContatos e 03-PokeIf)
    // =========================================================================

    private static void abrirAgenda(int usuarioId) {
        try {
            File pastaRaiz = obterPastaRaiz();
            File pastaAgenda = resolverPastaModulo(
                    pastaRaiz,
                    "02-AgendaContatos" + File.separator + "src" + File.separator + "AgendaContatos",
                    "modules" + File.separator + "02-AgendaContatos"
            );

            File targetClasses = new File(pastaAgenda, "target" + File.separator + "classes");
            File binAgenda = new File(pastaAgenda, "bin");
            File resourcesAgenda = new File(pastaAgenda, ".." + File.separator + ".." + File.separator + "resources");
            File resourcesLocal = new File(pastaAgenda, "resources");

            if (!targetClasses.exists() && !binAgenda.exists()) {
                mostrarAviso("Agenda não compilada",
                        "Pastas target/classes e bin não encontradas em:\n" + pastaAgenda.getAbsolutePath()
                                + "\n\nNo Eclipse, atualize/compile o projeto AgendaContatos e tente novamente.");
                return;
            }

            List<String> cp = new ArrayList<>();
            if (targetClasses.exists()) {
                cp.add(targetClasses.getAbsolutePath());
            }
            if (binAgenda.exists()) {
                cp.add(binAgenda.getAbsolutePath());
            }
            if (resourcesLocal.exists()) {
                cp.add(resourcesLocal.getAbsolutePath());
            }
            if (resourcesAgenda.exists()) {
                cp.add(resourcesAgenda.getCanonicalPath());
            }

            adicionarJarsPasta(new File(pastaAgenda, "lib"), cp);
            adicionarJarsDoClasspathAtual(cp, false);

            ProcessBuilder pb = new ProcessBuilder(
                    obterExecutavelJava(),
                    "-Dfile.encoding=UTF-8",
                    "-cp", String.join(File.pathSeparator, cp),
                    "br.edu.principal.Principal",
                    String.valueOf(usuarioId)
            );
            pb.directory(pastaAgenda);
            pb.inheritIO();
            pb.start();

            System.out.println("[MENU] Agenda de Contatos (JavaFX V2) iniciada para usuario_id=" + usuarioId);

        } catch (Exception ex) {
            ex.printStackTrace();
            SomUtil.tocarErro();
            mostrarAviso("Erro ao abrir Agenda", "Não foi possível iniciar a Agenda:\n" + ex.getMessage());
        }
    }

    private static void abrirPokeIf(int usuarioId) {
        try {
            File pastaRaiz = obterPastaRaiz();
            File pastaPokeIf = resolverPastaModulo(
                    pastaRaiz,
                    "03-PokeIf" + File.separator + "src" + File.separator + "PokeIf",
                    "modules" + File.separator + "03-PokeIf"
            );

            File binPokeIf = new File(pastaPokeIf, "bin");
            File targetClasses = new File(pastaPokeIf, "target" + File.separator + "classes");
            File resPokeIf = new File(pastaPokeIf, "res");

            if (!binPokeIf.exists() && !targetClasses.exists()) {
                mostrarAviso("PokéIF não compilado",
                        "Pasta bin não encontrada em:\n" + pastaPokeIf.getAbsolutePath()
                                + "\n\nAbra o projeto 03-PokeIf no Eclipse para compilar e tente novamente.");
                return;
            }

            List<String> cp = new ArrayList<>();
            if (binPokeIf.exists()) {
                cp.add(binPokeIf.getAbsolutePath());
            }
            if (targetClasses.exists()) {
                cp.add(targetClasses.getAbsolutePath());
            }
            if (resPokeIf.exists()) {
                cp.add(resPokeIf.getAbsolutePath());
            }

            adicionarJarsPasta(new File(pastaPokeIf, "lib"), cp);
            // Injeta automaticamente o mysql-connector-j (e dependencias necessarias) no classpath do jogo
            adicionarJarsDoClasspathAtual(cp, true);

            ProcessBuilder pb = new ProcessBuilder(
                    obterExecutavelJava(),
                    "-Dfile.encoding=UTF-8",
                    "-cp", String.join(File.pathSeparator, cp),
                    "Principal.Principal",
                    String.valueOf(usuarioId)
            );
            pb.directory(pastaPokeIf);
            pb.inheritIO();
            pb.start();

            System.out.println("[MENU] PokéIF iniciado para usuario_id=" + usuarioId);

        } catch (Exception ex) {
            ex.printStackTrace();
            SomUtil.tocarErro();
            mostrarAviso("Erro ao abrir PokéIF", "Não foi possível iniciar o jogo PokéIF:\n" + ex.getMessage());
        }
    }

    private static File obterPastaRaiz() {
        File dirAtual = new File(System.getProperty("user.dir"));

        // 1) Instalador jpackage: --app-content fica dentro da subpasta "app"
        File subApp = new File(dirAtual, "app");
        if (new File(subApp, "02-AgendaContatos").isDirectory()
                || new File(subApp, "03-PokeIf").isDirectory()) {
            return subApp;
        }

        // 2) Execucao portatil na mesma pasta dos modulos
        if (new File(dirAtual, "02-AgendaContatos").isDirectory()
                || new File(dirAtual, "03-PokeIf").isDirectory()) {
            return dirAtual;
        }

        // 3) Execucao no Eclipse dentro de 01-SistemaLogin
        File pai = dirAtual.getParentFile();
        return (pai != null) ? pai : dirAtual;
    }

    private static File resolverPastaModulo(File pastaRaiz, String caminhoDev, String caminhoDist) {
        File dev = new File(pastaRaiz, caminhoDev);
        if (dev.exists()) {
            return dev;
        }
        File dist = new File(pastaRaiz, caminhoDist);
        if (dist.exists()) {
            return dist;
        }
        return dev;
    }

    private static String obterExecutavelJava() {
        String javaHome = System.getProperty("java.home");
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        File executavel = new File(javaHome, "bin" + File.separator + (windows ? "java.exe" : "java"));
        return executavel.exists() ? executavel.getAbsolutePath() : "java";
    }

    private static void adicionarJarsPasta(File pastaLib, List<String> cp) {
        if (pastaLib == null || !pastaLib.isDirectory()) {
            return;
        }
        File[] arquivos = pastaLib.listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
        if (arquivos == null) {
            return;
        }
        for (File jar : arquivos) {
            String caminho = jar.getAbsolutePath();
            if (!cp.contains(caminho)) {
                cp.add(caminho);
            }
        }
    }

    private static void adicionarJarsDoClasspathAtual(List<String> cp, boolean somenteMysql) {
        String classpathAtual = System.getProperty("java.class.path", "");
        for (String entrada : classpathAtual.split(Pattern.quote(File.pathSeparator))) {
            String lower = entrada.toLowerCase();
            if (!lower.endsWith(".jar")) {
                continue;
            }
            if (somenteMysql && !lower.contains("mysql") && !lower.contains("protobuf")) {
                continue;
            }
            if (!cp.contains(entrada)) {
                cp.add(entrada);
            }
        }
    }

    private static void mostrarAviso(String titulo, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        TemaUtil.aplicarTema(alert.getDialogPane().getScene());
        Stage alertStage = (Stage) alert.getDialogPane().getScene().getWindow();
        TemaUtil.aplicarIcone(alertStage);
        alert.showAndWait();
    }
}