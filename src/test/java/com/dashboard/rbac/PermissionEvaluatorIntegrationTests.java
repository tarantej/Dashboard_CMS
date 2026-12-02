package com.dashboard.rbac;

import static org.assertj.core.api.Assertions.assertThat;

import com.dashboard.DashboardUsers;
import com.dashboard.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class PermissionEvaluatorIntegrationTests
{
    @Autowired
    private PermissionEvaluator permissionEvaluator;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserPermissionOverrideRepository userPermissionOverrideRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Test
    void resolvesProjectManagerPermissionsFromDatabase() {

        // Create a temporary Project Manager test user
        DashboardUsers user = new DashboardUsers();
        user.setUsername("rbac-test-" + UUID.randomUUID());
        user.setPassword("integration-test-only");
        user.setUserRole("PROJECT_MANAGER");

        // Persist the user and obtain its generated ID
        DashboardUsers savedUser = userRepository.saveAndFlush(user);

        Integer userId = savedUser.getUserId();

        // Verify permissions using actual PostgreSQL records
        boolean canViewProjects =
                permissionEvaluator.hasSystemPermission(
                        userId, "PROJECTS_VIEW");

        boolean canDeleteProjects =
                permissionEvaluator.hasSystemPermission(
                        userId, "PROJECTS_DELETE");

        assertThat(canViewProjects).isTrue();
        assertThat(canDeleteProjects).isFalse();
    }

    @Test
    void employeeCanOnlyAccessProfileAndAccountSettings() {

        // Create a temporary Employee account
        DashboardUsers user = new DashboardUsers();
        user.setUsername("employee-test-" + UUID.randomUUID());
        user.setPassword("integration-test-only");
        user.setUserRole("EMPLOYEE");

        DashboardUsers savedUser = userRepository.saveAndFlush(user);
        Integer userId = savedUser.getUserId();

        // Personal account permissions
        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "PROFILE_VIEW")).isTrue();

        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "ACCOUNT_SETTINGS_VIEW")).isTrue();

        // Dashboard must not be accessible
        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "DASHBOARD_VIEW")).isFalse();

        // Content and administration must not be accessible
        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "PROJECTS_VIEW")).isFalse();

        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "EMPLOYEE_MANAGEMENT_VIEW")).isFalse();

        assertThat(permissionEvaluator.hasSystemPermission(
                userId, "SYSTEM_SETTINGS_VIEW")).isFalse();
    }


    @Test
    void employeeAllowOverrideGrantsProjectAccess() {

        DashboardUsers user = new DashboardUsers();
        user.setUsername("employee-override-" + UUID.randomUUID());
        user.setPassword("integration-test-only");
        user.setUserRole("EMPLOYEE");

        DashboardUsers savedUser = userRepository.saveAndFlush(user);

        saveOverride(savedUser, "PROJECTS_VIEW", PermissionEffect.ALLOW);

        assertThat(permissionEvaluator.hasSystemPermission(
                savedUser.getUserId(), "PROJECTS_VIEW")).isTrue();
    }

    @Test
    void projectManagerDenyOverrideRevokesProjectAccess() {

        DashboardUsers user = new DashboardUsers();
        user.setUsername("pm-override-" + UUID.randomUUID());
        user.setPassword("integration-test-only");
        user.setUserRole("PROJECT_MANAGER");

        DashboardUsers savedUser = userRepository.saveAndFlush(user);

        // Confirm the role default grants access
        assertThat(permissionEvaluator.hasSystemPermission(
                savedUser.getUserId(), "PROJECTS_VIEW")).isTrue();

        // Explicit user DENY must override the role grant
        saveOverride(savedUser, "PROJECTS_VIEW", PermissionEffect.DENY);

        assertThat(permissionEvaluator.hasSystemPermission(
                savedUser.getUserId(), "PROJECTS_VIEW")).isFalse();
    }

    private void saveOverride(
            DashboardUsers user,
            String permissionKey,
            PermissionEffect effect) {

        Permission permission = permissionRepository
                .findByPermissionKey(permissionKey)
                .orElseThrow(() ->
                        new IllegalStateException("Permission not found: " + permissionKey));

        UserPermissionOverride override = new UserPermissionOverride();
        override.setUser(user);
        override.setPermission(permission);
        override.setEffect(effect);

        userPermissionOverrideRepository.saveAndFlush(override);
    }

}