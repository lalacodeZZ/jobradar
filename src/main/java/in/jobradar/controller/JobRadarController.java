package in.jobradar.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import in.jobradar.data.IndiaJobsCatalog;
import in.jobradar.model.AlertSubscription;
import in.jobradar.model.JobListing;
import in.jobradar.service.EmailDigestService;
import in.jobradar.service.RecommendationService;
import jakarta.annotation.PostConstruct;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1")
public class JobRadarController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final DateTimeFormatter IST_FORMATTER =
            DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss 'IST'", Locale.ENGLISH);
    private static final Path STORE_PATH = Path.of("data", "alerts.json");

    private final IndiaJobsCatalog catalog;
    private final RecommendationService recommendationService;
    private final EmailDigestService emailDigestService;
    private final ObjectMapper objectMapper;

    public JobRadarController(
            IndiaJobsCatalog catalog,
            RecommendationService recommendationService,
            EmailDigestService emailDigestService,
            ObjectMapper objectMapper) {
        this.catalog = catalog;
        this.recommendationService = recommendationService;
        this.emailDigestService = emailDigestService;
        this.objectMapper = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
    }

    @PostConstruct
    public void loadSavedSubscribers() {
        try {
            if (Files.exists(STORE_PATH)) {
                AlertSubscription[] loaded = objectMapper.readValue(STORE_PATH.toFile(), AlertSubscription[].class);
                for (AlertSubscription sub : loaded) {
                    if (sub.getId() != null) {
                        emailDigestService.registerSubscriber(sub);
                    }
                }
            }
        } catch (Exception ignored) {
            // Start cleanly even if store is absent or read-only
        }
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "ok", true,
                "service", "jobradar-spring-boot",
                "timestamp", formatIstTimestamp()
        );
    }

    @GetMapping("/jobs")
    public Map<String, Object> listJobs(@RequestParam(required = false, defaultValue = "all") String category) {
        List<JobListing> all = catalog.getAllJobs();
        String normalized = category.toLowerCase(Locale.ROOT);

        List<JobListing> filtered = all.stream()
                .filter(job -> {
                    if ("all".equals(normalized)) return true;
                    if ("grad".equals(normalized) || "new-grad".equals(normalized)) {
                        return !"internship".equals(job.category());
                    }
                    return normalized.equals(job.category());
                })
                .toList();

        long internships = all.stream().filter(j -> "internship".equals(j.category())).count();
        long fullTime = all.stream().filter(j -> !"internship".equals(j.category())).count();

        return Map.of(
                "jobs", filtered,
                "counts", Map.of(
                        "internships", internships,
                        "fullTime", fullTime,
                        "total", all.size()
                ),
                "lastUpdated", formatIstTimestamp()
        );
    }

    @PostMapping("/alerts")
    public ResponseEntity<Map<String, Object>> subscribe(@RequestBody Map<String, Object> payload) {
        String firstName = String.valueOf(payload.getOrDefault("firstName", "")).trim();
        String email = String.valueOf(payload.getOrDefault("email", "")).trim().toLowerCase(Locale.ROOT);
        String roleFocus = String.valueOf(payload.getOrDefault("roleFocus", "grad")).trim().toLowerCase(Locale.ROOT);
        String cadence = "weekly".equalsIgnoreCase(String.valueOf(payload.getOrDefault("cadence", "daily")))
                ? "weekly"
                : "daily";

        if (firstName.isEmpty() || firstName.length() > 60) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please enter your first name"));
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please enter a valid email"));
        }

        AlertSubscription subscription = new AlertSubscription(
                UUID.randomUUID().toString(),
                firstName,
                email,
                roleFocus,
                cadence
        );
        emailDigestService.registerSubscriber(subscription);
        persistSubscribers();

        List<JobListing> matchedJobs = recommendationService.matchJobsForRole(roleFocus, 6);
        EmailDigestService.DeliveryResult delivery = emailDigestService.sendImmediateDigest(subscription, matchedJobs);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("alert", subscription);
        response.put("matchedJobs", matchedJobs);
        response.put("emailSent", delivery.sent());
        response.put("emailNote", delivery.note());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private void persistSubscribers() {
        try {
            Files.createDirectories(STORE_PATH.getParent());
            objectMapper.writeValue(STORE_PATH.toFile(), emailDigestService.getSubscribers());
        } catch (Exception ignored) {
            // Safe no-op on read-only container filesystems
        }
    }

    private String formatIstTimestamp() {
        return ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(IST_FORMATTER);
    }
}
