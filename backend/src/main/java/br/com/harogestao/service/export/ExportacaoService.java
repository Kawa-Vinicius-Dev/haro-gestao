package br.com.harogestao.service.export;

import br.com.harogestao.domain.TipoTurno;
import br.com.harogestao.domain.TipoContagem;
import br.com.harogestao.dto.estoque.ContagemDetalheResponse;
import br.com.harogestao.dto.estoque.ListaComprasResponse;
import br.com.harogestao.dto.financeiro.DashboardFinanceiroResponse;
import br.com.harogestao.dto.folha.FolhaSemanalResponse;
import br.com.harogestao.service.EstoqueService;
import br.com.harogestao.service.FinanceiroService;
import br.com.harogestao.service.FolhaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Exporta os relatórios do sistema em Excel (.xlsx) ou PDF. */
@Service
@RequiredArgsConstructor
public class ExportacaoService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter BR_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final FolhaService folhaService;
    private final EstoqueService estoqueService;
    private final FinanceiroService financeiroService;
    private final ExcelRenderer excel;
    private final PdfRenderer pdf;

    public ArquivoExportado folhaSemanal(LocalDate dataNaSemana, FormatoExportacao formato) {
        FolhaSemanalResponse folha = folhaService.gerar(dataNaSemana);
        List<String> cabecalho = new ArrayList<>(List.of("Motoboy", "Data", "Dia"));
        Arrays.stream(TipoTurno.values()).forEach(t -> cabecalho.add(rotulo(t)));
        cabecalho.addAll(List.of("Entregas", "Valor entregas", "Total do dia", "Status"));

        List<List<Object>> linhas = new ArrayList<>();
        List<List<Object>> totais = new ArrayList<>();
        for (FolhaSemanalResponse.FolhaMotoboy m : folha.motoboys()) {
            for (FolhaSemanalResponse.FolhaDia d : m.dias()) {
                List<Object> linha = new ArrayList<>(List.of(m.nome(), d.data(), diaDaSemana(d.data())));
                Arrays.stream(TipoTurno.values()).forEach(t -> linha.add(d.turnos().get(t)));
                linha.addAll(List.of(d.entregas(), d.valorEntregas(), d.total(), d.status().name()));
                linhas.add(linha);
            }
            List<Object> subtotal = new ArrayList<>(List.of("Total " + m.nome(), "", ""));
            Arrays.stream(TipoTurno.values()).forEach(t -> subtotal.add(""));
            subtotal.addAll(List.of(m.totalEntregas(), m.totalValorEntregas(), m.total(),
                    "Vales: " + m.totalVales()));
            totais.add(subtotal);
        }
        List<Object> geral = new ArrayList<>(List.of("TOTAL GERAL", "", ""));
        Arrays.stream(TipoTurno.values()).forEach(t -> geral.add(""));
        geral.addAll(List.of(folha.totalEntregas(), "", folha.totalGeral(), "Vales: " + folha.totalVales()));
        totais.add(geral);

        Tabela tabela = new Tabela("Folha semanal dos motoboys",
                "Semana de " + folha.inicio().format(BR) + " a " + folha.fim().format(BR)
                        + " · pagamento em " + folha.dataPagamento().format(BR)
                        + " · vales não descontados",
                cabecalho, linhas, totais);
        return gerar("folha-motoboys-" + folha.inicio(), tabela, formato);
    }

    /** Uma contagem específica, com data/hora e o gestor responsável. */
    public ArquivoExportado contagem(Long id, FormatoExportacao formato) {
        ContagemDetalheResponse c = estoqueService.buscarContagem(id);
        List<List<Object>> linhas = c.itens().stream()
                .map(l -> (List<Object>) new ArrayList<Object>(Arrays.asList(
                        l.nome(), l.unidade(), l.quantidade(), l.quantidadeAnterior(), l.variacao(),
                        l.estoqueMinimo(), l.abaixoDoMinimo() ? "COMPRAR" : "OK", l.custoUnitario(), l.valor())))
                .toList();
        List<List<Object>> totais = List.of(Arrays.asList(
                "Itens abaixo do mínimo: " + c.itensAbaixoDoMinimo(), "", "", "", "", "", "", "Total", c.valorTotal()));
        String tipo = c.tipo() == TipoContagem.DIARIA ? "diária" : "semanal";
        String subtitulo = "Realizada em " + c.realizadaEm().format(BR_HORA) + " por " + c.responsavel()
                + (c.contagemAnteriorEm() == null ? "" : " · comparada com " + c.contagemAnteriorEm().format(BR_HORA));
        Tabela tabela = new Tabela("Contagem de estoque " + tipo, subtitulo,
                List.of("Item", "Unidade", "Quantidade", "Anterior", "Variação", "Mínimo", "Situação",
                        "Custo unit. (R$)", "Valor (R$)"),
                linhas, totais);
        return gerar("contagem-" + tipo.replace("á", "a") + "-" + c.realizadaEm().toLocalDate(), tabela, formato);
    }

    public ArquivoExportado listaDeCompras(FormatoExportacao formato) {
        ListaComprasResponse lista = estoqueService.listaDeCompras();
        List<List<Object>> linhas = lista.itens().stream()
                .map(i -> (List<Object>) new ArrayList<Object>(Arrays.asList(i.nome(), i.unidade(),
                        i.quantidadeAtual(), i.estoqueMinimo(), i.quantidadeSugerida(), i.custoEstimado())))
                .toList();
        Tabela tabela = new Tabela("Lista de compras", "Itens abaixo do estoque mínimo",
                List.of("Item", "Unidade", "Atual", "Mínimo", "Comprar", "Custo estimado (R$)"),
                linhas, List.of(Arrays.asList("Total estimado", "", "", "", "", lista.custoEstimado())));
        return gerar("lista-de-compras", tabela, formato);
    }

    public ArquivoExportado financeiro(LocalDate inicio, LocalDate fim, FormatoExportacao formato) {
        DashboardFinanceiroResponse d = financeiroService.dashboard(inicio, fim);
        List<List<Object>> linhas = new ArrayList<>();
        d.receitasPorCategoria().forEach(c -> linhas.add(List.of("Receita", c.categoria(), c.valor())));
        d.despesasPorCategoria().forEach(c -> linhas.add(List.of("Despesa", c.categoria(), c.valor())));
        List<List<Object>> totais = List.of(
                List.of("Total de receitas", "", d.receitas()),
                List.of("Total de despesas", "", d.despesasTotais()),
                List.of("Saldo", "", d.saldo()));
        Tabela tabela = new Tabela("Relatório financeiro",
                "Período de " + inicio.format(BR) + " a " + fim.format(BR)
                        + " · custo de motoboys calculado pelas jornadas aprovadas",
                List.of("Tipo", "Categoria", "Valor (R$)"), linhas, totais);
        return gerar("financeiro-" + inicio + "-a-" + fim, tabela, formato);
    }

    private ArquivoExportado gerar(String nome, Tabela tabela, FormatoExportacao formato) {
        byte[] bytes = formato == FormatoExportacao.PDF ? pdf.render(tabela) : excel.render(tabela);
        return new ArquivoExportado(nome + "." + formato.extensao(), formato, bytes);
    }

    private static String rotulo(TipoTurno t) {
        return switch (t) {
            case MANHA -> "Manhã (R$)";
            case TARDE -> "Intermédio (R$)";
            case NOITE -> "Noite (R$)";
        };
    }

    private static String diaDaSemana(LocalDate d) {
        return d.getDayOfWeek().getDisplayName(TextStyle.SHORT, PT_BR);
    }
}
