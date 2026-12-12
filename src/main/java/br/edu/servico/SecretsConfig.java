package br.edu.servico;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Leitor centralizado e seguro de "app-secrets.properties" (Gmail SMTP + Google OAuth 2.0).
 * Procura automaticamente na raiz do projeto, pasta pai, ~/.sdamk-studios ou classpath.
 */
public final class SecretsConfig {

    private static volatile Properties cache;

    private SecretsConfig() {
    }

    public static synchronized Properties carregar() {
        if (cache != null) {
            return cache;
        }
        return recarregar();
    }

    public static synchronized Properties recarregar() {
        Properties props = new Properties();

        Path[] caminhos = new Path[] {
            Paths.get("app-secrets.properties"),
            Paths.get("..", "app-secrets.properties"),
            Paths.get(System.getProperty("user.home"), ".sdamk-studios", "app-secrets.properties")
        };

        for (Path caminho : caminhos) {
            if (Files.isRegularFile(caminho)) {
                try (InputStream is = Files.newInputStream(caminho);
                     InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    props.load(reader);
                    System.out.println("[SECRETS] Credenciais carregadas de: " + caminho.toAbsolutePath());
                    cache = props;
                    return props;
                } catch (IOException e) {
                    System.err.println("[SECRETS] Aviso ao ler " + caminho + ": " + e.getMessage());
                }
            }
        }

        // Fallback: embutido no JAR (para versao distribuida em .exe / .msi)
        try (InputStream is = SecretsConfig.class.getResourceAsStream("/app-secrets.properties")) {
            if (is != null) {
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    props.load(reader);
                    System.out.println("[SECRETS] Credenciais carregadas do classpath.");
                    cache = props;
                    return props;
                }
            }
        } catch (IOException e) {
            System.err.println("[SECRETS] Aviso ao ler /app-secrets.properties do classpath: " + e.getMessage());
        }

        cache = props;
        return props;
    }

    public static String get(String chave, String padrao) {
        String valor = carregar().getProperty(chave);
        return (valor == null || valor.isBlank()) ? padrao : valor.trim();
    }

    public static boolean isSmtpConfigurado() {
        String email = get("smtp.email", "");
        String senha = get("smtp.appPassword", "");
        return !email.isEmpty()
                && !email.equalsIgnoreCase("seuemail@gmail.com")
                && !senha.isEmpty()
                && !senha.toLowerCase().contains("xxxx");
    }

    public static boolean isGoogleOAuthConfigurado() {
        String clientId = get("google.clientId", "");
        String clientSecret = get("google.clientSecret", "");
        return !clientId.isEmpty()
                && !clientId.startsWith("SEU_CLIENT_ID")
                && !clientSecret.isEmpty()
                && !clientSecret.equals("SEU_CLIENT_SECRET");
    }
}