package work.rokx.minecraftlauncher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ManifestInstaller {

    private static final String MANIFEST_URL =
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final HttpClient HTTP = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(java.time.Duration.ofSeconds(30))
        .build();

    private static final Path GAME = Paths.get("game");

    public static void main(String[] args) throws Exception {

        String requested = args.length == 0 ? "latest" : args[0];

        System.out.println("MINECRAFT LAUNCHER");
        System.out.println("Fetching official Mojang metadata...");

        JsonNode manifest = getJson(MANIFEST_URL);

        String version = requested.equalsIgnoreCase("latest")
            ? manifest.path("latest").path("release").asText()
            : requested;

        JsonNode entry = null;

        for (JsonNode item : manifest.path("versions")) {
            if (item.path("id").asText().equals(version)) {
                entry = item;
                break;
            }
        }

        if (entry == null) {
            throw new IllegalArgumentException("Unknown version: " + version);
        }

        JsonNode metadata = getJson(entry.path("url").asText());

        Path versionDir = GAME.resolve("versions").resolve(version);
        Files.createDirectories(versionDir);

        JSON.writerWithDefaultPrettyPrinter().writeValue(
            versionDir.resolve(version + ".json").toFile(),
            metadata
        );

        JsonNode client = metadata.path("downloads").path("client");

        if (client.isMissingNode()) {
            throw new IllegalStateException("Client JAR unavailable.");
        }

        System.out.println("Downloading official client JAR...");

        downloadVerified(
            client.path("url").asText(),
            versionDir.resolve(version + ".jar"),
            client.path("sha1").asText()
        );

        System.out.println("Downloading libraries...");

        List<DownloadTask> libraries = new ArrayList<>();

        for (JsonNode library : metadata.path("libraries")) {

            JsonNode artifact = library.path("downloads").path("artifact");

            if (artifact.isMissingNode()) continue;

            String url = artifact.path("url").asText();
            String path = artifact.path("path").asText();
            String hash = artifact.path("sha1").asText();

            if (url.isBlank() || path.isBlank()) continue;

            libraries.add(new DownloadTask(
                url,
                safePath(GAME.resolve("libraries"), path),
                hash
            ));
        }

        downloadAll(libraries);

        System.out.println("Downloading asset index...");

        JsonNode assetIndex = metadata.path("assetIndex");

        String indexId = assetIndex.path("id").asText();

        Path indexes = GAME.resolve("assets").resolve("indexes");
        Files.createDirectories(indexes);

        Path indexFile = indexes.resolve(indexId + ".json");

        downloadVerified(
            assetIndex.path("url").asText(),
            indexFile,
            assetIndex.path("sha1").asText()
        );

        JsonNode index = JSON.readTree(indexFile.toFile());

        System.out.println("Downloading assets...");

        List<DownloadTask> assets = new ArrayList<>();

        var fields = index.path("objects").fields();

        while (fields.hasNext()) {

            JsonNode object = fields.next().getValue();

            String hash = object.path("hash").asText();

            if (hash.length() != 40) continue;

            String url =
                "https://resources.download.minecraft.net/"
                + hash.substring(0, 2) + "/" + hash;

            Path destination = GAME.resolve("assets")
                .resolve("objects")
                .resolve(hash.substring(0, 2))
                .resolve(hash);

            assets.add(new DownloadTask(url, destination, hash));
        }

        downloadAll(assets);

        System.out.println();
        System.out.println("INSTALLATION COMPLETE");
        System.out.println("Minecraft: " + version);
        System.out.println("Java required: " +
            metadata.path("javaVersion").path("majorVersion").asInt(-1));
        System.out.println("Libraries: " + libraries.size());
        System.out.println("Assets: " + assets.size());
        System.out.println("Directory: " + GAME.toAbsolutePath());
    }

    private record DownloadTask(
        String url,
        Path destination,
        String sha1
    ) {}

    private static void downloadAll(List<DownloadTask> tasks)
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(8);
        AtomicInteger completed = new AtomicInteger();

        try {

            List<Future<?>> futures = new ArrayList<>();

            for (DownloadTask task : tasks) {

                futures.add(executor.submit(() -> {
                    try {
                        downloadVerified(
                            task.url(),
                            task.destination(),
                            task.sha1()
                        );

                        int count = completed.incrementAndGet();

                        if (count % 100 == 0 || count == tasks.size()) {
                            System.out.println(
                                "Verified " + count + "/" + tasks.size()
                            );
                        }

                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }));
            }

            for (Future<?> future : futures) future.get();

        } finally {
            executor.shutdownNow();
        }
    }

    private static void downloadVerified(
        String url,
        Path destination,
        String expectedSha1
    ) throws Exception {

        Files.createDirectories(destination.getParent());

        if (Files.exists(destination)
                && !expectedSha1.isBlank()
                && sha1(destination).equalsIgnoreCase(expectedSha1)) {
            return;
        }

        Path temporary = destination.resolveSibling(
            destination.getFileName() + ".part"
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(java.time.Duration.ofMinutes(5))
            .header("User-Agent", "minecraft-Launcher/1.0")
            .GET()
            .build();

        HttpResponse<InputStream> response = HTTP.send(
            request,
            HttpResponse.BodyHandlers.ofInputStream()
        );

        try (InputStream input = response.body()) {

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                    "HTTP " + response.statusCode()
                );
            }

            Files.copy(
                input,
                temporary,
                StandardCopyOption.REPLACE_EXISTING
            );
        }

        if (!expectedSha1.isBlank()
                && !sha1(temporary).equalsIgnoreCase(expectedSha1)) {

            Files.deleteIfExists(temporary);
            throw new SecurityException("SHA-1 verification failed: " + url);
        }

        Files.move(
            temporary,
            destination,
            StandardCopyOption.REPLACE_EXISTING
        );
    }

    private static JsonNode getJson(String url) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(java.time.Duration.ofSeconds(60))
            .GET()
            .build();

        HttpResponse<String> response = HTTP.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                "HTTP error: " + response.statusCode()
            );
        }

        return JSON.readTree(response.body());
    }

    private static String sha1(Path file) throws Exception {

        MessageDigest digest = MessageDigest.getInstance("SHA-1");

        try (InputStream input = Files.newInputStream(file)) {

            byte[] buffer = new byte[16384];
            int count;

            while ((count = input.read(buffer)) != -1) {
                digest.update(buffer, 0, count);
            }
        }

        return HexFormat.of().formatHex(digest.digest());
    }

    private static Path safePath(Path root, String relative) {

        Path base = root.toAbsolutePath().normalize();
        Path result = base.resolve(relative).normalize();

        if (!result.startsWith(base)) {
            throw new SecurityException("Invalid download path.");
        }

        return result;
    }
}