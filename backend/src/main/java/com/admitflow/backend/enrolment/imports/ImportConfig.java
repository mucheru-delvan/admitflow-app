package com.admitflow.backend.enrolment.imports;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableAsync
@EnableMethodSecurity
public class ImportConfig {}
