package pl.lodz.p.io.backend;

import lombok.AccessLevel;
import lombok.Getter;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureRestTestClient
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseIntegrationTests extends BaseTestcontainersTests {

    protected static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    @Getter(AccessLevel.PROTECTED)
    private MockMvc mockMvc;

    @Autowired
    @Getter(AccessLevel.PROTECTED)
    private RestTestClient restTestClient;
}
