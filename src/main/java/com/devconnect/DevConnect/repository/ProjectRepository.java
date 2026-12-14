package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // Duplicate rule: one owner cannot have two projects with the same title
    boolean existsByOwnerDeveloperIdAndTitleIgnoreCase(Long ownerId, String title);

    boolean existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(
            Long ownerId, String title, Long projectId);

    /**
     * Projects a developer is part of: as owner (Project.owner)
     * or as a member (Project.members -> ProjectMember.developer).
     */
    @Query("SELECT DISTINCT p FROM Project p"
            + " LEFT JOIN p.members m"
            + " LEFT JOIN m.developer md"
            + " WHERE p.owner.developerId = :developerId"
            + " OR md.developerId = :developerId"
            + " ORDER BY p.projectId")
    List<Project> findProjectsByDeveloper(@Param("developerId") Long developerId);

    /**
     * Project skill search. Project has no skill field of its own, so a project
     * matches when its owner or any member has the skill. DISTINCT removes the
     * duplicate rows the collection joins create.
     */
    @Query("SELECT DISTINCT p FROM Project p"
            + " JOIN p.owner o"
            + " LEFT JOIN o.skills os"
            + " LEFT JOIN p.members m"
            + " LEFT JOIN m.developer md"
            + " LEFT JOIN md.skills ms"
            + " WHERE LOWER(os.name) = LOWER(:skill)"
            + " OR LOWER(ms.name) = LOWER(:skill)"
            + " ORDER BY p.projectId")
    List<Project> findProjectsBySkill(@Param("skill") String skill);
}
