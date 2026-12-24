package br.com.harogestao.service;

import br.com.harogestao.domain.*;
import br.com.harogestao.security.UsuarioAutenticado;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;

final class Fixtures {

    static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    /** Quinta-feira, 7 de janeiro de 2027, 10h em São Paulo. */
    static final LocalDate HOJE = LocalDate.of(2027, 1, 7);
    static final Clock CLOCK = Clock.fixed(HOJE.atTime(10, 0).atZone(SP).toInstant(), SP);

    static final Long EMPRESA_ID = 1L;

    private Fixtures() {
    }

    static Empresa empresa() {
        Empresa e = new Empresa();
        e.setId(EMPRESA_ID);
        e.setNome("Haro Sushi");
        return e;
    }

    static Usuario usuario(Long id, String nome, Papel papel) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNome(nome);
        u.setEmail(nome.toLowerCase() + "@haro.com");
        u.setPapel(papel);
        u.setEmpresa(empresa());
        return u;
    }

    static UsuarioAutenticado logado(Usuario u) {
        return new UsuarioAutenticado(u.getId(), EMPRESA_ID, u.getPapel());
    }

    static ConfiguracaoPagamento configuracao() {
        ConfiguracaoPagamento c = new ConfiguracaoPagamento();
        c.setEmpresa(empresa());
        c.setValorManha(new BigDecimal("60.00"));
        c.setValorTarde(new BigDecimal("45.00"));
        c.setValorNoite(new BigDecimal("70.00"));
        c.setValorPorEntrega(new BigDecimal("1.00"));
        return c;
    }

    static Jornada jornada(Long id, Usuario motoboy, LocalDate data, StatusAprovacao status, int entregas,
                           TipoTurno... turnos) {
        Jornada j = new Jornada();
        j.setId(id);
        j.setEmpresa(empresa());
        j.setMotoboy(motoboy);
        j.setData(data);
        j.setStatus(status);
        j.setQuantidadeEntregas(entregas);
        j.setValorPorEntrega(new BigDecimal("1.00"));
        Map<TipoTurno, BigDecimal> mapa = new EnumMap<>(TipoTurno.class);
        for (TipoTurno t : turnos) {
            mapa.put(t, configuracao().valorDoTurno(t));
        }
        j.setTurnos(mapa);
        j.setCriadoEm(LocalDateTime.now(CLOCK));
        return j;
    }
}
