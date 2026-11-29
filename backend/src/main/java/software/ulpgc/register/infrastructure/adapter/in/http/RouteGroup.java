package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;

public interface RouteGroup {
    void addTo(RoutesConfig routes);
}
