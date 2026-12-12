package com.concurso.service;

import com.concurso.domain.Question;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Caderno de questões em PDF para o aluno resolver à mão. O enunciado e as alternativas saem sempre;
 * a folha de respostas também. Gabarito e comentário só quando o controller já checou o plano pago.
 */
@Service
public class QuestoesPdfService {

    private static final String SITE = "qbconcurso.com.br";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color AZUL = new Color(20, 55, 95);
    private static final Font MARCA = new Font(Font.HELVETICA, 18, Font.BOLD, AZUL);
    private static final Font SUB = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, new Color(95, 100, 105));
    private static final Font ENUNCIADO = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(25, 27, 30));
    private static final Font ALTERNATIVA = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, new Color(45, 48, 52));
    private static final Font PEQUENA = new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(105, 110, 115));
    private static final Font SECAO = new Font(Font.HELVETICA, 14, Font.BOLD, AZUL);
    private static final Font NEGRITO = new Font(Font.HELVETICA, 10, Font.BOLD, AZUL);
    private static final BaseFont BASE_RODAPE = baseRodape();

    private final QuestaoService questoes;

    public QuestoesPdfService(QuestaoService questoes) {
        this.questoes = questoes;
    }

    /** Seleciona e monta dentro da mesma transação (as alternativas são carregadas sob demanda). */
    @Transactional(readOnly = true)
    public byte[] caderno(Long usuarioId, String concurso, String materia, String assunto, String banca,
                          int quantidade, boolean gabarito) {
        List<Question> lista = questoes.selecionar(usuarioId, concurso, materia, assunto, banca,
                Math.min(quantidade, 30));
        if (lista.isEmpty()) {
            throw new RecursoNaoEncontradoException("Nenhuma questão encontrada com esses filtros.");
        }
        StringBuilder filtros = new StringBuilder();
        for (String f : new String[] {banca, concurso, materia, assunto}) {
            if (f != null && !f.isBlank() && !"TODAS".equalsIgnoreCase(f) && !"TODOS".equalsIgnoreCase(f)) {
                if (filtros.length() > 0) filtros.append(" · ");
                filtros.append(f.strip());
            }
        }
        return gerar(lista, filtros.toString(), gabarito);
    }

    byte[] gerar(List<Question> lista, String filtros, boolean gabarito) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 46);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, saida);
            writer.setPageEvent(new Rodape());
            doc.addTitle("Caderno de questões — QB Concurso");
            doc.addAuthor("QB Concurso — Quebrando a Banca");
            doc.addCreator(SITE);
            doc.open();

            doc.add(new Paragraph("QB Concurso — Caderno de questões", MARCA));
            Paragraph sub = new Paragraph(lista.size() + " questões · " + LocalDate.now().format(DATA)
                    + (filtros.isBlank() ? "" : " · " + filtros), SUB);
            sub.setSpacingAfter(6);
            doc.add(sub);
            Paragraph dica = new Paragraph("Marque as respostas na folha no final do caderno"
                    + (gabarito ? "; o gabarito comentado vem depois." : "."), SUB);
            dica.setSpacingAfter(8);
            doc.add(dica);

            for (int i = 0; i < lista.size(); i++) {
                questao(doc, i + 1, lista.get(i));
            }

            doc.newPage();
            folhaDeRespostas(doc, lista);
            if (gabarito) {
                doc.newPage();
                gabarito(doc, lista);
            }
        } catch (DocumentException e) {
            throw new IllegalStateException("Nao foi possivel gerar o PDF das questoes", e);
        } finally {
            if (doc.isOpen()) {
                try {
                    doc.close();
                } catch (Exception ignorada) {
                    // o erro original é o que importa
                }
            }
        }
        return saida.toByteArray();
    }

    private static boolean certoErrado(List<String> alts) {
        return alts.size() == 2 && "Certo".equals(alts.get(0)) && "Errado".equals(alts.get(1));
    }

    private void questao(Document doc, int numero, Question q) throws DocumentException {
        Paragraph titulo = new Paragraph(numero + ". " + limpar(q.getEnunciado()), ENUNCIADO);
        titulo.setLeading(14f);
        titulo.setSpacingBefore(10);
        titulo.setSpacingAfter(5);
        titulo.setKeepTogether(true);
        doc.add(titulo);

        List<String> alts = q.getAlternativas();
        boolean ce = certoErrado(alts);
        for (int j = 0; j < Math.min(5, alts.size()); j++) {
            String rotulo = ce ? "(   ) " : (char) ('A' + j) + ") ";
            Paragraph p = new Paragraph(rotulo + limpar(alts.get(j)), ALTERNATIVA);
            p.setIndentationLeft(16);
            p.setLeading(12.5f);
            p.setSpacingAfter(2);
            doc.add(p);
        }
        Paragraph fonte = new Paragraph(fonte(q), PEQUENA);
        fonte.setIndentationLeft(16);
        fonte.setSpacingBefore(2);
        doc.add(fonte);
    }

    private void folhaDeRespostas(Document doc, List<Question> lista) throws DocumentException {
        Paragraph t = new Paragraph("Folha de respostas", SECAO);
        t.setSpacingAfter(10);
        doc.add(t);
        for (int i = 0; i < lista.size(); i++) {
            List<String> alts = lista.get(i).getAlternativas();
            StringBuilder linha = new StringBuilder(String.format("%02d   ", i + 1));
            if (certoErrado(alts)) {
                linha.append("(   ) Certo     (   ) Errado");
            } else {
                for (int j = 0; j < Math.min(5, alts.size()); j++) {
                    linha.append("(   ) ").append((char) ('A' + j)).append("     ");
                }
            }
            Paragraph p = new Paragraph(linha.toString(), ENUNCIADO);
            p.setSpacingAfter(7);
            doc.add(p);
        }
    }

    private void gabarito(Document doc, List<Question> lista) throws DocumentException {
        Paragraph t = new Paragraph("Gabarito comentado", SECAO);
        t.setSpacingAfter(10);
        doc.add(t);
        for (int i = 0; i < lista.size(); i++) {
            Question q = lista.get(i);
            List<String> alts = q.getAlternativas();
            int c = q.getCorreta() == null ? -1 : q.getCorreta();
            String resposta = c >= 0 && c < alts.size()
                    ? (certoErrado(alts) ? alts.get(c) : String.valueOf((char) ('A' + c))) : "?";
            String texto = q.getExplicacao() != null && !q.getExplicacao().isBlank() ? q.getExplicacao()
                    : q.getFundamento() != null ? q.getFundamento() : "";
            Paragraph p = new Paragraph();
            p.setSpacingBefore(8);
            p.setLeading(13.5f);
            p.add(new Chunk((i + 1) + ". " + resposta, NEGRITO));
            if (!texto.isBlank()) {
                p.add(new Chunk("\n" + texto.replace("**", "").strip(), ALTERNATIVA));
            }
            doc.add(p);
        }
    }

    private static String fonte(Question q) {
        StringBuilder sb = new StringBuilder("Fonte: ");
        sb.append(q.getBanca() != null && !q.getBanca().isBlank() ? q.getBanca().strip()
                : q.getOrigem() == null ? "QB Concurso" : q.getOrigem().name());
        if (q.getAno() != null) sb.append(" · ").append(q.getAno());
        if (q.getOrgao() != null && !q.getOrgao().isBlank()) sb.append(" · ").append(q.getOrgao().strip());
        return sb.toString();
    }

    private static String limpar(String v) {
        return v == null ? "" : v.strip();
    }

    private static BaseFont baseRodape() {
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Fonte do rodape indisponivel", e);
        }
    }

    private static final class Rodape extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Rectangle p = document.getPageSize();
            canvas.saveState();
            canvas.setColorFill(new Color(120, 125, 130));
            canvas.setFontAndSize(BASE_RODAPE, 7);
            canvas.showTextAligned(Element.ALIGN_CENTER,
                    SITE + "  ·  Página " + writer.getPageNumber(), p.getWidth() / 2f, 18, 0);
            canvas.restoreState();
        }
    }
}
