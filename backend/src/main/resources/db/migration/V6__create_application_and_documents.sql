-- V6: applicant form, uploaded documents with staff review, and staff roles aligned to BRD section 6.

-- 1. Staff roles: BRD section 6 lists Administrator, Counsellor, Academic, Accounts, Director.
--    (Parent is not a staff role.) V5 allowed ACADEMIC_HEAD / ACADEMIC_STAFF, which the BRD does not use.
UPDATE staff SET role = 'ACADEMIC' WHERE role IN ('ACADEMIC_HEAD', 'ACADEMIC_STAFF');
ALTER TABLE staff DROP CONSTRAINT staff_role_check;
ALTER TABLE staff ADD CONSTRAINT staff_role_check
    CHECK (role IN ('ADMINISTRATOR', 'COUNSELLOR', 'ACADEMIC', 'ACCOUNTS', 'DIRECTOR'));

-- 2. Application: fields come from BRD R3 (student, parent mobile, course of interest, source).
--    The BRD gives no longer field list; more columns can be added before this migration is merged.
CREATE TABLE application (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id   UUID         NOT NULL REFERENCES institution (id),
    course_id        UUID         NOT NULL REFERENCES course (id),
    full_name        VARCHAR(150) NOT NULL,
    date_of_birth    DATE         NOT NULL,
    parent_mobile    VARCHAR(20)  NOT NULL,
    enquiry_source   VARCHAR(50),
    status           VARCHAR(20)  NOT NULL DEFAULT 'SUBMITTED',
    access_code_hash VARCHAR(64)  NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_application_institution ON application (institution_id);

-- 3. Documents: file kept in the database (Render's disk is wiped on deploy), 5 MB limit.
--    doc_type is a free label because the BRD does not define required documents.
CREATE TABLE application_document (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id   UUID         NOT NULL REFERENCES application (id),
    institution_id   UUID         NOT NULL REFERENCES institution (id),
    doc_type         VARCHAR(50)  NOT NULL,
    file_name        VARCHAR(255) NOT NULL,
    content_type     VARCHAR(100) NOT NULL
        CHECK (content_type IN ('application/pdf', 'image/jpeg', 'image/png')),
    size_bytes       INTEGER      NOT NULL CHECK (size_bytes > 0 AND size_bytes <= 5242880),
    content          BYTEA        NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    rejection_reason TEXT,
    reviewed_by      UUID REFERENCES staff (id),
    reviewed_at      TIMESTAMPTZ,
    uploaded_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT rejection_needs_reason
        CHECK (status <> 'REJECTED' OR length(btrim(coalesce(rejection_reason, ''))) > 0)
);

CREATE INDEX idx_document_application ON application_document (application_id);
CREATE INDEX idx_document_institution ON application_document (institution_id);
