package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperRefDTO;
import com.devconnect.DevConnect.model.ProjectStatus;

import java.time.LocalDateTime;
import java.util.List;

/** Full project, returned for a single project. */
public record ProjectResponseDTO(
        Long projectId,
        String title,
        String description,
        ProjectStatus status,
        DeveloperRefDTO owner,
        List<ProjectMemberResponseDTO> members,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
