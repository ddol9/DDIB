package com.a406.ddib.swap.global.config;

import jakarta.servlet.Servlet;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("local")
@ConditionalOnClass(name = "org.h2.server.web.JakartaWebServlet")
public class H2ConsoleConfig {

    @Bean
    public ServletRegistrationBean<Servlet> h2ConsoleServlet() {
        try {
            Class<?> servletClass = Class.forName("org.h2.server.web.JakartaWebServlet");
            Servlet servlet = (Servlet) servletClass.getDeclaredConstructor().newInstance();
            return new ServletRegistrationBean<>(servlet, "/h2-console/*");
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("H2 Console servlet load failed.", ex);
        }
    }
}
