package com.jobconnect.service;

import com.jobconnect.config.AppProperties;
import com.jobconnect.entity.Enums.ApplicationStatus;
import com.jobconnect.entity.Payment;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties props;
    private final RestClient restClient;
    private final String smtpHost;
    private final String brevoApiKey;
    private final String resendApiKey;

    public EmailService(
            JavaMailSender mailSender,
            AppProperties props,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${app.mail.brevo-api-key:}") String brevoApiKey,
            @Value("${app.mail.resend-api-key:}") String resendApiKey
    ) {
        this.mailSender = mailSender;
        this.props = props;
        this.restClient = RestClient.builder().build();
        this.smtpHost = smtpHost == null ? "" : smtpHost.trim();
        this.brevoApiKey = brevoApiKey == null ? "" : brevoApiKey.trim();
        this.resendApiKey = resendApiKey == null ? "" : resendApiKey.trim();
    }

    public boolean isSmtpConfigured() {
        return !brevoApiKey.isEmpty() || !resendApiKey.isEmpty() || !smtpHost.isEmpty();
    }

    @Async
    public void sendOtpEmail(String to, String fullName, String otp) {
        String subject = "Your JobConnect Verification Code: " + otp;
        String html = wrapTemplate(
                "Verify Your Email",
                """
                <p>Hi %s,</p>
                <p>Welcome to <strong>JobConnect</strong>! Enter the 6-digit code below to verify your email address and activate your account:</p>
                <div style="margin:24px 0;text-align:center;">
                  <span style="display:inline-block;padding:14px 28px;font-size:28px;font-weight:700;letter-spacing:6px;background:#eff6ff;color:#1d4ed8;border:1px solid #bfdbfe;border-radius:10px;">%s</span>
                </div>
                <p style="color:#64748b;font-size:13px;">This code expires in <strong>10 minutes</strong>. If you didn't create a JobConnect account, you can safely ignore this email.</p>
                """.formatted(escape(fullName), otp)
        );
        send(to, subject, html, "OTP=" + otp);
    }

    @Async
    public void sendPasswordResetEmail(String to, String fullName, String rawToken) {
        String resetUrl = props.frontendUrl() + "/reset-password?token=" + rawToken;
        String subject = "Reset your JobConnect password";
        String html = wrapTemplate(
                "Password Reset Request",
                """
                <p>Hi %s,</p>
                <p>We received a request to reset your JobConnect password. Click the button below to choose a new password:</p>
                <div style="margin:24px 0;text-align:center;">
                  <a href="%s" style="display:inline-block;padding:12px 26px;background:#2563eb;color:#ffffff;text-decoration:none;font-weight:600;border-radius:8px;">Reset Password</a>
                </div>
                <p style="color:#64748b;font-size:13px;">Or copy this link into your browser:<br><a href="%s">%s</a></p>
                <p style="color:#64748b;font-size:13px;">This link expires in <strong>30 minutes</strong>. If you didn't request this, ignore this email.</p>
                """.formatted(escape(fullName), resetUrl, resetUrl, resetUrl)
        );
        send(to, subject, html, "RESET_URL=" + resetUrl);
    }

    @Async
    public void sendApplicationConfirmationEmail(String to, String candidateName, String jobTitle, String companyName, int atsScore) {
        String subject = "Application received: " + jobTitle + " at " + companyName;
        String html = wrapTemplate(
                "Application Submitted!",
                """
                <p>Hi %s,</p>
                <p>Your application for <strong>%s</strong> at <strong>%s</strong> has been submitted successfully.</p>
                <div style="margin:18px 0;padding:14px 18px;background:#f8fafc;border-left:4px solid #2563eb;border-radius:6px;">
                  <strong>Your ATS Match Score:</strong> %d / 100
                </div>
                <p>Track your application status anytime from your <a href="%s/applications">My Applications</a> dashboard.</p>
                """.formatted(escape(candidateName), escape(jobTitle), escape(companyName), atsScore, props.frontendUrl())
        );
        send(to, subject, html, "Job=" + jobTitle + ", ATS=" + atsScore);
    }

    @Async
    public void sendApplicationStatusUpdateEmail(
            String to,
            String candidateName,
            String jobTitle,
            String companyName,
            ApplicationStatus status,
            String interviewDetails
    ) {
        String subject = "Application update (" + status.name() + "): " + jobTitle;
        String interviewBlock = (interviewDetails != null && !interviewDetails.isBlank())
                ? """
                  <div style="margin:16px 0;padding:14px;background:#eff6ff;border:1px solid #bfdbfe;border-radius:8px;">
                    <strong>Interview / Next Steps:</strong><br>%s
                  </div>
                  """.formatted(escape(interviewDetails).replace("\n", "<br>"))
                : "";
        String html = wrapTemplate(
                "Application Status Updated",
                """
                <p>Hi %s,</p>
                <p>Your application for <strong>%s</strong> at <strong>%s</strong> has moved to:</p>
                <p style="font-size:18px;font-weight:700;color:#2563eb;">%s</p>
                %s
                <p>View full details in your <a href="%s/applications">JobConnect Applications</a> page.</p>
                """.formatted(escape(candidateName), escape(jobTitle), escape(companyName), status.name(), interviewBlock, props.frontendUrl())
        );
        send(to, subject, html, "Status=" + status.name());
    }

    @Async
    public void sendPaymentReceiptEmail(String to, String fullName, Payment payment) {
        String amountStr = String.format("₹%.2f", payment.getAmountPaise() / 100.0);
        String subject = "JobConnect Pro Payment Receipt — " + payment.getReceiptNumber();
        String html = wrapTemplate(
                "Welcome to JobConnect Pro!",
                """
                <p>Hi %s,</p>
                <p>Thank you for upgrading! Your payment has been confirmed and your account is now active on <strong>%s</strong>.</p>
                <table style="width:100%%;border-collapse:collapse;margin:18px 0;font-size:14px;">
                  <tr><td style="padding:8px;border-bottom:1px solid #e2e8f0;color:#64748b;">Receipt #</td><td style="padding:8px;border-bottom:1px solid #e2e8f0;font-weight:600;">%s</td></tr>
                  <tr><td style="padding:8px;border-bottom:1px solid #e2e8f0;color:#64748b;">Order ID</td><td style="padding:8px;border-bottom:1px solid #e2e8f0;">%s</td></tr>
                  <tr><td style="padding:8px;border-bottom:1px solid #e2e8f0;color:#64748b;">Payment ID</td><td style="padding:8px;border-bottom:1px solid #e2e8f0;">%s</td></tr>
                  <tr><td style="padding:8px;color:#64748b;">Amount Paid</td><td style="padding:8px;font-weight:700;color:#059669;">%s</td></tr>
                </table>
                <p>You can download your PDF invoice anytime from <a href="%s/billing">Billing &amp; Invoices</a>.</p>
                """.formatted(
                        escape(fullName),
                        payment.getPlanCode().name(),
                        payment.getReceiptNumber(),
                        payment.getRazorpayOrderId(),
                        payment.getRazorpayPaymentId() == null ? "-" : payment.getRazorpayPaymentId(),
                        amountStr,
                        props.frontendUrl()
                )
        );
        send(to, subject, html, "Receipt=" + payment.getReceiptNumber() + " Amount=" + amountStr);
    }

    private void send(String to, String subject, String html, String devSummary) {
        if (!brevoApiKey.isEmpty()) {
            sendViaBrevo(to, subject, html);
            return;
        }
        if (!resendApiKey.isEmpty()) {
            sendViaResend(to, subject, html);
            return;
        }
        if (!smtpHost.isEmpty()) {
            sendViaSmtp(to, subject, html);
            return;
        }
        log.info("[DEV EMAIL FALLBACK] No email provider configured — skipping send.\n  To: {}\n  Subject: {}\n  Summary: {}",
                to, subject, devSummary);
    }

    private void sendViaBrevo(String to, String subject, String html) {
        try {
            Map<String, Object> payload = Map.of(
                    "sender", Map.of("name", props.mail().fromName(), "email", props.mail().from()),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "htmlContent", html
            );
            restClient.post()
                    .uri("https://api.brevo.com/v3/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("api-key", brevoApiKey)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Email sent via Brevo HTTPS API to {} | Subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email via Brevo API to {}: {}", to, e.getMessage());
        }
    }

    private void sendViaResend(String to, String subject, String html) {
        try {
            String fromHeader = props.mail().fromName() + " <" + props.mail().from() + ">";
            Map<String, Object> payload = Map.of(
                    "from", fromHeader,
                    "to", List.of(to),
                    "subject", subject,
                    "html", html
            );
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + resendApiKey)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Email sent via Resend HTTPS API to {} | Subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email via Resend API to {}: {}", to, e.getMessage());
        }
    }

    private void sendViaSmtp(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());
            helper.setFrom(props.mail().from(), props.mail().fromName());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email sent via SMTP to {} | Subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email via SMTP to {}: {}", to, e.getMessage());
        }
    }

    private String wrapTemplate(String title, String body) {
        return """
                <!DOCTYPE html>
                <html>
                <body style="margin:0;padding:0;background:#f1f5f9;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#0f172a;">
                  <div style="max-width:560px;margin:32px auto;background:#ffffff;border-radius:14px;overflow:hidden;border:1px solid #e2e8f0;">
                    <div style="background:linear-gradient(135deg,#1d4ed8,#2563eb);padding:22px 28px;color:#ffffff;">
                      <div style="font-size:18px;font-weight:700;letter-spacing:-0.02em;">JobConnect</div>
                      <div style="font-size:13px;opacity:0.9;margin-top:2px;">%s</div>
                    </div>
                    <div style="padding:26px 28px;font-size:14.5px;line-height:1.6;">
                      %s
                    </div>
                    <div style="padding:14px 28px;background:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;color:#64748b;text-align:center;">
                      © JobConnect Career Platform • Sent automatically, please do not reply.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(title, body);
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
