package br.edu.principal;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import br.edu.dao.UsuarioDAO;
import br.edu.util.ImagemUtil;
import br.edu.util.SomUtil;
import br.edu.util.TemaUtil;
import br.edu.util.TemaUtil.Tema;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Modal unificado de Configuracoes, Aparencia (5 Temas), Audio & Perfil (V2).
 * Pode ser aberto tanto na Tela de Login (usuario == null) quanto na TelaMenu (usuario != null).
 */
public final class ModalConfiguracoes {

    private ModalConfiguracoes() {
    }

    public static void mostrar(Window owner, Usuario usuarioLogado, Consumer<Usuario> aoAtualizarUsuario) {
        Stage modal = new Stage();
        modal.setTitle("Configurações e Aparência - SDAMK Studios");
        if (owner != null) {
            modal.initOwner(owner);
        }
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setResizable(false);
        TemaUtil.aplicarIcone(modal);

        Integer usuarioId = (usuarioLogado != null && usuarioLogado.getId() > 0) ? usuarioLogado.getId() : null;

        VBox raiz = new VBox(16);
        raiz.getStyleClass().add("app-root");
        raiz.setPadding(new Insets(20));

        // --- Cabecalho ---
        HBox topo = new HBox(12);
        topo.setAlignment(Pos.CENTER_LEFT);

        VBox titulos = new VBox(3);
        Label lblTitulo = new Label("Configurações & Aparência");
        lblTitulo.getStyleClass().add("title-main");
        Label lblSub = new Label("Personalize o visual, os efeitos sonoros e seu perfil");
        lblSub.getStyleClass().add("subtitle");
        titulos.getChildren().addAll(lblTitulo, lblSub);

        Region espacoTopo = new Region();
        HBox.setHgrow(espacoTopo, Priority.ALWAYS);

        Label badgeTema = new Label("Tema: " + TemaUtil.getTemaAtual().getNomeExibicao());
        badgeTema.getStyleClass().add("badge-accent");

        topo.getChildren().addAll(titulos, espacoTopo, badgeTema);

        // --- Secao 1: 5 Temas ---
        VBox secaoTemas = criarSecaoTemas(usuarioId, badgeTema);

        // --- Secao 2: Audio e Sons ---
        VBox secaoAudio = criarSecaoAudio(usuarioId);

        // --- Secao 3: Perfil do Usuario ---
        VBox secaoPerfil = criarSecaoPerfil(modal, usuarioLogado, aoAtualizarUsuario);

        VBox corpoScroll = new VBox(14);
        corpoScroll.getChildren().addAll(secaoTemas, secaoAudio, secaoPerfil);

        ScrollPane scroll = new ScrollPane(corpoScroll);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // --- Rodape ---
        HBox rodape = new HBox(10);
        rodape.setAlignment(Pos.CENTER_RIGHT);

        Button btnFechar = new Button("Concluir");
        btnFechar.getStyleClass().add("btn-primary");
        SomUtil.anexarSomBotao(btnFechar);
        btnFechar.setOnAction(e -> modal.close());

        rodape.getChildren().add(btnFechar);

        raiz.getChildren().addAll(topo, scroll, rodape);

        double altura = (usuarioLogado != null) ? 640 : 515;
        Scene scene = new Scene(raiz, 600, altura);
        TemaUtil.aplicarTema(scene);

        modal.setScene(scene);
        modal.showAndWait();
    }

    private static VBox criarSecaoTemas(Integer usuarioId, Label badgeTema) {
        VBox box = new VBox(12);
        box.getStyleClass().add("settings-section");

        Label titulo = new Label("🎨  Tema Visual (5 Temas)");
        titulo.getStyleClass().add("title-section");

        Label desc = new Label("A escolha é aplicada na hora e sincronizada entre Login, Menu e Agenda.");
        desc.getStyleClass().add("label-muted");

        FlowPane gradeTemas = new FlowPane(10, 10);
        Map<Tema, VBox> mapaCards = new LinkedHashMap<>();

        for (Tema tema : Tema.values()) {
            VBox card = new VBox(6);
            card.setPrefWidth(166);
            card.getStyleClass().add("theme-card");
            if (tema == TemaUtil.getTemaAtual()) {
                card.getStyleClass().add("theme-card-selected");
            }

            HBox bolinhas = new HBox(6);
            bolinhas.setAlignment(Pos.CENTER_LEFT);
            bolinhas.getChildren().addAll(
                    criarAmostraCor(tema.getCorPreviewFundo()),
                    criarAmostraCor(tema.getCorPreviewPrimaria()),
                    criarAmostraCor(tema.getCorPreviewAcento())
            );

            Label lblNome = new Label(tema.getNomeExibicao());
            lblNome.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px;");

            Label lblDesc = new Label(tema.getDescricao());
            lblDesc.getStyleClass().add("label-muted");
            lblDesc.setWrapText(true);

            card.getChildren().addAll(bolinhas, lblNome, lblDesc);
            mapaCards.put(tema, card);

            card.setOnMouseClicked(e -> {
                SomUtil.tocarClique();
                TemaUtil.definirTema(tema, usuarioId);
                badgeTema.setText("Tema: " + tema.getNomeExibicao());
                atualizarSelecaoTema(mapaCards, tema);
            });

            gradeTemas.getChildren().add(card);
        }

        box.getChildren().addAll(titulo, desc, gradeTemas);
        return box;
    }

    private static Circle criarAmostraCor(String hex) {
        Circle c = new Circle(8);
        c.setFill(Color.web(hex));
        c.setStroke(Color.rgb(255, 255, 255, 0.35));
        c.setStrokeWidth(1.2);
        return c;
    }

    private static void atualizarSelecaoTema(Map<Tema, VBox> mapaCards, Tema temaAtivo) {
        for (Map.Entry<Tema, VBox> entry : mapaCards.entrySet()) {
            VBox card = entry.getValue();
            card.getStyleClass().remove("theme-card-selected");
            if (entry.getKey() == temaAtivo) {
                card.getStyleClass().add("theme-card-selected");
            }
        }
    }

    private static VBox criarSecaoAudio(Integer usuarioId) {
        VBox box = new VBox(12);
        box.getStyleClass().add("settings-section");

        Label titulo = new Label("🔊  Áudio & Efeitos Sonoros");
        titulo.getStyleClass().add("title-section");

        HBox linhaVolume = new HBox(12);
        linhaVolume.setAlignment(Pos.CENTER_LEFT);

        Label lblVolTexto = new Label("Volume:");
        lblVolTexto.getStyleClass().add("label-field");

        Slider sliderVolume = new Slider(0, 100, SomUtil.getVolumePercentual());
        sliderVolume.setPrefWidth(290);
        sliderVolume.setDisable(SomUtil.isSilenciado());
        HBox.setHgrow(sliderVolume, Priority.ALWAYS);

        Label lblPercentual = new Label(SomUtil.getVolumePercentual() + "%");
        lblPercentual.setMinWidth(44);
        lblPercentual.setAlignment(Pos.CENTER_RIGHT);
        lblPercentual.setStyle("-fx-font-weight: bold;");

        linhaVolume.getChildren().addAll(lblVolTexto, sliderVolume, lblPercentual);

        HBox linhaControles = new HBox(10);
        linhaControles.setAlignment(Pos.CENTER_LEFT);

        ToggleButton btnMudo = new ToggleButton(SomUtil.isSilenciado() ? "🔇  Sons Silenciados" : "🔈  Silenciar Sons");
        btnMudo.setSelected(SomUtil.isSilenciado());

        Button btnTestar = new Button("▶  Testar Som");
        btnTestar.getStyleClass().add("btn-secondary");

        Label lblFeedbackSom = new Label();
        lblFeedbackSom.getStyleClass().add("label-muted");

        sliderVolume.valueProperty().addListener((obs, oldVal, newVal) -> {
            int pct = (int) Math.round(newVal.doubleValue());
            lblPercentual.setText(pct + "%");
            SomUtil.aplicarConfiguracao(!btnMudo.isSelected(), pct / 100.0, true);
        });

        sliderVolume.setOnMouseReleased(e -> {
            double vol = sliderVolume.getValue() / 100.0;
            SomUtil.definirESincronizar(!btnMudo.isSelected(), vol, usuarioId);
            if (!btnMudo.isSelected()) {
                SomUtil.tocarClique();
            }
        });

        btnMudo.setOnAction(e -> {
            boolean silenciado = btnMudo.isSelected();
            btnMudo.setText(silenciado ? "🔇  Sons Silenciados" : "🔈  Silenciar Sons");
            sliderVolume.setDisable(silenciado);
            SomUtil.definirESincronizar(!silenciado, sliderVolume.getValue() / 100.0, usuarioId);
            if (!silenciado) {
                SomUtil.tocarClique();
                lblFeedbackSom.setText("Sons reativados.");
            } else {
                lblFeedbackSom.setText("Áudio silenciado.");
            }
        });

        btnTestar.setOnAction(e -> {
            if (SomUtil.tocarTeste()) {
                lblFeedbackSom.setText("Volume atual: " + SomUtil.getVolumePercentual() + "%");
            } else {
                lblFeedbackSom.setText("Desative o modo silencioso para testar.");
            }
        });

        linhaControles.getChildren().addAll(btnMudo, btnTestar, lblFeedbackSom);
        box.getChildren().addAll(titulo, linhaVolume, linhaControles);
        return box;
    }

    private static VBox criarSecaoPerfil(Stage modal, Usuario usuarioLogado, Consumer<Usuario> aoAtualizarUsuario) {
        VBox box = new VBox(12);
        box.getStyleClass().add("settings-section");

        Label titulo = new Label("👤  Perfil do Usuário");
        titulo.getStyleClass().add("title-section");

        if (usuarioLogado == null || usuarioLogado.getId() <= 0) {
            Label aviso = new Label("Faça login para editar seu Nome de Exibição e enviar sua Foto de Perfil (256×256px).");
            aviso.getStyleClass().add("label-muted");
            aviso.setWrapText(true);
            box.getChildren().addAll(titulo, aviso);
            return box;
        }

        final byte[][] fotoPendente = new byte[][] { usuarioLogado.getFotoPerfil() };
        final boolean[] fotoAlterada = new boolean[] { false };

        HBox conteudoPerfil = new HBox(16);
        conteudoPerfil.setAlignment(Pos.CENTER_LEFT);

        // Avatar preview circular
        StackPane containerAvatar = criarAvatarCircular(usuarioLogado.getFotoPerfil(), usuarioLogado.getNomeExibicao(), 76);

        VBox colunaDados = new VBox(8);
        HBox.setHgrow(colunaDados, Priority.ALWAYS);

        Label lblNome = new Label("Nome de Exibição");
        lblNome.getStyleClass().add("label-field");

        TextField txtNome = new TextField(usuarioLogado.getNomeExibicao());
        txtNome.setPromptText("Como você quer ser chamado no Menu e na Agenda");
        SomUtil.anexarSomDigitacao(txtNome);

        HBox botoesFoto = new HBox(8);
        botoesFoto.setAlignment(Pos.CENTER_LEFT);

        Button btnEscolherFoto = new Button("📷  Alterar Foto");
        btnEscolherFoto.getStyleClass().add("btn-secondary");
        SomUtil.anexarSomBotao(btnEscolherFoto);

        Button btnRemoverFoto = new Button("Remover");
        btnRemoverFoto.getStyleClass().add("btn-ghost");
        btnRemoverFoto.setDisable(!usuarioLogado.temFotoPerfil());
        SomUtil.anexarSomBotao(btnRemoverFoto);

        Button btnSalvarPerfil = new Button("Salvar Perfil");
        btnSalvarPerfil.getStyleClass().add("btn-primary");
        SomUtil.anexarSomBotao(btnSalvarPerfil);

        Label lblStatusPerfil = new Label();
        lblStatusPerfil.setWrapText(true);

        btnEscolherFoto.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Escolher Foto de Perfil");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Imagens (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg")
            );
            File arquivo = chooser.showOpenDialog(modal);
            if (arquivo != null) {
                try {
                    byte[] processada = ImagemUtil.processarArquivoAvatar(arquivo);
                    fotoPendente[0] = processada;
                    fotoAlterada[0] = true;
                    atualizarAvatarContainer(containerAvatar, processada, txtNome.getText(), 76);
                    btnRemoverFoto.setDisable(false);
                    lblStatusPerfil.getStyleClass().setAll("mensagem-info");
                    lblStatusPerfil.setText("Foto pronta (256×256px). Clique em 'Salvar Perfil' para gravar.");
                } catch (Exception ex) {
                    SomUtil.tocarErro();
                    lblStatusPerfil.getStyleClass().setAll("mensagem-erro");
                    lblStatusPerfil.setText("Erro ao ler imagem: " + ex.getMessage());
                }
            }
        });

        btnRemoverFoto.setOnAction(e -> {
            SomUtil.tocarAtencao();
            fotoPendente[0] = null;
            fotoAlterada[0] = true;
            atualizarAvatarContainer(containerAvatar, null, txtNome.getText(), 76);
            btnRemoverFoto.setDisable(true);
            lblStatusPerfil.getStyleClass().setAll("mensagem-info");
            lblStatusPerfil.setText("Foto removida. Clique em 'Salvar Perfil' para confirmar.");
        });

        btnSalvarPerfil.setOnAction(e -> {
            String novoNome = txtNome.getText() == null ? "" : txtNome.getText().trim();
            if (novoNome.length() < 2) {
                SomUtil.tocarErro();
                lblStatusPerfil.getStyleClass().setAll("mensagem-erro");
                lblStatusPerfil.setText("O nome de exibição precisa ter pelo menos 2 caracteres.");
                return;
            }

            btnSalvarPerfil.setDisable(true);
            lblStatusPerfil.getStyleClass().setAll("mensagem-info");
            lblStatusPerfil.setText("Salvando perfil no MySQL...");

            Thread worker = new Thread(() -> {
                try {
                    UsuarioDAO dao = new UsuarioDAO();
                    boolean ok = dao.atualizarPerfil(
                            usuarioLogado.getId(),
                            novoNome,
                            fotoPendente[0],
                            fotoAlterada[0]
                    );

                    Platform.runLater(() -> {
                        btnSalvarPerfil.setDisable(false);
                        if (ok) {
                            usuarioLogado.setNomeExibicao(novoNome);
                            if (fotoAlterada[0]) {
                                usuarioLogado.setFotoPerfil(fotoPendente[0]);
                                fotoAlterada[0] = false;
                            }
                            lblStatusPerfil.getStyleClass().setAll("mensagem-sucesso");
                            lblStatusPerfil.setText("Perfil atualizado com sucesso!");
                            if (aoAtualizarUsuario != null) {
                                aoAtualizarUsuario.accept(usuarioLogado);
                            }
                        } else {
                            SomUtil.tocarErro();
                            lblStatusPerfil.getStyleClass().setAll("mensagem-erro");
                            lblStatusPerfil.setText("Não foi possível atualizar o perfil.");
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        btnSalvarPerfil.setDisable(false);
                        SomUtil.tocarErro();
                        lblStatusPerfil.getStyleClass().setAll("mensagem-erro");
                        lblStatusPerfil.setText(ex.getMessage());
                    });
                }
            }, "sdamk-salvar-perfil");
            worker.setDaemon(true);
            worker.start();
        });

        botoesFoto.getChildren().addAll(btnEscolherFoto, btnRemoverFoto, btnSalvarPerfil);
        colunaDados.getChildren().addAll(lblNome, txtNome, botoesFoto, lblStatusPerfil);

        conteudoPerfil.getChildren().addAll(containerAvatar, colunaDados);
        box.getChildren().addAll(titulo, conteudoPerfil);
        return box;
    }

    /**
     * Cria um avatar circular reutilizavel com foto do banco ou iniciais do usuario.
     */
    public static StackPane criarAvatarCircular(byte[] fotoBytes, String nomeExibicao, double tamanho) {
        StackPane container = new StackPane();
        container.setMinSize(tamanho, tamanho);
        container.setPrefSize(tamanho, tamanho);
        container.setMaxSize(tamanho, tamanho);
        container.getStyleClass().add("avatar-ring");
        atualizarAvatarContainer(container, fotoBytes, nomeExibicao, tamanho);
        return container;
    }

    public static void atualizarAvatarContainer(StackPane container, byte[] fotoBytes, String nomeExibicao, double tamanho) {
        container.getChildren().clear();
        double interno = tamanho - 6;

        Image img = ImagemUtil.bytesParaFxImage(fotoBytes);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(interno);
            iv.setFitHeight(interno);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);
            iv.setClip(new Circle(interno / 2.0, interno / 2.0, interno / 2.0));
            container.getChildren().add(iv);
        } else {
            Label lblIniciais = new Label(extrairIniciais(nomeExibicao));
            lblIniciais.setStyle("-fx-font-size: " + Math.round(tamanho * 0.34) + "px; -fx-font-weight: bold;");
            container.getChildren().add(lblIniciais);
        }
    }

    private static String extrairIniciais(String nome) {
        if (nome == null || nome.isBlank()) {
            return "SD";
        }
        String[] partes = nome.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase();
    }
}