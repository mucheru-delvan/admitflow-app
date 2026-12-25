CREATE TABLE IF NOT EXISTS enrolment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id UUID NOT NULL,
    student_id UUID NOT NULL,
    course_id UUID NOT NULL,
    centre_id UUID NOT NULL,
    batch_id UUID,
    session_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'APPLIED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_enrolment_institution_student_session
        UNIQUE (institution_id, student_id, session_id)
);
