package com.dashboard.rbac;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Integer>
{
    Optional<RolePermission> findByRole_RoleAndPermission_PermissionKey(String role, String permissionKey);

    List<RolePermission> findAllByRole_Role(String role);
}