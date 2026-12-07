package br.com.gestaofinanceira.financeiro;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.gestaofinanceira.usuario.Papel;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.path.json.config.JsonPathConfig.NumberReturnType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class FinanceiroTest {

    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    private String ana;
    private String bia;

    @BeforeEach
    void criarUsuarios() {
        ana = novoUsuarioLogado();
        bia = novoUsuarioLogado();
    }

    @Test
    void exigeLogin() {
        for (String rota : new String[] {"contas", "categorias", "lancamentos?mes=2026-01",
                "transferencias?mes=2026-01", "resumo?mes=2026-01"}) {
            given().get("/api/" + rota).then().statusCode(401);
        }
    }

    @Test
    void calculaSaldoEResumoSemContarLancamentosFuturosNoSaldo() {
        int conta = conta(ana, "Banco", "100.10");
        int salario = categoria(ana, "Salário", "RECEITA");
        int mercado = categoria(ana, "Mercado", "DESPESA");
        lancar(ana, conta, salario, "1000.20", HOJE).then().statusCode(201).body("tipo", equalTo("RECEITA"));
        lancar(ana, conta, mercado, "300.05", HOJE).then().statusCode(201);
        LocalDate futuro = HOJE.plusMonths(2);
        lancar(ana, conta, mercado, "50", futuro).then().statusCode(201);

        como(ana).get("/api/contas").then().statusCode(200).body("[0].saldo", equalTo(800.25f));
        como(ana).get("/api/resumo?mes=" + YearMonth.from(HOJE)).then().statusCode(200)
                .body("receitas", equalTo(1000.20f))
                .body("despesas", equalTo(300.05f))
                .body("resultado", equalTo(700.15f))
                .body("saldoTotal", equalTo(800.25f));
        como(ana).get("/api/lancamentos?mes=" + YearMonth.from(HOJE)).then().body("$", hasSize(2));
        como(ana).get("/api/lancamentos?mes=" + YearMonth.from(futuro)).then().body("$", hasSize(1));
    }

    @Test
    void usuarioNaoVeNemAlteraDadosDeOutro() {
        int conta = conta(ana, "Banco", "500");
        int categoria = categoria(ana, "Mercado", "DESPESA");
        int lancamento = lancar(ana, conta, categoria, "10", HOJE).path("id");
        String mes = "?mes=" + YearMonth.from(HOJE);

        como(bia).get("/api/contas").then().body("$", hasSize(0));
        como(bia).get("/api/categorias").then().body("$", hasSize(0));
        como(bia).get("/api/lancamentos" + mes).then().body("$", hasSize(0));
        como(bia).get("/api/resumo" + mes).then().body("saldoTotal", equalTo(0)).body("despesas", equalTo(0));

        int contaBia = conta(bia, "Banco", "0");
        int categoriaBia = categoria(bia, "Mercado", "DESPESA");
        como(bia).body(Map.of("nome", "X", "saldoInicial", 0)).put("/api/contas/" + conta).then().statusCode(404);
        como(bia).body(Map.of("nome", "X", "tipo", "DESPESA")).put("/api/categorias/" + categoria)
                .then().statusCode(404);
        como(bia).body(lancamento(contaBia, categoriaBia, "1", HOJE)).put("/api/lancamentos/" + lancamento)
                .then().statusCode(404);
        como(bia).delete("/api/contas/" + conta).then().statusCode(404);
        como(bia).delete("/api/categorias/" + categoria).then().statusCode(404);
        como(bia).delete("/api/lancamentos/" + lancamento).then().statusCode(404);

        // Nem usar a conta ou a categoria alheia em um lancamento proprio.
        lancar(bia, conta, categoriaBia, "1", HOJE).then().statusCode(400);
        lancar(bia, contaBia, categoria, "1", HOJE).then().statusCode(400);

        como(ana).get("/api/contas").then().body("nome", contains("Banco")).body("[0].saldo", equalTo(490.0f));
    }

    @Test
    void protegeRegistrosEmUsoENomesRepetidos() {
        int conta = conta(ana, "Banco", "0");
        int categoria = categoria(ana, "Mercado", "DESPESA");
        int lancamento = lancar(ana, conta, categoria, "10", HOJE).path("id");

        como(ana).body(Map.of("nome", " Banco ", "saldoInicial", 0)).post("/api/contas")
                .then().statusCode(409).body("mensagem", containsString("já tem uma conta"));
        como(ana).body(Map.of("nome", "Mercado", "tipo", "RECEITA")).put("/api/categorias/" + categoria)
                .then().statusCode(409);
        como(ana).delete("/api/contas/" + conta).then().statusCode(409);
        como(ana).delete("/api/categorias/" + categoria).then().statusCode(409);

        como(ana).delete("/api/lancamentos/" + lancamento).then().statusCode(204);
        como(ana).delete("/api/contas/" + conta).then().statusCode(204);
        como(ana).delete("/api/categorias/" + categoria).then().statusCode(204);
    }

    @Test
    void filtraPorContaECategoria() {
        int banco = conta(ana, "Banco", "0");
        int carteira = conta(ana, "Carteira", "0");
        int mercado = categoria(ana, "Mercado", "DESPESA");
        int salario = categoria(ana, "Salário", "RECEITA");
        int bancoMercado = lancar(ana, banco, mercado, "1", HOJE).path("id");
        int bancoSalario = lancar(ana, banco, salario, "2", HOJE).path("id");
        int carteiraMercado = lancar(ana, carteira, mercado, "3", HOJE).path("id");
        lancar(ana, banco, mercado, "4", HOJE.plusMonths(2)).then().statusCode(201);

        filtrar(ana, "").body("id", contains(carteiraMercado, bancoSalario, bancoMercado));
        filtrar(ana, "&contaId=" + banco).body("id", contains(bancoSalario, bancoMercado));
        filtrar(ana, "&categoriaId=" + mercado).body("id", contains(carteiraMercado, bancoMercado));
        filtrar(ana, "&contaId=" + banco + "&categoriaId=" + mercado).body("id", contains(bancoMercado));
        filtrar(ana, "&contaId=" + carteira + "&categoriaId=" + salario).body("$", hasSize(0));
        filtrar(bia, "&contaId=" + banco).body("$", hasSize(0));
        filtrar(bia, "&categoriaId=" + mercado).body("$", hasSize(0));
    }

    /** Refaz as contas em centavos, fora do sistema, e compara depois de criar, editar e excluir. */
    @Test
    void saldosConferemComOsLancamentos() {
        long[] iniciais = {100_010, -25_033, 0};
        int[] contas = new int[iniciais.length];
        for (int i = 0; i < contas.length; i++) {
            contas[i] = conta(ana, "Conta " + i, reais(iniciais[i]));
        }
        int receita = categoria(ana, "Entrada", "RECEITA");
        int despesa = categoria(ana, "Saída", "DESPESA");

        // Cada movimento: {id, indice da conta, centavos com sinal, 1 se for do mes atual}
        List<long[]> movimentos = new ArrayList<>();
        Random sorteio = new Random(42);
        for (int i = 0; i < 40; i++) {
            int conta = sorteio.nextInt(contas.length);
            long centavos = 1 + sorteio.nextInt(99_999);
            boolean entrada = sorteio.nextBoolean();
            boolean mesAtual = sorteio.nextInt(4) > 0;
            LocalDate data = mesAtual ? HOJE : HOJE.minusMonths(1);
            int id = lancar(ana, contas[conta], entrada ? receita : despesa, reais(centavos), data)
                    .then().statusCode(201).extract().path("id");
            movimentos.add(new long[] {id, conta, entrada ? centavos : -centavos, mesAtual ? 1 : 0});
        }
        conferir(iniciais, contas, movimentos);

        // Muda conta, tipo e valor de um lancamento e exclui outro.
        long[] editado = movimentos.get(0);
        como(ana).body(lancamento(contas[2], receita, "12.34", HOJE)).put("/api/lancamentos/" + editado[0])
                .then().statusCode(200);
        movimentos.set(0, new long[] {editado[0], 2, 1_234, 1});
        como(ana).delete("/api/lancamentos/" + movimentos.remove(1)[0]).then().statusCode(204);
        conferir(iniciais, contas, movimentos);
    }

    private void conferir(long[] iniciais, int[] contas, List<long[]> movimentos) {
        long total = 0;
        JsonPath lista = exato(como(ana).get("/api/contas"));
        for (int i = 0; i < contas.length; i++) {
            int indice = i;
            long saldo = iniciais[i]
                    + movimentos.stream().filter(m -> m[1] == indice).mapToLong(m -> m[2]).sum();
            assertEquals(saldo, centavos(lista, "find { it.id == " + contas[i] + " }.saldo"));
            total += saldo;
        }
        long receitas = movimentos.stream().filter(m -> m[3] == 1 && m[2] > 0).mapToLong(m -> m[2]).sum();
        long despesas = -movimentos.stream().filter(m -> m[3] == 1 && m[2] < 0).mapToLong(m -> m[2]).sum();
        JsonPath resumo = exato(como(ana).get("/api/resumo?mes=" + YearMonth.from(HOJE)));
        assertEquals(total, centavos(resumo, "saldoTotal"));
        assertEquals(receitas, centavos(resumo, "receitas"));
        assertEquals(despesas, centavos(resumo, "despesas"));
        assertEquals(receitas - despesas, centavos(resumo, "resultado"));
    }

    private static JsonPath exato(Response resposta) {
        return resposta.then().statusCode(200).extract()
                .jsonPath(JsonPathConfig.jsonPathConfig().numberReturnType(NumberReturnType.BIG_DECIMAL));
    }

    private static long centavos(JsonPath json, String caminho) {
        return new BigDecimal(json.getString(caminho)).movePointRight(2).longValueExact();
    }

    private static String reais(long centavos) {
        return BigDecimal.valueOf(centavos, 2).toPlainString();
    }

    private static ValidatableResponse filtrar(String token, String filtros) {
        return como(token).get("/api/lancamentos?mes=" + YearMonth.from(HOJE) + filtros).then().statusCode(200);
    }

    @Test
    void transferenciaMoveSaldoSemAlterarOTotalNemOResultado() {
        int banco = conta(ana, "Banco", "1000.00");
        int carteira = conta(ana, "Carteira", "50.00");

        int id = transferir(ana, banco, carteira, "300.25", HOJE).then().statusCode(201).extract().path("id");
        transferir(ana, banco, carteira, "10", HOJE.plusMonths(2)).then().statusCode(201);
        conferirSaldos(69_975, 35_025);
        JsonPath resumo = exato(como(ana).get("/api/resumo?mes=" + YearMonth.from(HOJE)));
        assertEquals(105_000, centavos(resumo, "saldoTotal"));
        assertEquals(0, centavos(resumo, "receitas"));
        assertEquals(0, centavos(resumo, "despesas"));
        como(ana).get("/api/transferencias?mes=" + YearMonth.from(HOJE)).then().body("id", contains(id));
        como(ana).delete("/api/contas/" + carteira).then().statusCode(409);

        como(ana).delete("/api/transferencias/" + id).then().statusCode(204);
        conferirSaldos(100_000, 5_000);
    }

    @Test
    void transferenciaInvalidaNaoAlteraNenhumSaldo() {
        int banco = conta(ana, "Banco", "1000.00");
        int carteira = conta(ana, "Carteira", "50.00");
        int contaBia = conta(bia, "Banco", "0");

        transferir(ana, banco, banco, "10", HOJE).then().statusCode(400);
        transferir(ana, banco, carteira, "0", HOJE).then().statusCode(400);
        transferir(ana, banco, carteira, "-10", HOJE).then().statusCode(400);
        transferir(ana, banco, 999_999, "10", HOJE).then().statusCode(400);
        transferir(ana, banco, contaBia, "10", HOJE).then().statusCode(400);
        transferir(bia, banco, contaBia, "10", HOJE).then().statusCode(400);
        conferirSaldos(100_000, 5_000);

        int id = transferir(ana, banco, carteira, "10", HOJE).path("id");
        como(bia).get("/api/transferencias?mes=" + YearMonth.from(HOJE)).then().body("$", hasSize(0));
        como(bia).delete("/api/transferencias/" + id).then().statusCode(404);
        conferirSaldos(99_000, 6_000);
    }

    private void conferirSaldos(long banco, long carteira) {
        JsonPath contas = exato(como(ana).get("/api/contas"));
        assertEquals(banco, centavos(contas, "find { it.nome == 'Banco' }.saldo"));
        assertEquals(carteira, centavos(contas, "find { it.nome == 'Carteira' }.saldo"));
    }

    private static Response transferir(String token, int origem, int destino, String valor, LocalDate data) {
        return como(token)
                .body(Map.of("origemId", origem, "destinoId", destino, "valor", valor, "data", data.toString()))
                .post("/api/transferencias");
    }

    @Test
    void editaLancamento() {
        int conta = conta(ana, "Banco", "0");
        int despesa = categoria(ana, "Mercado", "DESPESA");
        int receita = categoria(ana, "Estorno", "RECEITA");
        int id = lancar(ana, conta, despesa, "10", HOJE).path("id");

        como(ana).body(lancamento(conta, receita, "25.50", HOJE)).put("/api/lancamentos/" + id)
                .then().statusCode(200).body("tipo", equalTo("RECEITA"));
        como(ana).get("/api/contas").then().body("[0].saldo", equalTo(25.50f));
    }

    @Test
    void validaEntradas() {
        int conta = conta(ana, "Banco", "0");
        int categoria = categoria(ana, "Mercado", "DESPESA");
        for (String valor : new String[] {"0", "-5", "1.999"}) {
            lancar(ana, conta, categoria, valor, HOJE).then().statusCode(400);
        }
        lancar(ana, conta, categoria, "1", LocalDate.of(1, 1, 1)).then().statusCode(400);
        como(ana).get("/api/lancamentos").then().statusCode(400);
        como(ana).get("/api/lancamentos?mes=2026-13").then().statusCode(400);
    }

    private static String novoUsuarioLogado() {
        String email = UUID.randomUUID() + "@example.com";
        QuarkusTransaction.requiringNew().run(() -> Usuario.criar("Teste", email, "segredo", Papel.USUARIO));
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "segredo"))
                .post("/api/auth/login").then().statusCode(200).extract().cookie("access_token");
    }

    private static RequestSpecification como(String token) {
        return given().cookie("access_token", token).contentType(ContentType.JSON);
    }

    private static int conta(String token, String nome, String saldo) {
        return como(token).body(Map.of("nome", nome, "saldoInicial", saldo)).post("/api/contas")
                .then().statusCode(201).extract().path("id");
    }

    private static int categoria(String token, String nome, String tipo) {
        return como(token).body(Map.of("nome", nome, "tipo", tipo)).post("/api/categorias")
                .then().statusCode(201).extract().path("id");
    }

    private static Response lancar(String token, int conta, int categoria, String valor, LocalDate data) {
        return como(token).body(lancamento(conta, categoria, valor, data)).post("/api/lancamentos");
    }

    private static Map<String, Object> lancamento(int conta, int categoria, String valor, LocalDate data) {
        return Map.of("descricao", "Teste", "valor", valor, "data", data.toString(),
                "contaId", conta, "categoriaId", categoria);
    }
}
