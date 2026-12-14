package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/**
 * PATCH /api/v1/developers/{id} - partial update.
 * A field that is omitted OR sent as null is left unchanged.
 * To clear an optional text field (city, gitHubUrl, linkedInUrl) send "".
 * Required fields (name, email, phoneNumber, bio) cannot be cleared: "" gives 400.
 * skills, when present, replaces the whole skill list ([] removes all skills).
 */
public record PatchDeveloperRequestDTO(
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
