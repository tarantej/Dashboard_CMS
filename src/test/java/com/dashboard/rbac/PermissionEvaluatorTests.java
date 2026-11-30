package com.dashboard.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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
    private static final String PERMISSION_KEY = "projects.update";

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
    void explicitDenyOverridesGrantedRolePermission() {
        DashboardUsers user = mock(DashboardUsers.class);
        UserPermissionOverride override = new UserPermissionOverride();
        override.setEffect(PermissionEffect.DENY);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, PERMISSION_KEY))
                .thenReturn(Optional.of(override));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, PERMISSION_KEY)).isFalse();
    }

    @Test
    void explicitAllowOverridesRoleDefault() {
        DashboardUsers user = mock(DashboardUsers.class);
        UserPermissionOverride override = new UserPermissionOverride();
        override.setEffect(PermissionEffect.ALLOW);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, PERMISSION_KEY))
                .thenReturn(Optional.of(override));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, PERMISSION_KEY)).isTrue();
    }

    @Test
    void usesRoleDefaultWhenNoIndividualOverrideExists() {
        DashboardUsers user = userWithRole("PROJECT_MANAGER");
        RolePermission rolePermission = new RolePermission();
        rolePermission.setGranted(true);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, PERMISSION_KEY))
                .thenReturn(Optional.empty());
        when(rolePermissionRepository
                .findByRole_RoleAndPermission_PermissionKey("PROJECT_MANAGER", PERMISSION_KEY))
                .thenReturn(Optional.of(rolePermission));

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, PERMISSION_KEY)).isTrue();
    }

    @Test
    void deniesWhenNoOverrideOrRolePermissionExists() {
        DashboardUsers user = userWithRole("INTERN");

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(USER_ID, PERMISSION_KEY))
                .thenReturn(Optional.empty());
        when(rolePermissionRepository
                .findByRole_RoleAndPermission_PermissionKey("INTERN", PERMISSION_KEY))
                .thenReturn(Optional.empty());

        assertThat(permissionEvaluator.hasSystemPermission(USER_ID, PERMISSION_KEY)).isFalse();
    }

    @Test
    void rejectsUnknownUsers() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionEvaluator.hasSystemPermission(USER_ID, PERMISSION_KEY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User not found");
    }

    private DashboardUsers userWithRole(String role) {
        DashboardUsers user = mock(DashboardUsers.class);
        when(user.getUserRole()).thenReturn(role);
        return user;
    }
}
