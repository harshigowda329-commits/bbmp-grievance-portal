package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.AdminUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {
    Optional<AdminUser> findByUserId(Long userId);
    Optional<AdminUser> findByEmployeeId(String employeeId);
}
