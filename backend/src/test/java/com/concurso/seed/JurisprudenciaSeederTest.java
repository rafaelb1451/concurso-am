package com.concurso.seed;

import com.concurso.domain.Jurisprudencia;
import com.concurso.repo.JurisprudenciaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * O seed de jurisprudencia roda a cada boot. Se ele duplicasse pela chave
 * (tribunal, tipo, numero_tema), o banco cresceria a cada deploy; se nao atualizasse,
 * corrigir um enunciado exigiria SQL manual.
 */
@DataJpaTest
class JurisprudenciaSeederTest {

    @Autowired
    private JurisprudenciaRepository jurisprudencias;

    @Test
    void carregaPelaChaveEAtualizaSemDuplicar() throws Exception {
        JurisprudenciaSeeder seeder = seeder("classpath:jurisprudencia-teste.json");

        seeder.run(null);
        assertEquals(7, jurisprudencias.count());

        Jurisprudencia existente = jurisprudencias.findAll().stream()
                .filter(j -> "STJ".equals(j.getTribunal()) && "145".equals(j.getNumeroTema()))
                .findFirst().orElseThrow();
        Long idOriginal = existente.getId();
        assertEquals("sumula", existente.getTipo());
        assertEquals("cancelada", existente.getSituacao());

        // simula um enunciado desatualizado no banco: o seed deve repor o texto do arquivo
        existente.setEnunciado("Enunciado alterado");
        existente.setMateria("Materia alterada");
        jurisprudencias.saveAndFlush(existente);

        seeder.run(null);

        assertEquals(7, jurisprudencias.count(), "reiniciar o app nao pode duplicar jurisprudencia");
        Jurisprudencia depois = jurisprudencias.findById(idOriginal).orElseThrow();
        assertEquals("Enunciado de teste da sumula cento e quarenta e cinco.", depois.getEnunciado());
        assertEquals("Direito Penal", depois.getMateria());
        assertNotNull(depois.getAtualizadoEm());
    }

    @Test
    void arquivoAusenteNaoQuebraOBoot() throws Exception {
        JurisprudenciaSeeder seeder = seeder("classpath:jurisprudencia-que-nao-existe.json");

        seeder.run(null);

        assertEquals(0, jurisprudencias.count());
    }

    private JurisprudenciaSeeder seeder(String arquivo) {
        JurisprudenciaSeeder seeder = new JurisprudenciaSeeder(jurisprudencias, new ObjectMapper(),
                new DefaultResourceLoader());
        ReflectionTestUtils.setField(seeder, "arquivoJurisprudencia", arquivo);
        return seeder;
    }
}
