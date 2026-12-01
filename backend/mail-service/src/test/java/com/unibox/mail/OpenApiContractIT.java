package com.unibox.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.swagger.v3.core.util.Json;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Keeps the contract used to generate the frontend client in step with the code. Run with {@code
 * -Dopenapi.update=true} to rewrite the snapshot after an intended API change.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class OpenApiContractIT {

    private static final Path SNAPSHOT = Path.of("../../frontend/openapi/mail.json");

    @Autowired private MockMvc mockMvc;

    @Test
    void contractMatchesTheFrontendSnapshot() throws Exception {
        String json =
                mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        JsonNode contract = Json.mapper().readTree(json);
        // The server URL depends on where the service runs, not on the contract.
        ((ObjectNode) contract).remove("servers");
        String current = Json.pretty(contract) + "\n";

        String previous = Files.exists(SNAPSHOT) ? Files.readString(SNAPSHOT) : null;
        if (!current.equals(previous)) {
            // Rewritten so that the change can be reviewed with git diff and committed.
            Files.createDirectories(SNAPSHOT.getParent());
            Files.writeString(SNAPSHOT, current);
        }
        assertThat(current)
                .as(
                        "The OpenAPI contract changed and %s was rewritten: review and commit it,"
                                + " then run npm run api:generate in frontend/",
                        SNAPSHOT)
                .isEqualTo(previous);
    }
}
