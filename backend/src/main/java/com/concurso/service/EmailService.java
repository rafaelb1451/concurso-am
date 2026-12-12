package com.concurso.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Envio transacional por SMTP (e-mail profissional da UOL).
 *
 * <p>Sem credenciais SMTP o envio fica pausado e a conta nasce verificada; nesse modo o
 * link é apenas registrado no log para permitir testar o fluxo em desenvolvimento.</p>
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${concurso.email.remetente:}")
    private String remetente;

    @Value("${concurso.suporte.email:}")
    private String emailSuporte;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${spring.mail.username:}")
    private String smtpUsuario;

    @Value("${spring.mail.password:}")
    private String smtpSenha;

    @Value("${CONCURSO_APP_URL:http://localhost:5173}")
    private String appUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    /** Avisa no boot quando o SMTP esta' pela metade (caso classico: .env regravado sem a senha). */
    @jakarta.annotation.PostConstruct
    void avisarConfiguracaoIncompleta() {
        if (preenchido(smtpHost) && preenchido(smtpUsuario) && preenchido(remetente)
                && !preenchido(smtpSenha)) {
            log.error("SMTP configurado sem SMTP_PASSWORD: o cadastro vai falhar ao enviar e-mail.");
        }
    }

    public boolean configurado() {
        return preenchido(smtpHost) && preenchido(smtpUsuario) && preenchido(remetente)
                && mailSenderProvider.getIfAvailable() != null;
    }

    public void verificarEmail(String email, String nome, String token) {
        enviar(email, "Confirme seu e-mail — QB Concurso",
                "Olá, " + nome + ".", "Para confirmar sua conta, use o link abaixo:",
                appUrl + "/?verificar-email=" + token);
    }

    public void resetarSenha(String email, String nome, String token) {
        enviar(email, "Redefinição de senha — QB Concurso",
                "Olá, " + nome + ".", "Use o link abaixo para criar uma nova senha:",
                appUrl + "/?redefinir-senha=" + token);
    }

    public void alterarEmail(String novoEmail, String nome, String token) {
        enviar(novoEmail, "Confirme seu novo e-mail — QB Concurso",
                "Olá, " + nome + ".", "Confirme este novo e-mail para sua conta:",
                appUrl + "/?alterar-email=" + token);
    }

    /** Lembrete diario do plano de estudos (o aluno liga e desliga no proprio plano). */
    public void lembreteEstudo(String email, String nome, String titulo, String texto) {
        enviar(email, "Seu estudo de hoje — QB Concurso", "Olá, " + nome + "! " + titulo, texto, appUrl + "/",
                "Você recebe este lembrete porque ativou os avisos no seu plano de estudos. "
                        + "Para parar, desmarque a opção em Hoje → Ajustar plano.");
    }

    /** Aviso único para quem abriu o checkout e não pagou (CheckoutAbandonadoService). */
    public void checkoutAbandonado(String email, String nome, String plano) {
        enviar(email, "Sua assinatura ficou pela metade — QB Concurso",
                "Olá, " + nome + "! Você começou a assinar o plano " + plano + ", mas o pagamento não foi concluído.",
                "Se algo travou no caminho (o Pix expirou, o cartão foi recusado ou ficou alguma dúvida sobre os "
                        + "planos), é só voltar: escolha o plano de novo e um pagamento novo é gerado na hora. "
                        + "Se precisar de ajuda, responda este e-mail.",
                appUrl + "/?aba=planos&utm_source=email-checkout",
                "Enviamos este aviso uma única vez porque você iniciou um pagamento no QB Concurso. "
                        + "Se já resolveu, pode ignorá-lo.");
    }

    /**
     * Endereço mostrado ao público (link {@code mailto:} da central de ajuda): o remetente do site.
     * O destino real ({@link #emailSuporte()}) pode ser uma caixa pessoal e nunca é exposto.
     */
    public String emailContatoPublico() {
        return preenchido(remetente) ? remetente.strip() : null;
    }

    /** Endereço que recebe o contato da central de ajuda: {@code concurso.suporte.email} ou o remetente. */
    public String emailSuporte() {
        return preenchido(emailSuporte) ? emailSuporte.strip() : (preenchido(remetente) ? remetente.strip() : null);
    }

    /**
     * Mensagem da central de ajuda para a caixa do suporte, em texto puro (nada do usuário vira
     * HTML), com {@code Reply-To} no e-mail informado para a resposta ir direto ao aluno.
     */
    public void contatoSuporte(String replyTo, String assunto, String corpo) {
        String destino = emailSuporte();
        if (!configurado() || destino == null) {
            throw new AuthException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "O envio pelo site está indisponível. Escreva para o e-mail do suporte.");
        }
        try {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom("QB Concurso <" + remetente + ">");
            helper.setTo(destino);
            helper.setReplyTo(replyTo);
            helper.setSubject("[Suporte] " + assunto);
            helper.setText(corpo, false);
            sender.send(message);
        } catch (Exception e) {
            log.error("Falha ao enviar contato do suporte", e);
            throw new AuthException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Não foi possível enviar agora. Tente de novo em instantes ou escreva para o e-mail do suporte.");
        }
    }

    private void enviar(String to, String subject, String titulo, String texto, String link) {
        enviar(to, subject, titulo, texto, link, "Se você não solicitou esta mensagem, ignore-a.");
    }

    private void enviar(String to, String subject, String titulo, String texto, String link, String rodape) {
        if (!configurado()) {
            // O link carrega token válido (reset/verificação): nunca vai para o log.
            log.info("SMTP não configurado; e-mail '{}' para {} não enviado.", subject, to);
            return;
        }

        String tituloEscapado = HtmlUtils.htmlEscape(titulo);
        String textoEscapado = HtmlUtils.htmlEscape(texto);

        String html = """
                <!doctype html><html><body style="margin:0;background:#f7f6f3;font-family:Arial,sans-serif">
                <div style="max-width:560px;margin:32px auto;background:#fff;border:1px solid #e7e5e4;border-radius:14px;padding:28px">
                <h1 style="font-size:20px;color:#223453;margin:0 0 16px">""" + subject + "</h1>" +
                "<p style=\"color:#292524\">" + tituloEscapado + "</p>" +
                "<p style=\"color:#57534e\">" + textoEscapado + "</p>" +
                "<p><a href=\"" + link + "\" style=\"display:inline-block;background:#2a4067;color:#fff;text-decoration:none;padding:12px 18px;border-radius:10px;font-weight:bold\">Continuar</a></p>" +
                "<p style=\"color:#78716c;font-size:12px\">" + HtmlUtils.htmlEscape(rodape) + "</p>" +
                "</div></body></html>";

        try {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom("QB Concurso <" + remetente + ">");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            sender.send(message);
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail por SMTP para {}", to, e);
            throw new AuthException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Não foi possível enviar o e-mail agora. Tente novamente em instantes.");
        }
    }

    private static boolean preenchido(String valor) {
        return valor != null && !valor.isBlank();
    }
}
