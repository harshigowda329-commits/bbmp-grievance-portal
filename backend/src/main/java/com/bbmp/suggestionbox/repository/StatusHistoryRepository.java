package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    List<StatusHistory> findBySuggestionIdOrderByCreatedAtAsc(Long suggestionId);
}
