package me.machihatten.terrain.update;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;

/** Metadata only. This class never requests a JAR or writes to the mods directory. */
public final class UpdateHttpClient {
    public static final URI ENDPOINT = URI.create("https://dejvax-city-building.dejvax.workers.dev/api/updates");
    public static final int MAX_BYTES = 1_048_576;
    public static String fetch() throws IOException, InterruptedException { return fetch(ENDPOINT, Duration.ofSeconds(8)); }
    public static String fetch(URI endpoint, Duration timeout) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build()) {
            HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(timeout)
                .header("Accept", "application/json").header("User-Agent", "Dejvax-Terrain-Tools-Update-Checker").GET().build();
            HttpResponse<byte[]> response = client.send(request, info -> new LimitedBody());
            if (response.statusCode() != 200) throw new IOException("Update HTTP status " + response.statusCode());
            return new String(response.body(), StandardCharsets.UTF_8);
        }
    }
    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> delegate = HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription subscription;
        private long bytes;
        private boolean failed;
        public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
        public void onSubscribe(Flow.Subscription value) { subscription = value; delegate.onSubscribe(value); }
        public void onNext(List<ByteBuffer> buffers) {
            if (failed) return;
            for (ByteBuffer buffer : buffers) bytes += buffer.remaining();
            if (bytes > MAX_BYTES) { failed = true; subscription.cancel(); delegate.onError(new IOException("Update response too large")); }
            else delegate.onNext(buffers);
        }
        public void onError(Throwable error) { if (!failed) delegate.onError(error); }
        public void onComplete() { if (!failed) delegate.onComplete(); }
    }
    private UpdateHttpClient() {}
}
