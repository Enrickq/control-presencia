package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;

import java.time.format.DateTimeParseException;
import java.util.Map;

final class HttpErrors {

    private HttpErrors() {
    }

    static void register(RoutesConfig routes) {
        routes.exception(IllegalArgumentException.class, (error, ctx) -> reply(ctx, 400, "BAD_REQUEST", error.getMessage()));
        routes.exception(DateTimeParseException.class, (error, ctx) -> reply(ctx, 400, "INVALID_DATE", "Expected YYYY-MM-DD"));
        routes.exception(IllegalStateException.class, (error, ctx) -> reply(ctx, 409, "CONFLICT", error.getMessage()));
        routes.exception(NotFoundResponse.class, (error, ctx) -> reply(ctx, 404, "NOT_FOUND", error.getMessage()));
    }

    private static void reply(Context ctx, int status, String error, String message) {
        ctx.status(status);
        ctx.json(Map.of("error", error, "message", message));
    }
}
