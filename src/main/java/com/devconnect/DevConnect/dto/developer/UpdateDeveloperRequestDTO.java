package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/**
 * PUT /api/v1/developers/{id} - full replacement.
 * Required: name, email, phoneNumber, bio.
 * Optional fields that are left out (or null) are CLEARED, and skills left out means "no skills".
 */
public record UpdateDeveloperRequestDTO(
        String name,
        String email,
        String phoneNumber,
        String bio,
        String city,
        Double yearsOfExperience,
        String gitHubUrl,
        String linkedInUrl,
        List<String> skills
) {}
