package br.com.harogestao.service.export;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class ExcelRenderer {

    public byte[] render(Tabela tabela) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Relatório");
            Estilos estilos = new Estilos(wb);
            int r = 0;

            Cell titulo = sheet.createRow(r++).createCell(0);
            titulo.setCellValue(tabela.titulo());
            titulo.setCellStyle(estilos.titulo);
            if (tabela.subtitulo() != null) {
                sheet.createRow(r++).createCell(0).setCellValue(tabela.subtitulo());
            }
            r++;

            Row header = sheet.createRow(r++);
            for (int c = 0; c < tabela.cabecalho().size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(tabela.cabecalho().get(c));
                cell.setCellStyle(estilos.cabecalho);
            }
            for (List<Object> linha : tabela.linhas()) {
                escrever(sheet.createRow(r++), linha, estilos, false);
            }
            for (List<Object> linha : tabela.totais()) {
                escrever(sheet.createRow(r++), linha, estilos, true);
            }
            for (int c = 0; c < tabela.cabecalho().size(); c++) {
                sheet.autoSizeColumn(c);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar planilha", e);
        }
    }

    private static void escrever(Row row, List<Object> valores, Estilos estilos, boolean total) {
        for (int c = 0; c < valores.size(); c++) {
            Object v = valores.get(c);
            Cell cell = row.createCell(c);
            if (v instanceof BigDecimal n) {
                cell.setCellValue(n.doubleValue());
                cell.setCellStyle(total ? estilos.numeroTotal : estilos.numero);
            } else if (v instanceof Number n) {
                cell.setCellValue(n.doubleValue());
                cell.setCellStyle(total ? estilos.textoTotal : estilos.inteiro);
            } else if (v instanceof LocalDate d) {
                cell.setCellValue(d);
                cell.setCellStyle(estilos.data);
            } else {
                cell.setCellValue(v == null ? "" : v.toString());
                if (total) {
                    cell.setCellStyle(estilos.textoTotal);
                }
            }
        }
    }

    private static final class Estilos {
        final CellStyle titulo;
        final CellStyle cabecalho;
        final CellStyle numero;
        final CellStyle inteiro;
        final CellStyle data;
        final CellStyle numeroTotal;
        final CellStyle textoTotal;

        Estilos(Workbook wb) {
            DataFormat fmt = wb.createDataFormat();
            Font negrito = wb.createFont();
            negrito.setBold(true);
            Font grande = wb.createFont();
            grande.setBold(true);
            grande.setFontHeightInPoints((short) 14);

            titulo = wb.createCellStyle();
            titulo.setFont(grande);

            cabecalho = wb.createCellStyle();
            cabecalho.setFont(negrito);
            cabecalho.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            cabecalho.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            numero = wb.createCellStyle();
            numero.setDataFormat(fmt.getFormat("#,##0.00"));
            inteiro = wb.createCellStyle();
            inteiro.setDataFormat(fmt.getFormat("0"));
            data = wb.createCellStyle();
            data.setDataFormat(fmt.getFormat("dd/mm/yyyy"));

            numeroTotal = wb.createCellStyle();
            numeroTotal.cloneStyleFrom(numero);
            numeroTotal.setFont(negrito);
            textoTotal = wb.createCellStyle();
            textoTotal.setFont(negrito);
        }
    }
}
