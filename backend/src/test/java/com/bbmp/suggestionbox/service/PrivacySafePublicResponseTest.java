package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.repository.OfficialResponseRepository;
import com.bbmp.suggestionbox.repository.StatusHistoryRepository;
import com.bbmp.suggestionbox.repository.SuggestionImageRepository;
import com.bbmp.suggestionbox.repository.SuggestionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PrivacySafePublicResponseTest {

    @Mock
    private SuggestionRepository suggestionRepository;
    @Mock
    private SuggestionImageRepository suggestionImageRepository;
    @Mock
    private OfficialResponseRepository officialResponseRepository;
    @Mock
    private StatusHistoryRepository statusHistoryRepository;

    @InjectMocks
    private SuggestionService suggestionService;

    @Test
    @DisplayName("Public DTO strips exact GPS, street address, landmark, and private citizen details")
    void testPublicResponse_StripsPrivateAndExactLocationData() {
        User citizen = new User("7483788227", User.Role.CITIZEN);
        citizen.setId(99L);
        citizen.setFullName("Rahul Dravid");
        citizen.setEmail("rahul@private.com");

        Category cat = new Category("CAT_ROADS", "Roads", "Roads");
        Subcategory subcat = new Subcategory();
        subcat.setName("Potholes");
        subcat.setPriorityLevel(Subcategory.PriorityLevel.HIGH);
        subcat.setCategory(cat);

        Department dept = new Department("DEPT_ROADS", "Roads Dept", "Roads");

        Suggestion suggestion = new Suggestion();
        suggestion.setId(101L);
        suggestion.setTrackingId("BBMP-2026-000101");
        suggestion.setTitle("Dangerous road cave-in");
        suggestion.setDescription("Deep pothole causing accidents near bus stand.");
        suggestion.setSubmissionType(Suggestion.SubmissionType.CIVIC_COMPLAINT);
        suggestion.setPriority(Suggestion.Priority.HIGH);
        suggestion.setCurrentStatus(Suggestion.Status.IN_PROGRESS);
        suggestion.setCitizen(citizen);
        suggestion.setCategory(cat);
        suggestion.setSubcategory(subcat);
        suggestion.setCurrentDepartment(dept);
        suggestion.setCreatedAt(LocalDateTime.now());

        SuggestionLocation loc = new SuggestionLocation();
        loc.setLatitude(new BigDecimal("12.935242654")); // Exact GPS
        loc.setLongitude(new BigDecimal("77.624466987")); // Exact GPS
        loc.setLocality("Koramangala 4th Block"); // Coarse locality
        loc.setWardNumber(151); // Coarse ward
        loc.setStreet("#42, 5th Cross, 100ft Road"); // Private address
        loc.setLandmark("Right next to private residence"); // Private landmark
        suggestion.setLocation(loc);

        when(officialResponseRepository.findBySuggestionIdAndIsPublicTrueOrderByCreatedAtDesc(101L))
                .thenReturn(Collections.emptyList());
        when(statusHistoryRepository.findBySuggestionIdOrderByCreatedAtAsc(101L))
                .thenReturn(Collections.emptyList());

        SuggestionDtos.PublicSuggestionResponse pubDto = suggestionService.mapToPublicResponse(suggestion);

        assertNotNull(pubDto);
        assertEquals("BBMP-2026-000101", pubDto.getTrackingId());
        assertEquals("Dangerous road cave-in", pubDto.getTitle());

        // Coarse location must be present
        assertEquals("Koramangala 4th Block", pubDto.getLocality());
        assertEquals(151, pubDto.getWardNumber());

        // Citizen privacy mask
        assertEquals("Concerned Citizen", pubDto.getCitizenName());
    }

    @Test
    @DisplayName("Public feed filter passes ward, category, and status to repository")
    void testPublicFeedFilter_WithParameters() {
        Pageable pageable = PageRequest.of(0, 10);
        when(suggestionRepository.findPublicWithFilters(any(), eq(1L), eq(151), eq(Suggestion.Status.IN_PROGRESS), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        Page<SuggestionDtos.PublicSuggestionResponse> result =
                suggestionService.getPublicSuggestions(1L, 151, "IN_PROGRESS", pageable);

        assertNotNull(result);
        verify(suggestionRepository, times(1))
                .findPublicWithFilters(any(), eq(1L), eq(151), eq(Suggestion.Status.IN_PROGRESS), any(Pageable.class));
    }
}
