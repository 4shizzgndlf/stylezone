package dk.ek.stylezone.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Development only. Never forwards live events or persists signing secrets. */
@Component
public class LocalStripeListener {
    private static final Logger log = LoggerFactory.getLogger(LocalStripeListener.class);
    private static final String EVENTS = "checkout.session.completed,checkout.session.async_payment_succeeded,"
            + "checkout.session.async_payment_failed,checkout.session.expired";
    private Process listener;

    public String signingSecret(String key, String configured, String baseUrl) {
        if (!configured.isBlank() || !(key.startsWith("rk_test_") || key.startsWith("sk_test_"))) {
            return configured;
        }
        String appData = System.getenv("LOCALAPPDATA");
        if (appData == null) return "";
        Path cli = Path.of(appData, "Stylezone", "stripe-cli-1.57.0", "stripe.exe");
        if (!Files.isRegularFile(cli)) return "";
        try {
            URI url = URI.create(baseUrl);
            if (!"http".equals(url.getScheme()) || url.getHost() == null
                    || !Set.of("localhost", "127.0.0.1").contains(url.getHost())
                    || url.getPort() < 1 || url.getRawUserInfo() != null
                    || !Set.of("", "/").contains(url.getPath()) || url.getQuery() != null
                    || url.getFragment() != null) return "";
            String target = "http://127.0.0.1:" + url.getPort() + "/stripe/webhook";
            Process probe = command(cli, key, "--print-secret").start();
            try {
                if (!probe.waitFor(12, TimeUnit.SECONDS) || probe.exitValue() != 0) {
                    log.warn("Stripe CLI could not start a sandbox session. Check test key permissions.");
                    return "";
                }
                String secret = new String(probe.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                if (!secret.matches("whsec_[A-Za-z0-9]+")) return "";
                listener = command(cli, key, "--events", EVENTS, "--forward-to", target)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
                listener.onExit().thenRun(() -> log.info("Local Stripe listener stopped."));
                log.info("Starting Stripe sandbox event forwarding to {}", target);
                return secret;
            } finally {
                probe.destroy();
            }
        } catch (IOException | IllegalArgumentException ex) {
            log.warn("Local Stripe listener unavailable. Check the CLI installation and base URL.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return "";
    }

    private ProcessBuilder command(Path cli, String key, String... options) {
        var command = new ProcessBuilder(cli.toString(), "listen", "--skip-update");
        command.command().addAll(List.of(options));
        command.environment().keySet().retainAll(Set.of("SystemRoot", "USERPROFILE", "APPDATA",
                "LOCALAPPDATA", "TEMP", "TMP", "WINDIR", "SYSTEMROOT"));
        command.environment().put("STRIPE_API_KEY", key);
        command.redirectError(ProcessBuilder.Redirect.DISCARD);
        command.redirectInput(ProcessBuilder.Redirect.from(new java.io.File("NUL")));
        return command;
    }

    @PreDestroy
    public void stop() {
        if (listener != null) listener.destroy();
    }
}
