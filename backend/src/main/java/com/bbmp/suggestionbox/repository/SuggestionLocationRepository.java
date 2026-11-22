package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.SuggestionLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SuggestionLocationRepository extends JpaRepository<SuggestionLocation, Long> {
    Optional<SuggestionLocation> findBySuggestionId(Long suggestionId);
}
