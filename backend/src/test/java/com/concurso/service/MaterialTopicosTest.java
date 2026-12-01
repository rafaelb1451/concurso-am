package com.concurso.service;

import com.concurso.domain.MaterialCategoria;
import com.concurso.domain.MaterialEstudo;
import com.concurso.repo.QuestionRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Escolha das questoes do PDF do material: o PDF da Lei 4.950-A saia com questoes de Quimica. */
class MaterialTopicosTest {

    private static QuestionRepository.TopicCount topico(String materia, String assunto) {
        return new QuestionRepository.TopicCount() {
            public String getMateria() { return materia; }
            public String getAssunto() { return assunto; }
            public long getTotal() { return 1; }
        };
    }

    private static final List<QuestionRepository.TopicCount> BANCO = List.of(
            topico("Química", "Estequiometria"),
            topico("Legislação Profissional", "Lei 4.950-A/1966 — Salário mínimo profissional"),
            topico("Legislação Profissional", "Lei 5.194/1966 — Exercício das profissões"),
            topico("Legislação Profissional", "Regimento Interno do CREA-AM"),
            topico("Direito Constitucional", "Poder Judiciário (art. 103-B)"),
            topico("Direito Previdenciário", "RPPS"),
            topico("Direito Penal", "Crimes contra a pessoa"),
            topico("Direito Penal Militar", "Crimes militares"),
            topico("Geografia", "Relevo"),
            topico("História", "Colonização"),
            topico("Língua Portuguesa", "Crase"),
            topico("Legislação Institucional", "Estatuto da PM-AM"));

    private static MaterialEstudo material(String concurso, String titulo, String resumo, MaterialCategoria categoria) {
        MaterialEstudo m = new MaterialEstudo();
        m.setConcurso(concurso);
        m.setTitulo(titulo);
        m.setResumo(resumo);
        m.setCategoria(categoria);
        return m;
    }

    @Test
    void leiUsaOAssuntoDaPropriaNormaENaoAMateriaCitadaNoResumo() {
        var lei = material("CREA-AM", "Lei nº 4.950-A/1966 — Salário mínimo profissional",
                "Fixa o salário mínimo dos diplomados em Engenharia, Química, Arquitetura, Agronomia e Veterinária.",
                MaterialCategoria.LEI);
        assertThat(MaterialPdfService.topicosDoMaterial(lei, BANCO)).containsExactly(
                new MaterialPdfService.Topico("Legislação Profissional",
                        "Lei 4.950-A/1966 — Salário mínimo profissional", false));
    }

    @Test
    void numeroDaNormaExigeOAno() {
        // "EC 103/2019" nao pode casar com "art. 103-B" de outro assunto.
        var previdencia = material("MANAUSPREV", "Direito Previdenciário — RPPS e EC 103/2019 — resumo", "",
                MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(previdencia, BANCO))
                .extracting(MaterialPdfService.Topico::materia)
                .containsExactly("Direito Previdenciário");
    }

    @Test
    void normaSemQuestaoPropriaCaiNaLegislacaoProfissionalDoCertame() {
        var resolucao = material("CREA-AM", "Resolução CONFEA nº 1.047/2013 — Processos de infração",
                "Altera a Resolução nº 1.008/2004 sobre processos de Química.", MaterialCategoria.RESOLUCAO);
        assertThat(MaterialPdfService.topicosDoMaterial(resolucao, BANCO)).containsExactly(
                new MaterialPdfService.Topico("Legislação Profissional", null, true));
    }

    @Test
    void regimentoSoCasaComODoProprioCertame() {
        var crea = material("CREA-AM", "Regimento Interno do CREA-AM", "", MaterialCategoria.REGIMENTO);
        var tj = material("TJ-AP", "Regimento Interno do TJ-AP — resumo", "", MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(crea, BANCO))
                .extracting(MaterialPdfService.Topico::assunto)
                .containsExactly("Regimento Interno do CREA-AM");
        assertThat(MaterialPdfService.topicosDoMaterial(tj, BANCO)).isEmpty();
    }

    @Test
    void guiaNaoPuxaMateriaDoResumo() {
        var guia = material("PM-AC", "Guia de estudo — PM-AC (banca IDECAN)",
                "Prioridades: Direito Penal, Língua Portuguesa e Geografia.", MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(guia, BANCO)).isEmpty();
    }

    @Test
    void materiaMaisLongaGanhaERecorteRegionalNaoCompletaComOutroCertame() {
        var militar = material("PM-AC", "Direito Penal Militar (CPM/CPPM) — resumo", "", MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(militar, BANCO))
                .extracting(MaterialPdfService.Topico::materia)
                .startsWith("Direito Penal Militar")
                .doesNotContain("Direito Penal");

        var para = material("ITERPA", "História e Geografia do Pará — resumo", "", MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(para, BANCO))
                .containsExactlyInAnyOrder(new MaterialPdfService.Topico("Geografia", null, true),
                        new MaterialPdfService.Topico("História", null, true));
    }

    @Test
    void legislacaoDeUmaInstituicaoNaoCompletaOMaterialDeOutra() {
        var pc = material("PC-AM", "Legislação Institucional (PC-AM) — resumo de revisão", "", MaterialCategoria.OUTRO);
        assertThat(MaterialPdfService.topicosDoMaterial(pc, BANCO))
                .containsExactly(new MaterialPdfService.Topico("Legislação Institucional", null, true));
    }
}
