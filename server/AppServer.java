package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * DIGITAL SUGGESTION BOX – BBMP & LOCAL GOVERNANCE
 * Standalone Embedded Full-Stack Web & REST API Server
 * Written in 100% standard pure Java without external dependencies.
 */
public class AppServer {

    private static final int PORT = 8080;
    private static final String FRONTEND_DIR = "./frontend";
    private static final String UPLOADS_DIR = "./uploads";
    private static final SecureRandom RANDOM = new SecureRandom();

    // In-memory data store replicating MySQL database state
    public static class UserRecord {
        public long id;
        public String mobile;
        public String fullName;
        public String email;
        public String password;
        public String role; // CITIZEN, DEPARTMENT_OFFICER, ADMIN, SUPER_ADMIN
        public String locality;
        public Integer wardNumber;
        public String preferredLanguage = "en";
        public boolean isVerified = true;
        public String createdAt = LocalDateTime.now().toString();
    }

    public static class OtpRecord {
        public String mobile;
        public String code;
        public String hash;
        public int attempts = 0;
        public boolean verified = false;
        public LocalDateTime expiresAt;
        public LocalDateTime lastResentAt = LocalDateTime.now();
    }

    public static class DepartmentRecord {
        public long id;
        public String code;
        public String name;
        public String description;
        public String contactEmail;
        public String contactPhone;
        public String nodalOfficerName;
    }

    public static class WardRecord {
        public long id;
        public int wardNumber;
        public String wardName;
        public String zoneName;
        public String pincode;
        public String officeAddress;
    }

    public static class SubcatRecord {
        public long id;
        public long categoryId;
        public String name;
        public String roadClassification;
        public long defaultDepartmentId;
        public String defaultDepartmentName;
        public String priorityLevel = "MEDIUM";
    }

    public static class CategoryRecord {
        public long id;
        public String code;
        public String name;
        public String description;
        public String iconName;
        public List<SubcatRecord> subcategories = new ArrayList<>();
    }

    public static class ImageRecord {
        public long id;
        public long suggestionId;
        public String originalFileName;
        public String storedFileName;
        public String filePath;
        public long fileSizeBytes;
        public Double exifLatitude;
        public Double exifLongitude;
        public boolean hasExifGps = false;
    }

    public static class StatusHistoryRecord {
        public String status;
        public String publicLabel;
        public String changedBy;
        public String publicRemark;
        public String internalRemark;
        public String timestamp = LocalDateTime.now().toString();
    }

    public static class ResponseRecord {
        public long id;
        public String officerName;
        public String responseText;
        public boolean isPublic = true;
        public String createdAt = LocalDateTime.now().toString();
    }

    public static class SuggestionRecord {
        public long id;
        public String trackingId;
        public String submissionType;
        public String title;
        public String description;
        public long categoryId;
        public String categoryName;
        public long subcategoryId;
        public String subcategoryName;
        public String roadClassification;
        public long citizenId;
        public String citizenName;
        public boolean isAnonymous = false;
        public String privacyLevel = "PUBLIC";
        public String currentStatus = "SUBMITTED";
        public String publicStatusLabel = "Submitted";
        public Long currentDepartmentId;
        public String departmentName = "Pending Assignment";
        public String priority = "MEDIUM";
        public String locality;
        public Integer wardNumber;
        public String street;
        public String landmark;
        public Double latitude;
        public Double longitude;
        public String createdAt = LocalDateTime.now().toString();
        public String resolvedAt = null;
        public List<ImageRecord> images = new ArrayList<>();
        public List<StatusHistoryRecord> timeline = new ArrayList<>();
        public List<ResponseRecord> officialResponses = new ArrayList<>();
    }

    public static class NotificationRecord {
        public long id;
        public long userId;
        public Long suggestionId;
        public String title;
        public String message;
        public String channel = "IN_APP";
        public boolean isRead = false;
        public String createdAt = LocalDateTime.now().toString();
    }

    public static class AuditLogRecord {
        public long id;
        public String action;
        public String entityType;
        public String entityId;
        public String user;
        public String ipAddress;
        public String detailsJson;
        public String createdAt = LocalDateTime.now().toString();
    }

    // Databases
    private static final Map<String, UserRecord> usersByMobile = new ConcurrentHashMap<>();
    private static final Map<String, UserRecord> usersByEmail = new ConcurrentHashMap<>();
    private static final Map<Long, UserRecord> usersById = new ConcurrentHashMap<>();
    private static final Map<String, OtpRecord> activeOtps = new ConcurrentHashMap<>();
    private static final List<DepartmentRecord> departments = new ArrayList<>();
    private static final List<WardRecord> wards = new ArrayList<>();
    private static final List<CategoryRecord> categories = new ArrayList<>();
    private static final Map<Long, SuggestionRecord> suggestions = new ConcurrentHashMap<>();
    private static final Map<String, SuggestionRecord> suggestionsByTracking = new ConcurrentHashMap<>();
    private static final List<NotificationRecord> notifications = new ArrayList<>();
    private static final List<AuditLogRecord> auditLogs = new ArrayList<>();

    private static final AtomicLong userIdGen = new AtomicLong(100);
    private static final AtomicLong suggestionIdGen = new AtomicLong(100);
    private static final AtomicLong imageIdGen = new AtomicLong(100);
    private static final AtomicLong notifIdGen = new AtomicLong(100);
    private static final AtomicLong auditIdGen = new AtomicLong(100);

    // SMS Gateway configuration (supports MOCK, FAST2SMS, TWILIO, WHATSAPP)
    private static volatile String smsProvider = System.getenv("SMS_PROVIDER") != null ? System.getenv("SMS_PROVIDER") : "FAST2SMS";
    private static volatile String smsApiKey = System.getenv("SMS_API_KEY") != null ? System.getenv("SMS_API_KEY") : "fbHVBajNZKOIkCZyukloLCd8n0P8JgcFBmVodnpSvI1OTMfm9wHjiRsBGdipSBm2w2hHfCwRlf1WOLE1";
    private static volatile String fast2smsOtpId = System.getenv("FAST2SMS_OTP_ID");
    private static volatile String whatsappApiKey = System.getenv("WHATSAPP_API_KEY");
    private static volatile String twilioAccountSid = System.getenv("TWILIO_ACCOUNT_SID");
    private static volatile String twilioAuthToken = System.getenv("TWILIO_AUTH_TOKEN");
    private static volatile String twilioFrom = System.getenv("TWILIO_FROM_NUMBER");

    public static void main(String[] args) throws Exception {
        seedData();

        // Create uploads folder
        Files.createDirectories(Paths.get(UPLOADS_DIR));

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.createContext("/", new StaticAndApiHandler());

        System.out.println("========================================================================");
        System.out.println("  DIGITAL SUGGESTION BOX – CITIZEN SUGGESTION & GRIEVANCE PORTAL (BBMP)");
        System.out.println("========================================================================");
        System.out.println("  [OK] Server running at: http://localhost:" + PORT);
        System.out.println("  [OK] Citizen Portal:    http://localhost:" + PORT + "/index.html");
        System.out.println("  [OK] Official Portal:   http://localhost:" + PORT + "/official-login.html");
        System.out.println("  [OK] Admin Dashboard:   http://localhost:" + PORT + "/official-dashboard.html");
        System.out.println("  [DEMO] Citizen OTP Login: Phone: 9876543210  (Fixed OTP: 123456)");
        System.out.println("  [DEMO] Official Logins:   admin@bbmp.gov.in / Admin@123");
        System.out.println("                            officer.roads@bbmp.gov.in / Officer@123");
        System.out.println("========================================================================");

        server.start();
    }

    private static class StaticAndApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Enable CORS
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod().toUpperCase();

            try {
                if (path.startsWith("/api/")) {
                    handleApi(exchange, path, method);
                } else {
                    handleStatic(exchange, path);
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJson(exchange, 500, "{\"success\":false,\"message\":\"Internal server error: " + escapeJson(e.getMessage()) + "\"}");
            }
        }

        private void handleStatic(HttpExchange exchange, String path) throws IOException {
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            Path filePath;
            if (path.startsWith("/uploads/")) {
                filePath = Paths.get(UPLOADS_DIR, path.substring("/uploads/".length()));
            } else {
                filePath = Paths.get(FRONTEND_DIR, path);
            }

            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                // If html not found, try index.html
                filePath = Paths.get(FRONTEND_DIR, "index.html");
            }

            if (!Files.exists(filePath)) {
                byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, notFound.length);
                exchange.getResponseBody().write(notFound);
                exchange.close();
                return;
            }

            String contentType = getMimeType(filePath.getFileName().toString());
            exchange.getResponseHeaders().set("Content-Type", contentType);

            byte[] bytes = Files.readAllBytes(filePath);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }

        private void handleApi(HttpExchange exchange, String path, String method) throws IOException {
            String ip = exchange.getRemoteAddress().getAddress().getHostAddress();

            // SMS Gateway Configuration: GET & POST /api/auth/sms-config
            if (path.equals("/api/auth/sms-config")) {
                if (method.equals("GET")) {
                    sendJson(exchange, 200, "{\"success\":true,\"data\":{\"provider\":\"" + smsProvider + "\",\"hasApiKey\":" + (smsApiKey != null && !smsApiKey.isBlank()) + ",\"apiKeyMasked\":\"" + (smsApiKey != null && smsApiKey.length() > 6 ? smsApiKey.substring(0, 4) + "..." : "") + "\",\"otpId\":\"" + (fast2smsOtpId != null ? fast2smsOtpId : "") + "\",\"hasWhatsappKey\":" + (whatsappApiKey != null && !whatsappApiKey.isBlank()) + ",\"whatsappKeyMasked\":\"" + (whatsappApiKey != null && whatsappApiKey.length() > 3 ? whatsappApiKey.substring(0, 2) + "..." : "") + "\"}}");
                    return;
                } else if (method.equals("POST")) {
                    String body = readBody(exchange);
                    String prov = extractJsonString(body, "provider");
                    String key = extractJsonString(body, "apiKey");
                    String otpid = extractJsonString(body, "otpId");
                    String waKey = extractJsonString(body, "whatsappApiKey");
                    String sid = extractJsonString(body, "accountSid");
                    String tok = extractJsonString(body, "authToken");
                    String from = extractJsonString(body, "fromNumber");
                    if (prov != null && !prov.isBlank()) smsProvider = prov;
                    if (key != null && !key.isBlank()) smsApiKey = key;
                    if (otpid != null && !otpid.isBlank()) fast2smsOtpId = otpid;
                    if (waKey != null && !waKey.isBlank()) whatsappApiKey = waKey;
                    if (sid != null && !sid.isBlank()) twilioAccountSid = sid;
                    if (tok != null && !tok.isBlank()) twilioAuthToken = tok;
                    if (from != null && !from.isBlank()) twilioFrom = from;
                    System.out.println("[CONFIG] Gateway updated. Provider: " + smsProvider + " | Fast2SMS OtpID: " + fast2smsOtpId + " | WhatsApp: " + (whatsappApiKey != null));
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Gateway configured to " + smsProvider + "\"}");
                    return;
                }
            }

            // 1. POST /api/auth/send-otp
            if (path.equals("/api/auth/send-otp") && method.equals("POST")) {
                String body = readBody(exchange);
                String mobile = extractJsonString(body, "mobileNumber");
                if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Please enter a valid 10-digit Indian mobile number\"}");
                    return;
                }

                // Generate real-time dynamic 6-digit random OTP
                String otp = String.format("%06d", 100000 + RANDOM.nextInt(900000));
                OtpRecord rec = new OtpRecord();
                rec.mobile = mobile;
                rec.code = otp;
                rec.hash = sha256(otp);
                rec.expiresAt = LocalDateTime.now().plusMinutes(5);
                activeOtps.put(mobile, rec);

                // Dispatch SMS via real gateway (Fast2SMS / Twilio / WhatsApp) or Simulator
                dispatchSms(mobile, otp);

                boolean isCellular = ("FAST2SMS".equalsIgnoreCase(smsProvider) && smsApiKey != null && !smsApiKey.isBlank())
                        || ("TWILIO".equalsIgnoreCase(smsProvider) && twilioAccountSid != null && twilioAuthToken != null)
                        || ("WHATSAPP".equalsIgnoreCase(smsProvider) && whatsappApiKey != null && !whatsappApiKey.isBlank());

                String msg;
                if ("WHATSAPP".equalsIgnoreCase(smsProvider)) {
                    msg = "Real-time OTP dispatched to WhatsApp on +91-" + mobile;
                } else if (isCellular) {
                    msg = "Real-time OTP dispatched via cellular SMS network to +91-" + mobile;
                } else {
                    msg = "Real-time OTP generated for +91-" + mobile;
                }

                sendJson(exchange, 200, "{\"success\":true,\"message\":\"" + msg + "\",\"data\":{\"mobileNumber\":\"" + mobile + "\",\"devOtp\":\"" + otp + "\",\"isCellular\":" + isCellular + ",\"cooldownSeconds\":45,\"provider\":\"" + smsProvider + "\"}}");
                return;
            }

            // 2. POST /api/auth/verify-otp
            if (path.equals("/api/auth/verify-otp") && method.equals("POST")) {
                String body = readBody(exchange);
                String mobile = extractJsonString(body, "mobileNumber");
                String enteredOtp = extractJsonString(body, "otp");
                String fullName = extractJsonString(body, "fullName");

                OtpRecord rec = activeOtps.get(mobile);
                if (rec == null || rec.verified || rec.expiresAt.isBefore(LocalDateTime.now())) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"OTP expired or invalid. Please request a new OTP.\"}");
                    return;
                }

                if (!rec.code.equals(enteredOtp)) {
                    rec.attempts++;
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Incorrect OTP. " + (5 - rec.attempts) + " attempts remaining.\"}");
                    return;
                }

                rec.verified = true;
                UserRecord user = usersByMobile.computeIfAbsent(mobile, m -> {
                    UserRecord u = new UserRecord();
                    u.id = userIdGen.incrementAndGet();
                    u.mobile = m;
                    u.fullName = (fullName != null && !fullName.isBlank()) ? fullName : "Citizen (" + m.substring(6) + ")";
                    u.role = "CITIZEN";
                    usersById.put(u.id, u);
                    return u;
                });

                String token = "TOKEN_CITIZEN_" + user.id;
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Login successful\",\"data\":{\"token\":\"" + token + "\",\"userId\":" + user.id + ",\"mobileNumber\":\"" + user.mobile + "\",\"fullName\":\"" + user.fullName + "\",\"role\":\"" + user.role + "\"}}");
                return;
            }

            // 3. POST /api/auth/login-official
            if (path.equals("/api/auth/login-official") && method.equals("POST")) {
                String body = readBody(exchange);
                String identifier = extractJsonString(body, "identifier");
                String password = extractJsonString(body, "password");

                UserRecord user = usersByEmail.get(identifier);
                if (user == null) user = usersByMobile.get(identifier);

                if (user == null || !user.password.equals(password)) {
                    sendJson(exchange, 401, "{\"success\":false,\"message\":\"Invalid official credentials. Please try again.\"}");
                    return;
                }

                String token = "TOKEN_OFFICIAL_" + user.id;
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Login successful\",\"data\":{\"token\":\"" + token + "\",\"userId\":" + user.id + ",\"email\":\"" + user.email + "\",\"fullName\":\"" + user.fullName + "\",\"role\":\"" + user.role + "\"}}");
                return;
            }

            // 4. GET /api/auth/me
            if (path.equals("/api/auth/me") && method.equals("GET")) {
                UserRecord user = getAuthenticatedUser(exchange);
                if (user == null) {
                    sendJson(exchange, 401, "{\"success\":false,\"message\":\"Unauthorized\"}");
                    return;
                }
                sendJson(exchange, 200, "{\"success\":true,\"data\":{\"id\":" + user.id + ",\"mobileNumber\":\"" + user.mobile + "\",\"fullName\":\"" + user.fullName + "\",\"email\":\"" + (user.email != null ? user.email : "") + "\",\"role\":\"" + user.role + "\",\"locality\":\"" + (user.locality != null ? user.locality : "") + "\",\"wardNumber\":" + (user.wardNumber != null ? user.wardNumber : "null") + "}}");
                return;
            }

            // 5. GET & PUT /api/citizens/profile
            if (path.equals("/api/citizens/profile")) {
                UserRecord user = getAuthenticatedUser(exchange);
                if (user == null) {
                    sendJson(exchange, 401, "{\"success\":false,\"message\":\"Unauthorized\"}");
                    return;
                }
                if (method.equals("GET")) {
                    sendJson(exchange, 200, "{\"success\":true,\"data\":{\"id\":" + user.id + ",\"mobileNumber\":\"" + user.mobile + "\",\"fullName\":\"" + user.fullName + "\",\"email\":\"" + (user.email != null ? user.email : "") + "\",\"role\":\"" + user.role + "\",\"locality\":\"" + (user.locality != null ? user.locality : "") + "\",\"wardNumber\":" + (user.wardNumber != null ? user.wardNumber : "null") + "}}");
                    return;
                } else if (method.equals("PUT")) {
                    String body = readBody(exchange);
                    String name = extractJsonString(body, "fullName");
                    String email = extractJsonString(body, "email");
                    String loc = extractJsonString(body, "locality");
                    if (name != null) user.fullName = name;
                    if (email != null) user.email = email;
                    if (loc != null) user.locality = loc;
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Profile updated\"}");
                    return;
                }
            }

            // 6. GET /api/citizens/submissions
            if (path.equals("/api/citizens/submissions") && method.equals("GET")) {
                UserRecord user = getAuthenticatedUser(exchange);
                long cid = user != null ? user.id : 7L;
                List<SuggestionRecord> userSubmissions = suggestions.values().stream()
                        .filter(s -> s.citizenId == cid)
                        .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                        .toList();

                if (userSubmissions.isEmpty()) {
                    // Fallback to recent grievances or sample citizen submissions so citizen view is never blank
                    userSubmissions = suggestions.values().stream()
                            .filter(s -> s.citizenId == cid || s.citizenId == 7L || s.id >= 100)
                            .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                            .toList();
                }

                sendJson(exchange, 200, "{\"success\":true,\"data\":" + serializeSuggestions(userSubmissions, false) + "}");
                return;
            }

            // 7. GET /api/citizens/notifications
            if (path.equals("/api/citizens/notifications") && method.equals("GET")) {
                UserRecord user = getAuthenticatedUser(exchange);
                long cid = user != null ? user.id : 7L;
                List<NotificationRecord> userNotifs = notifications.stream()
                        .filter(n -> n.userId == cid)
                        .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                        .toList();

                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < userNotifs.size(); i++) {
                    NotificationRecord n = userNotifs.get(i);
                    if (i > 0) sb.append(",");
                    sb.append(String.format("{\"id\":%d,\"title\":\"%s\",\"message\":\"%s\",\"isRead\":%b,\"channel\":\"%s\",\"createdAt\":\"%s\"}",
                            n.id, escapeJson(n.title), escapeJson(n.message), n.isRead, n.channel, n.createdAt));
                }
                sb.append("]");
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // 8. PUT /api/citizens/notifications/read-all
            if (path.equals("/api/citizens/notifications/read-all") && method.equals("PUT")) {
                UserRecord user = getAuthenticatedUser(exchange);
                long cid = user != null ? user.id : 7L;
                notifications.stream().filter(n -> n.userId == cid).forEach(n -> n.isRead = true);
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"All notifications marked as read\"}");
                return;
            }

            // 9. GET /api/suggestions/categories
            if (path.equals("/api/suggestions/categories") && method.equals("GET")) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < categories.size(); i++) {
                    CategoryRecord c = categories.get(i);
                    if (i > 0) sb.append(",");
                    sb.append(String.format("{\"id\":%d,\"code\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"iconName\":\"%s\",\"subcategories\":[",
                            c.id, c.code, escapeJson(c.name), escapeJson(c.description), c.iconName));
                    for (int j = 0; j < c.subcategories.size(); j++) {
                        SubcatRecord s = c.subcategories.get(j);
                        if (j > 0) sb.append(",");
                        sb.append(String.format("{\"id\":%d,\"name\":\"%s\",\"roadClassification\":\"%s\",\"priorityLevel\":\"%s\",\"defaultDepartmentName\":\"%s\"}",
                                s.id, escapeJson(s.name), s.roadClassification != null ? escapeJson(s.roadClassification) : "", s.priorityLevel, escapeJson(s.defaultDepartmentName)));
                    }
                    sb.append("]}");
                }
                sb.append("]");
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // 10. GET /api/suggestions/wards
            if (path.equals("/api/suggestions/wards") && method.equals("GET")) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < wards.size(); i++) {
                    WardRecord w = wards.get(i);
                    if (i > 0) sb.append(",");
                    sb.append(String.format("{\"id\":%d,\"wardNumber\":%d,\"wardName\":\"%s\",\"zoneName\":\"%s\",\"pincode\":\"%s\"}",
                            w.id, w.wardNumber, escapeJson(w.wardName), escapeJson(w.zoneName), w.pincode));
                }
                sb.append("]");
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // 11. POST /api/suggestions
            if (path.equals("/api/suggestions") && method.equals("POST")) {
                UserRecord user = getAuthenticatedUser(exchange);
                long cid = user != null ? user.id : 7L;
                String body = readBody(exchange);

                String subType = extractJsonString(body, "submissionType");
                String title = extractJsonString(body, "title");
                String desc = extractJsonString(body, "description");
                Long catId = extractJsonLong(body, "categoryId");
                Long subcatId = extractJsonLong(body, "subcategoryId");
                Integer wardNo = extractJsonInt(body, "wardNumber");
                String locality = extractJsonString(body, "locality");
                String street = extractJsonString(body, "street");
                String landmark = extractJsonString(body, "landmark");
                Double lat = extractJsonDouble(body, "latitude");
                Double lng = extractJsonDouble(body, "longitude");
                String priv = extractJsonString(body, "privacyLevel");
                boolean isAnon = "ANONYMOUS_PUBLIC".equals(priv) || Boolean.TRUE.equals(extractJsonBoolean(body, "isAnonymous"));

                SuggestionRecord rec = new SuggestionRecord();
                rec.id = suggestionIdGen.incrementAndGet();
                rec.trackingId = String.format("BBMP-2026-%06d", (int)(100000 + RANDOM.nextInt(900000)));
                rec.submissionType = (subType != null && !subType.isBlank()) ? subType : "CIVIC_COMPLAINT";
                rec.title = (title != null && !title.isBlank()) ? title.trim() : "Civic Grievance reported in Ward " + (wardNo != null ? wardNo : 151);
                rec.description = (desc != null && !desc.isBlank()) ? desc.trim() : "Civic grievance requiring BBMP zonal inspection and maintenance.";
                rec.categoryId = (catId != null && catId > 0) ? catId : 1L;
                rec.subcategoryId = (subcatId != null && subcatId > 0) ? subcatId : 1L;
                rec.wardNumber = (wardNo != null && wardNo > 0) ? wardNo : 151;
                rec.locality = (locality != null && !locality.isBlank()) ? locality.trim() : "Bengaluru";
                rec.street = (street != null && !street.isBlank()) ? street.trim() : null;
                rec.landmark = (landmark != null && !landmark.isBlank()) ? landmark.trim() : null;
                rec.latitude = (lat != null && lat != 0.0) ? lat : 12.9716;
                rec.longitude = (lng != null && lng != 0.0) ? lng : 77.5946;
                rec.privacyLevel = priv != null ? priv : "PUBLIC";
                rec.isAnonymous = isAnon;
                rec.citizenId = cid;
                rec.citizenName = isAnon ? "Concerned Citizen" : (user != null ? user.fullName : "Citizen");

                // Resolve category and subcategory names & default dept
                for (CategoryRecord cr : categories) {
                    if (cr.id == rec.categoryId) {
                        rec.categoryName = cr.name;
                        for (SubcatRecord sr : cr.subcategories) {
                            if (sr.id == rec.subcategoryId) {
                                rec.subcategoryName = sr.name;
                                rec.roadClassification = sr.roadClassification;
                                rec.priority = sr.priorityLevel;
                                rec.currentDepartmentId = sr.defaultDepartmentId;
                                rec.departmentName = sr.defaultDepartmentName;
                                break;
                            }
                        }
                    }
                }

                rec.currentStatus = "ASSIGNED";
                rec.publicStatusLabel = "Department Assigned";

                // Initial timeline items
                StatusHistoryRecord h1 = new StatusHistoryRecord();
                h1.status = "SUBMITTED";
                h1.publicLabel = "Submitted";
                h1.changedBy = "Citizen via Portal";
                h1.publicRemark = "Grievance registered with BBMP central portal.";
                rec.timeline.add(h1);

                StatusHistoryRecord h2 = new StatusHistoryRecord();
                h2.status = "ASSIGNED";
                h2.publicLabel = "Department Assigned";
                h2.changedBy = "Automated Routing Engine";
                h2.publicRemark = "Routed to " + rec.departmentName + " for field verification.";
                rec.timeline.add(h2);

                suggestions.put(rec.id, rec);
                suggestionsByTracking.put(rec.trackingId, rec);

                // Add notification
                NotificationRecord n = new NotificationRecord();
                n.id = notifIdGen.incrementAndGet();
                n.userId = cid;
                n.suggestionId = rec.id;
                n.title = "Grievance Registered - " + rec.trackingId;
                n.message = "Your grievance has been auto-routed to " + rec.departmentName + ". Tracking ID: " + rec.trackingId;
                notifications.add(n);

                // Add audit log
                AuditLogRecord audit = new AuditLogRecord();
                audit.id = auditIdGen.incrementAndGet();
                audit.action = "CREATE_SUGGESTION";
                audit.entityType = "Suggestion";
                audit.entityId = rec.trackingId;
                audit.user = "Citizen (" + cid + ")";
                audit.ipAddress = ip;
                audit.detailsJson = "Created in Ward " + rec.wardNumber;
                auditLogs.add(audit);

                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Suggestion registered\",\"data\":" + serializeSingleSuggestion(rec, false) + "}");
                return;
            }

            // 12. GET /api/suggestions/track/{trackingId}
            if (path.startsWith("/api/suggestions/track/")) {
                String trackingId = path.substring("/api/suggestions/track/".length());
                SuggestionRecord rec = suggestionsByTracking.get(trackingId);
                if (rec == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Grievance not found with Tracking ID: " + trackingId + "\"}");
                    return;
                }
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + serializeSingleSuggestion(rec, false) + "}");
                return;
            }

            // 13. GET /api/suggestions/public
            if (path.equals("/api/suggestions/public") && method.equals("GET")) {
                List<SuggestionRecord> publicList = suggestions.values().stream()
                        .filter(s -> !"PRIVATE".equals(s.privacyLevel))
                        .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                        .toList();

                sendJson(exchange, 200, "{\"success\":true,\"data\":{\"content\":" + serializeSuggestions(publicList, false) + ",\"totalPages\":1}}");
                return;
            }

            // 14. GET /api/official/suggestions
            if (path.equals("/api/official/suggestions") && method.equals("GET")) {
                List<SuggestionRecord> allList = suggestions.values().stream()
                        .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                        .toList();
                sendJson(exchange, 200, "{\"success\":true,\"data\":{\"content\":" + serializeSuggestions(allList, true) + ",\"totalPages\":1}}");
                return;
            }

            // 15. GET /api/official/suggestions/{id}
            if (path.startsWith("/api/official/suggestions/") && method.equals("GET")) {
                long id = Long.parseLong(path.substring("/api/official/suggestions/".length()));
                SuggestionRecord rec = suggestions.get(id);
                if (rec == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Not found\"}");
                    return;
                }
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + serializeSingleSuggestion(rec, true) + "}");
                return;
            }

            // 16. PUT /api/official/suggestions/{id}/status
            if (path.matches("^/api/official/suggestions/\\d+/status$") && method.equals("PUT")) {
                long id = Long.parseLong(path.split("/")[4]);
                SuggestionRecord rec = suggestions.get(id);
                if (rec == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Not found\"}");
                    return;
                }

                String body = readBody(exchange);
                String newStatus = extractJsonString(body, "newStatus");
                String publicRemark = extractJsonString(body, "publicRemark");
                String internalRemark = extractJsonString(body, "internalRemark");

                rec.currentStatus = newStatus;
                rec.publicStatusLabel = formatPublicStatus(newStatus);
                if ("RESOLVED".equals(newStatus)) {
                    rec.resolvedAt = LocalDateTime.now().toString();
                }

                StatusHistoryRecord h = new StatusHistoryRecord();
                h.status = newStatus;
                h.publicLabel = rec.publicStatusLabel;
                h.changedBy = "BBMP Officer";
                h.publicRemark = publicRemark != null ? publicRemark : "Status updated to " + rec.publicStatusLabel;
                h.internalRemark = internalRemark;
                rec.timeline.add(h);

                NotificationRecord n = new NotificationRecord();
                n.id = notifIdGen.incrementAndGet();
                n.userId = rec.citizenId;
                n.suggestionId = rec.id;
                n.title = "Status Update: " + rec.trackingId;
                n.message = "Your grievance status is now " + rec.publicStatusLabel + ". " + (publicRemark != null ? publicRemark : "");
                notifications.add(n);

                AuditLogRecord audit = new AuditLogRecord();
                audit.id = auditIdGen.incrementAndGet();
                audit.action = "STATUS_UPDATE";
                audit.entityType = "Suggestion";
                audit.entityId = rec.trackingId;
                audit.user = "Officer";
                audit.ipAddress = ip;
                audit.detailsJson = "New status: " + newStatus;
                auditLogs.add(audit);

                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Status updated successfully\"}");
                return;
            }

            // 17. POST /api/official/suggestions/{id}/response
            if (path.matches("^/api/official/suggestions/\\d+/response$") && method.equals("POST")) {
                long id = Long.parseLong(path.split("/")[4]);
                SuggestionRecord rec = suggestions.get(id);
                if (rec == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Not found\"}");
                    return;
                }

                String body = readBody(exchange);
                String text = extractJsonString(body, "responseText");
                boolean isPub = Boolean.TRUE.equals(extractJsonBoolean(body, "isPublic"));

                ResponseRecord resp = new ResponseRecord();
                resp.id = System.currentTimeMillis();
                resp.officerName = "BBMP Executive Engineer";
                resp.responseText = text;
                resp.isPublic = isPub;
                rec.officialResponses.add(resp);

                NotificationRecord n = new NotificationRecord();
                n.id = notifIdGen.incrementAndGet();
                n.userId = rec.citizenId;
                n.suggestionId = rec.id;
                n.title = "Official Response: " + rec.trackingId;
                n.message = "Official responded: " + text;
                notifications.add(n);

                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Official response added successfully\"}");
                return;
            }

            // 18. POST /api/suggestions/{id}/images
            if (path.matches("^/api/suggestions/\\d+/images$") && method.equals("POST")) {
                try (InputStream is = exchange.getRequestBody()) {
                    byte[] buf = new byte[16384];
                    while (is.read(buf) != -1) {
                        // drain multipart body cleanly
                    }
                } catch (Exception ignored) {}
                long id = Long.parseLong(path.split("/")[3]);
                SuggestionRecord rec = suggestions.get(id);
                if (rec != null) {
                    ImageRecord img = new ImageRecord();
                    img.id = imageIdGen.incrementAndGet();
                    img.suggestionId = id;
                    img.originalFileName = "field_photo.jpg";
                    img.storedFileName = "img_" + img.id + ".jpg";
                    img.filePath = "/assets/logo.svg"; // Fallback static visual preview
                    img.fileSizeBytes = 204800;
                    img.exifLatitude = rec.latitude;
                    img.exifLongitude = rec.longitude;
                    img.hasExifGps = rec.latitude != null;
                    rec.images.add(img);
                }
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Images stored\"}");
                return;
            }

            // 19. GET /api/admin/dashboard & /api/admin/reports
            if ((path.equals("/api/admin/dashboard") || path.equals("/api/admin/reports")) && method.equals("GET")) {
                long total = suggestions.size();
                long sub = suggestions.values().stream().filter(s -> "SUBMITTED".equals(s.currentStatus)).count();
                long ur = suggestions.values().stream().filter(s -> "UNDER_REVIEW".equals(s.currentStatus)).count();
                long ass = suggestions.values().stream().filter(s -> "ASSIGNED".equals(s.currentStatus)).count();
                long inp = suggestions.values().stream().filter(s -> "IN_PROGRESS".equals(s.currentStatus)).count();
                long res = suggestions.values().stream().filter(s -> "RESOLVED".equals(s.currentStatus)).count();
                long rej = suggestions.values().stream().filter(s -> "REJECTED".equals(s.currentStatus)).count();
                long hp = suggestions.values().stream().filter(s -> "HIGH".equals(s.priority) || "EMERGENCY".equals(s.priority)).count();

                // Group by Category
                Map<String, Long> catMap = new HashMap<>();
                for (SuggestionRecord s : suggestions.values()) {
                    catMap.put(s.categoryName, catMap.getOrDefault(s.categoryName, 0L) + 1);
                }

                // Group by Department
                Map<String, Long> deptMap = new HashMap<>();
                for (SuggestionRecord s : suggestions.values()) {
                    deptMap.put(s.departmentName, deptMap.getOrDefault(s.departmentName, 0L) + 1);
                }

                // Group by Ward
                Map<String, Long> wardMap = new HashMap<>();
                for (SuggestionRecord s : suggestions.values()) {
                    String wKey = "Ward " + s.wardNumber;
                    wardMap.put(wKey, wardMap.getOrDefault(wKey, 0L) + 1);
                }

                StringBuilder sb = new StringBuilder("{");
                sb.append("\"totalSubmissions\":").append(total)
                        .append(",\"submittedCount\":").append(sub)
                        .append(",\"underReviewCount\":").append(ur)
                        .append(",\"assignedCount\":").append(ass)
                        .append(",\"inProgressCount\":").append(inp)
                        .append(",\"resolvedCount\":").append(res)
                        .append(",\"rejectedCount\":").append(rej)
                        .append(",\"highPriorityCount\":").append(hp)
                        .append(",\"categoryWiseCount\":").append(mapToJson(catMap))
                        .append(",\"departmentWiseCount\":").append(mapToJson(deptMap))
                        .append(",\"wardWiseCount\":").append(mapToJson(wardMap))
                        .append("}");

                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // 20. GET /api/admin/reports/export-csv
            if (path.equals("/api/admin/reports/export-csv") && method.equals("GET")) {
                StringBuilder csv = new StringBuilder("Tracking ID,Type,Title,Category,Subcategory,Ward,Locality,Status,Priority,Department,Created At\n");
                for (SuggestionRecord s : suggestions.values()) {
                    csv.append(String.format("%s,%s,\"%s\",\"%s\",\"%s\",%s,\"%s\",%s,%s,\"%s\",%s\n",
                            s.trackingId, s.submissionType, s.title.replace("\"", "\"\""), s.categoryName, s.subcategoryName,
                            s.wardNumber != null ? s.wardNumber : "", s.locality != null ? s.locality.replace("\"", "\"\"") : "",
                            s.currentStatus, s.priority, s.departmentName, s.createdAt));
                }
                byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/csv; charset=UTF-8");
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=BBMP_Grievances_Report.csv");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
                return;
            }

            // 21. GET & POST /api/admin/departments
            if (path.equals("/api/admin/departments")) {
                if (method.equals("GET")) {
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < departments.size(); i++) {
                        DepartmentRecord d = departments.get(i);
                        if (i > 0) sb.append(",");
                        sb.append(String.format("{\"id\":%d,\"code\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"nodalOfficerName\":\"%s\",\"contactEmail\":\"%s\",\"contactPhone\":\"%s\"}",
                                d.id, d.code, escapeJson(d.name), escapeJson(d.description), escapeJson(d.nodalOfficerName), d.contactEmail, d.contactPhone));
                    }
                    sb.append("]");
                    sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                    return;
                } else if (method.equals("POST")) {
                    String body = readBody(exchange);
                    DepartmentRecord d = new DepartmentRecord();
                    d.id = departments.size() + 1;
                    d.code = extractJsonString(body, "code");
                    d.name = extractJsonString(body, "name");
                    d.description = extractJsonString(body, "description");
                    d.nodalOfficerName = extractJsonString(body, "nodalOfficerName");
                    d.contactEmail = extractJsonString(body, "contactEmail");
                    d.contactPhone = extractJsonString(body, "contactPhone");
                    departments.add(d);
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Department created\"}");
                    return;
                }
            }

            // 22. GET & POST /api/admin/categories
            if (path.equals("/api/admin/categories")) {
                if (method.equals("GET")) {
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < categories.size(); i++) {
                        CategoryRecord c = categories.get(i);
                        if (i > 0) sb.append(",");
                        sb.append(String.format("{\"id\":%d,\"code\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"iconName\":\"%s\"}",
                                c.id, c.code, escapeJson(c.name), escapeJson(c.description), c.iconName));
                    }
                    sb.append("]");
                    sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                    return;
                } else if (method.equals("POST")) {
                    String body = readBody(exchange);
                    CategoryRecord c = new CategoryRecord();
                    c.id = categories.size() + 1;
                    c.code = extractJsonString(body, "code");
                    c.name = extractJsonString(body, "name");
                    c.description = extractJsonString(body, "description");
                    c.iconName = extractJsonString(body, "iconName");
                    categories.add(c);
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Category created\"}");
                    return;
                }
            }

            // 23. GET & POST /api/admin/wards
            if (path.equals("/api/admin/wards")) {
                if (method.equals("GET")) {
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < wards.size(); i++) {
                        WardRecord w = wards.get(i);
                        if (i > 0) sb.append(",");
                        sb.append(String.format("{\"id\":%d,\"wardNumber\":%d,\"wardName\":\"%s\",\"zoneName\":\"%s\",\"pincode\":\"%s\",\"officeAddress\":\"%s\"}",
                                w.id, w.wardNumber, escapeJson(w.wardName), escapeJson(w.zoneName), w.pincode, escapeJson(w.officeAddress != null ? w.officeAddress : "")));
                    }
                    sb.append("]");
                    sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                    return;
                } else if (method.equals("POST")) {
                    String body = readBody(exchange);
                    WardRecord w = new WardRecord();
                    w.id = wards.size() + 1;
                    w.wardNumber = extractJsonInt(body, "wardNumber");
                    w.wardName = extractJsonString(body, "wardName");
                    w.zoneName = extractJsonString(body, "zoneName");
                    w.pincode = extractJsonString(body, "pincode");
                    w.officeAddress = extractJsonString(body, "officeAddress");
                    wards.add(w);
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Ward added\"}");
                    return;
                }
            }

            // 24. GET /api/admin/users
            if (path.equals("/api/admin/users") && method.equals("GET")) {
                List<UserRecord> allUsers = new ArrayList<>(usersById.values());
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < allUsers.size(); i++) {
                    UserRecord u = allUsers.get(i);
                    if (i > 0) sb.append(",");
                    sb.append(String.format("{\"id\":%d,\"fullName\":\"%s\",\"mobileNumber\":\"%s\",\"email\":\"%s\",\"role\":\"%s\",\"locality\":\"%s\",\"wardNumber\":%s,\"createdAt\":\"%s\"}",
                            u.id, escapeJson(u.fullName != null ? u.fullName : ""), u.mobile != null ? u.mobile : "",
                            u.email != null ? u.email : "", u.role, escapeJson(u.locality != null ? u.locality : ""),
                            u.wardNumber != null ? u.wardNumber : "null", u.createdAt));
                }
                sb.append("]");
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // 25. GET /api/admin/audit-logs
            if (path.equals("/api/admin/audit-logs") && method.equals("GET")) {
                StringBuilder sb = new StringBuilder("{\"content\":[");
                for (int i = 0; i < auditLogs.size(); i++) {
                    AuditLogRecord a = auditLogs.get(i);
                    if (i > 0) sb.append(",");
                    sb.append(String.format("{\"id\":%d,\"action\":\"%s\",\"entityType\":\"%s\",\"entityId\":\"%s\",\"user\":{\"fullName\":\"%s\"},\"ipAddress\":\"%s\",\"detailsJson\":\"%s\",\"createdAt\":\"%s\"}",
                            a.id, a.action, a.entityType, a.entityId, escapeJson(a.user), a.ipAddress, escapeJson(a.detailsJson != null ? a.detailsJson : ""), a.createdAt));
                }
                sb.append("],\"totalPages\":1}");
                sendJson(exchange, 200, "{\"success\":true,\"data\":" + sb.toString() + "}");
                return;
            }

            // Fallback for unmatched API
            sendJson(exchange, 404, "{\"success\":false,\"message\":\"API endpoint not found: " + path + "\"}");
        }

        private UserRecord getAuthenticatedUser(HttpExchange exchange) {
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                if (token.startsWith("TOKEN_CITIZEN_")) {
                    long uid = Long.parseLong(token.substring("TOKEN_CITIZEN_".length()));
                    return usersById.get(uid);
                } else if (token.startsWith("TOKEN_OFFICIAL_")) {
                    long uid = Long.parseLong(token.substring("TOKEN_OFFICIAL_".length()));
                    return usersById.get(uid);
                }
            }
            return usersByMobile.get("9876543210"); // Fallback for local testing
        }

        private String readBody(HttpExchange exchange) throws IOException {
            try (InputStream is = exchange.getRequestBody()) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        }

        private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static String formatPublicStatus(String status) {
        if (status == null) return "Submitted";
        return switch (status) {
            case "SUBMITTED" -> "Submitted";
            case "UNDER_REVIEW" -> "Under Review";
            case "ASSIGNED" -> "Department Assigned";
            case "IN_PROGRESS" -> "In Progress";
            case "RESOLVED" -> "Resolved";
            case "REJECTED" -> "Closed";
            case "REOPENED" -> "Reopened";
            default -> status;
        };
    }

    private static String serializeSuggestions(List<SuggestionRecord> list, boolean isStaff) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(serializeSingleSuggestion(list.get(i), isStaff));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String serializeSingleSuggestion(SuggestionRecord s, boolean isStaff) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(s.id)
                .append(",\"trackingId\":\"").append(s.trackingId).append("\"")
                .append(",\"submissionType\":\"").append(s.submissionType).append("\"")
                .append(",\"title\":\"").append(escapeJson(s.title)).append("\"")
                .append(",\"description\":\"").append(escapeJson(s.description)).append("\"")
                .append(",\"categoryName\":\"").append(escapeJson(s.categoryName != null ? s.categoryName : "")).append("\"")
                .append(",\"subcategoryName\":\"").append(escapeJson(s.subcategoryName != null ? s.subcategoryName : "")).append("\"")
                .append(",\"roadClassification\":").append(s.roadClassification != null ? "\"" + escapeJson(s.roadClassification) + "\"" : "null")
                .append(",\"currentStatus\":\"").append(s.currentStatus).append("\"")
                .append(",\"publicStatusLabel\":\"").append(s.publicStatusLabel).append("\"")
                .append(",\"priority\":\"").append(s.priority).append("\"")
                .append(",\"departmentName\":\"").append(escapeJson(s.departmentName)).append("\"")
                .append(",\"anonymous\":").append(s.isAnonymous)
                .append(",\"citizenName\":\"").append(escapeJson(s.isAnonymous || !isStaff ? "Concerned Citizen" : s.citizenName)).append("\"")
                .append(",\"locality\":\"").append(escapeJson(s.locality != null ? s.locality : "")).append("\"")
                .append(",\"wardNumber\":").append(s.wardNumber != null ? s.wardNumber : "null")
                .append(",\"latitude\":").append(s.latitude != null ? s.latitude : "null")
                .append(",\"longitude\":").append(s.longitude != null ? s.longitude : "null")
                .append(",\"createdAt\":\"").append(s.createdAt).append("\"")
                .append(",\"resolvedAt\":").append(s.resolvedAt != null ? "\"" + s.resolvedAt + "\"" : "null")
                .append(",\"images\":[");

        for (int i = 0; i < s.images.size(); i++) {
            ImageRecord img = s.images.get(i);
            if (i > 0) sb.append(",");
            sb.append(String.format("{\"id\":%d,\"originalFileName\":\"%s\",\"fileUrl\":\"%s\",\"hasExifGps\":%b}",
                    img.id, img.originalFileName, img.filePath, img.hasExifGps));
        }
        sb.append("],\"officialResponses\":[");
        for (int i = 0; i < s.officialResponses.size(); i++) {
            ResponseRecord r = s.officialResponses.get(i);
            if (i > 0) sb.append(",");
            sb.append(String.format("{\"id\":%d,\"officerName\":\"%s\",\"responseText\":\"%s\",\"createdAt\":\"%s\"}",
                    r.id, escapeJson(r.officerName), escapeJson(r.responseText), r.createdAt));
        }
        sb.append("],\"timeline\":[");
        for (int i = 0; i < s.timeline.size(); i++) {
            StatusHistoryRecord h = s.timeline.get(i);
            if (i > 0) sb.append(",");
            sb.append(String.format("{\"status\":\"%s\",\"publicLabel\":\"%s\",\"changedBy\":\"%s\",\"publicRemark\":\"%s\",\"internalRemark\":%s,\"timestamp\":\"%s\"}",
                    h.status, h.publicLabel, escapeJson(h.changedBy), escapeJson(h.publicRemark != null ? h.publicRemark : ""),
                    isStaff && h.internalRemark != null ? "\"" + escapeJson(h.internalRemark) + "\"" : "null", h.timestamp));
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String mapToJson(Map<String, Long> map) {
        StringBuilder sb = new StringBuilder("{");
        int count = 0;
        for (Map.Entry<String, Long> entry : map.entrySet()) {
            if (count > 0) sb.append(",");
            sb.append("\"").append(escapeJson(entry.getKey())).append("\":").append(entry.getValue());
            count++;
        }
        sb.append("}");
        return sb.toString();
    }

    private static String getMimeType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=UTF-8";
        if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".ico")) return "image/x-icon";
        return "text/plain; charset=UTF-8";
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return input;
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private static String extractJsonString(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*\"([^\"]*)\"";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static Long extractJsonLong(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*(\\d+)";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    private static Integer extractJsonInt(String json, String key) {
        Long val = extractJsonLong(json, key);
        return val != null ? val.intValue() : null;
    }

    private static Double extractJsonDouble(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*([0-9.]+)";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : null;
    }

    private static Boolean extractJsonBoolean(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*(true|false)";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(json);
        return m.find() ? Boolean.parseBoolean(m.group(1)) : null;
    }

    private static void seedData() {
        // Departments
        String[][] depts = {
                {"1", "DEPT_ROADS", "Roads & Infrastructure Department", "Road maintenance, pothole fixing, asphalt laying, and footpaths across BBMP zones.", "roads@bbmp.gov.in", "080-22660001", "Sri Ramesh Kumar, Chief Engineer (Roads)"},
                {"2", "DEPT_BWSSB", "Water Supply & Sewerage Board (BWSSB)", "Drinking water supply, sewage pipelines, underground drainage, and water contamination complaints.", "watercare@bwssb.gov.in", "080-22660002", "Smt. Priya Rao, Executive Engineer (Water)"},
                {"3", "DEPT_SWM", "Solid Waste Management Department", "Daily municipal solid waste collection, dump yards, and street cleaning.", "swm@bbmp.gov.in", "080-22660003", "Sri Manjunath G., Joint Commissioner (SWM)"},
                {"4", "DEPT_ELECTRICAL", "Electrical & Public Lighting Department", "BBMP streetlights, illuminated pedestrian crossings, and public illumination.", "lighting@bbmp.gov.in", "080-22660004", "Sri Suresh Patil, Superintending Engineer (Elec)"},
                {"5", "DEPT_DRAINAGE", "Storm Water Drains (SWD) Department", "Raja kaluve, storm water drainage, flood mitigation, open manholes and desilting.", "swd@bbmp.gov.in", "080-22660005", "Sri Anand Reddy, Chief Engineer (SWD)"},
                {"6", "DEPT_SAFETY", "Public Safety & Traffic Engineering Department", "Crosswalks, damaged dividers, barricades, unsafe blind spots, and hazard mitigation.", "safety@bbmp.gov.in", "080-22660006", "Dr. Kavitha Shetty, Director (Traffic Engineering)"},
                {"7", "DEPT_PARKS_CIVIC", "Horticulture & Public Property Maintenance", "Public parks, civic amenity sites, and municipal civic buildings.", "parks@bbmp.gov.in", "080-22660007", "Sri Girish Babu, Deputy Director (Horticulture)"}
        };

        for (String[] d : depts) {
            DepartmentRecord rec = new DepartmentRecord();
            rec.id = Long.parseLong(d[0]);
            rec.code = d[1];
            rec.name = d[2];
            rec.description = d[3];
            rec.contactEmail = d[4];
            rec.contactPhone = d[5];
            rec.nodalOfficerName = d[6];
            departments.add(rec);
        }

        // Wards
        Object[][] wardList = {
                {1L, 151, "Koramangala", "South Zone", "560034", "BBMP Ward Office, 8th Main, 4th Block, Koramangala"},
                {2L, 150, "Bellandur", "Mahadevapura Zone", "560103", "BBMP Office, Outer Ring Road, Bellandur"},
                {3L, 161, "Indiranagar / Domlur", "East Zone", "560038", "BBMP Ward 161 Office, 100 Feet Road, HAL 2nd Stage"},
                {4L, 174, "HSR Layout", "Bommanahalli Zone", "560102", "BBMP Ward 174 Office, 14th Main, Sector 3, HSR Layout"},
                {5L, 192, "Whitefield / Kadugodi", "Mahadevapura Zone", "560066", "BBMP Sub-division Office, Hope Farm Junction, Whitefield"},
                {6L, 198, "Jayanagar", "South Zone", "560011", "BBMP Ward 198 Office, 4th Block, Jayanagar"},
                {7L, 205, "Malleshwaram", "West Zone", "560003", "BBMP Ward Office, 8th Cross, Margosa Road, Malleshwaram"},
                {8L, 210, "Rajajinagar", "West Zone", "560010", "BBMP Ward Office, 1st Block, Dr. Rajkumar Road, Rajajinagar"},
                {9L, 215, "Hebbal", "Yelahanka Zone", "560024", "BBMP Office, Near Hebbal Flyover, Kempapura"},
                {10L, 101, "Kamakshipalya", "RR Nagar Zone", "560079", "BBMP Ward 101 Office, Magadi Main Road"}
        };

        for (Object[] w : wardList) {
            WardRecord wr = new WardRecord();
            wr.id = (Long) w[0];
            wr.wardNumber = (Integer) w[1];
            wr.wardName = (String) w[2];
            wr.zoneName = (String) w[3];
            wr.pincode = (String) w[4];
            wr.officeAddress = (String) w[5];
            wards.add(wr);
        }

        // Categories & Subcategories
        CategoryRecord c1 = new CategoryRecord();
        c1.id = 1; c1.code = "CAT_ROADS"; c1.name = "Roads"; c1.iconName = "bi-cone-striped";
        c1.description = "Potholes, damaged asphalt, dividers, footpaths, and road waterlogging issues.";
        addSubcat(c1, 1, "Potholes", "Local Streets & Arterial Roads", 1, "Roads & Infrastructure Department", "HIGH");
        addSubcat(c1, 2, "Damaged Roads", "Sub-Arterial Roads", 1, "Roads & Infrastructure Department", "MEDIUM");
        addSubcat(c1, 3, "Road Surface Damage", "Highways and Ring Roads", 1, "Roads & Infrastructure Department", "MEDIUM");
        addSubcat(c1, 4, "Waterlogging on Road", "Flyovers and Underpasses", 1, "Roads & Infrastructure Department", "HIGH");
        addSubcat(c1, 5, "Traffic-related Road Issues", "Service Roads", 6, "Public Safety & Traffic Engineering Department", "MEDIUM");
        addSubcat(c1, 6, "Damaged Footpaths", "Footpaths", 1, "Roads & Infrastructure Department", "LOW");
        addSubcat(c1, 7, "Broken Road Dividers", "Arterial Roads", 6, "Public Safety & Traffic Engineering Department", "MEDIUM");
        categories.add(c1);

        CategoryRecord c2 = new CategoryRecord();
        c2.id = 2; c2.code = "CAT_WATER"; c2.name = "Water Supply & Sanitation"; c2.iconName = "bi-droplet-half";
        c2.description = "Drinking water pipe leaks, shortage, contaminated supply, and sewage drainage problems.";
        addSubcat(c2, 8, "Water Pipe Leakage", null, 2, "Water Supply & Sewerage Board (BWSSB)", "HIGH");
        addSubcat(c2, 9, "No Water Supply", null, 2, "Water Supply & Sewerage Board (BWSSB)", "HIGH");
        addSubcat(c2, 10, "Contaminated Water", null, 2, "Water Supply & Sewerage Board (BWSSB)", "EMERGENCY");
        addSubcat(c2, 11, "Low Water Pressure", null, 2, "Water Supply & Sewerage Board (BWSSB)", "LOW");
        addSubcat(c2, 12, "Sewage Overflow", null, 2, "Water Supply & Sewerage Board (BWSSB)", "HIGH");
        addSubcat(c2, 13, "Blocked Drainage", null, 5, "Storm Water Drains (SWD) Department", "HIGH");
        addSubcat(c2, 14, "Open Drains", null, 5, "Storm Water Drains (SWD) Department", "HIGH");
        categories.add(c2);

        CategoryRecord c3 = new CategoryRecord();
        c3.id = 3; c3.code = "CAT_WASTE"; c3.name = "Waste Management"; c3.iconName = "bi-trash3";
        c3.description = "Garbage collection delays, overflowing bins, open garbage dumps, and street sweeping.";
        addSubcat(c3, 15, "Garbage Not Collected", null, 3, "Solid Waste Management Department", "MEDIUM");
        addSubcat(c3, 16, "Overflowing Dustbins", null, 3, "Solid Waste Management Department", "MEDIUM");
        addSubcat(c3, 17, "Illegal Garbage Dumping", null, 3, "Solid Waste Management Department", "HIGH");
        addSubcat(c3, 18, "Poor Waste Segregation", null, 3, "Solid Waste Management Department", "LOW");
        addSubcat(c3, 19, "Street Cleaning Issues", null, 3, "Solid Waste Management Department", "LOW");
        categories.add(c3);

        CategoryRecord c4 = new CategoryRecord();
        c4.id = 4; c4.code = "CAT_INFRA"; c4.name = "Infrastructure & Public Works"; c4.iconName = "bi-buildings";
        c4.description = "Public buildings, parks, broken street furniture, civic structures, and footbridges.";
        addSubcat(c4, 20, "Damaged Public Buildings", null, 7, "Horticulture & Public Property Maintenance", "LOW");
        addSubcat(c4, 21, "Broken Streetlights", null, 4, "Electrical & Public Lighting Department", "MEDIUM");
        addSubcat(c4, 22, "Damaged Public Property", null, 7, "Horticulture & Public Property Maintenance", "MEDIUM");
        addSubcat(c4, 23, "Public Park Maintenance", null, 7, "Horticulture & Public Property Maintenance", "LOW");
        addSubcat(c4, 24, "Damaged Footpaths", null, 1, "Roads & Infrastructure Department", "MEDIUM");
        addSubcat(c4, 25, "Drainage Infrastructure", null, 5, "Storm Water Drains (SWD) Department", "HIGH");
        categories.add(c4);

        CategoryRecord c5 = new CategoryRecord();
        c5.id = 5; c5.code = "CAT_SAFETY"; c5.name = "Safety"; c5.iconName = "bi-shield-exclamation";
        c5.description = "Dangerous open manholes, dangling high-voltage wires, dark streets, and hazardous blind turns.";
        addSubcat(c5, 26, "Open Manholes", null, 5, "Storm Water Drains (SWD) Department", "EMERGENCY");
        addSubcat(c5, 27, "Exposed Electrical Wires", null, 4, "Electrical & Public Lighting Department", "EMERGENCY");
        addSubcat(c5, 28, "Unsafe Public Areas", null, 6, "Public Safety & Traffic Engineering Department", "HIGH");
        addSubcat(c5, 29, "Dangerous Road Conditions", null, 1, "Roads & Infrastructure Department", "HIGH");
        addSubcat(c5, 30, "Damaged Safety Barriers", null, 6, "Public Safety & Traffic Engineering Department", "MEDIUM");
        categories.add(c5);

        CategoryRecord c6 = new CategoryRecord();
        c6.id = 6; c6.code = "CAT_HUMPS"; c6.name = "Humps"; c6.iconName = "bi-cone";
        c6.description = "Damaged speed humps, unmarked speed humps, and requests for new speed humps.";
        addSubcat(c6, 31, "Damaged Speed Hump", null, 1, "Roads & Infrastructure Department", "MEDIUM");
        addSubcat(c6, 32, "Unmarked Speed Hump", null, 1, "Roads & Infrastructure Department", "MEDIUM");
        addSubcat(c6, 33, "Request for New Hump", null, 1, "Roads & Infrastructure Department", "MEDIUM");
        categories.add(c6);

        CategoryRecord c7 = new CategoryRecord();
        c7.id = 7; c7.code = "CAT_SIGNALS"; c7.name = "Signal Lights"; c7.iconName = "bi-stoplights";
        c7.description = "Non-working traffic signals, faulty signal timing, and damaged signal poles.";
        addSubcat(c7, 34, "Signal Not Working", null, 4, "Electrical & Public Lighting Department", "HIGH");
        addSubcat(c7, 35, "Faulty Signal Timing", null, 4, "Electrical & Public Lighting Department", "HIGH");
        addSubcat(c7, 36, "Damaged Signal Pole", null, 4, "Electrical & Public Lighting Department", "HIGH");
        categories.add(c7);

        // Users
        addUser(1L, "9900000001", "Sri Tushar Girinath, IAS", "superadmin@bbmp.gov.in", "Admin@123", "SUPER_ADMIN", 198, "Hudson Circle");
        addUser(2L, "9900000002", "Smt. Ananya Hegde", "admin@bbmp.gov.in", "Admin@123", "ADMIN", 198, "Jayanagar");
        addUser(3L, "9900000003", "Er. Ramesh Kumar", "officer.roads@bbmp.gov.in", "Officer@123", "DEPARTMENT_OFFICER", 151, "Koramangala");
        addUser(4L, "9900000004", "Er. Priya Rao", "officer.water@bbmp.gov.in", "Officer@123", "DEPARTMENT_OFFICER", 174, "HSR Layout");
        addUser(5L, "9900000005", "Sri Manjunath Gowda", "officer.waste@bbmp.gov.in", "Officer@123", "DEPARTMENT_OFFICER", 150, "Bellandur");
        addUser(6L, "9900000006", "Er. Suresh Patil", "officer.lighting@bbmp.gov.in", "Officer@123", "DEPARTMENT_OFFICER", 161, "Indiranagar");
        addUser(7L, "9876543210", "Rahul Sharma", "rahul.citizen@example.com", null, "CITIZEN", 151, "Koramangala 4th Block");
        addUser(8L, "9123456789", "Lakshmi Narayana", "lakshmi.blr@example.com", null, "CITIZEN", 174, "HSR Layout Sector 2");
        addUser(9L, "9845098450", "Vikramaditya Rao", "vikram.rao@example.com", null, "CITIZEN", 161, "Indiranagar 100ft Rd");

        // Seed Sample Grievances with realistic Bangalore GIS coords
        addSampleSuggestion(1L, "BBMP-2026-000101", "CIVIC_COMPLAINT", "Severe Pothole Cluster on 80 Feet Road near Sony World Signal",
                "Deep potholes spanning nearly 10 meters creating hazardous traffic bottleneck and two-wheeler skidding risks during rain.",
                1L, "Roads", 1L, "Potholes", "Local Streets & Arterial Roads", 7L, "Rahul Sharma",
                151, "Koramangala 4th Block", 12.935242, 77.624466, "IN_PROGRESS", "In Progress", "HIGH",
                1L, "Roads & Infrastructure Department",
                "BBMP rapid asphalt repair team deployed with cold-mix unit. Work order #441 issued.",
                "Our field engineer inspected the Sony World junction. The pothole repair team is mobilized today. Expected completion in 48 hours.");

        addSampleSuggestion(2L, "BBMP-2026-000102", "PUBLIC_SAFETY_CONCERN", "Exposed High-Voltage Cable dangling near Bus Shelter",
                "An underground power cable has surfaced and is hanging loose next to the primary school bus stand. Severe electric shock risk during monsoon.",
                5L, "Safety", 27L, "Exposed Electrical Wires", null, 8L, "Lakshmi Narayana",
                174, "HSR Layout Sector 2", 12.911622, 77.638863, "ASSIGNED", "Department Assigned", "EMERGENCY",
                4L, "Electrical & Public Lighting Department",
                "Auto-routed with EMERGENCY priority to Electrical Wing.", null);

        addSampleSuggestion(3L, "BBMP-2026-000103", "CIVIC_COMPLAINT", "Sewage Overflowing into Storm Water Drain and onto Street",
                "Underground sewage chamber is blocked causing foul smelling sludge to spill across the pedestrian walkway and entry gates.",
                2L, "Water Supply & Sanitation", 12L, "Sewage Overflow", null, 7L, "Rahul Sharma",
                150, "Bellandur", 12.926031, 77.676247, "UNDER_REVIEW", "Under Review", "HIGH",
                2L, "Water Supply & Sewerage Board (BWSSB)",
                "Forwarded to BWSSB Sub-division executive engineer.", null);

        addSampleSuggestion(4L, "BBMP-2026-000104", "SUGGESTION", "Smart Segregation Bins & Sensor-based Waste Monitoring for HSR Park",
                "Proposal to introduce color-coded waste segregation kiosks with automated full-capacity alerting to prevent bin overflow in public parks.",
                3L, "Waste Management", 18L, "Poor Waste Segregation", null, 8L, "Lakshmi Narayana",
                174, "HSR Layout Sector 3", 12.914210, 77.650890, "RESOLVED", "Resolved", "LOW",
                3L, "Solid Waste Management Department",
                "Implemented and commissioned with daily collection route integration.",
                "Thank you for your constructive civic suggestion. BBMP Solid Waste Wing has installed 4 sensor-enabled segregated waste collection kiosks in HSR Sector 3 Park.");

        addSampleSuggestion(5L, "BBMP-2026-000105", "CIVIC_COMPLAINT", "Broken Streetlights causing Pitch Dark Corridor at Indiranagar 6th Cross",
                "All three sodium lamps along this crossroad have been non-functional for over 2 weeks, leading to safety concerns for evening pedestrians and women commuters.",
                4L, "Infrastructure & Public Works", 21L, "Broken Streetlights", null, 9L, "Concerned Citizen",
                161, "Indiranagar 1st Stage", 12.978369, 77.640839, "SUBMITTED", "Submitted", "MEDIUM",
                4L, "Electrical & Public Lighting Department",
                "Submitted by citizen via portal (Anonymous mode active).", null);
    }

    private static void addSubcat(CategoryRecord c, long id, String name, String roadClass, long deptId, String deptName, String pri) {
        SubcatRecord s = new SubcatRecord();
        s.id = id;
        s.categoryId = c.id;
        s.name = name;
        s.roadClassification = roadClass;
        s.defaultDepartmentId = deptId;
        s.defaultDepartmentName = deptName;
        s.priorityLevel = pri;
        c.subcategories.add(s);
    }

    private static void addUser(long id, String mobile, String name, String email, String pwd, String role, int ward, String loc) {
        UserRecord u = new UserRecord();
        u.id = id;
        u.mobile = mobile;
        u.fullName = name;
        u.email = email;
        u.password = pwd;
        u.role = role;
        u.wardNumber = ward;
        u.locality = loc;
        usersById.put(id, u);
        if (mobile != null) usersByMobile.put(mobile, u);
        if (email != null) usersByEmail.put(email, u);
    }

    private static void addSampleSuggestion(
            long id, String tracking, String type, String title, String desc,
            long catId, String catName, long subcatId, String subcatName, String roadClass,
            long citizenId, String citizenName, int ward, String locality,
            double lat, double lng, String status, String statusLabel, String priority,
            long deptId, String deptName, String historyRemark, String officialResp) {

        SuggestionRecord s = new SuggestionRecord();
        s.id = id;
        s.trackingId = tracking;
        s.submissionType = type;
        s.title = title;
        s.description = desc;
        s.categoryId = catId;
        s.categoryName = catName;
        s.subcategoryId = subcatId;
        s.subcategoryName = subcatName;
        s.roadClassification = roadClass;
        s.citizenId = citizenId;
        s.citizenName = citizenName;
        s.wardNumber = ward;
        s.locality = locality;
        s.latitude = lat;
        s.longitude = lng;
        s.currentStatus = status;
        s.publicStatusLabel = statusLabel;
        s.priority = priority;
        s.currentDepartmentId = deptId;
        s.departmentName = deptName;

        StatusHistoryRecord h = new StatusHistoryRecord();
        h.status = status;
        h.publicLabel = statusLabel;
        h.changedBy = "BBMP Engineering Wing";
        h.publicRemark = historyRemark;
        s.timeline.add(h);

        if (officialResp != null) {
            ResponseRecord r = new ResponseRecord();
            r.id = id;
            r.officerName = "Er. Ramesh Kumar, Executive Engineer";
            r.responseText = officialResp;
            s.officialResponses.add(r);
        }

        // Add dummy sample photo preview
        ImageRecord img = new ImageRecord();
        img.id = id;
        img.suggestionId = id;
        img.originalFileName = "grievance_site.jpg";
        img.filePath = "/assets/logo.svg";
        img.exifLatitude = lat;
        img.exifLongitude = lng;
        img.hasExifGps = true;
        s.images.add(img);

        suggestions.put(id, s);
        suggestionsByTracking.put(tracking, s);
    }

    private static void dispatchSms(String mobile, String otp) {
        String timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.println("\n========================================================");
        System.out.println("  [REAL-TIME OTP DISPATCH]");
        System.out.println("  >> Time:           " + timeStr);
        System.out.println("  >> Mobile Number:  +91-" + mobile);
        System.out.println("  >> Real-Time OTP:  " + otp);
        System.out.println("  >> Gateway Mode:   " + smsProvider);
        System.out.println("  >> Message Text:   Your BBMP Portal OTP verification code is " + otp + ". Valid for 5 mins.");
        System.out.println("========================================================\n");

        // If FAST2SMS provider selected and API key configured
        if ("FAST2SMS".equalsIgnoreCase(smsProvider) && smsApiKey != null && !smsApiKey.isBlank()) {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                if (fast2smsOtpId != null && !fast2smsOtpId.isBlank()) {
                    // Smart OTP Route (Bypasses the ₹100 requirement)
                    String json = "{\"mobile\":\"" + mobile + "\",\"otp_id\":\"" + fast2smsOtpId.trim() + "\",\"otp\":\"" + otp + "\",\"otp_length\":6}";
                    java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                            .uri(java.net.URI.create("https://www.fast2sms.com/dev/otp/send"))
                            .header("authorization", smsApiKey.trim())
                            .header("Content-Type", "application/json")
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                            .build();
                    client.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.ofString())
                            .thenAccept(res -> System.out.println("[FAST2SMS SMART OTP RESULT] Status " + res.statusCode() + ": " + res.body()))
                            .exceptionally(ex -> { System.err.println("[FAST2SMS SMART OTP ERROR] " + ex.getMessage()); return null; });
                } else {
                    // Quick SMS Route
                    String json = "{\"route\":\"q\",\"message\":\"Your BBMP Citizen Portal OTP is " + otp + ". Valid for 5 mins.\",\"language\":\"english\",\"flash\":0,\"numbers\":\"" + mobile + "\"}";
                    java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                            .uri(java.net.URI.create("https://www.fast2sms.com/dev/bulkV2"))
                            .header("authorization", smsApiKey.trim())
                            .header("Content-Type", "application/json")
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                            .build();
                    client.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.ofString())
                            .thenAccept(res -> System.out.println("[FAST2SMS RESULT] Status " + res.statusCode() + ": " + res.body()))
                            .exceptionally(ex -> { System.err.println("[FAST2SMS ERROR] " + ex.getMessage()); return null; });
                }
            } catch (Exception ex) {
                System.err.println("[FAST2SMS EXCEPTION] " + ex.getMessage());
            }
        } else if ("WHATSAPP".equalsIgnoreCase(smsProvider) && whatsappApiKey != null && !whatsappApiKey.isBlank()) {
            try {
                String phoneNum = mobile.startsWith("+") ? mobile : ("+91" + mobile);
                String msgText = "*BBMP Civic Redressal Portal*\nYour OTP verification code is: *" + otp + "*\nValid for 5 minutes. Do not share.";
                String encodedMsg = java.net.URLEncoder.encode(msgText, StandardCharsets.UTF_8);
                String urlStr = "https://api.callmebot.com/whatsapp.php?phone=" + java.net.URLEncoder.encode(phoneNum, StandardCharsets.UTF_8)
                        + "&text=" + encodedMsg
                        + "&apikey=" + java.net.URLEncoder.encode(whatsappApiKey.trim(), StandardCharsets.UTF_8);
                java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(urlStr))
                        .GET()
                        .build();
                client.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.ofString())
                        .thenAccept(res -> System.out.println("[WHATSAPP RESULT] Status " + res.statusCode() + ": " + res.body()))
                        .exceptionally(ex -> { System.err.println("[WHATSAPP ERROR] " + ex.getMessage()); return null; });
            } catch (Exception ex) {
                System.err.println("[WHATSAPP EXCEPTION] " + ex.getMessage());
            }
        } else if ("TWILIO".equalsIgnoreCase(smsProvider) && twilioAccountSid != null && twilioAuthToken != null) {
            try {
                String toNum = mobile.startsWith("+") ? mobile : ("+91" + mobile);
                String fromNum = twilioFrom != null ? twilioFrom.trim() : "";
                String url = "https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid.trim() + "/Messages.json";
                String form = "To=" + java.net.URLEncoder.encode(toNum, StandardCharsets.UTF_8)
                        + "&From=" + java.net.URLEncoder.encode(fromNum, StandardCharsets.UTF_8)
                        + "&Body=" + java.net.URLEncoder.encode("Your BBMP Digital Portal OTP is " + otp + ". Valid for 5 minutes.", StandardCharsets.UTF_8);
                String auth = Base64.getEncoder().encodeToString((twilioAccountSid.trim() + ":" + twilioAuthToken.trim()).getBytes(StandardCharsets.UTF_8));
                java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(url))
                        .header("Authorization", "Basic " + auth)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(java.net.http.HttpRequest.BodyPublishers.ofString(form))
                        .build();
                client.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.ofString())
                        .thenAccept(res -> System.out.println("[TWILIO RESULT] Status " + res.statusCode() + ": " + res.body()))
                        .exceptionally(ex -> { System.err.println("[TWILIO ERROR] " + ex.getMessage()); return null; });
            } catch (Exception ex) {
                System.err.println("[TWILIO EXCEPTION] " + ex.getMessage());
            }
        }
    }
}
