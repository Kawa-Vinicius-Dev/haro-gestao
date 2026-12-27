package br.com.harogestao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.super-admin")
public record SuperAdminProperties(String email, String password, String name) {
}
