package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.Suggestion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {
    Optional<Suggestion> findByTrackingId(String trackingId);

    Page<Suggestion> findByCitizenId(Long citizenId, Pageable pageable);

    List<Suggestion> findByCitizenIdOrderByCreatedAtDesc(Long citizenId);

    Page<Suggestion> findByPrivacyLevelIn(List<Suggestion.PrivacyLevel> levels, Pageable pageable);

    Page<Suggestion> findByCurrentDepartmentId(Long departmentId, Pageable pageable);

    Page<Suggestion> findByCurrentStatus(Suggestion.Status status, Pageable pageable);

    long countByCurrentStatus(Suggestion.Status status);

    long countByCitizenId(Long citizenId);

    @Query("SELECT s FROM Suggestion s WHERE s.privacyLevel IN :levels " +
           "AND (:categoryId IS NULL OR s.category.id = :categoryId) " +
           "AND (:wardNumber IS NULL OR s.location.wardNumber = :wardNumber) " +
           "AND (:status IS NULL OR s.currentStatus = :status)")
    Page<Suggestion> findPublicWithFilters(
            @Param("levels") List<Suggestion.PrivacyLevel> levels,
            @Param("categoryId") Long categoryId,
            @Param("wardNumber") Integer wardNumber,
            @Param("status") Suggestion.Status status,
            Pageable pageable);

    @Query("SELECT s FROM Suggestion s WHERE " +
           "(:departmentId IS NULL OR s.currentDepartment.id = :departmentId) " +
           "AND (:categoryId IS NULL OR s.category.id = :categoryId) " +
           "AND (:wardNumber IS NULL OR s.location.wardNumber = :wardNumber) " +
           "AND (:status IS NULL OR s.currentStatus = :status) " +
           "AND (:priority IS NULL OR s.priority = :priority)")
    Page<Suggestion> findCitywideWithFilters(
            @Param("departmentId") Long departmentId,
            @Param("categoryId") Long categoryId,
            @Param("wardNumber") Integer wardNumber,
            @Param("status") Suggestion.Status status,
            @Param("priority") Suggestion.Priority priority,
            Pageable pageable);

    @Query("SELECT s.currentStatus, COUNT(s) FROM Suggestion s GROUP BY s.currentStatus")
    List<Object[]> countGroupByStatus();

    @Query("SELECT s.category.name, COUNT(s) FROM Suggestion s GROUP BY s.category.name")
    List<Object[]> countGroupByCategory();

    @Query("SELECT s.currentDepartment.name, COUNT(s) FROM Suggestion s WHERE s.currentDepartment IS NOT NULL GROUP BY s.currentDepartment.name")
    List<Object[]> countGroupByDepartment();

    @Query("SELECT s.location.wardNumber, COUNT(s) FROM Suggestion s WHERE s.location IS NOT NULL GROUP BY s.location.wardNumber")
    List<Object[]> countGroupByWard();
}
