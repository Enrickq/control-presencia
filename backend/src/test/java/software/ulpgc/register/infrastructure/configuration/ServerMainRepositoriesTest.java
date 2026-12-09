package software.ulpgc.register.infrastructure.configuration;

import io.javalin.Javalin;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

class ServerMainRepositoriesTest {

    @Test
    void serverWorksWithAnotherFamilyOfRepositories() throws Exception {
        Javalin server = ServerMain.createServer(new InMemoryRepositories()).start("127.0.0.1", 0);
        try {
            String api = "http://127.0.0.1:" + server.port() + "/api/v1/employees";
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> created = client.send(HttpRequest.newBuilder(URI.create(api))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"id\":\"E-1\",\"name\":\"Ana\"}"))
                    .build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> found = client.send(HttpRequest.newBuilder(URI.create(api + "/E-1")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(created.statusCode()).isEqualTo(201);
            assertThat(found.statusCode()).isEqualTo(200);
            assertThat(found.body()).contains("Ana");
        } finally {
            server.stop();
        }
    }
}
