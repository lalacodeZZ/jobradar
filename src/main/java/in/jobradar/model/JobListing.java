package in.jobradar.model;

import java.util.List;

public record JobListing(
        String id,
        String company,
        String stage,
        String sector,
        String title,
        String category,
        String city,
        String workMode,
        String compensation,
        String experience,
        List<String> skills,
        String applyUrl
) {
}
