package com.kovil.rbac;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/** Enables @PreAuthorize. Every controller method carries one (ArchitectureTest enforces it). */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig {}
