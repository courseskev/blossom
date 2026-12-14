package com.blossom.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Activa @CreatedDate / @LastModifiedDate de BaseEntity. */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
