// ============================================================
// EMAIL NOTIFICATION SERVICE
// Package: com.hospital.optimizer.service
// Sends recommendation summaries via Spring Mail
// ============================================================

package com.hospital.optimizer.service;

import com.hospital.optimizer.dto.HospitalScoreDTO;
import com.hospital.optimizer.dto.RecommendationResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from:noreply@hospitaloptimizer.com}")
    private String fromAddress;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    /**
     * Sends the top-5 recommendation results to the patient/user.
     * Runs @Async so it never blocks the HTTP response.
     */
    @Async
    public void sendRecommendationEmail(String toEmail,
                                        String username,
                                        RecommendationResponseDTO response) {
        if (!mailEnabled) {
            log.debug("Email disabled. Skipping recommendation email to {}", toEmail);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Your Hospital Recommendations — " +
                    response.getPatientQuery().getTreatmentType());

            // Build HTML body using Thymeleaf template
            Context ctx = new Context();
            ctx.setVariable("username",  username);
            ctx.setVariable("response",  response);
            ctx.setVariable("topHosp",   response.getTopHospitals());
            ctx.setVariable("query",     response.getPatientQuery());
            ctx.setVariable("timestamp", response.getGeneratedAt()
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")));

            String htmlBody = templateEngine.process("email/recommendation-email", ctx);
            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("Recommendation email sent to {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send recommendation email to {}: {}", toEmail, e.getMessage());
            // Don't rethrow — email failure must never break the recommendation flow
        }
    }

    /**
     * Sends a welcome email after successful registration.
     */
    @Async
    public void sendWelcomeEmail(String toEmail, String username) {
        if (!mailEnabled) {
            log.debug("Email disabled. Skipping welcome email to {}", toEmail);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Welcome to Hospital Optimizer, " + username + "!");

            Context ctx = new Context();
            ctx.setVariable("username", username);
            String htmlBody = templateEngine.process("email/welcome-email", ctx);
            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("Welcome email sent to {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", toEmail, e.getMessage());
        }
    }
}
