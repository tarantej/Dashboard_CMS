package com.dashboard.service;

import com.dashboard.UserRole;
import com.dashboard.rbac.*;
import com.dashboard.repository.UserRoleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dashboard.DashboardUsers;
import com.dashboard.repository.UserRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RolePermissionService
{
    private final UserRoleRepository userRoleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserPermissionOverrideRepository userPermissionOverrideRepository;

    public RolePermissionService(
            UserRoleRepository userRoleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository,
            UserRepository userRepository,
            UserPermissionOverrideRepository userPermissionOverrideRepository) {

        this.userRoleRepository = userRoleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRepository = userRepository;
        this.userPermissionOverrideRepository = userPermissionOverrideRepository;
    }

    public List<UserRole> getAllRoles() {
        return userRoleRepository.findAllByOrderByIdAsc();
    }

    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll()
                .stream()
                .sorted((a, b) -> {
                    int moduleComparison =
                            a.getModuleName().compareToIgnoreCase(b.getModuleName());

                    return moduleComparison != 0
                            ? moduleComparison
                            : a.getAction().compareTo(b.getAction());
                })
                .toList();
    }

    public Map<String, Boolean> getRolePermissions(String role) {

        Set<String> grantedKeys = rolePermissionRepository
                .findAllByRole_Role(role)
                .stream()
                .filter(RolePermission::isGranted)
                .map(rp -> rp.getPermission().getPermissionKey())
                .collect(Collectors.toSet());

        return getAllPermissions().stream()
                .collect(Collectors.toMap(
                        Permission::getPermissionKey,
                        permission -> grantedKeys.contains(
                                permission.getPermissionKey())
                ));
    }

    @Transactional
    public void saveRolePermissions(String role, Map<String, Boolean> permissions) {

        if (permissions == null || permissions.isEmpty()) {
            throw new IllegalArgumentException("No role permissions supplied.");
        }

        UserRole selectedRole = userRoleRepository.findAllByOrderByIdAsc()
                .stream()
                .filter(r -> r.getRole().equals(role))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + role));

        permissions.forEach((permissionKey, granted) -> {

            Permission permission = permissionRepository
                    .findByPermissionKey(permissionKey)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Unknown permission: " + permissionKey));

            RolePermission rolePermission = rolePermissionRepository
                    .findByRole_RoleAndPermission_PermissionKey(role, permissionKey)
                    .orElseGet(RolePermission::new);

            rolePermission.setRole(selectedRole);
            rolePermission.setPermission(permission);
            rolePermission.setGranted(Boolean.TRUE.equals(granted));

            rolePermissionRepository.save(rolePermission);
        });
    }

    public List<DashboardUsers> getAllUsers() {
        return userRepository.findAll();
    }

    public List<UserPermissionOverride> getUserOverrides(Integer userId) {
        return userPermissionOverrideRepository.findAllByUser_UserId(userId);
    }

    @Transactional
    public void saveUserOverrides(Integer userId, Map<String, String> overrides) {

        if (overrides == null || overrides.isEmpty()) {
            return;
        }

        DashboardUsers user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        overrides.forEach((permissionKey, effectValue) -> {

            Permission permission = permissionRepository
                    .findByPermissionKey(permissionKey)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Unknown permission: " + permissionKey));

            var existingOverride = userPermissionOverrideRepository
                    .findByUser_UserIdAndPermission_PermissionKey(
                            userId, permissionKey);

            if ("INHERIT".equals(effectValue)) {
                existingOverride.ifPresent(userPermissionOverrideRepository::delete);
                return;
            }

            PermissionEffect effect;

            try {
                effect = PermissionEffect.valueOf(effectValue);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                        "Invalid override effect: " + effectValue);
            }

            UserPermissionOverride override = existingOverride.orElseGet(
                    UserPermissionOverride::new);

            override.setUser(user);
            override.setPermission(permission);
            override.setEffect(effect);

            userPermissionOverrideRepository.save(override);
        });
    }
}