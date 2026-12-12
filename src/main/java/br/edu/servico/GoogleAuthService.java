package br.edu.servico;

import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import br.edu.dao.UsuarioDAO;
import br.edu.principal.Usuario;
import br.edu.util.ImagemUtil;

/**
 * Servico oficial de Login com Google (OAuth 2.0 Desktop + PKCE S256).
 *
 * Fluxo:
 * 1) Sobe um HttpServer temporario em http://127.0.0.1:<porta>/callback.
 * 2) Abre o navegador padrao na tela oficial de login do Google.
 * 3) Recebe o authorization code no callback local (validando o parametro state).
 * 4) Troca o code pelo access_token via POST https://oauth2.googleapis.com/token.
 * 5) Consulta https://www.googleapis.com/oauth2/v3/userinfo (sub, email, name, picture).
 * 6) Baixa/redimensiona a foto de perfil para 256x256px e autentica/cria a conta no MySQL.
 */
public class GoogleAuthService {

    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo";
    private static final int TIMEOUT_SEGUNDOS = 120;

    private final UsuarioDAO usuarioDAO;
    private final HttpClient httpClient;

    private volatile HttpServer servidorAtivo;
    private volatile CompletableFuture<String> futuroCodigoAtivo;

    public GoogleAuthService() {
        this(new UsuarioDAO());
    }

    public GoogleAuthService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(12))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Executa o fluxo completo de login com Google.
     * IMPORTANTE: Chame este metodo fora da JavaFX Application Thread (ex.: via Task/Thread).
     */
    public Usuario autenticarComGoogle() throws Exception {
        SecretsConfig.recarregar();
        if (!SecretsConfig.isGoogleOAuthConfigurado()) {
            throw new IllegalStateException(
                    "Login com Google ainda nao foi configurado. Preencha google.clientId e google.clientSecret no app-secrets.properties (Etapa 6)."
            );
        }

        String clientId = SecretsConfig.get("google.clientId", "");
        String clientSecret = SecretsConfig.get("google.clientSecret", "");
        int portaConfigurada = lerPortaOpcional();

        // Cancela eventual tentativa anterior pendente
        cancelarLoginPendente();

        String state = gerarTokenAleatorioUrlSafe(24);
        String codeVerifier = gerarTokenAleatorioUrlSafe(48);
        String codeChallenge = gerarCodeChallengeS256(codeVerifier);

        CompletableFuture<String> futuroCodigo = new CompletableFuture<>();
        this.futuroCodigoAtivo = futuroCodigo;

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", portaConfigurada), 0);
        this.servidorAtivo = server;

        int portaReal = server.getAddress().getPort();
        String redirectUri = "http://127.0.0.1:" + portaReal + "/callback";

        server.createContext("/callback", exchange -> tratarCallback(exchange, state, futuroCodigo));
        server.setExecutor(null);
        server.start();

        try {
            String urlAutorizacao = AUTH_URL
                    + "?client_id=" + urlEncode(clientId)
                    + "&redirect_uri=" + urlEncode(redirectUri)
                    + "&response_type=code"
                    + "&scope=" + urlEncode("openid email profile")
                    + "&state=" + urlEncode(state)
                    + "&code_challenge=" + urlEncode(codeChallenge)
                    + "&code_challenge_method=S256"
                    + "&prompt=select_account";

            System.out.println("[GOOGLE-AUTH] Aguardando login no navegador (callback em " + redirectUri + ")...");
            abrirNoNavegador(urlAutorizacao);

            String authorizationCode;
            try {
                authorizationCode = futuroCodigo.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Tempo esgotado aguardando o login com o Google. Tente novamente.");
            }

            // 1) Troca authorization code pelo access_token
            String accessToken = trocarCodigoPorToken(authorizationCode, clientId, clientSecret, redirectUri, codeVerifier);

            // 2) Consulta dados do perfil Google (sub, name, email, picture)
            JsonObject userInfo = buscarPerfilGoogle(accessToken);

            String googleId = getTexto(userInfo, "sub");
            String email = getTexto(userInfo, "email");
            String nome = getTexto(userInfo, "name");
            String fotoUrl = getTexto(userInfo, "picture");

            if (googleId.isBlank() || email.isBlank()) {
                throw new IllegalStateException("O Google nao retornou o e-mail da conta selecionada.");
            }

            // 3) Baixa e redimensiona foto para 256x256px (opcional; nao bloqueia se falhar)
            byte[] fotoBytes = baixarFotoPerfil(fotoUrl);

            // 4) Busca, vincula ou cria a conta no MySQL
            return usuarioDAO.autenticarOuCriarComGoogle(googleId, email, nome, fotoBytes);

        } finally {
            encerrarServidor();
        }
    }

    /**
     * Cancela um login com Google que esteja aguardando o retorno do navegador.
     */
    public void cancelarLoginPendente() {
        CompletableFuture<String> futuro = this.futuroCodigoAtivo;
        if (futuro != null && !futuro.isDone()) {
            futuro.completeExceptionally(new IllegalStateException("Login com Google cancelado."));
        }
        encerrarServidor();
    }

    private void encerrarServidor() {
        HttpServer server = this.servidorAtivo;
        this.servidorAtivo = null;
        if (server != null) {
            try {
                server.stop(0);
            } catch (Exception ignored) {
            }
        }
    }

    private void tratarCallback(HttpExchange exchange, String stateEsperado, CompletableFuture<String> futuroCodigo)
            throws IOException {
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());

        String erro = params.get("error");
        String code = params.get("code");
        String stateRecebido = params.get("state");

        if (erro != null) {
            enviarPaginaHtml(exchange, 200,
                    "Login cancelado",
                    "Voce cancelou o acesso com o Google. Pode fechar esta aba e voltar para o SDAMK Studios.",
                    false);
            futuroCodigo.completeExceptionally(new IllegalStateException("Login com Google cancelado pelo usuario."));
            return;
        }

        if (code == null || code.isBlank() || !stateEsperado.equals(stateRecebido)) {
            enviarPaginaHtml(exchange, 400,
                    "Resposta invalida",
                    "Nao foi possivel validar o retorno do Google. Tente novamente pelo aplicativo.",
                    false);
            futuroCodigo.completeExceptionally(new IllegalStateException("Falha de seguranca (state invalido) no retorno do Google."));
            return;
        }

        enviarPaginaHtml(exchange, 200,
                "Login concluido!",
                "Autenticacao realizada com sucesso! Voce ja pode fechar esta aba e voltar para o aplicativo SDAMK Studios.",
                true);
        futuroCodigo.complete(code);
    }

    private String trocarCodigoPorToken(String code, String clientId, String clientSecret,
                                        String redirectUri, String codeVerifier) throws Exception {
        String formBody = "code=" + urlEncode(code)
                + "&client_id=" + urlEncode(clientId)
                + "&client_secret=" + urlEncode(clientSecret)
                + "&redirect_uri=" + urlEncode(redirectUri)
                + "&grant_type=authorization_code"
                + "&code_verifier=" + urlEncode(codeVerifier);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TOKEN_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            System.err.println("[GOOGLE-AUTH] Erro ao trocar token (" + response.statusCode() + "): " + response.body());
            throw new IllegalStateException("Google recusou a troca de token (HTTP " + response.statusCode() + "). Verifique Client ID/Secret.");
        }

        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
        String accessToken = getTexto(json, "access_token");
        if (accessToken.isBlank()) {
            throw new IllegalStateException("Access token nao retornado pelo Google.");
        }
        return accessToken;
    }

    private JsonObject buscarPerfilGoogle(String accessToken) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(USERINFO_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Nao foi possivel obter dados do perfil Google (HTTP " + response.statusCode() + ").");
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private byte[] baixarFotoPerfil(String fotoUrl) {
        if (fotoUrl == null || fotoUrl.isBlank()) {
            return null;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(fotoUrl))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 200 && response.body() != null && response.body().length > 0) {
                return ImagemUtil.processarBytesAvatar(response.body());
            }
        } catch (Exception e) {
            System.err.println("[GOOGLE-AUTH] Aviso: nao foi possivel baixar foto do Google: " + e.getMessage());
        }
        return null;
    }

    private void abrirNoNavegador(String url) throws IOException {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI.create(url));
            return;
        }
        // Fallback para Windows caso Desktop.browse nao esteja disponivel
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
        } else if (os.contains("mac")) {
            new ProcessBuilder("open", url).start();
        } else {
            new ProcessBuilder("xdg-open", url).start();
        }
    }

    private void enviarPaginaHtml(HttpExchange exchange, int status, String titulo, String mensagem, boolean sucesso)
            throws IOException {
        String corDestaque = sucesso ? "#22C55E" : "#EF4444";
        String icone = sucesso ? "✔" : "✖";

        String html = "<!DOCTYPE html><html lang='pt-BR'><head><meta charset='UTF-8'>"
                + "<title>SDAMK Studios - Google Login</title>"
                + "<style>"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:linear-gradient(135deg,#180D2E,#2B1854);font-family:'Segoe UI',Arial,sans-serif;color:#F8FAFC;}"
                + ".card{background:#231443;border:1px solid #4C2F85;border-radius:18px;padding:36px 40px;"
                + "max-width:420px;text-align:center;box-shadow:0 20px 50px rgba(0,0,0,0.45);}"
                + ".badge{width:64px;height:64px;border-radius:50%;margin:0 auto 18px;display:flex;"
                + "align-items:center;justify-content:center;font-size:30px;color:#fff;background:" + corDestaque + ";}"
                + "h1{margin:0 0 10px;font-size:22px;color:#F5C542;}"
                + "p{margin:0;font-size:15px;line-height:1.5;color:#E2E8F0;}"
                + "</style></head><body>"
                + "<div class='card'><div class='badge'>" + icone + "</div>"
                + "<h1>" + titulo + "</h1><p>" + mensagem + "</p></div>"
                + "</body></html>";

        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private int lerPortaOpcional() {
        String valor = SecretsConfig.get("google.redirectPort", "0");
        try {
            int porta = Integer.parseInt(valor);
            return (porta >= 0 && porta <= 65535) ? porta : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String gerarTokenAleatorioUrlSafe(int numBytes) {
        byte[] bytes = new byte[numBytes];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String gerarCodeChallengeS256(String codeVerifier) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) {
            return map;
        }
        for (String par : query.split("&")) {
            String[] partes = par.split("=", 2);
            String chave = URLDecoder.decode(partes[0], StandardCharsets.UTF_8);
            String valor = partes.length > 1 ? URLDecoder.decode(partes[1], StandardCharsets.UTF_8) : "";
            map.put(chave, valor);
        }
        return map;
    }

    private static String urlEncode(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private static String getTexto(JsonObject obj, String campo) {
        if (obj == null || !obj.has(campo) || obj.get(campo).isJsonNull()) {
            return "";
        }
        return obj.get(campo).getAsString().trim();
    }
}