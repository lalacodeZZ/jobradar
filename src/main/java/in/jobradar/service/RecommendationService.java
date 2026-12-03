package in.jobradar.service;

import in.jobradar.data.IndiaJobsCatalog;
import in.jobradar.model.JobListing;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RecommendationService {

    private final IndiaJobsCatalog catalog;

    public RecommendationService(IndiaJobsCatalog catalog) {
        this.catalog = catalog;
    }

    public List<JobListing> matchJobsForRole(String roleFocus, int limit) {
        String normalized = roleFocus == null ? "grad" : roleFocus.trim().toLowerCase();

        return catalog.getAllJobs().stream()
                .filter(job -> {
                    if ("internship".equals(normalized) || "intern".equals(normalized)) {
                        return "internship".equals(job.category());
                    }
                    if ("experienced".equals(normalized)) {
                        return "experienced".equals(job.category());
                    }
                    return !"internship".equals(job.category());
                })
                .limit(limit)
                .toList();
    }
}
