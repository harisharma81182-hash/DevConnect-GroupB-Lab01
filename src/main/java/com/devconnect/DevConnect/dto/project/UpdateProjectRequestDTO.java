package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * PUT /api/v1/projects/{id} - full replacement.
 * Required: title, description, status, ownerId.
 * members replaces the member list; leaving it out (or null) removes all members.
 */
public record UpdateProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {}
