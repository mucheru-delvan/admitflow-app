package com.admitflow.backend.application;

import static com.admitflow.backend.application.ApplicationDtos.*;

import com.admitflow.backend.staff.StaffPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** The addresses below are fixed by BRD annexure A.3 (list, upload and content are our additions). */
@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationFormController {

    private static final String ACCESS_CODE_HEADER = "X-Access-Code";

    private final ApplicationService service;

    public ApplicationFormController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubmitResponse submit(@Valid @RequestBody SubmitRequest request) {
        return service.submit(request);
    }

    /** Staff only: the applications of the caller's own institution. */
    @GetMapping
    public List<ApplicationSummary> list(@AuthenticationPrincipal StaffPrincipal staff) {
        return service.list(staff);
    }

    @GetMapping("/{id}")
    public ApplicationView get(@PathVariable UUID id,
                               @AuthenticationPrincipal StaffPrincipal staff,
                               @RequestHeader(name = ACCESS_CODE_HEADER, required = false) String accessCode) {
        return service.view(id, staff, accessCode);
    }

    @PostMapping(path = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentView upload(@PathVariable UUID id,
                               @RequestParam("docType") String docType,
                               @RequestParam("file") MultipartFile file,
                               @AuthenticationPrincipal StaffPrincipal staff,
                               @RequestHeader(name = ACCESS_CODE_HEADER, required = false) String accessCode) {
        return service.upload(id, docType, file, staff, accessCode);
    }

    @GetMapping("/{id}/documents/{docId}/content")
    public ResponseEntity<byte[]> content(@PathVariable UUID id, @PathVariable UUID docId,
                                          @AuthenticationPrincipal StaffPrincipal staff,
                                          @RequestHeader(name = ACCESS_CODE_HEADER, required = false) String accessCode) {
        ApplicationDocument doc = service.content(id, docId, staff, accessCode);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(doc.getContent());
    }

    @PostMapping("/{id}/documents/{docId}/verify")
    public DocumentView verify(@PathVariable UUID id, @PathVariable UUID docId,
                               @Valid @RequestBody ReviewRequest request,
                               @AuthenticationPrincipal StaffPrincipal staff) {
        return service.review(id, docId, staff, request);
    }
}
