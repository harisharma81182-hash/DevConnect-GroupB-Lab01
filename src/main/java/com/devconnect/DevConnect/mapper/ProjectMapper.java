package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.project.ProjectMemberResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectSummaryDTO;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;

import java.util.List;

/** Entity -> DTO conversion for projects. Used only by the service layer. */
public final class ProjectMapper {

    private ProjectMapper() {}

    public static ProjectResponseDTO toResponse(Project p) {
        List<ProjectMemberResponseDTO> members = p.getMembers().stream()
                .map(ProjectMapper::toMember)
                .toList();
        return new ProjectResponseDTO(
                p.getProjectId(),
                p.getTitle(),
                p.getDescription(),
                p.getStatus(),
                DeveloperMapper.toRef(p.getOwner()),
                members,
                p.getCreatedAt(),
                p.getUpdatedAt());
    }

    public static ProjectSummaryDTO toSummary(Project p) {
        return new ProjectSummaryDTO(
                p.getProjectId(),
                p.getTitle(),
                p.getStatus(),
                DeveloperMapper.toRef(p.getOwner()),
                p.getMembers().size());
    }

    private static ProjectMemberResponseDTO toMember(ProjectMember m) {
        return new ProjectMemberResponseDTO(
                m.getDeveloper().getDeveloperId(),
                m.getDeveloper().getName(),
                m.getMemberRole(),
                m.getJoinedAt());
    }
}
