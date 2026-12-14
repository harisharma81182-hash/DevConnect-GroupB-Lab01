package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * findAll / findById / save / existsById come from JpaRepository.
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // Derived queries, used for the duplicate checks (email, phone, LinkedIn, GitHub are unique)
    Optional<Developer> findByEmail(String email);

    Optional<Developer> findByPhoneNumber(String phoneNumber);

    Optional<Developer> findByLinkedInURL(String linkedInURL);

    Optional<Developer> findByGithubInURL(String githubInURL);

    /**
     * Skill search. JPQL uses entity/field names: Developer.skills is a
     * ManyToMany to Skill, so we join it and compare Skill.name.
     * DISTINCT stops a developer showing up twice.
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s"
            + " WHERE LOWER(s.name) = LOWER(:skill)"
            + " ORDER BY d.developerId")
    List<Developer> findDevelopersBySkill(@Param("skill") String skill);
}
