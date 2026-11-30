package com.dashboard.rbac;

import com.dashboard.Project;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, Integer> {
    List<ProjectMembership> findByProject(Project project);
    List<ProjectMembership> findByUser_UserId(Integer userId);
}
