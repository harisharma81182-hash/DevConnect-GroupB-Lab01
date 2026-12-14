package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.developer.DeveloperRefDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;

import java.util.List;

/**
 * Entity -> list/reference DTOs for developers. Used only by the service layer.
 * Single-developer responses use DeveloperResponseDTO.from(...) from the starter.
 */
public final class DeveloperMapper {

    private DeveloperMapper() {}

    public static DeveloperSummaryDTO toSummary(Developer d) {
        return new DeveloperSummaryDTO(
                d.getDeveloperId(),
                d.getName(),
                d.getEmail(),
                d.getCity(),
                d.getYearsOfExperience(),
                skillNames(d));
    }

    public static DeveloperRefDTO toRef(Developer d) {
        return new DeveloperRefDTO(d.getDeveloperId(), d.getName());
    }

    private static List<String> skillNames(Developer d) {
        if (d.getSkills() == null) {
            return List.of();
        }
        return d.getSkills().stream().map(Skill::getName).sorted().toList();
    }
}
