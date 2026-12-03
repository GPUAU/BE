package com.gpumarket.domain.simulation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "DATABASE_URL=jdbc:h2:mem:contractscenario;MODE=PostgreSQL",
      "DATABASE_USER=sa",
      "DATABASE_PASSWORD="
    })
@ActiveProfiles("local")
class ContractPriceScenarioHttpTest {
  private static final String PATH = "/api/v1/contract-price-scenarios";

  @Autowired TestRestTemplate http;

  @Test
  void returnsOnePricePathPerRequestedPathForTheContractTerm() {
    var response = post(request(60, 200, "0.5"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode result = response.getBody().path("result");
    assertThat(result.path("metadata").path("nPaths").asInt()).isEqualTo(200);
    assertThat(result.path("metadata").path("isSample").asBoolean()).isFalse();
    assertThat(result.path("metadata").path("datasetVersion").asText())
        .isEqualTo("getdeploying-b300-ondemand-2026-11");
    JsonNode paths = result.path("paths");
    assertThat(paths.size()).isEqualTo(200);
    assertThat(paths.get(0).path("prices").size()).isEqualTo(61);
    assertThat(paths.get(0).path("prices").get(0).asDouble()).isEqualTo(5.51);
  }

  @Test
  void rejectsOutOfRangeAssumptions() {
    assertThat(post(request(36, 200, "1.5")).getStatusCode().value()).isEqualTo(422);
    assertThat(post(request(72, 200, "0.5")).getStatusCode().is4xxClientError()).isTrue();
    assertThat(post(request(36, 50, "0.5")).getStatusCode().is4xxClientError()).isTrue();
  }

  @Test
  void usesTheChosenModelsPublicHistoryForMonthlyMoves() {
    var b300 = post(withModel(request(36, 200, "0.5"), "B300")).getBody().path("result");
    var h100 = post(withModel(request(36, 200, "0.5"), "h100")).getBody().path("result");
    var b200 = post(withModel(request(36, 200, "0.5"), "B200")).getBody().path("result");

    assertThat(h100.path("metadata").path("datasetVersion").asText())
        .isEqualTo("getdeploying-h100-ondemand-2026-11");
    assertThat(b200.path("metadata").path("datasetVersion").asText())
        .isEqualTo("getdeploying-b200-ondemand-2026-11");
    assertThat(h100.path("metadata").path("historyHash").asText())
        .isNotEqualTo(b300.path("metadata").path("historyHash").asText());
    // 같은 시드·가정이라도 모델 이력이 다르면 경로가 달라진다
    assertThat(h100.path("paths").get(0).path("prices"))
        .isNotEqualTo(b300.path("paths").get(0).path("prices"));
  }

  @Test
  void defaultsToB300AndRejectsUnknownModels() {
    var none = post(request(36, 200, "0.5")).getBody().path("result");
    assertThat(none.path("metadata").path("datasetVersion").asText())
        .isEqualTo("getdeploying-b300-ondemand-2026-11");
    assertThat(post(withModel(request(36, 200, "0.5"), "A100")).getStatusCode().is4xxClientError())
        .isTrue();
  }

  private static String withModel(String body, String model) {
    return body.replace(
        "\"volatilityScale\":0.5}", "\"volatilityScale\":0.5,\"model\":\"" + model + "\"}");
  }

  private static String request(int months, int paths, String riseProbability) {
    return """
    {"basePrice":5.51,"termMonths":%d,"nPaths":%d,"seed":20261129,
     "dropMonthTri":[2,6,18],"dropSizeTri":[0.35,0.42,0.49],
     "riseProbability":%s,"riseSizeTri":[0.05,0.12,0.25],
     "noDropProbability":0.15,"volatilityScale":0.5}
    """
        .formatted(months, paths, riseProbability);
  }

  private ResponseEntity<JsonNode> post(String body) {
    var headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    return http.postForEntity(PATH, new HttpEntity<>(body, headers), JsonNode.class);
  }
}
