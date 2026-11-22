package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SuggestionServiceTest {

    @Mock
    private SuggestionRepository suggestionRepository;
    @Mock
    private SuggestionLocationRepository suggestionLocationRepository;
    @Mock
    private SuggestionImageRepository suggestionImageRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private SubcategoryRepository subcategoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DepartmentRoutingService departmentRoutingService;
    @Mock
    private StatusHistoryRepository statusHistoryRepository;
    @Mock
    private OfficialResponseRepository officialResponseRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private SuggestionService suggestionService;

    @Test
    void testCreateSuggestion_Success() {
        Long citizenId = 7L;
        User citizen = new User("9876543210", User.Role.CITIZEN);
        citizen.setId(citizenId);
        citizen.setFullName("Rahul Sharma");

        Category category = new Category("CAT_ROADS", "Roads", "Roads");
        category.setId(1L);

        Department dept = new Department("DEPT_ROADS", "Roads Dept", "Roads");
        dept.setId(1L);

        Subcategory subcategory = new Subcategory();
        subcategory.setId(1L);
        subcategory.setName("Potholes");
        subcategory.setPriorityLevel(Subcategory.PriorityLevel.HIGH);
        subcategory.setDefaultDepartment(dept);

        when(userRepository.findById(citizenId)).thenReturn(Optional.of(citizen));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(subcategoryRepository.findById(1L)).thenReturn(Optional.of(subcategory));

        when(suggestionRepository.save(any(Suggestion.class))).thenAnswer(invocation -> {
            Suggestion s = invocation.getArgument(0);
            s.setId(101L);
            return s;
        });

        when(departmentRoutingService.autoRouteDepartment(any(), any())).thenReturn(dept);

        SuggestionDtos.CreateSuggestionRequest req = new SuggestionDtos.CreateSuggestionRequest();
        req.setSubmissionType(Suggestion.SubmissionType.CIVIC_COMPLAINT);
        req.setTitle("Dangerous pothole near Sony Signal");
        req.setDescription("Deep pothole causing serious accidents and traffic delays for commuters.");
        req.setCategoryId(1L);
        req.setSubcategoryId(1L);
        req.setLocality("Koramangala");
        req.setWardNumber(151);
        req.setLatitude(new BigDecimal("12.935242"));
        req.setLongitude(new BigDecimal("77.624466"));

        SuggestionDtos.SuggestionResponse resp = suggestionService.createSuggestion(req, citizenId, "127.0.0.1");

        assertNotNull(resp);
        assertNotNull(resp.getTrackingId());
        assertTrue(resp.getTrackingId().startsWith("BBMP-"));
        assertEquals("Dangerous pothole near Sony Signal", resp.getTitle());
        verify(suggestionRepository, atLeastOnce()).save(any(Suggestion.class));
        verify(notificationService, times(1)).sendNotification(any(), any(), any(), any(), any());
    }
}
