package com.admitflow.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.backend.course.Course;
import com.admitflow.backend.course.CourseRepository;
import com.admitflow.backend.institution.Institution;
import com.admitflow.backend.institution.InstitutionRepository;
import com.admitflow.backend.staff.Staff;
import com.admitflow.backend.staff.StaffRepository;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApplicationDocumentsIntegrationTest {

    private static final String PASSWORD = "test-password";
    private static final String CODE_HEADER = "X-Access-Code";

    @Autowired MockMvc mvc;
    @Autowired InstitutionRepository institutions;
    @Autowired CourseRepository courses;
    @Autowired StaffRepository staffRepository;
    @Autowired PasswordEncoder encoder;

    Institution institutionA;
    Course courseA;
    String counsellorA;
    String accountsA;
    String counsellorB;

    record Submitted(UUID id, String code) {}

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        institutionA = institutions.save(new Institution("A-" + suffix, "Institution A"));
        Institution institutionB = institutions.save(new Institution("B-" + suffix, "Institution B"));
        courseA = courses.save(new Course(institutionA.getId(), "Course A"));
        counsellorA = staff(institutionA, "COUNSELLOR", "ca-" + suffix);
        accountsA = staff(institutionA, "ACCOUNTS", "aa-" + suffix);
        counsellorB = staff(institutionB, "COUNSELLOR", "cb-" + suffix);
    }

    private String staff(Institution institution, String role, String local) {
        String email = local + "@test.invalid";
        staffRepository.save(new Staff(institution.getId(), "Test Staff", email, encoder.encode(PASSWORD), role));
        return email;
    }

    private String applicationJson(String institutionCode, String mobile) {
        return """
                {"institutionCode":"%s","courseId":"%s","fullName":"Test Applicant One",
                 "dateOfBirth":"2008-05-17","parentMobile":"%s","enquirySource":"WALK_IN"}
                """.formatted(institutionCode, courseA.getId(), mobile);
    }

    private Submitted submit() throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson(institutionA.getCode(), "9876543210")))
                .andExpect(status().isCreated())
                .andReturn();
        String json = result.getResponse().getContentAsString();
        return new Submitted(UUID.fromString(JsonPath.read(json, "$.id")), JsonPath.read(json, "$.accessCode"));
    }

    private MockMultipartFile pdf() {
        return new MockMultipartFile("file", "marksheet.pdf", "application/pdf",
                "%PDF-1.4 test document".getBytes(StandardCharsets.US_ASCII));
    }

    private UUID uploadPdf(Submitted s) throws Exception {
        MvcResult result = mvc.perform(multipart("/api/v1/applications/{id}/documents", s.id())
                        .file(pdf()).param("docType", "MARKSHEET").header(CODE_HEADER, s.code()))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
    }

    @Test
    void submitReturnsIdAndAccessCode() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson(institutionA.getCode(), "9876543210")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.accessCode").isNotEmpty())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void submitToUnknownInstitutionReturnsNotFound() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson("NO-SUCH-CODE", "9876543210")))
                .andExpect(status().isNotFound());
    }

    @Test
    void submitWithInvalidMobileIsRefused() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson(institutionA.getCode(), "12345")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void applicantUploadsDocumentAndSeesItPending() throws Exception {
        Submitted s = submit();
        uploadPdf(s);
        mvc.perform(get("/api/v1/applications/{id}", s.id()).header(CODE_HEADER, s.code()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents.length()").value(1))
                .andExpect(jsonPath("$.documents[0].docType").value("MARKSHEET"))
                .andExpect(jsonPath("$.documents[0].status").value("PENDING"));
    }

    @Test
    void uploadOfSomethingThatIsNotPdfOrImageIsRefused() throws Exception {
        Submitted s = submit();
        MockMultipartFile text = new MockMultipartFile("file", "notes.pdf", "application/pdf",
                "just some text".getBytes(StandardCharsets.US_ASCII));
        mvc.perform(multipart("/api/v1/applications/{id}/documents", s.id())
                        .file(text).param("docType", "MARKSHEET").header(CODE_HEADER, s.code()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadWithoutLoginOrCodeIsRejected() throws Exception {
        Submitted s = submit();
        mvc.perform(multipart("/api/v1/applications/{id}/documents", s.id())
                        .file(pdf()).param("docType", "MARKSHEET"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongAccessCodeReturnsNotFound() throws Exception {
        Submitted s = submit();
        mvc.perform(get("/api/v1/applications/{id}", s.id()).header(CODE_HEADER, "WRONGCODE1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffVerifiesDocumentAndApplicantSeesVerified() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(counsellorA, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"));
        mvc.perform(get("/api/v1/applications/{id}", s.id()).header(CODE_HEADER, s.code()))
                .andExpect(jsonPath("$.documents[0].status").value("VERIFIED"));
    }

    @Test
    void rejectionWithoutReasonIsRefused() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(counsellorA, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"REJECTED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(counsellorA, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"REJECTED\",\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectionWithReasonIsShownToApplicant() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(counsellorA, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\",\"reason\":\"Page is blurred, please upload again\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(get("/api/v1/applications/{id}", s.id()).header(CODE_HEADER, s.code()))
                .andExpect(jsonPath("$.documents[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.documents[0].rejectionReason").value("Page is blurred, please upload again"));
    }

    @Test
    void staffOfAnotherInstitutionGetsNotFound() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(get("/api/v1/applications/{id}", s.id()).with(httpBasic(counsellorB, PASSWORD)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(counsellorB, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void roleWithoutReviewRightIsForbidden() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .with(httpBasic(accountsA, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void verifyWithoutLoginIsUnauthorized() throws Exception {
        Submitted s = submit();
        UUID docId = uploadPdf(s);
        mvc.perform(post("/api/v1/applications/{id}/documents/{docId}/verify", s.id(), docId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
                .andExpect(status().isUnauthorized());
    }
}
