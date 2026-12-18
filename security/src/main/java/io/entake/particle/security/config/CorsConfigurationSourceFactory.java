package io.entake.particle.security.config;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

final class CorsConfigurationSourceFactory {

    private CorsConfigurationSourceFactory() {
    }

    static CorsConfigurationSource create(CorsConfigurationProperties properties) {
        List<String> origins = properties.getOrigin();
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowCredentials(origins != null && !origins.isEmpty() && !origins.contains("*"));
        corsConfig.setAllowedOrigins(origins == null ? List.of() : origins);
        corsConfig.setAllowedMethods(properties.getMethods());
        corsConfig.setAllowedHeaders(properties.getAllowheaders());
        corsConfig.setExposedHeaders(properties.getExposeheaders());
        corsConfig.setMaxAge(properties.getMaxage());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        return source;
    }
}