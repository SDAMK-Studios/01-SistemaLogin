package br.edu.util;

import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.prefs.Preferences;

import br.edu.conexao.Conexao;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Engine de 5 Temas CSS + Sincronizacao Bidirecional (MySQL + Preferences)
 * da SDAMK Studios (V2).
 *
 * Recursos:
 * - 5 temas: SDAMK, Claro, Escuro, Luna e Magma.
 * - Troca instantanea (hot-swap) em todas as janelas JavaFX abertas.
 * - Persistencia local em Preferences (compartilhada com a 02-AgendaContatos).
 * - Sincronizacao com a tabela usuarios (tema_preferido, sons_ativos, volume_sons).
 * - Aplicacao padronizada do icone oficial iconeSDAMK.jpg em qualquer Stage.
 */
public final class TemaUtil {

    public enum Tema {
        SDAMK("SDAMK", "SDAMK", "Roxo royal, lavanda e dourado",
                "/themes/tema-sdamk.css", "#251542", "#8B5CF6", "#F5C542"),
        CLARO("CLARO", "Claro", "Branco limpo e cinza gelo",
                "/themes/tema-claro.css", "#F2F5FA", "#6D28D9", "#FFFFFF"),
        ESCURO("ESCURO", "Escuro", "Grafite e preto fosco moderno",
                "/themes/tema-escuro.css", "#151821", "#6366F1", "#38BDF8"),
        LUNA("LUNA", "Luna", "Azul-indigo noturno, lilas e prata",
                "/themes/tema-luna.css", "#192040", "#7C9CFF", "#D8B4FE"),
        MAGMA("MAGMA", "Magma", "Tons quentes ambar e dourado",
                "/themes/tema-magma.css", "#2A190D", "#F59E0B", "#FDE047");

        private final String codigo;
        private final String nomeExibicao;
        private final String descricao;
        private final String cssPath;
        private final String corPreviewFundo;
        private final String corPreviewPrimaria;
        private final String corPreviewAcento;

        Tema(String codigo, String nomeExibicao, String descricao, String cssPath,
             String corPreviewFundo, String corPreviewPrimaria, String corPreviewAcento) {
            this.codigo = codigo;
            this.nomeExibicao = nomeExibicao;
            this.descricao = descricao;
            this.cssPath = cssPath;
            this.corPreviewFundo = corPreviewFundo;
            this.corPreviewPrimaria = corPreviewPrimaria;
            this.corPreviewAcento = corPreviewAcento;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getNomeExibicao() {
            return nomeExibicao;
        }

        public String getDescricao() {
            return descricao;
        }

        public String getCssPath() {
            return cssPath;
        }

        public String getCorPreviewFundo() {
            return corPreviewFundo;
        }

        public String getCorPreviewPrimaria() {
            return corPreviewPrimaria;
        }

        public String getCorPreviewAcento() {
            return corPreviewAcento;
        }

        public static Tema fromCodigo(String valor) {
            if (valor == null || valor.isBlank()) {
                return SDAMK;
            }
            String normalizado = valor.trim().toUpperCase();
            for (Tema t : values()) {
                if (t.codigo.equals(normalizado) || t.nomeExibicao.equalsIgnoreCase(normalizado)) {
                    return t;
                }
            }
            return SDAMK;
        }
    }

    private static final String BASE_CSS_PATH = "/themes/base.css";
    private static final String ICONE_SDAMK_PATH = "/icons/iconeSDAMK.jpg";

    // No compartilhado entre 01-SistemaLogin e 02-AgendaContatos
    private static final String PREFS_NODE = "br/edu/sdamk/studios/v2";
    private static final String KEY_TEMA_PREFERIDO = "tema_preferido";

    private static final Preferences PREFS = Preferences.userRoot().node(PREFS_NODE);
    private static final List<WeakReference<Scene>> CENAS_ATIVAS = new CopyOnWriteArrayList<>();

    private static volatile Tema temaAtual = Tema.fromCodigo(PREFS.get(KEY_TEMA_PREFERIDO, Tema.SDAMK.getCodigo()));
    private static volatile Image cacheIconeSdamk;

    private TemaUtil() {
    }

    public static Tema getTemaAtual() {
        return temaAtual;
    }

    /**
     * Aplica o tema ativo em uma Scene e a registra para receber trocas ao vivo.
     */
    public static void aplicarTema(Scene scene) {
        if (scene == null) {
            return;
        }
        registrarCena(scene);
        aplicarFolhasDeEstilo(scene, temaAtual);
    }

    /**
     * Troca o tema globalmente, atualiza todas as janelas abertas e salva no Preferences.
     * Se usuarioId for informado (> 0), tambem sincroniza com o MySQL.
     */
    public static void definirTema(Tema novoTema, Integer usuarioId) {
        if (novoTema == null) {
            novoTema = Tema.SDAMK;
        }
        temaAtual = novoTema;
        PREFS.put(KEY_TEMA_PREFERIDO, novoTema.getCodigo());
        atualizarTodasAsCenas();

        if (usuarioId != null && usuarioId > 0) {
            salvarPreferenciasNoBanco(usuarioId);
        }
    }

    public static void definirTema(Tema novoTema) {
        definirTema(novoTema, null);
    }

    public static void definirTemaPorCodigo(String codigoTema, Integer usuarioId) {
        definirTema(Tema.fromCodigo(codigoTema), usuarioId);
    }

    /**
     * Recarrega tema e sons do Preferences local e reaplica em todas as janelas abertas.
     * Ideal para chamar quando o Menu recupera foco apos alterar preferencias na Agenda.
     */
    public static void recarregarDoPreferences() {
        Tema temaSalvo = Tema.fromCodigo(PREFS.get(KEY_TEMA_PREFERIDO, Tema.SDAMK.getCodigo()));
        SomUtil.recarregarDoPreferences();
        if (temaSalvo != temaAtual) {
            temaAtual = temaSalvo;
            atualizarTodasAsCenas();
        }
    }

    /**
     * Carrega tema_preferido, sons_ativos e volume_sons do usuario no MySQL,
     * sincroniza com Preferences local e atualiza todas as cenas abertas.
     */
    public static void carregarPreferenciasDoBanco(int usuarioId) {
        if (usuarioId <= 0) {
            return;
        }

        String sql = "SELECT tema_preferido, sons_ativos, volume_sons FROM usuarios WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String temaDb = rs.getString("tema_preferido");
                    boolean sonsDb = rs.getObject("sons_ativos") != null ? rs.getBoolean("sons_ativos") : true;
                    double volDb = rs.getObject("volume_sons") != null ? rs.getDouble("volume_sons") : 0.75;

                    Tema novoTema = Tema.fromCodigo(temaDb);
                    temaAtual = novoTema;
                    PREFS.put(KEY_TEMA_PREFERIDO, novoTema.getCodigo());

                    SomUtil.aplicarConfiguracao(sonsDb, volDb, true);
                    atualizarTodasAsCenas();

                    System.out.println("[TEMA] Preferencias sincronizadas do MySQL (usuarioId=" + usuarioId
                            + "): tema=" + novoTema.getCodigo()
                            + ", sons=" + sonsDb
                            + ", volume=" + SomUtil.getVolumePercentual() + "%");
                }
            }
        } catch (SQLException e) {
            System.err.println("[TEMA] Aviso ao carregar preferencias do MySQL: " + e.getMessage());
        }
    }

    /**
     * Persiste tema_preferido, sons_ativos e volume_sons atuais na tabela usuarios do MySQL.
     */
    public static boolean salvarPreferenciasNoBanco(int usuarioId) {
        if (usuarioId <= 0) {
            return false;
        }

        String sql = "UPDATE usuarios SET tema_preferido = ?, sons_ativos = ?, volume_sons = ? WHERE id = ?";

        try (Connection conn = Conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, temaAtual.getCodigo());
            stmt.setBoolean(2, SomUtil.isSonsAtivos());
            stmt.setDouble(3, SomUtil.getVolume());
            stmt.setInt(4, usuarioId);

            int linhas = stmt.executeUpdate();
            return linhas > 0;
        } catch (SQLException e) {
            System.err.println("[TEMA] Aviso ao salvar preferencias no MySQL: " + e.getMessage());
            return false;
        }
    }

    /**
     * Aplica o icone oficial iconeSDAMK.jpg na barra de titulo e barra de tarefas do Stage.
     */
    public static void aplicarIcone(Stage stage) {
        if (stage == null) {
            return;
        }
        Image icone = carregarIconeSdamk();
        if (icone != null) {
            stage.getIcons().setAll(icone);
        }
    }

    /**
     * Carrega (com cache) a imagem oficial da logo SDAMK (iconeSDAMK.jpg).
     */
    public static Image carregarIconeSdamk() {
        if (cacheIconeSdamk != null) {
            return cacheIconeSdamk;
        }

        try (InputStream is = TemaUtil.class.getResourceAsStream(ICONE_SDAMK_PATH)) {
            if (is != null) {
                cacheIconeSdamk = new Image(is);
                return cacheIconeSdamk;
            }
        } catch (Exception e) {
            System.err.println("[TEMA] Aviso ao carregar icone do classpath: " + e.getMessage());
        }

        // Fallback para execucao fora do pacote Maven
        Path[] candidatos = new Path[] {
            Paths.get("src", "main", "resources", "icons", "iconeSDAMK.jpg"),
            Paths.get("resources", "icons", "iconeSDAMK.jpg"),
            Paths.get("..", "resources", "icons", "iconeSDAMK.jpg")
        };

        for (Path p : candidatos) {
            if (Files.isRegularFile(p)) {
                cacheIconeSdamk = new Image(p.toUri().toString());
                return cacheIconeSdamk;
            }
        }

        System.err.println("[TEMA] Aviso: iconeSDAMK.jpg nao encontrado em " + ICONE_SDAMK_PATH);
        return null;
    }

    private static void registrarCena(Scene scene) {
        limparCenasColetadas();
        for (WeakReference<Scene> ref : CENAS_ATIVAS) {
            if (ref.get() == scene) {
                return;
            }
        }
        CENAS_ATIVAS.add(new WeakReference<>(scene));
    }

    private static void limparCenasColetadas() {
        Iterator<WeakReference<Scene>> it = CENAS_ATIVAS.iterator();
        while (it.hasNext()) {
            WeakReference<Scene> ref = it.next();
            if (ref.get() == null) {
                CENAS_ATIVAS.remove(ref);
            }
        }
    }

    private static void atualizarTodasAsCenas() {
        Runnable acao = () -> {
            limparCenasColetadas();
            for (WeakReference<Scene> ref : CENAS_ATIVAS) {
                Scene s = ref.get();
                if (s != null) {
                    aplicarFolhasDeEstilo(s, temaAtual);
                }
            }
        };

        if (Platform.isFxApplicationThread()) {
            acao.run();
        } else {
            try {
                Platform.runLater(acao);
            } catch (IllegalStateException ignored) {
                // Toolkit JavaFX ainda nao inicializado
            }
        }
    }

    private static void aplicarFolhasDeEstilo(Scene scene, Tema tema) {
        String baseUrl = resolverUrlCss(BASE_CSS_PATH);
        String temaUrl = resolverUrlCss(tema.getCssPath());

        scene.getStylesheets().removeIf(css ->
                css.contains("/themes/base.css") || css.contains("/themes/tema-"));

        if (baseUrl != null) {
            scene.getStylesheets().add(baseUrl);
        }
        if (temaUrl != null) {
            scene.getStylesheets().add(temaUrl);
        }
    }

    private static String resolverUrlCss(String caminhoClasspath) {
        URL url = TemaUtil.class.getResource(caminhoClasspath);
        if (url != null) {
            return url.toExternalForm();
        }

        String relativo = caminhoClasspath.startsWith("/") ? caminhoClasspath.substring(1) : caminhoClasspath;
        Path[] candidatos = new Path[] {
            Paths.get("src", "main", "resources", relativo),
            Paths.get("resources", relativo),
            Paths.get("..", "resources", relativo)
        };

        for (Path p : candidatos) {
            if (Files.isRegularFile(p)) {
                return p.toUri().toString();
            }
        }

        System.err.println("[TEMA] Arquivo CSS nao encontrado: " + caminhoClasspath);
        return null;
    }
}