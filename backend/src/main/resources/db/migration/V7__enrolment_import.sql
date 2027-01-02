CREATE TABLE imported_enrolment (
  institution_id UUID NOT NULL REFERENCES institution(id),
  enrol_no TEXT NOT NULL,
  student_name TEXT NOT NULL, gender TEXT, dob DATE NOT NULL, course TEXT NOT NULL, board TEXT,
  asat_score TEXT, scholarship TEXT, course_fee TEXT, fee_plan TEXT, fee_paid TEXT, batch TEXT,
  status TEXT NOT NULL, parent_mobile TEXT NOT NULL, stay TEXT, home_state TEXT,
  PRIMARY KEY (institution_id, enrol_no)
);
CREATE TABLE import_job (
  id UUID PRIMARY KEY, institution_id UUID NOT NULL REFERENCES institution(id), status TEXT NOT NULL,
  started_at TIMESTAMPTZ NOT NULL DEFAULT now(), finished_at TIMESTAMPTZ
);
CREATE TABLE import_row (
  job_id UUID NOT NULL REFERENCES import_job(id), row_no INT NOT NULL,
  enrol_no TEXT, outcome TEXT NOT NULL, reason TEXT, PRIMARY KEY (job_id, row_no)
);
