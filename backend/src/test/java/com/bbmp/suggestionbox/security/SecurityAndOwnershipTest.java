package com.bbmp.suggestionbox.security;

import com.bbmp.suggestionbox.controller.SuggestionAttachmentController;
import com.bbmp.suggestionbox.entity.AdminUser;
import com.bbmp.suggestionbox.entity.Department;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.repository.AdminUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class SecurityAndOwnershipTest {

    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AdminUserRepository adminUserRepository;

    @InjectMocks
    private SuggestionAttachmentController attachmentController;

    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationInMs", 3600000L); // 1 hour
    }

    @Test
    @DisplayName("JWT is generated with correct claims and successfully validated")
    void testJwtGenerationAndValidation() {
        String token = jwtTokenProvider.generateTokenFromUserId(101L, "7483788227", "CITIZEN");

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals(101L, jwtTokenProvider.getUserIdFromJWT(token));
    }

    @Test
    @DisplayName("Expired JWT fails validation")
    void testExpiredJwtFailsValidation() {
        // Set negative expiration to simulate expired token
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationInMs", -1000L);

        String expiredToken = jwtTokenProvider.generateTokenFromUserId(101L, "7483788227", "CITIZEN");

        assertNotNull(expiredToken);
        assertFalse(jwtTokenProvider.validateToken(expiredToken));
    }

    @Test
    @DisplayName("Tampered JWT signature fails validation")
    void testTamperedJwtFailsValidation() {
        String validToken = jwtTokenProvider.generateTokenFromUserId(101L, "7483788227", "CITIZEN");
        String tamperedToken = validToken + "tampered";

        assertFalse(jwtTokenProvider.validateToken(tamperedToken));
    }

    @Test
    @DisplayName("Citizen owner is authorized to access grievance attachments")
    void testCitizenOwnerAccess_Authorized() {
        User citizenOwner = new User("7483788227", User.Role.CITIZEN);
        citizenOwner.setId(5L);

        Suggestion suggestion = new Suggestion();
        suggestion.setId(1L);
        suggestion.setCitizen(citizenOwner);

        UserPrincipal principal = new UserPrincipal(5L, "7483788227", null, null, User.Role.CITIZEN, null);

        boolean authorized = (boolean) ReflectionTestUtils.invokeMethod(
                attachmentController, "isAuthorizedForSuggestion", suggestion, principal);

        assertTrue(authorized, "Citizen who filed the grievance must be authorized");
    }

    @Test
    @DisplayName("Another citizen is NOT authorized to access someone else's grievance attachments")
    void testDifferentCitizenAccess_Denied() {
        User citizenOwner = new User("7483788227", User.Role.CITIZEN);
        citizenOwner.setId(5L);

        Suggestion suggestion = new Suggestion();
        suggestion.setId(1L);
        suggestion.setCitizen(citizenOwner);

        // Different citizen (ID 6)
        UserPrincipal otherCitizen = new UserPrincipal(6L, "9998887776", null, null, User.Role.CITIZEN, null);

        boolean authorized = (boolean) ReflectionTestUtils.invokeMethod(
                attachmentController, "isAuthorizedForSuggestion", suggestion, otherCitizen);

        assertFalse(authorized, "Unrelated citizen must NOT be authorized");
    }

    @Test
    @DisplayName("Department officer can only access grievances assigned to their own department")
    void testDepartmentOfficerBoundaryAccess() {
        Department roadsDept = new Department("DEPT_ROADS", "Roads Dept", "Roads");
        roadsDept.setId(1L);

        Department waterDept = new Department("DEPT_BWSSB", "Water Dept", "Water");
        waterDept.setId(2L);

        User citizen = new User("7483788227", User.Role.CITIZEN);
        citizen.setId(5L);

        Suggestion roadSuggestion = new Suggestion();
        roadSuggestion.setId(10L);
        roadSuggestion.setCitizen(citizen);
        roadSuggestion.setCurrentDepartment(roadsDept);

        // Officer belongs to Roads Dept
        User roadsOfficerUser = new User("officer.roads@bbmp.gov.in", User.Role.DEPARTMENT_OFFICER);
        roadsOfficerUser.setId(20L);
        AdminUser adminUserRoads = new AdminUser();
        adminUserRoads.setUser(roadsOfficerUser);
        adminUserRoads.setDepartment(roadsDept);
        adminUserRoads.setDesignation("Roads Engineer");
        adminUserRoads.setEmployeeId("EMP-ROADS-01");
        when(adminUserRepository.findByUserId(20L)).thenReturn(Optional.of(adminUserRoads));

        UserPrincipal roadsOfficerPrincipal = new UserPrincipal(20L, "officer.roads@bbmp.gov.in", null, null, User.Role.DEPARTMENT_OFFICER, null);

        // Officer belongs to Water Dept
        User waterOfficerUser = new User("officer.water@bbmp.gov.in", User.Role.DEPARTMENT_OFFICER);
        waterOfficerUser.setId(30L);
        AdminUser adminUserWater = new AdminUser();
        adminUserWater.setUser(waterOfficerUser);
        adminUserWater.setDepartment(waterDept);
        adminUserWater.setDesignation("Water Officer");
        adminUserWater.setEmployeeId("EMP-WATER-01");
        when(adminUserRepository.findByUserId(30L)).thenReturn(Optional.of(adminUserWater));

        UserPrincipal waterOfficerPrincipal = new UserPrincipal(30L, "officer.water@bbmp.gov.in", null, null, User.Role.DEPARTMENT_OFFICER, null);

        boolean roadsOfficerAuthorized = (boolean) ReflectionTestUtils.invokeMethod(
                attachmentController, "isAuthorizedForSuggestion", roadSuggestion, roadsOfficerPrincipal);

        boolean waterOfficerAuthorized = (boolean) ReflectionTestUtils.invokeMethod(
                attachmentController, "isAuthorizedForSuggestion", roadSuggestion, waterOfficerPrincipal);

        assertTrue(roadsOfficerAuthorized, "Roads officer must be authorized for road grievances");
        assertFalse(waterOfficerAuthorized, "Water officer must NOT be authorized for road grievances");
    }

    @Test
    @DisplayName("Admin has cross-department access to all grievances")
    void testAdminHasFullCrossDepartmentAccess() {
        User citizen = new User("7483788227", User.Role.CITIZEN);
        citizen.setId(5L);

        Department roadsDept = new Department("DEPT_ROADS", "Roads Dept", "Roads");
        roadsDept.setId(1L);

        Suggestion suggestion = new Suggestion();
        suggestion.setId(10L);
        suggestion.setCitizen(citizen);
        suggestion.setCurrentDepartment(roadsDept);

        UserPrincipal adminPrincipal = new UserPrincipal(1L, "admin@bbmp.gov.in", null, null, User.Role.ADMIN, null);

        boolean authorized = (boolean) ReflectionTestUtils.invokeMethod(
                attachmentController, "isAuthorizedForSuggestion", suggestion, adminPrincipal);

        assertTrue(authorized, "Admin must have cross-department access");
    }
}
