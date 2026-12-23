package com.example.usermanagement.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA entity auditing for {@code @CreatedDate} and {@code @LastModifiedDate}.
 * Isolated from the main application class so WebMvc slice tests do not require a JPA metamodel.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
