package com.dashboard.rbac;

import com.dashboard.DashboardUsers;
import com.dashboard.Project;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "project_memberships",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_project_memberships_project_user",
                columnNames = {"project_id", "user_id"}),
        indexes = {
                @Index(name = "idx_project_memberships_project", columnList = "project_id"),
                @Index(name = "idx_project_memberships_user", columnList = "user_id")
        })
public class ProjectMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_membership_id")
    private Integer projectMembershipId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private DashboardUsers user;

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_role", nullable = false, length = 30)
    private ProjectMembershipRole membershipRole = ProjectMembershipRole.MEMBER;

    public Integer getProjectMembershipId() {
        return projectMembershipId;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public DashboardUsers getUser() {
        return user;
    }

    public void setUser(DashboardUsers user) {
        this.user = user;
    }

    public ProjectMembershipRole getMembershipRole() {
        return membershipRole;
    }

    public void setMembershipRole(ProjectMembershipRole membershipRole) {
        this.membershipRole = membershipRole;
    }
}
