package com.finscape.jsontransformer.audit.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@EnableJpaAuditing( auditorAwareRef = "auditorProvider" )
public class JpaAuditConfiguration
{
    @Bean
    public AuditorAware< String > auditorProvider()
    {
        return () -> Optional.ofNullable( "json2json" );
    }
}
