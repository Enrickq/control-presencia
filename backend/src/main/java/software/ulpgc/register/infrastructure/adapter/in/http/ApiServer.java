package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.Javalin;

import java.util.List;
import java.util.Map;

public final class ApiServer {

    private ApiServer() {
    }

    public static Javalin create(List<RouteGroup> groups) {
        return Javalin.create(config -> {
            var routes = config.routes;
            routes.get("/api/v1/health", ctx -> ctx.json(Map.of("status", "UP")));
            groups.forEach(group -> group.addTo(routes));
            HttpErrors.register(routes);
        });
    }
}
