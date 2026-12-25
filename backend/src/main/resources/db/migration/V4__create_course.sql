CREATE TABLE course (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id UUID         NOT NULL REFERENCES institution (id),
    name           VARCHAR(100) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (institution_id, name)
);
