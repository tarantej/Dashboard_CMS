package com.dashboard.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dashboard.DashboardUsers;
import com.dashboard.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionEvaluatorTests {

    private static final Integer USER_ID = 42;
    @Mock
    private UserRepository userRepository;

    @Mock
    private UserPermissionOverrideRepository userPermissionOverrideRepository;

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    private PermissionEvaluator permissionEvaluator;

    @BeforeEach
    void setUp() {
        permissionEvaluator = new PermissionEvaluator(
                userRepository,
                userPermissionOverrideRepository,
                rolePermissionRepository);
    }

    @Test
    void allowsGrantedPermissionForSuperAdmin() {
        assertRoleDecision("SUPER_ADMIN", "users.manage", true);
    }

    @Test
    void allowsGrantedPermissionForAdministrator() {
        assertRoleDecision("ADMINISTRATOR", "content.publish", true);
    }

    @Test
    void allowsGrantedPermissionForProjectManager() {
        assertRoleDecision("PROJECT_MANAGER", "projects.create", true);
    }

    @Test
    void deniesRevokedPermissionForProjectLead() {
        assertRoleDecision("PROJECT_LEAD", "projects.delete", false);
    }

    @Test
    void allowsGrantedPermissionForEmployee() {
        assertRoleDecision("EMPLOYEE", "dashboard.view", true);
    }

    @Test
    void deniesRevokedPermissionForIntern() {
        assertRoleDecision("INTERN", "projects.view", false);
    }

    @Test
    void deniesWhenNoOverrideOrRolePermissionExists() {
        DashboardUsers user = userWithRole("INTERN");
        String permissionKey = "reports.export";

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, permissionKey))
                .thenReturn(Optional.empty());
        when(rolePermissionRepository
                .findByRole_RoleAndPermission_PermissionKey("INTERN", permissionKey))
                .thenReturn(Optional.empty());

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, permissionKey)).isFalse();
    }

    @Test
    void explicitAllowOverridesRoleDefault() {
        DashboardUsers user = mock(DashboardUsers.class);
        String permissionKey = "projects.create";
        UserPermissionOverride override = overrideWith(PermissionEffect.ALLOW);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, permissionKey))
                .thenReturn(Optional.of(override));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, permissionKey)).isTrue();
        verifyNoInteractions(rolePermissionRepository);
    }

    @Test
    void explicitDenyOverridesRoleGrant() {
        DashboardUsers user = mock(DashboardUsers.class);
        String permissionKey = "projects.update";
        UserPermissionOverride override = overrideWith(PermissionEffect.DENY);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, permissionKey))
                .thenReturn(Optional.of(override));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, permissionKey)).isFalse();
        verifyNoInteractions(rolePermissionRepository);
    }

    @Test
    void rejectsUnknownUsers() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionEvaluator.hasSystemPermission(USER_ID, "dashboard.view"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User not found");
    }

    private void assertRoleDecision(String role, String permissionKey, boolean granted) {
        DashboardUsers user = userWithRole(role);
        RolePermission rolePermission = new RolePermission();
        rolePermission.setGranted(granted);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, permissionKey))
                .thenReturn(Optional.empty());
        when(rolePermissionRepository
                .findByRole_RoleAndPermission_PermissionKey(role, permissionKey))
                .thenReturn(Optional.of(rolePermission));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, permissionKey)).isEqualTo(granted);
    }

    private UserPermissionOverride overrideWith(PermissionEffect effect) {
        UserPermissionOverride override = new UserPermissionOverride();
        override.setEffect(effect);
        return override;
    }

    private DashboardUsers userWithRole(String role) {
        DashboardUsers user = mock(DashboardUsers.class);
        when(user.getUserRole()).thenReturn(role);
        return user;
    }
}
