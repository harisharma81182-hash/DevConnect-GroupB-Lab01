package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/** Lighter developer item, returned in lists (GET all, skill search). */
public record DeveloperSummaryDTO(
        Long developerId,
        String name,
        String email,
        String city,
        Double yearsOfExperience,
        List<String> skills
) {}
