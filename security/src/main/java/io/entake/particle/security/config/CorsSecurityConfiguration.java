package io.entake.particle.security.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfigurationSource;

public class CorsSecurityConfiguration {

    private CorsConfigurationProperties corsConfigurationProperties;

    @Autowired
    void setCorsConfigurationProperties(CorsConfigurationProperties corsConfigurationProperties) {
        this.corsConfigurationProperties = corsConfigurationProperties;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        return CorsConfigurationSourceFactory.create(corsConfigurationProperties);
    }

}
