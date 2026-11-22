package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.SuggestionImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SuggestionImageRepository extends JpaRepository<SuggestionImage, Long> {
    List<SuggestionImage> findBySuggestionId(Long suggestionId);
}
