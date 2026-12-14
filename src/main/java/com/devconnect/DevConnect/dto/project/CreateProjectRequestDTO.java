package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * POST /api/v1/projects
 * Required: title, description, ownerId. status defaults to OPEN. members is optional.
 */
public record CreateProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {}
