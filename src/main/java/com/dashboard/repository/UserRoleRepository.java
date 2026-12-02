package com.dashboard.repository;

import com.dashboard.UserRole;
import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, Integer>
{
    Optional<UserRole> findByRole(String role);
    List<UserRole> findAllByOrderByIdAsc();
}