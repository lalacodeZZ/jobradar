package in.jobradar.service;

import in.jobradar.model.AlertSubscription;
import in.jobradar.model.JobListing;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailDigestService {

    public record DeliveryResult(boolean sent, String note) {
    }

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final RecommendationService recommendationService;
    private final Map<String, AlertSubscription> subscribers = new ConcurrentHashMap<>();

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${jobradar.mail.from:alerts@jobradar.in}")
    private String fromAddress;

    public EmailDigestService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            RecommendationService recommendationService) {
        this.mailSenderProvider = mailSenderProvider;
        this.recommendationService = recommendationService;
    }

    public void registerSubscriber(AlertSubscription subscription) {
        subscribers.put(subscription.getId(), subscription);
    }

    public Collection<AlertSubscription> getSubscribers() {
        return subscribers.values();
    }

    public DeliveryResult sendImmediateDigest(AlertSubscription subscriber, List<JobListing> matchedJobs) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || mailUsername == null || mailUsername.isBlank()
                || mailPassword == null || mailPassword.isBlank()) {
            return new DeliveryResult(
                    false,
                    "Set SMTP_USER and SMTP_PASS environment variables to deliver emails directly to inboxes."
            );
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            String safeFrom = (fromAddress != null && !fromAddress.isBlank()) ? fromAddress : mailUsername;
            helper.setFrom(safeFrom);
            helper.setTo(subscriber.getEmail());
            helper.setSubject("[jobradar.in] Your " + subscriber.getCadence()
                    + " India tech job digest (" + matchedJobs.size() + " roles)");

            StringBuilder html = new StringBuilder();
            html.append("<div style='font-family:ui-monospace,SFMono-Regular,Menlo,monospace;max-width:620px;color:#09090b;line-height:1.6;'>");
            html.append("<p>Hi ").append(escapeHtml(subscriber.getFirstName())).append(",</p>");
            html.append("<p>Here are your matched India company &amp; startup openings with direct apply links:</p>");

            for (JobListing job : matchedJobs) {
                html.append("<div style='margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid #e4e4e7;'>");
                html.append("<div style='font-weight:600;color:#09090b;'>")
                        .append(escapeHtml(job.company()))
                        .append(" — ")
                        .append(escapeHtml(job.title()))
                        .append("</div>");
                html.append("<div style='font-size:13px;color:#52525b;margin:4px 0;'>")
                        .append(escapeHtml(job.city()))
                        .append(" · ")
                        .append(escapeHtml(job.workMode()))
                        .append(" · ")
                        .append(escapeHtml(job.compensation()))
                        .append(" · ")
                        .append(escapeHtml(String.join(", ", job.skills())))
                        .append("</div>");
                html.append("<a href='").append(escapeHtml(job.applyUrl()))
                        .append("' style='color:#2563eb;font-size:13px;text-decoration:underline;'>Apply directly &rarr;</a>");
                html.append("</div>");
            }

            html.append("<p style='font-size:12px;color:#71717a;'>Subscribed for ")
                    .append(escapeHtml(subscriber.getCadence()))
                    .append(" updates at jobradar.in</p>");
            html.append("</div>");

            helper.setText(html.toString(), true);
            mailSender.send(message);

            return new DeliveryResult(
                    true,
                    "Digest email with " + matchedJobs.size() + " apply links sent to " + subscriber.getEmail() + "."
            );
        } catch (Exception ex) {
            return new DeliveryResult(false, "SMTP delivery failed: " + ex.getMessage());
        }
    }

    @Scheduled(cron = "${jobradar.alerts.daily-cron}", zone = "${jobradar.alerts.timezone}")
    public void runDailyIstDigest() {
        dispatchScheduledDigests("daily");
    }

    @Scheduled(cron = "${jobradar.alerts.weekly-cron}", zone = "${jobradar.alerts.timezone}")
    public void runWeeklyIstDigest() {
        dispatchScheduledDigests("weekly");
    }

    private void dispatchScheduledDigests(String cadence) {
        for (AlertSubscription subscriber : subscribers.values()) {
            if (subscriber.isActive() && cadence.equalsIgnoreCase(subscriber.getCadence())) {
                List<JobListing> jobs = recommendationService.matchJobsForRole(subscriber.getRoleFocus(), 6);
                sendImmediateDigest(subscriber, jobs);
            }
        }
    }

    private String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
