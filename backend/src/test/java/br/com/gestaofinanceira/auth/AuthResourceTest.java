package br.com.gestaofinanceira.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.http.Cookie;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AuthResourceTest {

    private static final String EMAIL = "admin@gestao.local";
    private static final String SENHA = "admin123";

    private static Response login(String email, String senha) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "senha", senha))
                .post("/api/auth/login");
    }

    @Test
    void loginCriaCookieProtegidoENaoExpoeSenhaNemToken() {
        Response resposta = login(EMAIL, SENHA);
        Cookie cookie = resposta.getDetailedCookie("access_token");

        resposta.then().statusCode(200)
                .body("email", equalTo(EMAIL))
                .body("papel", equalTo("ADMIN"))
                .body("keySet()", containsInAnyOrder("id", "nome", "email", "papel", "senhaProvisoria"))
                .body(not(containsString(cookie.getValue())));
        assertTrue(cookie.isHttpOnly());
        assertEquals("Strict", cookie.getSameSite());
        assertEquals("/api", cookie.getPath());
        assertEquals(3600, cookie.getMaxAge());
    }

    @Test
    void emailNaoDiferenciaMaiusculas() {
        login("Admin@Gestao.Local", SENHA).then().statusCode(200);
    }

    @Test
    void recusaCredenciaisInvalidasDaMesmaForma() {
        Response senhaErrada = login(EMAIL, "errada");
        Response emailInexistente = login("ninguem@gestao.local", SENHA);

        assertEquals(401, senhaErrada.statusCode());
        assertEquals(401, emailInexistente.statusCode());
        assertEquals(senhaErrada.asString(), emailInexistente.asString());
        assertTrue(senhaErrada.getCookies().isEmpty());
    }

    @Test
    void recusaDadosMalformados() {
        login("nao-e-email", "").then().statusCode(400);
        given().contentType(ContentType.JSON).post("/api/auth/login").then().statusCode(400);
    }

    @Test
    void retornaUsuarioAtualComCookie() {
        given().get("/api/auth/me").then().statusCode(401);
        given().cookie("access_token", login(EMAIL, SENHA).getCookie("access_token"))
                .get("/api/auth/me")
                .then().statusCode(200).body("email", equalTo(EMAIL));
    }

    @Test
    void cookieInvalidoNaoImpedeLoginNemLogout() {
        given().cookie("access_token", "invalido").get("/api/auth/me").then().statusCode(401);
        given().cookie("access_token", "invalido").contentType(ContentType.JSON)
                .body(Map.of("email", EMAIL, "senha", SENHA))
                .post("/api/auth/login").then().statusCode(200);

        Response logout = given().cookie("access_token", "invalido").post("/api/auth/logout");
        assertEquals(204, logout.statusCode());
        assertEquals(0, logout.getDetailedCookie("access_token").getMaxAge());
    }
}
