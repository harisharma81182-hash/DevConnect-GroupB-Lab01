package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectSummaryDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.ProjectMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    public List<ProjectSummaryDTO> getAllProjects() {
        return projectRepository.findAll(Sort.by("projectId")).stream()
                .map(ProjectMapper::toSummary)
                .toList();
    }

    @Override
    public ProjectResponseDTO getProjectById(Long projectId) {
        return ProjectMapper.toResponse(findProject(projectId));
    }

    @Override
    public List<ProjectSummaryDTO> getProjectsBySkill(String skill) {
        String name = requireText(skill, "skill");
        return projectRepository.findProjectsBySkill(name).stream()
                .map(ProjectMapper::toSummary)
                .toList();
    }

    @Override
    public List<ProjectSummaryDTO> getProjectsByDeveloper(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer with id " + developerId + " not found");
        }
        return projectRepository.findProjectsByDeveloper(developerId).stream()
                .map(ProjectMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO addProject(CreateProjectRequestDTO request) {
        String title = requireText(request.title(), "title");
        String description = requireText(request.description(), "description");
        Developer owner = findDeveloper(requireId(request.ownerId(), "ownerId"));
        Long ownerId = owner.getDeveloperId();

        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCase(ownerId, title)) {
            throw new ConflictException(
                    "Developer " + ownerId + " already owns a project titled '" + title + "'");
        }
        Map<Long, ProjectMember> members = resolveMembers(request.members(), ownerId);

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(description);
        project.setStatus(request.status() == null ? ProjectStatus.OPEN : request.status());
        project.setOwner(owner);
        applyMembers(project, members);

        return ProjectMapper.toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO request) {
        Project project = findProject(projectId);

        String title = requireText(request.title(), "title");
        String description = requireText(request.description(), "description");
        if (request.status() == null) {
            throw new BadRequestException("'status' is required for a full update (PUT)");
        }
        Developer owner = findDeveloper(requireId(request.ownerId(), "ownerId"));
        Long ownerId = owner.getDeveloperId();

        checkDuplicateTitle(ownerId, title, projectId);
        // members missing = empty list (full replace)
        Map<Long, ProjectMember> members = resolveMembers(request.members(), ownerId);

        project.setTitle(title);
        project.setDescription(description);
        project.setStatus(request.status());
        project.setOwner(owner);
        applyMembers(project, members);

        return ProjectMapper.toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO request) {
        Project project = findProject(projectId);

        // null = keep the current value
        String title = request.title() == null
                ? project.getTitle() : requireText(request.title(), "title");
        String description = request.description() == null
                ? project.getDescription() : requireText(request.description(), "description");
        Developer owner = request.ownerId() == null
                ? project.getOwner() : findDeveloper(request.ownerId());
        Long ownerId = owner.getDeveloperId();

        checkDuplicateTitle(ownerId, title, projectId);
        Map<Long, ProjectMember> members = request.members() == null
                ? null : resolveMembers(request.members(), ownerId);

        project.setTitle(title);
        project.setDescription(description);
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        project.setOwner(owner);

        if (members != null) {
            applyMembers(project, members);
        } else {
            // If the new owner was a member, drop that membership (owner is not a member)
            project.getMembers().removeIf(
                    m -> m.getDeveloper().getDeveloperId().equals(ownerId));
        }

        return ProjectMapper.toResponse(projectRepository.saveAndFlush(project));
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Project with id " + id + " not found"));
    }

    private Developer findDeveloper(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Developer with id " + id + " not found"));
    }

    private void checkDuplicateTitle(Long ownerId, String title, Long projectId) {
        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(
                ownerId, title, projectId)) {
            throw new ConflictException(
                    "Developer " + ownerId + " already owns a project titled '" + title + "'");
        }
    }

    /**
     * Validates the requested members and looks each developer up.
     * Returns new (not yet attached) ProjectMember objects keyed by developer id.
     */
    private Map<Long, ProjectMember> resolveMembers(List<ProjectMemberRequestDTO> requests,
                                                    Long ownerId) {
        Map<Long, ProjectMember> result = new LinkedHashMap<>();
        if (requests == null) {
            return result;
        }
        for (ProjectMemberRequestDTO req : requests) {
            if (req == null || req.developerId() == null) {
                throw new BadRequestException("Each member needs a developerId");
            }
            Long devId = req.developerId();
            if (devId.equals(ownerId)) {
                throw new BadRequestException(
                        "Developer " + devId + " is the owner and must not be listed in members");
            }
            if (req.role() == MemberRole.OWNER) {
                throw new BadRequestException(
                        "Role OWNER is reserved for the owner; use ADMIN, MENTOR or CONTRIBUTOR");
            }
            if (result.containsKey(devId)) {
                throw new BadRequestException(
                        "Developer " + devId + " is listed more than once in members");
            }
            ProjectMember member = new ProjectMember();
            member.setDeveloper(findDeveloper(devId));
            member.setMemberRole(req.role() == null ? MemberRole.CONTRIBUTOR : req.role());
            result.put(devId, member);
        }
        return result;
    }

    /**
     * Makes project.members match the wanted map without deleting and
     * re-inserting rows that stay (that would break the unique constraint).
     */
    private void applyMembers(Project project, Map<Long, ProjectMember> wanted) {
        project.getMembers().removeIf(
                m -> !wanted.containsKey(m.getDeveloper().getDeveloperId()));

        for (ProjectMember existing : project.getMembers()) {
            ProjectMember w = wanted.remove(existing.getDeveloper().getDeveloperId());
            existing.setMemberRole(w.getMemberRole());
        }
        for (ProjectMember member : wanted.values()) {
            member.setProject(project);
            project.getMembers().add(member);
        }
    }

    private static Long requireId(Long id, String field) {
        if (id == null) {
            throw new BadRequestException("'" + field + "' is required");
        }
        return id;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("'" + field + "' is required and must not be blank");
        }
        return value.trim();
    }
}
