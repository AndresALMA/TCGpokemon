package ar.edu.utn.frc.tup.piii.services;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.email.provider", havingValue = "smtp")
public class SmtpEmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.from}")
    private String fromAddress;

    public SmtpEmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendOtp(String toEmail, String code, int expiryMinutes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Tu código de acceso — Pokémon TCG");
            helper.setText(buildHtml(code, expiryMinutes), true);
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar el email OTP a: " + toEmail, e);
        }
    }

    private String buildHtml(String code, int expiryMinutes) {
        return """
                <!DOCTYPE html>
                <html>
                <body style="margin:0;padding:0;background:#070b14;font-family:'DM Sans',Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0">
                    <tr>
                      <td align="center" style="padding:40px 16px;">
                        <table width="480" cellpadding="0" cellspacing="0"
                          style="background:#13131f;border-radius:16px;border:1px solid rgba(255,255,255,0.08);overflow:hidden;">
                          <tr>
                            <td style="padding:32px 40px 24px;text-align:center;">
                              <div style="display:inline-block;width:48px;height:48px;border-radius:12px;
                                background:linear-gradient(135deg,#818cf8,#c084fc);
                                line-height:48px;font-size:24px;">⚡</div>
                              <h1 style="color:#ffffff;font-size:22px;font-weight:700;margin:16px 0 6px;">
                                Tu código de acceso
                              </h1>
                              <p style="color:#94a3b8;font-size:14px;margin:0;">
                                Ingresá este código en Pokémon TCG para iniciar sesión.
                              </p>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:0 40px 32px;text-align:center;">
                              <div style="background:#1a1a2e;border-radius:12px;border:1px solid rgba(129,140,248,0.3);
                                padding:20px;margin:0 auto;display:inline-block;">
                                <span style="font-family:'Fira Code',Courier,monospace;font-size:36px;
                                  font-weight:700;letter-spacing:0.3em;
                                  background:linear-gradient(135deg,#818cf8,#c084fc,#38bdf8);
                                  -webkit-background-clip:text;-webkit-text-fill-color:transparent;">
                                  %s
                                </span>
                              </div>
                              <p style="color:#64748b;font-size:12px;margin:16px 0 0;">
                                Válido por %d minutos · Uso único
                              </p>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:16px 40px 32px;border-top:1px solid rgba(255,255,255,0.05);">
                              <p style="color:#475569;font-size:11px;text-align:center;margin:0;">
                                Si no solicitaste este código, podés ignorar este email.
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(code, expiryMinutes);
    }
}
