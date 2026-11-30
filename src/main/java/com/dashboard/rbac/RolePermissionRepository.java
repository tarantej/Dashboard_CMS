package com.dashboard.rbac;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Integer> {
    Optional<RolePermission> findByRole_RoleAndPermission_PermissionKey(String role, String permissionKey);
}
