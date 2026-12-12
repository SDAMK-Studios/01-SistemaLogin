package br.edu.util;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Map;
import java.util.prefs.Preferences;

import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.media.AudioClip;

/**
 * Motor de efeitos sonoros MP3 da SDAMK Studios (V2).
 *
 * Usa javafx.scene.media.AudioClip em cache de memoria para reproducao instantanea
 * sem travamentos, respeitando o volume (0.0 a 1.0) e a opcao de silenciar (mudo),
 * com persistencia sincronizada via Preferences + MySQL (via TemaUtil).
 */
public final class SomUtil {

    public enum Efeito {
        CLIQUE("/sounds/clique.mp3", 1.00),
        DIGITACAO("/sounds/cliquealternativo.mp3", 0.35),
        ATENCAO("/sounds/atencao.mp3", 0.90),
        ERRO("/sounds/erro.mp3", 0.95);

        private final String recurso;
        private final double multiplicadorVolume;

        Efeito(String recurso, double multiplicadorVolume) {
            this.recurso = recurso;
            this.multiplicadorVolume = multiplicadorVolume;
        }

        public String getRecurso() {
            return recurso;
        }

        public double getMultiplicadorVolume() {
            return multiplicadorVolume;
        }
    }

    // No compartilhado entre 01-SistemaLogin e 02-AgendaContatos
    private static final String PREFS_NODE = "br/edu/sdamk/studios/v2";
    private static final String KEY_SONS_ATIVOS = "sons_ativos";
    private static final String KEY_VOLUME_SONS = "volume_sons";

    private static final long DEBOUNCE_DIGITACAO_MS = 35L;

    private static final Preferences PREFS = Preferences.userRoot().node(PREFS_NODE);
    private static final Map<Efeito, AudioClip> CACHE = new EnumMap<>(Efeito.class);

    private static volatile boolean sonsAtivos = PREFS.getBoolean(KEY_SONS_ATIVOS, true);
    private static volatile double volume = limitarVolume(PREFS.getDouble(KEY_VOLUME_SONS, 0.75));
    private static volatile long ultimoSomDigitacaoMs = 0L;
    private static volatile boolean audioIndisponivelLogado = false;

    private SomUtil() {
    }

    /**
     * Pre-carrega os 4 arquivos MP3 na memoria para evitar atraso no primeiro clique.
     */
    public static void preCarregar() {
        for (Efeito efeito : Efeito.values()) {
            obterClip(efeito);
        }
    }

    /**
     * Recarrega configuracoes de som das preferencias locais (util ao voltar da Agenda).
     */
    public static void recarregarDoPreferences() {
        sonsAtivos = PREFS.getBoolean(KEY_SONS_ATIVOS, true);
        volume = limitarVolume(PREFS.getDouble(KEY_VOLUME_SONS, 0.75));
    }

    public static boolean isSonsAtivos() {
        return sonsAtivos;
    }

    public static boolean isSilenciado() {
        return !sonsAtivos;
    }

    public static double getVolume() {
        return volume;
    }

    public static int getVolumePercentual() {
        return (int) Math.round(volume * 100.0);
    }

    /**
     * Atualiza configuracoes em memoria e salva no Preferences local.
     */
    public static void aplicarConfiguracao(boolean ativo, double novoVolume, boolean salvarLocal) {
        sonsAtivos = ativo;
        volume = limitarVolume(novoVolume);
        if (salvarLocal) {
            PREFS.putBoolean(KEY_SONS_ATIVOS, sonsAtivos);
            PREFS.putDouble(KEY_VOLUME_SONS, volume);
        }
    }

    public static void setSonsAtivos(boolean ativo) {
        aplicarConfiguracao(ativo, volume, true);
    }

    public static void setVolume(double novoVolume) {
        aplicarConfiguracao(sonsAtivos, novoVolume, true);
    }

    /**
     * Atalho para atualizar som + sincronizar imediatamente no MySQL quando ha usuario logado.
     */
    public static void definirESincronizar(boolean ativo, double novoVolume, Integer usuarioId) {
        aplicarConfiguracao(ativo, novoVolume, true);
        if (usuarioId != null && usuarioId > 0) {
            TemaUtil.salvarPreferenciasNoBanco(usuarioId);
        }
    }

    public static void tocarClique() {
        tocar(Efeito.CLIQUE);
    }

    public static void tocarDigitacao() {
        if (!sonsAtivos || volume <= 0.001) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (agora - ultimoSomDigitacaoMs < DEBOUNCE_DIGITACAO_MS) {
            return;
        }
        ultimoSomDigitacaoMs = agora;
        tocar(Efeito.DIGITACAO);
    }

    public static void tocarAtencao() {
        tocar(Efeito.ATENCAO);
    }

    public static void tocarErro() {
        tocar(Efeito.ERRO);
    }

    /**
     * Reproduz um som de teste (clique.mp3) respeitando o volume atual.
     * Retorna false se os sons estiverem silenciados.
     */
    public static boolean tocarTeste() {
        if (!sonsAtivos) {
            return false;
        }
        tocar(Efeito.CLIQUE);
        return true;
    }

    public static void tocar(Efeito efeito) {
        if (efeito == null || !sonsAtivos || volume <= 0.001) {
            return;
        }
        try {
            AudioClip clip = obterClip(efeito);
            if (clip != null) {
                double volEfetivo = limitarVolume(volume * efeito.getMultiplicadorVolume());
                clip.play(volEfetivo);
            }
        } catch (Exception e) {
            if (!audioIndisponivelLogado) {
                audioIndisponivelLogado = true;
                System.err.println("[SOM] Aviso: nao foi possivel reproduzir audio: " + e.getMessage());
            }
        }
    }

    /**
     * Anexa som suave de digitacao a qualquer TextField, PasswordField ou TextArea.
     */
    public static void anexarSomDigitacao(TextInputControl campo) {
        if (campo == null) {
            return;
        }
        campo.addEventFilter(KeyEvent.KEY_TYPED, event -> {
            String ch = event.getCharacter();
            if (ch != null && !ch.isEmpty() && ch.charAt(0) >= 32) {
                tocarDigitacao();
            }
        });
    }

    /**
     * Anexa som de clique a qualquer Button, ToggleButton ou CheckBox sem sobrescrever setOnAction.
     */
    public static void anexarSomBotao(ButtonBase botao) {
        if (botao == null) {
            return;
        }
        botao.addEventFilter(ActionEvent.ACTION, event -> tocarClique());
    }

    private static synchronized AudioClip obterClip(Efeito efeito) {
        if (CACHE.containsKey(efeito)) {
            return CACHE.get(efeito);
        }

        try {
            String mediaUrl = resolverUrlRecurso(efeito.getRecurso());
            if (mediaUrl == null) {
                System.err.println("[SOM] Arquivo de som nao encontrado: " + efeito.getRecurso());
                CACHE.put(efeito, null);
                return null;
            }
            AudioClip clip = new AudioClip(mediaUrl);
            CACHE.put(efeito, clip);
            return clip;
        } catch (Throwable t) {
            if (!audioIndisponivelLogado) {
                audioIndisponivelLogado = true;
                System.err.println("[SOM] Aviso ao carregar " + efeito.getRecurso() + ": " + t.getMessage());
            }
            CACHE.put(efeito, null);
            return null;
        }
    }

    private static String resolverUrlRecurso(String caminhoClasspath) {
        URL url = SomUtil.class.getResource(caminhoClasspath);
        if (url != null) {
            return url.toExternalForm();
        }

        // Fallback para execucao direta fora do empacotamento Maven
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
        return null;
    }

    private static double limitarVolume(double v) {
        if (Double.isNaN(v) || v < 0.0) {
            return 0.0;
        }
        if (v > 1.0) {
            return 1.0;
        }
        return v;
    }
}