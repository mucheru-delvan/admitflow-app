CREATE TABLE staff (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id UUID         NOT NULL REFERENCES institution (id),
    full_name      VARCHAR(150) NOT NULL,
    email          VARCHAR(200) NOT NULL UNIQUE,
    password_hash  VARCHAR(100) NOT NULL,
    role           VARCHAR(30)  NOT NULL
        CHECK (role IN ('DIRECTOR', 'ACADEMIC_HEAD', 'ACADEMIC_STAFF', 'COUNSELLOR')),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_staff_institution ON staff (institution_id);
