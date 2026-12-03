package particles;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;
import io.javalin.websocket.WsContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    private static final int TICKS_PER_SECOND = 60;
    private static final double DT = 1.0 / TICKS_PER_SECOND;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor();
    /** Running simulation timers, by WebSocket session id. */
    private static final Map<String, ScheduledFuture<?>> RUNNING = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(JSON, false));
            config.staticFiles.add("src/main/web", Location.EXTERNAL);
            config.routes.ws("/ws", ws -> {
                ws.onMessage(ctx -> start(ctx, ctx.messageAsClass(Start.class)));
                ws.onClose(ctx -> stop(ctx.sessionId()));
            });
        }).start(8080);
    }

    /** Creates a world from the browser's initial state and sends its balls back every tick. */
    private static void start(WsContext ctx, Start start) {
        stop(ctx.sessionId());
        var world = new AtomicReference<>(new World(start.config(), start.balls()));
        ScheduledFuture<?> timer = TIMER.scheduleAtFixedRate(() -> {
            try {
                var next = world.get().step(DT);
                ctx.send(Map.of("balls", next.balls()));
                world.set(next);
            } catch (Exception e) {
                e.printStackTrace();
                ctx.send(Map.of("error", String.valueOf(e)));
                stop(ctx.sessionId());
            }
        }, 0, 1_000_000 / TICKS_PER_SECOND, TimeUnit.MICROSECONDS);
        RUNNING.put(ctx.sessionId(), timer);
    }

    private static void stop(String sessionId) {
        ScheduledFuture<?> timer = RUNNING.remove(sessionId);
        if (timer != null) {
            timer.cancel(false);
        }
    }
}
