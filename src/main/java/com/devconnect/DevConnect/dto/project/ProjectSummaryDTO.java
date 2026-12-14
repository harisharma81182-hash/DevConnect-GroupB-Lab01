package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperRefDTO;
import com.devconnect.DevConnect.model.ProjectStatus;

/** Lighter project item, returned in lists. */
public record ProjectSummaryDTO(
        Long projectId,
        String title,
        ProjectStatus status,
        DeveloperRefDTO owner,
        int memberCount
) {}
