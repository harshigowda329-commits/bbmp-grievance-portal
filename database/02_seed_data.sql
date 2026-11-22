-- ============================================================================
-- DIGITAL SUGGESTION BOX – BBMP SEED DATA
-- Default Categories, Subcategories, Wards, Departments, Officers, Citizens
-- ============================================================================

USE bbmp_suggestion_box;

-- ----------------------------------------------------------------------------
-- 1. DEPARTMENTS
-- ----------------------------------------------------------------------------
INSERT INTO departments (id, code, name, description, contact_email, contact_phone, nodal_officer_name, is_active) VALUES
(1, 'DEPT_ROADS', 'Roads & Infrastructure Department', 'Responsible for road maintenance, pothole fixing, asphalt laying, footpaths and flyovers across BBMP zones.', 'roads@bbmp.gov.in', '080-22660001', 'Sri Ramesh Kumar, Chief Engineer (Roads)', TRUE),
(2, 'DEPT_BWSSB', 'Water Supply & Sewerage Board (BWSSB)', 'Governs drinking water supply, sewage pipelines, underground drainage and water contaminated complaints.', 'watercare@bwssb.gov.in', '080-22660002', 'Smt. Priya Rao, Executive Engineer (Water)', TRUE),
(3, 'DEPT_SWM', 'Solid Waste Management Department', 'Manages municipal daily solid waste collection, dump yards, commercial waste clearance, and community cleanliness.', 'swm@bbmp.gov.in', '080-22660003', 'Sri Manjunath G., Joint Commissioner (SWM)', TRUE),
(4, 'DEPT_ELECTRICAL', 'Electrical & Public Lighting Department', 'Responsible for BBMP streetlights, illuminated pedestrian crossings, exposed electrical cables and public illumination.', 'lighting@bbmp.gov.in', '080-22660004', 'Sri Suresh Patil, Superintending Engineer (Elec)', TRUE),
(5, 'DEPT_DRAINAGE', 'Storm Water Drains (SWD) Department', 'Specialized wing for raja kaluve, storm water drainage, flood mitigation, open manholes and desilting.', 'swd@bbmp.gov.in', '080-22660005', 'Sri Anand Reddy, Chief Engineer (SWD)', TRUE),
(6, 'DEPT_SAFETY', 'Public Safety & Traffic Engineering Department', 'Focuses on pedestrian crosswalks, damaged dividers, barricades, unsafe blind spots and accident mitigation.', 'safety@bbmp.gov.in', '080-22660006', 'Dr. Kavitha Shetty, Director (Traffic Engineering)', TRUE),
(7, 'DEPT_PARKS_CIVIC', 'Horticulture & Public Property Maintenance', 'Maintains public parks, open spaces, civic amenity sites, boundary walls and municipal civic buildings.', 'parks@bbmp.gov.in', '080-22660007', 'Sri Girish Babu, Deputy Director (Horticulture)', TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- ----------------------------------------------------------------------------
-- 2. WARDS (BBMP Major Wards)
-- ----------------------------------------------------------------------------
INSERT INTO wards (id, ward_number, ward_name, zone_name, pincode, office_address, is_active) VALUES
(1, 151, 'Koramangala', 'South Zone', '560034', 'BBMP Ward Office, 8th Main, 4th Block, Koramangala, Bengaluru', TRUE),
(2, 150, 'Bellandur', 'Mahadevapura Zone', '560103', 'BBMP Office, Outer Ring Road, Bellandur, Bengaluru', TRUE),
(3, 161, 'Indiranagar / Domlur', 'East Zone', '560038', 'BBMP Ward 161 Office, 100 Feet Road, HAL 2nd Stage, Bengaluru', TRUE),
(4, 174, 'HSR Layout', 'Bommanahalli Zone', '560102', 'BBMP Ward 174 Office, 14th Main, Sector 3, HSR Layout, Bengaluru', TRUE),
(5, 192, 'Whitefield / Kadugodi', 'Mahadevapura Zone', '560066', 'BBMP Sub-division Office, Hope Farm Junction, Whitefield, Bengaluru', TRUE),
(6, 198, 'Jayanagar', 'South Zone', '560011', 'BBMP Ward 198 Office, 4th Block, Jayanagar, Bengaluru', TRUE),
(7, 205, 'Malleshwaram', 'West Zone', '560003', 'BBMP Ward Office, 8th Cross, Margosa Road, Malleshwaram, Bengaluru', TRUE),
(8, 210, 'Rajajinagar', 'West Zone', '560010', 'BBMP Ward Office, 1st Block, Dr. Rajkumar Road, Rajajinagar, Bengaluru', TRUE),
(9, 215, 'Hebbal', 'Yelahanka Zone', '560024', 'BBMP Office, Near Hebbal Flyover, Kempapura, Bengaluru', TRUE),
(10, 101, 'Kamakshipalya', 'RR Nagar Zone', '560079', 'BBMP Ward 101 Office, Magadi Main Road, Bengaluru', TRUE)
ON DUPLICATE KEY UPDATE ward_name=VALUES(ward_name);

-- ----------------------------------------------------------------------------
-- 3. CATEGORIES
-- ----------------------------------------------------------------------------
INSERT INTO categories (id, code, name, description, icon_name, is_active) VALUES
(1, 'CAT_ROADS', 'Roads', 'Potholes, damaged asphalt, dividers, footpaths, and road waterlogging issues.', 'bi-cone-striped', TRUE),
(2, 'CAT_WATER', 'Water Supply & Sanitation', 'Drinking water pipe leaks, shortage, contaminated supply, and sewage drainage problems.', 'bi-droplet-half', TRUE),
(3, 'CAT_WASTE', 'Waste Management', 'Garbage collection delays, overflowing bins, open garbage dumps, and street sweeping.', 'bi-trash3', TRUE),
(4, 'CAT_INFRA', 'Infrastructure & Public Works', 'Public buildings, parks, broken street furniture, civic structures, and footbridges.', 'bi-buildings', TRUE),
(5, 'CAT_SAFETY', 'Safety', 'Dangerous open manholes, dangling high-voltage wires, dark streets, and hazardous blind turns.', 'bi-shield-exclamation', TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- ----------------------------------------------------------------------------
-- 4. SUBCATEGORIES (With Road Classifications and Auto-Routing defaults)
-- ----------------------------------------------------------------------------
-- Roads Subcategories
INSERT INTO subcategories (id, category_id, name, road_classification, default_department_id, priority_level, is_active) VALUES
(1, 1, 'Potholes', 'Local Streets & Arterial Roads', 1, 'HIGH', TRUE),
(2, 1, 'Damaged Roads', 'Sub-Arterial Roads', 1, 'MEDIUM', TRUE),
(3, 1, 'Road Surface Damage', 'Highways and Ring Roads', 1, 'MEDIUM', TRUE),
(4, 1, 'Waterlogging on Road', 'Flyovers and Underpasses', 1, 'HIGH', TRUE),
(5, 1, 'Traffic-related Road Issues', 'Service Roads', 6, 'MEDIUM', TRUE),
(6, 1, 'Damaged Footpaths', 'Footpaths', 1, 'LOW', TRUE),
(7, 1, 'Broken Road Dividers', 'Arterial Roads', 6, 'MEDIUM', TRUE);

-- Water Supply & Sanitation Subcategories
INSERT INTO subcategories (id, category_id, name, road_classification, default_department_id, priority_level, is_active) VALUES
(8, 2, 'Water Pipe Leakage', NULL, 2, 'HIGH', TRUE),
(9, 2, 'No Water Supply', NULL, 2, 'HIGH', TRUE),
(10, 2, 'Contaminated Water', NULL, 2, 'EMERGENCY', TRUE),
(11, 2, 'Low Water Pressure', NULL, 2, 'LOW', TRUE),
(12, 2, 'Sewage Overflow', NULL, 2, 'HIGH', TRUE),
(13, 2, 'Blocked Drainage', NULL, 5, 'HIGH', TRUE),
(14, 2, 'Open Drains', NULL, 5, 'HIGH', TRUE);

-- Waste Management Subcategories
INSERT INTO subcategories (id, category_id, name, road_classification, default_department_id, priority_level, is_active) VALUES
(15, 3, 'Garbage Not Collected', NULL, 3, 'MEDIUM', TRUE),
(16, 3, 'Overflowing Dustbins', NULL, 3, 'MEDIUM', TRUE),
(17, 3, 'Illegal Garbage Dumping', NULL, 3, 'HIGH', TRUE),
(18, 3, 'Poor Waste Segregation', NULL, 3, 'LOW', TRUE),
(19, 3, 'Street Cleaning Issues', NULL, 3, 'LOW', TRUE);

-- Infrastructure & Public Works Subcategories
INSERT INTO subcategories (id, category_id, name, road_classification, default_department_id, priority_level, is_active) VALUES
(20, 4, 'Damaged Public Buildings', NULL, 7, 'LOW', TRUE),
(21, 4, 'Broken Streetlights', NULL, 4, 'MEDIUM', TRUE),
(22, 4, 'Damaged Public Property', NULL, 7, 'MEDIUM', TRUE),
(23, 4, 'Public Park Maintenance', NULL, 7, 'LOW', TRUE),
(24, 4, 'Damaged Footpaths', NULL, 1, 'MEDIUM', TRUE),
(25, 4, 'Drainage Infrastructure', NULL, 5, 'HIGH', TRUE);

-- Safety Subcategories
INSERT INTO subcategories (id, category_id, name, road_classification, default_department_id, priority_level, is_active) VALUES
(26, 5, 'Open Manholes', NULL, 5, 'EMERGENCY', TRUE),
(27, 5, 'Exposed Electrical Wires', NULL, 4, 'EMERGENCY', TRUE),
(28, 5, 'Unsafe Public Areas', NULL, 6, 'HIGH', TRUE),
(29, 5, 'Dangerous Road Conditions', NULL, 1, 'HIGH', TRUE),
(30, 5, 'Damaged Safety Barriers', NULL, 6, 'MEDIUM', TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- ----------------------------------------------------------------------------
-- 5. USERS (Super Admin, Admins, Officers, Citizens)
-- Password for all officials is: Admin@123 (BCrypt: $2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve)
-- ----------------------------------------------------------------------------
INSERT INTO users (id, mobile_number, full_name, email, password_hash, role, locality, ward_number, preferred_language, is_mobile_verified, is_active) VALUES
(1, '9900000001', 'Sri Tushar Girinath, IAS', 'superadmin@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'SUPER_ADMIN', 'Hudson Circle, Bengaluru', 198, 'en', TRUE, TRUE),
(2, '9900000002', 'Smt. Ananya Hegde', 'admin@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'ADMIN', 'Jayanagar, Bengaluru', 198, 'en', TRUE, TRUE),
(3, '9900000003', 'Er. Ramesh Kumar', 'officer.roads@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'DEPARTMENT_OFFICER', 'Koramangala, Bengaluru', 151, 'kn', TRUE, TRUE),
(4, '9900000004', 'Er. Priya Rao', 'officer.water@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'DEPARTMENT_OFFICER', 'HSR Layout, Bengaluru', 174, 'en', TRUE, TRUE),
(5, '9900000005', 'Sri Manjunath Gowda', 'officer.waste@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'DEPARTMENT_OFFICER', 'Bellandur, Bengaluru', 150, 'kn', TRUE, TRUE),
(6, '9900000006', 'Er. Suresh Patil', 'officer.lighting@bbmp.gov.in', '$2a$10$w09Zp4Qe7G3qfN00/1pQ0e0E.V5Yn2e22zWJzY1B7z8vM.1d9vBve', 'DEPARTMENT_OFFICER', 'Indiranagar, Bengaluru', 161, 'en', TRUE, TRUE),
(7, '9876543210', 'Rahul Sharma', 'rahul.citizen@example.com', NULL, 'CITIZEN', 'Koramangala 4th Block', 151, 'en', TRUE, TRUE),
(8, '9123456789', 'Lakshmi Narayana', 'lakshmi.blr@example.com', NULL, 'CITIZEN', 'HSR Layout Sector 2', 174, 'kn', TRUE, TRUE),
(9, '9845098450', 'Vikramaditya Rao', 'vikram.rao@example.com', NULL, 'CITIZEN', 'Indiranagar 100ft Rd', 161, 'en', TRUE, TRUE)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- ----------------------------------------------------------------------------
-- 6. ADMIN USERS (Official details)
-- ----------------------------------------------------------------------------
INSERT INTO admin_users (user_id, department_id, designation, employee_id, office_location) VALUES
(1, NULL, 'Chief Civic Commissioner', 'BBMP-HQ-001', 'BBMP Head Office, NR Square, Bengaluru'),
(2, NULL, 'Central Grievance Administrator', 'BBMP-ADM-042', 'BBMP IT & Public Redressal Wing, Bengaluru'),
(3, 1, 'Executive Engineer (Major Roads)', 'BBMP-ENG-108', 'BBMP Engineering Division, Koramangala'),
(4, 2, 'Assistant Executive Engineer (BWSSB)', 'BWSSB-ENG-204', 'BWSSB Sub-Division Office, HSR Layout'),
(5, 3, 'Zonal Health Officer (SWM)', 'BBMP-SWM-312', 'BBMP SWM Office, Mahadevapura'),
(6, 4, 'Electrical Inspector', 'BBMP-ELE-405', 'BBMP Electrical Wing, East Zone')
ON DUPLICATE KEY UPDATE designation=VALUES(designation);

-- ----------------------------------------------------------------------------
-- 7. SAMPLE SUGGESTIONS & COMPLAINTS
-- ----------------------------------------------------------------------------
INSERT INTO suggestions (id, tracking_id, submission_type, title, description, category_id, subcategory_id, citizen_id, is_anonymous, privacy_level, current_status, current_department_id, assigned_officer_id, priority, created_at, updated_at, resolved_at) VALUES
(1, 'BBMP-2026-000101', 'CIVIC_COMPLAINT', 'Severe Pothole Cluster on 80 Feet Road near Sony World Signal', 'Deep potholes spanning nearly 10 meters creating hazardous traffic bottleneck and two-wheeler skidding risks during rain.', 1, 1, 7, FALSE, 'PUBLIC', 'IN_PROGRESS', 1, 3, 'HIGH', DATE_SUB(NOW(), INTERVAL 3 DAY), NOW(), NULL),
(2, 'BBMP-2026-000102', 'PUBLIC_SAFETY_CONCERN', 'Exposed High-Voltage Cable dangling near Bus Shelter', 'An underground power cable has surfaced and is hanging loose next to the primary school bus stand. Severe electric shock risk during monsoon.', 5, 27, 8, FALSE, 'PUBLIC', 'ASSIGNED', 4, 6, 'EMERGENCY', DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), NULL),
(3, 'BBMP-2026-000103', 'CIVIC_COMPLAINT', 'Sewage Overflowing into Storm Water Drain and onto Street', 'Underground sewage chamber is blocked causing foul smelling sludge to spill across the pedestrian walkway and entry gates.', 2, 12, 7, FALSE, 'PUBLIC', 'UNDER_REVIEW', 2, 4, 'HIGH', DATE_SUB(NOW(), INTERVAL 5 HOUR), NOW(), NULL),
(4, 'BBMP-2026-000104', 'SUGGESTION', 'Smart Segregation Bins & Sensor-based Waste Monitoring for HSR Park', 'Proposal to introduce color-coded waste segregation kiosks with automated full-capacity alerting to prevent bin overflow in public parks.', 3, 18, 8, FALSE, 'PUBLIC', 'RESOLVED', 3, 5, 'LOW', DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 'BBMP-2026-000105', 'CIVIC_COMPLAINT', 'Broken Streetlights causing Pitch Dark Corridor at Indiranagar 6th Cross', 'All three sodium lamps along this crossroad have been non-functional for over 2 weeks, leading to safety concerns for evening pedestrians and women commuters.', 4, 21, 9, TRUE, 'ANONYMOUS_PUBLIC', 'SUBMITTED', 4, NULL, 'MEDIUM', DATE_SUB(NOW(), INTERVAL 1 HOUR), NOW(), NULL)
ON DUPLICATE KEY UPDATE title=VALUES(title);

-- ----------------------------------------------------------------------------
-- 8. SUGGESTION LOCATIONS
-- ----------------------------------------------------------------------------
INSERT INTO suggestion_locations (suggestion_id, latitude, longitude, locality, ward_number, street, landmark, address_text, source) VALUES
(1, 12.93524200, 77.62446600, 'Koramangala 4th Block', 151, '80 Feet Road', 'Near Sony World Signal', '80 Feet Road, 4th Block, Koramangala, Bengaluru, Karnataka 560034', 'BROWSER_GPS'),
(2, 12.91162200, 77.63886300, 'HSR Layout Sector 2', 174, '24th Main Road', 'Adjacent to Government Model Primary School', '24th Main, Sector 2, HSR Layout, Bengaluru 560102', 'BROWSER_GPS'),
(3, 12.92603100, 77.67624700, 'Bellandur', 150, 'Green Glen Layout Main Road', 'Behind Sobha Iris Gate', 'Green Glen Layout, Bellandur, Bengaluru 560103', 'MANUAL_PIN'),
(4, 12.91421000, 77.65089000, 'HSR Layout Sector 3', 174, '14th Cross Park', 'Near BDA Complex HSR', '14th Cross, Sector 3, HSR Layout, Bengaluru 560102', 'BROWSER_GPS'),
(5, 12.97836900, 77.64083900, 'Indiranagar 1st Stage', 161, '6th Cross Road', 'Opposite Café Coffee Day', '6th Cross Road, HAL 2nd Stage, Indiranagar, Bengaluru 560038', 'BROWSER_GPS')
ON DUPLICATE KEY UPDATE locality=VALUES(locality);

-- ----------------------------------------------------------------------------
-- 9. STATUS HISTORY
-- ----------------------------------------------------------------------------
INSERT INTO status_history (suggestion_id, previous_status, new_status, changed_by_user_id, public_remark, internal_remark, created_at) VALUES
(1, NULL, 'SUBMITTED', 7, 'Grievance submitted by citizen via portal.', 'Automated receipt generated.', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1, 'SUBMITTED', 'UNDER_REVIEW', 2, 'Assigned to central triage. Classified as high-traffic hazard.', 'Priority escalated due to heavy traffic on 80ft road.', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1, 'UNDER_REVIEW', 'ASSIGNED', 2, 'Routed to Major Roads Division for field verification.', 'Notified Executive Engineer Sri Ramesh Kumar.', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1, 'ASSIGNED', 'IN_PROGRESS', 3, 'BBMP rapid asphalt repair team deployed with cold-mix asphalt patch unit.', 'Work order #RD-2026-441 issued to contractor. Inspection scheduled.', DATE_SUB(NOW(), INTERVAL 1 DAY)),

(4, NULL, 'SUBMITTED', 8, 'Citizen suggestion submitted for park waste management.', NULL, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(4, 'SUBMITTED', 'UNDER_REVIEW', 2, 'Forwarded to Solid Waste Management & Horticulture department.', NULL, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(4, 'UNDER_REVIEW', 'IN_PROGRESS', 5, 'Feasibility study completed. 4 dual-compartment bins installed.', 'Pilot installed in HSR Sector 3 Park.', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(4, 'IN_PROGRESS', 'RESOLVED', 5, 'Installation and daily clearance schedule successfully commissioned.', 'Completed per citizen recommendation.', DATE_SUB(NOW(), INTERVAL 2 DAY))
ON DUPLICATE KEY UPDATE public_remark=VALUES(public_remark);

-- ----------------------------------------------------------------------------
-- 10. OFFICIAL RESPONSES
-- ----------------------------------------------------------------------------
INSERT INTO official_responses (suggestion_id, officer_id, response_text, is_public, created_at) VALUES
(1, 3, 'Our field engineer has inspected the 80 Feet Road junction. The pothole filling team has been mobilized today with cold-mix asphalt. Expected completion within 48 hours.', TRUE, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 5, 'Thank you for your constructive civic suggestion. BBMP Solid Waste Wing has installed 4 sensor-enabled segregated waste collection kiosks in HSR Sector 3 Park. The daily clearance has been integrated into the ward SWM vehicle route.', TRUE, DATE_SUB(NOW(), INTERVAL 2 DAY))
ON DUPLICATE KEY UPDATE response_text=VALUES(response_text);

-- ----------------------------------------------------------------------------
-- 11. DEPARTMENT ROUTING HISTORY
-- ----------------------------------------------------------------------------
INSERT INTO department_assignments (suggestion_id, from_department_id, to_department_id, assigned_by_user_id, assignment_type, assignment_reason, assigned_at) VALUES
(1, NULL, 1, NULL, 'AUTO_ROUTED', 'Auto-routed by category Roads -> Potholes', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, NULL, 4, NULL, 'AUTO_ROUTED', 'Auto-routed by category Safety -> Exposed Electrical Wires', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, NULL, 2, NULL, 'AUTO_ROUTED', 'Auto-routed by category Water -> Sewage Overflow', DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(4, NULL, 3, NULL, 'AUTO_ROUTED', 'Auto-routed by category Waste -> Segregation', DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, NULL, 4, NULL, 'AUTO_ROUTED', 'Auto-routed by category Infrastructure -> Streetlights', DATE_SUB(NOW(), INTERVAL 1 HOUR))
ON DUPLICATE KEY UPDATE assignment_reason=VALUES(assignment_reason);

-- ----------------------------------------------------------------------------
-- 12. SAMPLE NOTIFICATIONS
-- ----------------------------------------------------------------------------
INSERT INTO notifications (user_id, suggestion_id, title, message, channel, delivery_status, is_read, created_at) VALUES
(7, 1, 'Grievance Under Progress', 'Your grievance BBMP-2026-000101 status has been updated to IN_PROGRESS. Asphalt patching team deployed.', 'IN_APP', 'DELIVERED', FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(8, 4, 'Suggestion Implemented & Resolved', 'Congratulations! Your suggestion BBMP-2026-000104 has been reviewed and implemented in HSR Sector 3 Park.', 'IN_APP', 'DELIVERED', TRUE, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(8, 2, 'Complaint Registered', 'Your safety concern BBMP-2026-000102 has been registered with HIGH priority and routed to Electrical Wing.', 'SMS', 'DELIVERED', FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY))
ON DUPLICATE KEY UPDATE title=VALUES(title);
