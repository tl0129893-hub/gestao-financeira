package br.com.gestaofinanceira.financeiro;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class SaldoService {

    @Inject
    EntityManager em;

    @ConfigProperty(name = "app.fuso-horario")
    ZoneId fuso;

    /**
     * Receitas menos despesas, mais transferencias recebidas menos enviadas, de cada conta ate hoje.
     * Movimentos futuros nao entram no saldo.
     */
    public Map<Long, BigDecimal> movimentoPorConta(Long usuarioId) {
        LocalDate hoje = LocalDate.now(fuso);
        Map<Long, BigDecimal> movimentos = new HashMap<>();
        em.createQuery("""
                select l.conta.id, c.tipo, sum(l.valor)
                from Lancamento l join l.categoria c
                where l.usuario.id = :usuario and l.data <= :hoje
                group by l.conta.id, c.tipo
                """, Object[].class)
                .setParameter("usuario", usuarioId)
                .setParameter("hoje", hoje)
                .getResultList()
                .forEach(linha -> {
                    BigDecimal total = (BigDecimal) linha[2];
                    movimentos.merge((Long) linha[0],
                            linha[1] == Tipo.RECEITA ? total : total.negate(), BigDecimal::add);
                });
        // A mesma transferencia sai de uma conta e entra na outra, entao a soma geral nao muda.
        em.createQuery("""
                select t.origem.id, t.destino.id, sum(t.valor)
                from Transferencia t
                where t.usuario.id = :usuario and t.data <= :hoje
                group by t.origem.id, t.destino.id
                """, Object[].class)
                .setParameter("usuario", usuarioId)
                .setParameter("hoje", hoje)
                .getResultList()
                .forEach(linha -> {
                    BigDecimal total = (BigDecimal) linha[2];
                    movimentos.merge((Long) linha[0], total.negate(), BigDecimal::add);
                    movimentos.merge((Long) linha[1], total, BigDecimal::add);
                });
        return movimentos;
    }

    /** Total de receitas e de despesas do mes inteiro, incluindo lancamentos futuros. */
    public Map<Tipo, BigDecimal> totaisDoMes(Long usuarioId, YearMonth mes) {
        Map<Tipo, BigDecimal> totais = new EnumMap<>(Tipo.class);
        em.createQuery("""
                select c.tipo, sum(l.valor)
                from Lancamento l join l.categoria c
                where l.usuario.id = :usuario and l.data between :inicio and :fim
                group by c.tipo
                """, Object[].class)
                .setParameter("usuario", usuarioId)
                .setParameter("inicio", mes.atDay(1))
                .setParameter("fim", mes.atEndOfMonth())
                .getResultList()
                .forEach(linha -> totais.put((Tipo) linha[0], (BigDecimal) linha[1]));
        return totais;
    }
}
