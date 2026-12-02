package com.concurso.service.planejamento;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

/** Relogio no fuso do aluno (injetavel nos testes) e agendador dos lembretes. */
@Configuration
@EnableScheduling
public class PlanejamentoConfig {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    public Clock relogioEstudo() {
        return Clock.system(FUSO);
    }
}
