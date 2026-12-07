package br.com.gestaofinanceira;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ConfiguracaoSegurancaTest {

    private static final String URL = "/api/teste/protegido";

    @Test
    void aceitaPreflightDoFrontendComCredenciais() {
        given().header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type")
                .when().options(URL)
                .then().statusCode(200)
                .header("Access-Control-Allow-Origin", equalTo("http://localhost:4200"))
                .header("Access-Control-Allow-Credentials", equalTo("true"));
    }

    @Test
    void naoLiberaOutrasOrigens() {
        given().header("Origin", "http://malicioso.example")
                .header("Access-Control-Request-Method", "POST")
                .when().options(URL)
                .then().header("Access-Control-Allow-Origin", nullValue());
    }

    @Test
    void recusaRequisicaoSemCookie() {
        given().when().get(URL).then().statusCode(401);
    }

    @Test
    void autenticaComJwtNoCookie() {
        String token = Jwt.upn("ana@example.com").sign();
        given().cookie("access_token", token)
                .when().get(URL)
                .then().statusCode(200).body(equalTo("ana@example.com"));
    }
}
