package br.edu.servico;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Properties;

import br.edu.dao.UsuarioDAO;
import br.edu.principal.Usuario;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

/**
 * Servico real de recuperacao de senha via Gmail SMTP (Jakarta Mail).
 * Gera codigo numerico seguro de 6 digitos, salva no MySQL com validade
 * de 15 minutos e envia o e-mail formatado ao usuario.
 */
public class EmailRecuperacaoService {

    public static final int VALIDADE_MINUTOS = 15;
    private static final SecureRandom RANDOM = new SecureRandom();

    public record ResultadoEnvio(boolean sucesso, String mensagem) {
    }

    private final UsuarioDAO usuarioDAO;

    public EmailRecuperacaoService() {
        this(new UsuarioDAO());
    }

    public EmailRecuperacaoService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    /**
     * Valida o e-mail cadastrado, gera codigo de 6 digitos, persiste no banco
     * e envia via Gmail SMTP usando as credenciais de app-secrets.properties.
     */
    public ResultadoEnvio enviarCodigoRecuperacao(String emailDigitado) {
        if (emailDigitado == null || emailDigitado.isBlank()) {
            return new ResultadoEnvio(false, "Digite o e-mail cadastrado na sua conta.");
        }

        String email = emailDigitado.trim();
        Usuario usuario = usuarioDAO.buscarPorEmail(email);
        if (usuario == null) {
            return new ResultadoEnvio(false, "Nenhuma conta encontrada com este e-mail.");
        }

        SecretsConfig.recarregar();
        if (!SecretsConfig.isSmtpConfigurado()) {
            return new ResultadoEnvio(
                    false,
                    "O envio de e-mails ainda nao foi configurado. Preencha o arquivo app-secrets.properties (Etapa 6)."
            );
        }

        String codigo = gerarCodigo6Digitos();
        usuarioDAO.salvarCodigoRecuperacao(email, codigo, VALIDADE_MINUTOS);

        try {
            enviarEmailSmtp(email, usuario.getNomeExibicao(), codigo);
            System.out.println("[SMTP] Codigo de recuperacao enviado com sucesso para: " + email);
            return new ResultadoEnvio(
                    true,
                    "Codigo de 6 digitos enviado para " + mascararEmail(email) + "! Valido por " + VALIDADE_MINUTOS + " minutos."
            );
        } catch (Exception e) {
            System.err.println("[SMTP] Falha ao enviar e-mail para " + email + ": " + e.getMessage());
            String detalhe = (e.getMessage() != null && e.getMessage().contains("535"))
                    ? "Credenciais SMTP invalidas (verifique a Senha de App do Gmail em app-secrets.properties)."
                    : "Nao foi possivel enviar o e-mail. Verifique sua conexao com a internet e o app-secrets.properties.";
            return new ResultadoEnvio(false, detalhe);
        }
    }

    private String gerarCodigo6Digitos() {
        int numero = RANDOM.nextInt(1_000_000);
        return String.format("%06d", numero);
    }

    private void enviarEmailSmtp(String destinatario, String nomeUsuario, String codigo) throws Exception {
        String host = SecretsConfig.get("smtp.host", "smtp.gmail.com");
        String port = SecretsConfig.get("smtp.port", "587");
        String remetente = SecretsConfig.get("smtp.email", "");
        // Remove espacos caso o usuario tenha colado a Senha de App no formato "xxxx xxxx xxxx xxxx"
        String appPassword = SecretsConfig.get("smtp.appPassword", "").replaceAll("\\s+", "");
        String fromName = SecretsConfig.get("smtp.fromName", "SDAMK Studios");

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.ssl.trust", host);
        props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remetente, appPassword);
            }
        });

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(remetente, fromName, StandardCharsets.UTF_8.name()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario, false));
        message.setSubject("Codigo de Recuperacao de Senha - SDAMK Studios", StandardCharsets.UTF_8.name());

        // Corpo texto simples (fallback)
        MimeBodyPart parteTexto = new MimeBodyPart();
        parteTexto.setText(
                "Ola, " + nomeUsuario + "!\n\n" +
                "Recebemos uma solicitacao para redefinir a senha da sua conta na SDAMK Studios.\n\n" +
                "Seu codigo de verificacao: " + codigo + "\n" +
                "Este codigo e valido por " + VALIDADE_MINUTOS + " minutos.\n\n" +
                "Se voce nao solicitou esta alteracao, ignore este e-mail com seguranca.\n\n" +
                "-- Equipe SDAMK Studios",
                StandardCharsets.UTF_8.name()
        );

        // Corpo HTML estilizado com a identidade da SDAMK Studios
        MimeBodyPart parteHtml = new MimeBodyPart();
        String html =
                "<div style='font-family:Segoe UI,Arial,sans-serif;background:#19102E;padding:32px;color:#F8FAFC;'>" +
                "  <div style='max-width:480px;margin:0 auto;background:#26174A;border:1px solid #4C2F85;border-radius:16px;padding:28px;'>" +
                "    <h2 style='margin:0 0 8px 0;color:#F5C542;text-align:center;'>SDAMK Studios</h2>" +
                "    <p style='margin:0 0 20px 0;text-align:center;color:#CBD5E1;font-size:14px;'>Recuperacao de Senha</p>" +
                "    <p style='font-size:15px;line-height:1.5;'>Ola, <strong>" + escaparHtml(nomeUsuario) + "</strong>!</p>" +
                "    <p style='font-size:14px;line-height:1.5;color:#E2E8F0;'>Use o codigo abaixo no aplicativo para redefinir sua senha:</p>" +
                "    <div style='margin:24px 0;text-align:center;'>" +
                "      <span style='display:inline-block;background:#140B26;border:2px solid #8B5CF6;border-radius:12px;" +
                "            padding:14px 28px;font-size:32px;font-weight:bold;letter-spacing:8px;color:#F5C542;'>" +
                codigo +
                "      </span>" +
                "    </div>" +
                "    <p style='font-size:13px;color:#CBD5E1;text-align:center;'>Valido por <strong>" + VALIDADE_MINUTOS + " minutos</strong>.</p>" +
                "    <hr style='border:none;border-top:1px solid #3F276E;margin:22px 0;'/>" +
                "    <p style='font-size:12px;color:#94A3B8;text-align:center;margin:0;'>Se voce nao solicitou esta alteracao, pode ignorar este e-mail.</p>" +
                "  </div>" +
                "</div>";
        parteHtml.setContent(html, "text/html; charset=UTF-8");

        MimeMultipart multipart = new MimeMultipart("alternative");
        multipart.addBodyPart(parteTexto);
        multipart.addBodyPart(parteHtml);

        message.setContent(multipart);
        Transport.send(message);
    }

    private String mascararEmail(String email) {
        int arroba = email.indexOf('@');
        if (arroba <= 2) {
            return email;
        }
        return email.substring(0, 2) + "***" + email.substring(arroba);
    }

    private String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}