package com.concurso;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class ConcursoApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConcursoApplication.class, args);
    }
}
