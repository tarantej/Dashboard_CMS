package com.dashboard.rbac;

import com.dashboard.DashboardUsers;
import com.dashboard.repository.UserRepository;
import org.springframework.stereotype.Service;

/**
 * Evaluates system-level permissions only. Project-scoped checks will be added
 * after the project pilot defines the remaining project-specific rules.
 *
 * Precedence: an explicit user override wins over the role default; absent
 * permissions deny access. Project membership cannot grant a system permission.
 */
@Service
public class PermissionEvaluator {

    private final UserRepository userRepository;
    private final UserPermissionOverrideRepository userPermissionOverrideRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public PermissionEvaluator(
            UserRepository userRepository,
            UserPermissionOverrideRepository userPermissionOverrideRepository,
            RolePermissionRepository rolePermissionRepository) {
        this.userRepository = userRepository;
        this.userPermissionOverrideRepository = userPermissionOverrideRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    public boolean hasSystemPermission(Integer userId, String permissionKey) {
        DashboardUsers user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return userPermissionOverrideRepository
                .findByUser_UserIdAndPermission_PermissionKey(userId, permissionKey)
                .map(override -> override.getEffect() == PermissionEffect.ALLOW)
                .orElseGet(() -> rolePermissionRepository
                        .findByRole_RoleAndPermission_PermissionKey(user.getUserRole(), permissionKey)
                        .map(RolePermission::isGranted)
                        .orElse(false));
    }
}
