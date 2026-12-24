package com.bss.security.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter IST_DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JavaMailSender mailSender;
    private final String mailFrom;
    private final String mailUsername;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:}") String mailFrom,
                        @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
        this.mailUsername = mailUsername;
    }

    public void sendPasswordResetOtpEmail(String toEmail, String userName, String otp) {
        String subject = "BSS Security Services - Password Reset OTP";
        String safeName = HtmlUtils.htmlEscape(StringUtils.hasText(userName) ? userName.trim() : "User");
        String safeOtp = HtmlUtils.htmlEscape(otp);

        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>BSS Security Services - Password Reset OTP</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#1e293b;">
                  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:560px;background-color:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #cbd5e1;">
                          <tr>
                            <td style="background-color:#0a192f;padding:24px 28px;border-bottom:4px solid #f59e0b;">
                              <div style="font-size:18px;font-weight:800;letter-spacing:0.06em;color:#ffffff;">
                                BSS <span style="color:#f59e0b;">SURAKSHA</span> SERVICES
                              </div>
                              <div style="font-size:11px;color:#cbd5e1;margin-top:4px;letter-spacing:0.08em;text-transform:uppercase;">
                                Account Security &amp; Password Recovery
                              </div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:28px;">
                              <p style="margin:0 0 14px;font-size:15px;">Dear <strong>""" + safeName + """
                </strong>,</p>
                              <p style="margin:0 0 18px;font-size:14px;line-height:1.6;">
                                We received a request to reset your BSS account password.
                              </p>
                              <p style="margin:0 0 10px;font-size:13px;font-weight:700;color:#475569;text-transform:uppercase;letter-spacing:0.05em;">
                                Your verification code is:
                              </p>
                              <div style="margin:0 0 20px;padding:18px;background-color:#f8fafc;border:2px dashed #f59e0b;border-radius:12px;text-align:center;">
                                <span style="font-size:32px;font-weight:900;letter-spacing:0.28em;color:#0a192f;font-family:'Courier New',monospace;">""" + safeOtp + """
                </span>
                              </div>
                              <p style="margin:0 0 10px;font-size:14px;font-weight:700;color:#0f172a;">
                                This code is valid for 5 minutes.
                              </p>
                              <p style="margin:0 0 14px;font-size:13px;color:#b45309;font-weight:600;">
                                Please do not share this code with anyone.
                              </p>
                              <p style="margin:0 0 22px;font-size:13px;line-height:1.6;color:#475569;">
                                If you did not request a password reset, please ignore this email.
                              </p>
                              <p style="margin:0;font-size:14px;line-height:1.6;">
                                Regards,<br />
                                <strong>BSS Suraksha Services Pvt. Ltd.</strong>
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """;

        sendHtmlEmail(toEmail, subject, html);
    }

    public void sendPasswordResetConfirmationEmail(String toEmail, String userName, LocalDateTime resetAtIst) {
        String subject = "BSS Security Services - Password Reset Confirmation";
        String safeName = HtmlUtils.htmlEscape(StringUtils.hasText(userName) ? userName.trim() : "User");
        String formattedTime = resetAtIst != null ? resetAtIst.format(IST_DATE_TIME_FMT) + " IST" : "just now";

        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>BSS Security Services - Password Reset Confirmation</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#1e293b;">
                  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:560px;background-color:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #cbd5e1;">
                          <tr>
                            <td style="background-color:#0a192f;padding:24px 28px;border-bottom:4px solid #10b981;">
                              <div style="font-size:18px;font-weight:800;letter-spacing:0.06em;color:#ffffff;">
                                BSS <span style="color:#f59e0b;">SURAKSHA</span> SERVICES
                              </div>
                              <div style="font-size:11px;color:#cbd5e1;margin-top:4px;letter-spacing:0.08em;text-transform:uppercase;">
                                Security Notification
                              </div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:28px;">
                              <p style="margin:0 0 14px;font-size:15px;">Dear <strong>""" + safeName + """
                </strong>,</p>
                              <p style="margin:0 0 16px;font-size:14px;line-height:1.6;">
                                Your BSS Suraksha Services account password was successfully reset on <strong>""" + HtmlUtils.htmlEscape(formattedTime) + """
                </strong>.
                              </p>
                              <p style="margin:0 0 16px;font-size:13px;line-height:1.6;color:#334155;">
                                For your security, all previous sign-in sessions have been invalidated. Please sign in again using your new password.
                              </p>
                              <p style="margin:0 0 22px;font-size:13px;line-height:1.6;color:#b91c1c;font-weight:600;">
                                If you did not perform this password reset, please contact BSS Administration immediately at +91 96641 54689.
                              </p>
                              <p style="margin:0;font-size:14px;line-height:1.6;">
                                Regards,<br />
                                <strong>BSS Suraksha Services Pvt. Ltd.</strong>
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """;

        sendHtmlEmail(toEmail, subject, html);
    }

    private void sendHtmlEmail(String toEmail, String subject, String htmlBody) {
        String fromAddress = resolveFromAddress();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
        } catch (MessagingException ex) {
            logger.error("Failed to compose recovery email");
            throw new MailSendException("Failed to prepare recovery email", ex);
        }
    }

    private String resolveFromAddress() {
        if (StringUtils.hasText(mailFrom)) {
            return mailFrom.trim();
        }
        if (StringUtils.hasText(mailUsername)) {
            return mailUsername.trim();
        }
        throw new MailSendException(
                "SMTP sender address is not configured. Configure MAIL_FROM and SMTP credentials in environment properties.");
    }
}
