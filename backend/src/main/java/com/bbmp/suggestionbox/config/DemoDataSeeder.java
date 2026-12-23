package com.bbmp.suggestionbox.config;

import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DemoDataSeeder.class);

    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private WardRepository wardRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private SubcategoryRepository subcategoryRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AdminUserRepository adminUserRepository;
    @Autowired
    private SuggestionRepository suggestionRepository;
    @Autowired
    private SuggestionLocationRepository suggestionLocationRepository;
    @Autowired
    private StatusHistoryRepository statusHistoryRepository;
    @Autowired
    private OfficialResponseRepository officialResponseRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            logger.info("Demo database already seeded. Skipping initialization.");
            return;
        }

        logger.info("Seeding demo database with initial master data and demo grievances...");

        // 1. Departments
        Department roadsDept = new Department("DEPT_ROADS", "Roads & Infrastructure Department", "Roads and footpaths");
        roadsDept.setContactEmail("roads@bbmp.gov.in");
        roadsDept.setContactPhone("080-22660001");
        roadsDept.setNodalOfficerName("Sri Ramesh Kumar, Chief Engineer (Roads)");
        roadsDept = departmentRepository.save(roadsDept);

        Department waterDept = new Department("DEPT_BWSSB", "Water Supply & Sewerage Board (BWSSB)", "Drinking water and sewage");
        waterDept.setContactEmail("watercare@bwssb.gov.in");
        waterDept.setContactPhone("080-22660002");
        waterDept.setNodalOfficerName("Smt. Priya Rao, Executive Engineer (Water)");
        waterDept = departmentRepository.save(waterDept);

        Department swmDept = new Department("DEPT_SWM", "Solid Waste Management Department", "Garbage collection and waste");
        swmDept.setContactEmail("swm@bbmp.gov.in");
        swmDept.setContactPhone("080-22660003");
        swmDept.setNodalOfficerName("Sri Manjunath G., Joint Commissioner (SWM)");
        swmDept = departmentRepository.save(swmDept);

        Department elecDept = new Department("DEPT_ELECTRICAL", "Electrical & Public Lighting Department", "Streetlights and electrical");
        elecDept.setContactEmail("lighting@bbmp.gov.in");
        elecDept.setContactPhone("080-22660004");
        elecDept.setNodalOfficerName("Sri Suresh Patil, Superintending Engineer (Elec)");
        elecDept = departmentRepository.save(elecDept);

        Department drainageDept = new Department("DEPT_DRAINAGE", "Storm Water Drains (SWD) Department", "Drainage and open manholes");
        drainageDept.setContactEmail("swd@bbmp.gov.in");
        drainageDept.setContactPhone("080-22660005");
        drainageDept.setNodalOfficerName("Sri Anand Reddy, Chief Engineer (SWD)");
        drainageDept = departmentRepository.save(drainageDept);

        Department safetyDept = new Department("DEPT_SAFETY", "Public Safety & Traffic Engineering Department", "Traffic and blind spots");
        safetyDept.setContactEmail("safety@bbmp.gov.in");
        safetyDept.setContactPhone("080-22660006");
        safetyDept.setNodalOfficerName("Dr. Kavitha Shetty, Director (Traffic Engineering)");
        safetyDept = departmentRepository.save(safetyDept);

        Department parksDept = new Department("DEPT_PARKS_CIVIC", "Horticulture & Public Property Maintenance", "Parks and public property");
        parksDept.setContactEmail("parks@bbmp.gov.in");
        parksDept.setContactPhone("080-22660007");
        parksDept.setNodalOfficerName("Sri Girish Babu, Deputy Director (Horticulture)");
        parksDept = departmentRepository.save(parksDept);

        // 2. Wards
        wardRepository.save(new Ward(151, "Koramangala", "South Zone", "560034"));
        wardRepository.save(new Ward(150, "Bellandur", "Mahadevapura Zone", "560103"));
        wardRepository.save(new Ward(161, "Indiranagar / Domlur", "East Zone", "560038"));
        wardRepository.save(new Ward(174, "HSR Layout", "Bommanahalli Zone", "560102"));
        wardRepository.save(new Ward(192, "Whitefield / Kadugodi", "Mahadevapura Zone", "560066"));
        wardRepository.save(new Ward(198, "Jayanagar", "South Zone", "560011"));
        wardRepository.save(new Ward(205, "Malleshwaram", "West Zone", "560003"));
        wardRepository.save(new Ward(210, "Rajajinagar", "West Zone", "560010"));
        wardRepository.save(new Ward(215, "Hebbal", "Yelahanka Zone", "560024"));
        wardRepository.save(new Ward(101, "Kamakshipalya", "RR Nagar Zone", "560079"));

        // 3. Categories & Subcategories
        Category catRoads = categoryRepository.save(new Category("CAT_ROADS", "Roads", "Potholes and damaged asphalt", "bi-cone-striped"));
        Category catWater = categoryRepository.save(new Category("CAT_WATER", "Water Supply & Sanitation", "Water pipe leaks and drainage", "bi-droplet-half"));
        Category catWaste = categoryRepository.save(new Category("CAT_WASTE", "Waste Management", "Garbage collection and open dumps", "bi-trash3"));
        Category catInfra = categoryRepository.save(new Category("CAT_INFRA", "Infrastructure & Public Works", "Public buildings and streetlights", "bi-buildings"));
        Category catSafety = categoryRepository.save(new Category("CAT_SAFETY", "Safety", "Open manholes and exposed wires", "bi-shield-exclamation"));
        Category catHumps = categoryRepository.save(new Category("CAT_HUMPS", "Humps", "Damaged and unmarked speed humps", "bi-cone"));
        Category catSignals = categoryRepository.save(new Category("CAT_SIGNALS", "Signal Lights", "Faulty signals and damaged poles", "bi-stoplights"));

        // Subcategories
        Subcategory subPotholes = createSubcat("Potholes", "Local Streets & Arterial Roads", roadsDept, Subcategory.PriorityLevel.HIGH, catRoads);
        Subcategory subDamagedRoad = createSubcat("Damaged Roads", "Sub-Arterial Roads", roadsDept, Subcategory.PriorityLevel.MEDIUM, catRoads);
        Subcategory subWaterPipeLeak = createSubcat("Water Pipe Leakage", null, waterDept, Subcategory.PriorityLevel.HIGH, catWater);
        Subcategory subSewageOverflow = createSubcat("Sewage Overflow", null, waterDept, Subcategory.PriorityLevel.HIGH, catWater);
        Subcategory subGarbage = createSubcat("Garbage Not Collected", null, swmDept, Subcategory.PriorityLevel.MEDIUM, catWaste);
        Subcategory subStreetlights = createSubcat("Broken Streetlights", null, elecDept, Subcategory.PriorityLevel.MEDIUM, catInfra);
        Subcategory subOpenManholes = createSubcat("Open Manholes", null, drainageDept, Subcategory.PriorityLevel.EMERGENCY, catSafety);
        Subcategory subExposedWires = createSubcat("Exposed Electrical Wires", null, elecDept, Subcategory.PriorityLevel.EMERGENCY, catSafety);
        createSubcat("Damaged Speed Hump", null, roadsDept, Subcategory.PriorityLevel.MEDIUM, catHumps);
        createSubcat("Unmarked Speed Hump", null, roadsDept, Subcategory.PriorityLevel.MEDIUM, catHumps);
        createSubcat("Request for New Hump", null, roadsDept, Subcategory.PriorityLevel.MEDIUM, catHumps);
        createSubcat("Signal Not Working", null, elecDept, Subcategory.PriorityLevel.HIGH, catSignals);
        createSubcat("Faulty Signal Timing", null, elecDept, Subcategory.PriorityLevel.HIGH, catSignals);
        createSubcat("Damaged Signal Pole", null, elecDept, Subcategory.PriorityLevel.HIGH, catSignals);

        // 4. Official Users
        String encAdminPwd = passwordEncoder.encode("Admin@123");
        String encOfficerPwd = passwordEncoder.encode("Officer@123");

        User superAdmin = new User("9900000001", User.Role.SUPER_ADMIN);
        superAdmin.setFullName("Sri Tushar Girinath, IAS");
        superAdmin.setEmail("superadmin@bbmp.gov.in");
        superAdmin.setPasswordHash(encAdminPwd);
        superAdmin.setIsMobileVerified(true);
        superAdmin = userRepository.save(superAdmin);

        User admin = new User("9900000002", User.Role.ADMIN);
        admin.setFullName("Smt. Ananya Hegde");
        admin.setEmail("admin@bbmp.gov.in");
        admin.setPasswordHash(encAdminPwd);
        admin.setIsMobileVerified(true);
        admin = userRepository.save(admin);

        User officerRoads = new User("9900000003", User.Role.DEPARTMENT_OFFICER);
        officerRoads.setFullName("Er. Ramesh Kumar");
        officerRoads.setEmail("officer.roads@bbmp.gov.in");
        officerRoads.setPasswordHash(encOfficerPwd);
        officerRoads.setIsMobileVerified(true);
        officerRoads = userRepository.save(officerRoads);

        User officerWater = new User("9900000004", User.Role.DEPARTMENT_OFFICER);
        officerWater.setFullName("Er. Priya Rao");
        officerWater.setEmail("officer.water@bbmp.gov.in");
        officerWater.setPasswordHash(encOfficerPwd);
        officerWater.setIsMobileVerified(true);
        officerWater = userRepository.save(officerWater);

        User officerWaste = new User("9900000005", User.Role.DEPARTMENT_OFFICER);
        officerWaste.setFullName("Sri Manjunath Gowda");
        officerWaste.setEmail("officer.waste@bbmp.gov.in");
        officerWaste.setPasswordHash(encOfficerPwd);
        officerWaste.setIsMobileVerified(true);
        officerWaste = userRepository.save(officerWaste);

        // AdminUser details linking department
        saveAdminUser(superAdmin, null, "Chief Civic Commissioner", "BBMP-HQ-001");
        saveAdminUser(admin, null, "Central Grievance Administrator", "BBMP-ADM-042");
        saveAdminUser(officerRoads, roadsDept, "Executive Engineer (Roads)", "BBMP-ENG-108");
        saveAdminUser(officerWater, waterDept, "Assistant Executive Engineer (BWSSB)", "BWSSB-ENG-204");
        saveAdminUser(officerWaste, swmDept, "Zonal Health Officer (SWM)", "BBMP-SWM-312");

        // 5. Citizen Users
        User citizen1 = new User("7483788227", User.Role.CITIZEN);
        citizen1.setFullName("Rahul Sharma");
        citizen1.setEmail("rahul.citizen@example.com");
        citizen1.setLocality("Koramangala 4th Block");
        citizen1.setWardNumber(151);
        citizen1.setIsMobileVerified(true);
        citizen1 = userRepository.save(citizen1);

        User citizen2 = new User("9876543210", User.Role.CITIZEN);
        citizen2.setFullName("Lakshmi Narayana");
        citizen2.setEmail("lakshmi.blr@example.com");
        citizen2.setLocality("HSR Layout Sector 2");
        citizen2.setWardNumber(174);
        citizen2.setIsMobileVerified(true);
        citizen2 = userRepository.save(citizen2);

        // 6. Sample Initial Grievance Records
        createGrievance("BBMP-2026-000101", Suggestion.SubmissionType.CIVIC_COMPLAINT,
                "Severe Pothole Cluster on 80 Feet Road near Sony World Signal",
                "Deep potholes spanning nearly 10 meters creating hazardous traffic bottleneck and two-wheeler skidding risks during rain.",
                catRoads, subPotholes, citizen1, roadsDept, Suggestion.Status.IN_PROGRESS, Suggestion.Priority.HIGH,
                "Koramangala 4th Block", 151, new BigDecimal("12.935242"), new BigDecimal("77.624466"),
                "Asphalt laying crew scheduled for deployment tonight.", officerRoads);

        createGrievance("BBMP-2026-000102", Suggestion.SubmissionType.PUBLIC_SAFETY_CONCERN,
                "Exposed High-Voltage Cable dangling near Bus Shelter",
                "An underground power cable has surfaced and is hanging loose next to the primary school bus stand. Severe electric shock risk during monsoon.",
                catSafety, subExposedWires, citizen2, elecDept, Suggestion.Status.ASSIGNED, Suggestion.Priority.EMERGENCY,
                "HSR Layout Sector 2", 174, new BigDecimal("12.911622"), new BigDecimal("77.638863"),
                null, null);

        createGrievance("BBMP-2026-000103", Suggestion.SubmissionType.CIVIC_COMPLAINT,
                "Sewage Overflowing into Storm Water Drain and onto Street",
                "Underground sewage chamber is blocked causing foul smelling sludge to spill across the pedestrian walkway and entry gates.",
                catWater, subSewageOverflow, citizen1, waterDept, Suggestion.Status.UNDER_REVIEW, Suggestion.Priority.HIGH,
                "Bellandur", 150, new BigDecimal("12.926031"), new BigDecimal("77.676247"),
                null, null);

        logger.info("Demo database seeding complete with all categories, departments, officers, and initial complaints!");
    }

    private Subcategory createSubcat(String name, String roadClass, Department dept, Subcategory.PriorityLevel prio, Category cat) {
        Subcategory sub = new Subcategory();
        sub.setName(name);
        sub.setRoadClassification(roadClass);
        sub.setDefaultDepartment(dept);
        sub.setPriorityLevel(prio);
        sub.setCategory(cat);
        return subcategoryRepository.save(sub);
    }

    private void saveAdminUser(User user, Department dept, String designation, String empId) {
        AdminUser adminUser = new AdminUser();
        adminUser.setUser(user);
        adminUser.setDepartment(dept);
        adminUser.setDesignation(designation);
        adminUser.setEmployeeId(empId);
        adminUserRepository.save(adminUser);
    }

    private void createGrievance(String trackingId, Suggestion.SubmissionType type, String title, String desc,
                                 Category cat, Subcategory subcat, User citizen, Department dept,
                                 Suggestion.Status status, Suggestion.Priority priority,
                                 String locality, int ward, BigDecimal lat, BigDecimal lng,
                                 String officialReply, User officer) {
        Suggestion s = new Suggestion();
        s.setTrackingId(trackingId);
        s.setSubmissionType(type);
        s.setTitle(title);
        s.setDescription(desc);
        s.setCategory(cat);
        s.setSubcategory(subcat);
        s.setCitizen(citizen);
        s.setCurrentDepartment(dept);
        s.setCurrentStatus(status);
        s.setPriority(priority);
        s.setPrivacyLevel(Suggestion.PrivacyLevel.PUBLIC);
        s.setIsAnonymous(false);
        s.setCreatedAt(LocalDateTime.now().minusDays(1));
        s.setUpdatedAt(LocalDateTime.now());
        s = suggestionRepository.save(s);

        SuggestionLocation loc = new SuggestionLocation();
        loc.setSuggestion(s);
        loc.setLocality(locality);
        loc.setWardNumber(ward);
        loc.setLatitude(lat);
        loc.setLongitude(lng);
        loc.setSource(SuggestionLocation.LocationSource.BROWSER_GPS);
        suggestionLocationRepository.save(loc);
        s.setLocation(loc);

        StatusHistory h = new StatusHistory();
        h.setSuggestion(s);
        h.setPreviousStatus("SUBMITTED");
        h.setNewStatus(status.name());
        h.setChangedByUser(officer != null ? officer : citizen);
        h.setPublicRemark("Grievance registered and routed to " + dept.getName());
        statusHistoryRepository.save(h);

        if (officialReply != null && officer != null) {
            OfficialResponse resp = new OfficialResponse();
            resp.setSuggestion(s);
            resp.setOfficer(officer);
            resp.setResponseText(officialReply);
            resp.setIsPublic(true);
            officialResponseRepository.save(resp);
        }
    }
}
