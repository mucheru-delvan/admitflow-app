package com.admitflow.backend.application;

import static com.admitflow.backend.application.ApplicationDtos.*;

import com.admitflow.backend.course.CourseRepository;
import com.admitflow.backend.institution.Institution;
import com.admitflow.backend.institution.InstitutionRepository;
import com.admitflow.backend.staff.StaffPrincipal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    // No 0/O or 1/I so a parent typing on a phone does not mix them up.
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 10;

    private final SecureRandom random = new SecureRandom();
    private final ApplicationRepository applications;
    private final ApplicationDocumentRepository documents;
    private final InstitutionRepository institutions;
    private final CourseRepository courses;

    public ApplicationService(ApplicationRepository applications, ApplicationDocumentRepository documents,
                              InstitutionRepository institutions, CourseRepository courses) {
        this.applications = applications;
        this.documents = documents;
        this.institutions = institutions;
        this.courses = courses;
    }

    @Transactional
    public SubmitResponse submit(SubmitRequest request) {
        Institution institution = institutions.findByCode(request.institutionCode().trim())
                .orElseThrow(ApplicationService::notFound);
        courses.findByIdAndInstitutionId(request.courseId(), institution.getId())
                .orElseThrow(ApplicationService::notFound);

        String code = newAccessCode();
        String source = request.enquirySource() == null || request.enquirySource().isBlank()
                ? null : request.enquirySource().trim();
        Application saved = applications.save(new Application(
                institution.getId(), request.courseId(), request.fullName().trim(),
                request.dateOfBirth(), request.parentMobile(), source, sha256(code)));
        return new SubmitResponse(saved.getId(), code, saved.getStatus());
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummary> list(StaffPrincipal staff) {
        return applications.findByInstitutionIdOrderByCreatedAtDesc(staff.getInstitutionId()).stream()
                .map(a -> new ApplicationSummary(a.getId(), a.getFullName(), a.getCourseId(),
                        a.getStatus(), a.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationView view(UUID id, StaffPrincipal staff, String accessCode) {
        Application app = load(id, staff, accessCode);
        List<DocumentView> docs = documents.findByApplicationIdOrderByUploadedAt(app.getId()).stream()
                .map(ApplicationService::metaToView)
                .toList();
        return new ApplicationView(app.getId(), app.getStatus(), app.getCourseId(), app.getFullName(),
                app.getCreatedAt(), docs);
    }

    @Transactional
    public DocumentView upload(UUID id, String docType, MultipartFile file,
                               StaffPrincipal staff, String accessCode) {
        Application app = load(id, staff, accessCode);

        String type = docType == null ? "" : docType.trim();
        if (type.isEmpty() || type.length() > 50) {
            throw badRequest("docType is required (up to 50 characters)");
        }
        if (file == null || file.isEmpty()) {
            throw badRequest("A file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(413), "FILE_TOO_LARGE");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw badRequest("The file could not be read");
        }
        // Decide the type from the file's own bytes, never from the name or the client's header.
        String contentType = detectContentType(bytes);
        if (contentType == null) {
            throw badRequest("Only PDF, JPEG and PNG files are accepted");
        }
        ApplicationDocument doc = new ApplicationDocument(app.getId(), app.getInstitutionId(), type,
                cleanFileName(file.getOriginalFilename()), contentType, bytes.length, bytes);
        return entityToView(documents.save(doc));
    }

    @Transactional(readOnly = true)
    public ApplicationDocument content(UUID id, UUID docId, StaffPrincipal staff, String accessCode) {
        Application app = load(id, staff, accessCode);
        return documents.findByIdAndApplicationIdAndInstitutionId(docId, app.getId(), app.getInstitutionId())
                .orElseThrow(ApplicationService::notFound);
    }

    @Transactional
    public DocumentView review(UUID id, UUID docId, StaffPrincipal staff, ReviewRequest request) {
        Application app = applications.findByIdAndInstitutionId(id, staff.getInstitutionId())
                .orElseThrow(ApplicationService::notFound);
        ApplicationDocument doc = documents
                .findByIdAndApplicationIdAndInstitutionId(docId, app.getId(), app.getInstitutionId())
                .orElseThrow(ApplicationService::notFound);

        String decision = normaliseDecision(request.decision());
        String reason = request.reason() == null ? "" : request.reason().trim();
        if ("REJECTED".equals(decision) && reason.isEmpty()) {
            throw badRequest("A reason is required when rejecting a document");
        }
        doc.review(decision, "REJECTED".equals(decision) ? reason : null, staff.getStaffId());
        return entityToView(documents.save(doc));
    }

    // ------------------------------------------------------------ access rules

    /** Staff see only their own institution's applications; an applicant needs the access code. */
    private Application load(UUID id, StaffPrincipal staff, String accessCode) {
        if (staff != null) {
            return applications.findByIdAndInstitutionId(id, staff.getInstitutionId())
                    .orElseThrow(ApplicationService::notFound);
        }
        if (accessCode == null || accessCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
        }
        Application app = applications.findById(id).orElseThrow(ApplicationService::notFound);
        String presented = sha256(accessCode.trim().toUpperCase(Locale.ROOT));
        boolean same = MessageDigest.isEqual(
                presented.getBytes(StandardCharsets.UTF_8),
                app.getAccessCodeHash().getBytes(StandardCharsets.UTF_8));
        if (!same) {
            throw notFound();
        }
        return app;
    }

    // ------------------------------------------------------------ helpers

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "NOT_FOUND");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private String newAccessCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normaliseDecision(String raw) {
        String d = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        return switch (d) {
            case "VERIFIED", "VERIFY", "APPROVED", "APPROVE" -> "VERIFIED";
            case "REJECTED", "REJECT" -> "REJECTED";
            default -> throw badRequest("decision must be VERIFIED or REJECTED");
        };
    }

    private static String detectContentType(byte[] b) {
        if (startsWith(b, new byte[] {'%', 'P', 'D', 'F', '-'})) {
            return "application/pdf";
        }
        if (startsWith(b, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        if (startsWith(b, new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) {
            return "image/png";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    /** Keep only the base name; the name is a label and is never used as a path. */
    private static String cleanFileName(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) {
            name = "document";
        }
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    private static DocumentView metaToView(DocumentMeta m) {
        return new DocumentView(m.getId(), m.getDocType(), m.getFileName(), m.getContentType(),
                m.getSizeBytes(), m.getStatus(), m.getRejectionReason(), m.getUploadedAt());
    }

    private static DocumentView entityToView(ApplicationDocument d) {
        return new DocumentView(d.getId(), d.getDocType(), d.getFileName(), d.getContentType(),
                d.getSizeBytes(), d.getStatus(), d.getRejectionReason(), d.getUploadedAt());
    }
}
