package com.concurso.seo;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.UrlHandlerFilter;

/** Endereco publico com barra no fim ({@code /materias/}) respondia 404: agora leva com 301 ao endereco canonico. */
@Configuration
class BarraFinalConfig {

    @Bean
    FilterRegistrationBean<UrlHandlerFilter> barraFinal() {
        return new FilterRegistrationBean<>(UrlHandlerFilter
                .trailingSlashHandler("/materiais/**", "/materias/**", "/editais/**",
                        "/planos/", "/faq/", "/sobre/", "/contato/")
                .redirect(HttpStatus.MOVED_PERMANENTLY)
                .build());
    }
}
