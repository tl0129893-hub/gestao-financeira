package br.com.gestaofinanceira.usuario;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class UsuarioResourceTest {

    private static final String PROVISORIA = "provisoria1";

    private String admin;
    private String email;

    @BeforeEach
    void entrarComoAdmin() {
        admin = token("admin@gestao.local", "admin123");
        email = UUID.randomUUID() + "@example.com";
    }

    @Test
    void somenteAdministradorGerenciaUsuarios() {
        int id = criar(email, PROVISORIA).then().statusCode(201).extract().path("id");
        String comum = token(email, PROVISORIA);

        given().get("/api/usuarios").then().statusCode(401);
        como(comum).get("/api/usuarios").then().statusCode(403);
        como(comum).body(novo("x" + email, PROVISORIA)).post("/api/usuarios").then().statusCode(403);
        como(comum).body(Map.of("senha", "outrasenha")).put("/api/usuarios/" + id + "/senha")
                .then().statusCode(403);

        como(admin).get("/api/usuarios").then().statusCode(200)
                .body("email", hasItem(email))
                .body(not(containsString("$2")));
    }

    @Test
    void pessoaTrocaASenhaProvisoria() {
        criar(email, PROVISORIA).then().statusCode(201).body("senhaProvisoria", equalTo(true));
        String token = token(email, PROVISORIA);

        trocar(token, "errada", "definitiva1").then().statusCode(400)
                .body("mensagem", containsString("atual está incorreta"));
        trocar(token, PROVISORIA, PROVISORIA).then().statusCode(400);
        trocar(token, PROVISORIA, "curta").then().statusCode(400);
        login(email, PROVISORIA).then().statusCode(200);

        trocar(token, PROVISORIA, "definitiva1").then().statusCode(200).body("senhaProvisoria", equalTo(false));
        login(email, PROVISORIA).then().statusCode(401);
        login(email, "definitiva1").then().statusCode(200).body("senhaProvisoria", equalTo(false));
        given().contentType(ContentType.JSON).body(Map.of("senhaAtual", "a", "novaSenha", "definitiva2"))
                .put("/api/auth/senha").then().statusCode(401);
    }

    @Test
    void administradorRedefineSenhaDeOutraPessoaMasNaoAPropria() {
        int id = criar(email, PROVISORIA).path("id");
        trocar(token(email, PROVISORIA), PROVISORIA, "definitiva1").then().statusCode(200);

        como(admin).body(Map.of("senha", "novaprovisoria")).put("/api/usuarios/" + id + "/senha")
                .then().statusCode(204);
        login(email, "definitiva1").then().statusCode(401);
        login(email, "novaprovisoria").then().statusCode(200).body("senhaProvisoria", equalTo(true));

        int idAdmin = como(admin).get("/api/auth/me").path("id");
        como(admin).body(Map.of("senha", "novaprovisoria")).put("/api/usuarios/" + idAdmin + "/senha")
                .then().statusCode(400);
        como(admin).body(Map.of("senha", "novaprovisoria")).put("/api/usuarios/999999/senha")
                .then().statusCode(404);
    }

    @Test
    void recusaEmailRepetidoESenhaCurta() {
        criar(email, PROVISORIA).then().statusCode(201);
        criar(email.toUpperCase(), PROVISORIA).then().statusCode(409)
                .body("mensagem", containsString("Já existe"));
        criar("y" + email, "curta").then().statusCode(400);
    }

    private Response criar(String email, String senha) {
        return como(admin).body(novo(email, senha)).post("/api/usuarios");
    }

    private static Map<String, String> novo(String email, String senha) {
        return Map.of("nome", "Pessoa", "email", email, "papel", "USUARIO", "senha", senha);
    }

    private static Response trocar(String token, String atual, String nova) {
        return como(token).body(Map.of("senhaAtual", atual, "novaSenha", nova)).put("/api/auth/senha");
    }

    private static Response login(String email, String senha) {
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", senha))
                .post("/api/auth/login");
    }

    private static String token(String email, String senha) {
        return login(email, senha).then().statusCode(200).extract().cookie("access_token");
    }

    private static RequestSpecification como(String token) {
        return given().cookie("access_token", token).contentType(ContentType.JSON);
    }
}
