package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class DeveloperResponseDTO {

    private Long id;
    private String name;
    private String email;
    private String phoneNumber;
    private String city;
    private String bio;
    private Double yearsOfExperience;
    private String githubUrl;
    private String linkedinUrl;
    private List<String> skills;    // Flattened from Set<Skill> — client gets names only
//    private int activeProjectCount; // Computed field — not a column in the developer table
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    // -------------------------------------------------------------------------
    // Static Factory Method
    // -------------------------------------------------------------------------

    /**
     * Creates a {@link DeveloperResponseDTO} from a {@link Developer} entity.
     *
     * This is a static factory method, not a mapper class. For the scale of
     * DevConnect, in-class mapping is clear and maintainable. If the project
     * grows to need more complex mapping, a dedicated mapper (MapStruct) is
     * the recommended next step.
     *
     * @param developer the Developer entity loaded from the repository; must not be null
     * @return a fully populated DeveloperResponse
     */
    public static DeveloperResponseDTO from(Developer developer) {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.id = developer.getDeveloperId();
        response.name = developer.getName();
        response.email = developer.getEmail();
        response.phoneNumber = developer.getPhoneNumber();
        response.city = developer.getCity();
        response.bio = developer.getBio();
        response.yearsOfExperience = developer.getYearsOfExperience();
        response.githubUrl = developer.getGithubInURL();
        response.linkedinUrl = developer.getLinkedInURL();

        // Map the Set<Skill> to a List<String> of skill names
        // The null check guards against lazy-loading scenarios where skills
        // might not have been fetched from the database yet.
        if (developer.getSkills() != null) {
            response.skills = developer.getSkills()
                    .stream()
                    .map(skill -> skill.getName())
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.skills = List.of();
        }

        // Compute the number of active project memberships.
        // ProjectMember has a status field; we count only ACTIVE memberships.
//        if (developer.getProjectMembers() != null) {
//            response.activeProjectCount = (int) developer.getProjectMembers()
//                    .stream()
//                    .filter(pm -> "ACTIVE".equals(pm.getStatus()))
//                    .count();
//        } else {
//            response.activeProjectCount = 0;
//        }

        response.createdAt = developer.getCreatedAt();
        response.updatedAt = developer.getUpdatedAt();

        return response;
    }

    // -------------------------------------------------------------------------
    // Getters (added: without them Jackson returned an empty {} response)
    // -------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getCity() {
        return city;
    }

    public String getBio() {
        return bio;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
