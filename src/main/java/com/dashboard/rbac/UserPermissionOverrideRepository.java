package com.dashboard.rbac;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPermissionOverrideRepository extends JpaRepository<UserPermissionOverride, Integer> {
    Optional<UserPermissionOverride> findByUser_UserIdAndPermission_PermissionKey(Integer userId, String permissionKey);
}
