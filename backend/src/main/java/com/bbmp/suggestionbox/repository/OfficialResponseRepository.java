package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.OfficialResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfficialResponseRepository extends JpaRepository<OfficialResponse, Long> {
    List<OfficialResponse> findBySuggestionIdOrderByCreatedAtDesc(Long suggestionId);
    List<OfficialResponse> findBySuggestionIdAndIsPublicTrueOrderByCreatedAtDesc(Long suggestionId);
}
