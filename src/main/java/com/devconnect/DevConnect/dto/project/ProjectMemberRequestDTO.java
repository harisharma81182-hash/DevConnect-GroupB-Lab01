package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

/** One collaborator. role is ADMIN, MENTOR or CONTRIBUTOR (default CONTRIBUTOR). */
public record ProjectMemberRequestDTO(Long developerId, MemberRole role) {}
