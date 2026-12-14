package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * PATCH /api/v1/projects/{id} - partial update.
 * Omitted OR null fields are left unchanged. title/description cannot be blank.
 * members, when present, replaces the whole member list ([] removes all members).
 */
public record PatchProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {}
