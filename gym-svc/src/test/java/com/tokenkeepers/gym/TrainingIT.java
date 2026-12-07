package com.tokenkeepers.gym;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.skyscreamer.jsonassert.Customization;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.skyscreamer.jsonassert.comparator.CustomComparator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * POST /trainings against the four analytics-svc outcomes (infrastructure: see ContainerizedEnvironmentTest).
 *
 * Every WireMock stub matches the EXACT request body gym-svc must send, and the scenario is picked by trainerId.
 * If gym-svc sends a different body, no stub matches, WireMock answers 404 and the test fails:
 * the stubs double as a check of the outgoing contract.
 */
class TrainingIT extends ContainerizedEnvironmentTest {

    @Autowired
    TrainingRepository trainingRepository;

    @BeforeEach
    void cleanDatabase() {
        trainingRepository.deleteAll();
    }

    /**
     * scenario = folder in src/test/resources/scenarios (request.json + expected-response.json)
     * and the status the matching WireMock stub returns.
     */
    @ParameterizedTest(name = "analytics returns {0} -> gym returns {1}, {2} row(s) stored")
    @CsvSource({
            "200, 200, 1",   // happy path: training stored
            "400, 400, 0",   // analytics rejected it    -> rolled back
            "500, 500, 0",   // analytics crashed        -> rolled back
            "503, 503, 0",   // analytics unavailable    -> rolled back
    })
    void createTraining(String scenario, int expectedStatus, long expectedRows) throws Exception {
        String request = readResource("scenarios/" + scenario + "/request.json");
        String expectedResponse = readResource("scenarios/" + scenario + "/expected-response.json");

        String responseBody = rest.post().uri("/trainings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .exchange()
                .expectStatus().isEqualTo(expectedStatus)
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        JSONAssert.assertEquals(expectedResponse, responseBody, ignoring("trainingId"));
        assertThat(trainingRepository.count()).isEqualTo(expectedRows);
    }

    /** STRICT comparison, except the given fields (random values) */
    private static CustomComparator ignoring(String... fields) {
        Customization[] customizations = new Customization[fields.length];
        for (int i = 0; i < fields.length; i++) {
            customizations[i] = new Customization(fields[i], (actual, expected) -> true);
        }
        return new CustomComparator(JSONCompareMode.STRICT, customizations);
    }
}
