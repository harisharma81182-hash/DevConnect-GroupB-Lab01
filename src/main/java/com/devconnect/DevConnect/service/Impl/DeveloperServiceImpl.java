package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.DeveloperMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private static final String DEFAULT_SKILL_CATEGORY = "General";

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository,
                                SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    public List<DeveloperSummaryDTO> getAllDevelopers() {
        return developerRepository.findAll(Sort.by("developerId")).stream()
                .map(DeveloperMapper::toSummary)
                .toList();
    }

    @Override
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        return DeveloperResponseDTO.from(findDeveloper(developerId));
    }

    @Override
    public List<DeveloperSummaryDTO> getDevelopersBySkill(String skill) {
        String name = requireText(skill, "skill");
        return developerRepository.findDevelopersBySkill(name).stream()
                .map(DeveloperMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO request) {
        String name = requireText(request.getName(), "name");
        String email = requireText(request.getEmail(), "email");
        String phone = requireText(request.getPhoneNumber(), "phoneNumber");
        String bio = requireText(request.getBio(), "bio");
        String gitHub = blankToNull(request.getGitHubUrl());
        String linkedIn = blankToNull(request.getLinkedInUrl());
        checkExperience(request.getYearsOfExperience());

        // Checks and lookups run before the entity is changed
        ensureUnique(email, phone, linkedIn, gitHub, null);
        List<Skill> skills = resolveSkills(request.getSkills());

        Developer developer = new Developer();
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setCity(blankToNull(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(gitHub);
        developer.setLinkedInURL(linkedIn);
        developer.setSkills(skills);

        Developer saved = developerRepository.saveAndFlush(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId,
                                                 UpdateDeveloperRequestDTO request) {
        Developer developer = findDeveloper(developerId);

        String name = requireText(request.name(), "name");
        String email = requireText(request.email(), "email");
        String phone = requireText(request.phoneNumber(), "phoneNumber");
        String bio = requireText(request.bio(), "bio");
        String gitHub = blankToNull(request.gitHubUrl());
        String linkedIn = blankToNull(request.linkedInUrl());
        checkExperience(request.yearsOfExperience());

        ensureUnique(email, phone, linkedIn, gitHub, developerId);
        List<Skill> skills = resolveSkills(request.skills());

        // Full replace: every field is overwritten, id and createdAt are kept
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setCity(blankToNull(request.city()));
        developer.setYearsOfExperience(request.yearsOfExperience());
        developer.setGithubInURL(gitHub);
        developer.setLinkedInURL(linkedIn);
        developer.setSkills(skills);

        // flush so @PreUpdate runs and the response shows the new updatedAt
        return DeveloperResponseDTO.from(developerRepository.saveAndFlush(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId,
                                                PatchDeveloperRequestDTO request) {
        Developer developer = findDeveloper(developerId);

        // null = keep the current value
        String name = request.name() == null
                ? developer.getName() : requireText(request.name(), "name");
        String email = request.email() == null
                ? developer.getEmail() : requireText(request.email(), "email");
        String phone = request.phoneNumber() == null
                ? developer.getPhoneNumber() : requireText(request.phoneNumber(), "phoneNumber");
        String bio = request.bio() == null
                ? developer.getBio() : requireText(request.bio(), "bio");
        String city = request.city() == null
                ? developer.getCity() : blankToNull(request.city());
        String gitHub = request.gitHubUrl() == null
                ? developer.getGithubInURL() : blankToNull(request.gitHubUrl());
        String linkedIn = request.linkedInUrl() == null
                ? developer.getLinkedInURL() : blankToNull(request.linkedInUrl());
        checkExperience(request.yearsOfExperience());

        ensureUnique(email, phone, linkedIn, gitHub, developerId);
        List<Skill> skills = request.skills() == null ? null : resolveSkills(request.skills());

        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setCity(city);
        developer.setGithubInURL(gitHub);
        developer.setLinkedInURL(linkedIn);
        if (request.yearsOfExperience() != null) {
            developer.setYearsOfExperience(request.yearsOfExperience());
        }
        if (skills != null) {
            developer.setSkills(skills);
        }

        return DeveloperResponseDTO.from(developerRepository.saveAndFlush(developer));
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private Developer findDeveloper(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Developer with id " + id + " not found"));
    }

    /** 409 if another developer already uses this email/phone/LinkedIn/GitHub. */
    private void ensureUnique(String email, String phone, String linkedIn,
                              String gitHub, Long selfId) {
        if (takenByOther(developerRepository.findByEmail(email), selfId)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }
        if (takenByOther(developerRepository.findByPhoneNumber(phone), selfId)) {
            throw new ConflictException("Phone number '" + phone + "' is already registered");
        }
        if (linkedIn != null
                && takenByOther(developerRepository.findByLinkedInURL(linkedIn), selfId)) {
            throw new ConflictException("LinkedIn URL is already used by another developer");
        }
        if (gitHub != null
                && takenByOther(developerRepository.findByGithubInURL(gitHub), selfId)) {
            throw new ConflictException("GitHub URL is already used by another developer");
        }
    }

    private boolean takenByOther(Optional<Developer> found, Long selfId) {
        return found.filter(d -> !d.getDeveloperId().equals(selfId)).isPresent();
    }

    /** Turns skill names into Skill entities, reusing existing ones (case-insensitive). */
    private List<Skill> resolveSkills(List<String> names) {
        Map<String, Skill> result = new LinkedHashMap<>();
        if (names == null) {
            return new ArrayList<>();
        }
        for (String raw : names) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String name = raw.trim();
            String key = name.toLowerCase();
            if (result.containsKey(key)) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(
                            new Skill(name, DEFAULT_SKILL_CATEGORY)));
            result.put(key, skill);
        }
        return new ArrayList<>(result.values());
    }

    private void checkExperience(Double years) {
        if (years != null && years < 0) {
            throw new BadRequestException("yearsOfExperience cannot be negative");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("'" + field + "' is required and must not be blank");
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
