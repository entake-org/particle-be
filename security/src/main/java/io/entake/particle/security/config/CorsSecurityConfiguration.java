package io.entake.particle.security.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfigurationSource;

public class CorsSecurityConfiguration {

    @Autowired
    private CorsConfigurationProperties corsConfigurationProperties;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        return CorsConfigurationSourceFactory.create(corsConfigurationProperties);
    }

}
