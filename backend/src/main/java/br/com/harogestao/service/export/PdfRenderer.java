package br.com.harogestao.service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class PdfRenderer {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    public byte[] render(Tabela tabela) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Rectangle pagina = tabela.cabecalho().size() > 6 ? PageSize.A4.rotate() : PageSize.A4;
        Document doc = new Document(pagina, 28, 28, 28, 28);
        PdfWriter.getInstance(doc, out);
        doc.open();

        doc.add(new Paragraph(tabela.titulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
        if (tabela.subtitulo() != null) {
            doc.add(new Paragraph(tabela.subtitulo(), FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY)));
        }
        doc.add(Chunk.NEWLINE);

        PdfPTable table = new PdfPTable(tabela.cabecalho().size());
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        Font fonteCabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
        Font fonte = FontFactory.getFont(FontFactory.HELVETICA, 8);
        Font fonteTotal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);

        for (String h : tabela.cabecalho()) {
            PdfPCell cell = new PdfPCell(new Phrase(h, fonteCabecalho));
            cell.setBackgroundColor(new Color(230, 230, 230));
            table.addCell(cell);
        }
        tabela.linhas().forEach(l -> adicionar(table, l, fonte, null));
        tabela.totais().forEach(l -> adicionar(table, l, fonteTotal, new Color(245, 245, 245)));

        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    private static void adicionar(PdfPTable table, List<Object> valores, Font fonte, Color fundo) {
        for (Object v : valores) {
            PdfPCell cell = new PdfPCell(new Phrase(formatar(v), fonte));
            if (v instanceof Number) {
                cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            }
            if (fundo != null) {
                cell.setBackgroundColor(fundo);
            }
            table.addCell(cell);
        }
    }

    private static String formatar(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof BigDecimal n) {
            NumberFormat nf = NumberFormat.getNumberInstance(PT_BR);
            nf.setMinimumFractionDigits(2);
            nf.setMaximumFractionDigits(2);
            return nf.format(n.setScale(2, RoundingMode.HALF_UP));
        }
        if (v instanceof LocalDate d) {
            return d.format(DATA);
        }
        return v.toString();
    }
}
