package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Preenche o usuario inicial com tres meses de exemplos para demonstracao. Ativo so em dev. */
@ApplicationScoped
public class DadosExemplo {

    @ConfigProperty(name = "app.dados-exemplo")
    boolean ativo;

    @ConfigProperty(name = "app.usuario-inicial.email")
    Optional<String> email;

    @ConfigProperty(name = "app.fuso-horario")
    ZoneId fuso;

    /** A prioridade faz este metodo rodar depois da criacao do usuario inicial. */
    @Transactional
    void aoIniciar(@Observes @Priority(3000) StartupEvent evento) {
        if (ativo) {
            email.flatMap(Usuario::buscarPorEmail)
                    .filter(usuario -> Conta.count("usuario.id", usuario.id) == 0
                            && Categoria.count("usuario.id", usuario.id) == 0)
                    .ifPresent(usuario -> criar(usuario, LocalDate.now(fuso)));
        }
    }

    @Transactional
    void criar(Usuario usuario, LocalDate hoje) {
        Conta corrente = conta(usuario, "Conta corrente", "1500.00");
        Conta carteira = conta(usuario, "Carteira", "200.00");
        Conta poupanca = conta(usuario, "Poupança", "5000.00");

        Categoria salario = categoria(usuario, "Salário", Tipo.RECEITA);
        Categoria extra = categoria(usuario, "Renda extra", Tipo.RECEITA);
        Categoria rendimentos = categoria(usuario, "Rendimentos", Tipo.RECEITA);
        Categoria moradia = categoria(usuario, "Moradia", Tipo.DESPESA);
        Categoria mercado = categoria(usuario, "Mercado", Tipo.DESPESA);
        Categoria transporte = categoria(usuario, "Transporte", Tipo.DESPESA);
        Categoria lazer = categoria(usuario, "Lazer", Tipo.DESPESA);

        // Um valor por mes: dois meses atras, mes passado e mes atual.
        mensal(hoje, 1, salario, corrente, "Salário", "4200.00", "4200.00", "4200.00");
        mensal(hoje, 1, rendimentos, poupanca, "Rendimento da poupança", "28.40", "28.95", "29.31");
        mensal(hoje, 2, moradia, corrente, "Aluguel", "1350.00", "1350.00", "1350.00");
        mensal(hoje, 3, mercado, corrente, "Compras do mês", "612.35", "587.90", "640.18");
        mensal(hoje, 4, moradia, corrente, "Conta de luz", "142.77", "158.20", "171.46");
        mensal(hoje, 5, transporte, corrente, "Combustível", "220.00", "195.50", "210.00");
        mensal(hoje, 6, lazer, carteira, "Cinema", "48.00", "36.00", "52.00");
        mensal(hoje, 18, extra, carteira, "Trabalho avulso", "350.00", "420.00", null);
        mensal(hoje, 22, mercado, carteira, "Feira", "74.60", "81.25", null);

        for (int meses = 0; meses < 3; meses++) {
            Transferencia transferencia = new Transferencia();
            transferencia.usuario = usuario;
            transferencia.origem = corrente;
            transferencia.destino = poupanca;
            transferencia.valor = new BigDecimal("300.00");
            transferencia.data = ateHoje(YearMonth.from(hoje).minusMonths(meses).atDay(5), hoje);
            transferencia.persist();
        }
    }

    private static void mensal(
            LocalDate hoje, int dia, Categoria categoria, Conta conta, String descricao, String... valores) {
        for (int i = 0; i < valores.length; i++) {
            if (valores[i] == null) {
                continue;
            }
            LocalDate data = YearMonth.from(hoje).minusMonths(valores.length - 1L - i).atDay(dia);
            Lancamento lancamento = new Lancamento();
            lancamento.usuario = conta.usuario;
            lancamento.conta = conta;
            lancamento.categoria = categoria;
            lancamento.descricao = descricao;
            lancamento.valor = new BigDecimal(valores[i]);
            lancamento.data = ateHoje(data, hoje);
            lancamento.persist();
        }
    }

    /** Nada no futuro: assim todos os exemplos ja contam no saldo. */
    private static LocalDate ateHoje(LocalDate data, LocalDate hoje) {
        return data.isAfter(hoje) ? hoje : data;
    }

    private static Conta conta(Usuario usuario, String nome, String saldoInicial) {
        Conta conta = new Conta();
        conta.usuario = usuario;
        conta.nome = nome;
        conta.saldoInicial = new BigDecimal(saldoInicial);
        conta.persist();
        return conta;
    }

    private static Categoria categoria(Usuario usuario, String nome, Tipo tipo) {
        Categoria categoria = new Categoria();
        categoria.usuario = usuario;
        categoria.nome = nome;
        categoria.tipo = tipo;
        categoria.persist();
        return categoria;
    }
}
