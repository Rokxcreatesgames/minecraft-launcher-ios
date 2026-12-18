package work.rokx.minecraftlauncher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

public class LaunchConfigResolver {
    private static final ObjectMapper JSON = new ObjectMapper();

    private static String version;
    private static String platform;
    private static Path gameDir;
    private static Path versionDir;
    private static Path librariesDir;
    private static Path assetsDir;
    private static Path nativesDir;

    public static void main(String[] args) throws Exception {
        version = args.length > 0 ? args[0] : "26.4.1";
        platform = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "windows";

        gameDir = Paths.get("game").toAbsolutePath().normalize();
        versionDir = gameDir.resolve("versions").resolve(version);
        librariesDir = gameDir.resolve("libraries");
        assetsDir = gameDir.resolve("assets");
        nativesDir = gameDir.resolve("natives").resolve(version);

        Path metadataFile = versionDir.resolve(version + ".json");

        if (!Files.exists(metadataFile)) {
            throw new IllegalStateException("Version metadata not found: " + metadataFile);
        }

        JsonNode metadata = JSON.readTree(metadataFile.toFile());

        System.out.println("MINECRAFT LAUNCH CONFIGURATION");
        System.out.println("Version: " + version);
        System.out.println("Platform: " + platform);

        List<String> classpath = new ArrayList<>();
        List<String> missingLibraries = new ArrayList<>();
        List<String> nativeLibraries = new ArrayList<>();

        JsonNode libraries = metadata.path("libraries");

        for (JsonNode library : libraries) {
            if (!allowed(library.path("rules"))) continue;

            JsonNode downloads = library.path("downloads");
            JsonNode artifact = downloads.path("artifact");

            if (artifact.hasNonNull("path")) {
                Path jar = librariesDir.resolve(artifact.path("path").asText()).normalize();

                if (jar.startsWith(librariesDir) && Files.exists(jar)) {
                    classpath.add(jar.toString());
                } else {
                    missingLibraries.add(jar.toString());
                }
            }

            JsonNode classifiers = downloads.path("classifiers");
            JsonNode natives = library.path("natives");

            if (natives.isObject()) {
                String nativeKey = natives.path(platform).asText("");

                if (!nativeKey.isEmpty()) {
                    String arch = System.getProperty("os.arch", "").contains("64") ? "64" : "32";
                    nativeKey = nativeKey.replace("${arch}", arch);

                    JsonNode nativeArtifact = classifiers.path(nativeKey);

                    if (nativeArtifact.hasNonNull("path")) {
                        Path nativeJar = librariesDir.resolve(nativeArtifact.path("path").asText()).normalize();

                        if (nativeJar.startsWith(librariesDir)) {
                            nativeLibraries.add(nativeJar.toString());
                        }
                    }
                }
            }
        }

        Path clientJar = versionDir.resolve(version + ".jar");
        if (!Files.exists(clientJar)) {
            throw new IllegalStateException("Minecraft client JAR is missing: " + clientJar);
        }
        classpath.add(clientJar.toString());

        String separator = System.getProperty("path.separator");
        String classpathString = String.join(separator, classpath);

        String assetIndex = metadata.path("assets").asText(
            metadata.path("assetIndex").path("id").asText(version)
        );

        Map<String, String> replacements = new HashMap<>();
        replacements.put("version_name", version);
        replacements.put("version_type", metadata.path("type").asText("release"));
        replacements.put("game_directory", gameDir.toString());
        replacements.put("assets_root", assetsDir.toString());
        replacements.put("assets_index_name", assetIndex);
        replacements.put("natives_directory", nativesDir.toString());
        replacements.put("library_directory", librariesDir.toString());
        replacements.put("classpath", classpathString);
        replacements.put("classpath_separator", separator);
        replacements.put("launcher_name", "minecraft Launcher");
        replacements.put("launcher_version", "1.0");
        replacements.put("user_type", "msa");
        replacements.put("clientid", "");
        replacements.put("auth_player_name", "${auth_player_name}");
        replacements.put("auth_uuid", "${auth_uuid}");
        replacements.put("auth_access_token", "${auth_access_token}");
        replacements.put("auth_xuid", "${auth_xuid}");

        ArrayNode gameArguments = JSON.createArrayNode();
        ArrayNode jvmArguments = JSON.createArrayNode();

        JsonNode arguments = metadata.path("arguments");

        addArguments(arguments.path("game"), gameArguments, replacements);
        addArguments(arguments.path("jvm"), jvmArguments, replacements);

        if (arguments.path("game").isMissingNode()) {
            String legacy = metadata.path("minecraftArguments").asText("");
            for (String part : legacy.split("\\s+")) {
                if (!part.isBlank()) gameArguments.add(replace(part, replacements));
            }
        }

        String mainClass = metadata.path("mainClass").asText("");

        ObjectNode output = JSON.createObjectNode();
        output.put("version", version);
        output.put("platform", platform);
        output.put("mainClass", mainClass);
        output.put("gameDirectory", gameDir.toString());
        output.put("clientJar", clientJar.toString());
        output.put("assetsDirectory", assetsDir.toString());
        output.put("assetsIndex", assetIndex);
        output.put("classpath", classpathString);
        output.set("classpathEntries", toArray(classpath));
        output.set("nativeLibraries", toArray(nativeLibraries));
        output.set("missingLibraries", toArray(missingLibraries));
        output.set("gameArguments", gameArguments);
        output.set("jvmArguments", jvmArguments);

        Files.createDirectories(versionDir);
        Path outputFile = versionDir.resolve("launch-profile.json");
        JSON.writerWithDefaultPrettyPrinter().writeValue(outputFile.toFile(), output);

        System.out.println();
        System.out.println("Main class: " + mainClass);
        System.out.println("Classpath entries: " + classpath.size());
        System.out.println("Native libraries listed: " + nativeLibraries.size());
        System.out.println("Missing library files: " + missingLibraries.size());
        System.out.println("Game arguments: " + gameArguments.size());
        System.out.println("JVM arguments: " + jvmArguments.size());
        System.out.println();
        System.out.println("LAUNCH PROFILE CREATED");
        System.out.println(outputFile.toAbsolutePath());

        if (!missingLibraries.isEmpty()) {
            System.out.println();
            System.out.println("WARNING: Some library files are missing.");
            for (String missing : missingLibraries) {
                System.out.println("MISSING: " + missing);
            }
        }
    }

    private static void addArguments(JsonNode source, ArrayNode target,
                                     Map<String, String> replacements) {
        if (!source.isArray()) return;

        for (JsonNode item : source) {
            if (item.isTextual()) {
                target.add(replace(item.asText(), replacements));
                continue;
            }

            if (!item.isObject() || !allowed(item.path("rules"))) continue;

            JsonNode value = item.path("value");

            if (value.isTextual()) {
                target.add(replace(value.asText(), replacements));
            } else if (value.isArray()) {
                for (JsonNode entry : value) {
                    if (entry.isTextual()) {
                        target.add(replace(entry.asText(), replacements));
                    }
                }
            }
        }
    }

    private static boolean allowed(JsonNode rules) {
        if (!rules.isArray() || rules.isEmpty()) return true;

        boolean result = false;

        for (JsonNode rule : rules) {
            if (!matches(rule)) continue;
            result = rule.path("action").asText("allow").equals("allow");
        }

        return result;
    }

    private static boolean matches(JsonNode rule) {
        JsonNode os = rule.path("os");

        if (os.isObject()) {
            String expected = os.path("name").asText("");
            if (!expected.isEmpty() && !expected.equals(platform)) return false;

            String arch = os.path("arch").asText("");
            if (!arch.isEmpty() && !Pattern.matches(arch, System.getProperty("os.arch", ""))) {
                return false;
            }

            String osVersion = os.path("version").asText("");
            if (!osVersion.isEmpty() &&
                !Pattern.compile(osVersion).matcher(System.getProperty("os.version", "")).find()) {
                return false;
            }
        }

        JsonNode features = rule.path("features");
        if (features.isObject() && !features.isEmpty()) return false;

        return true;
    }

    private static String replace(String value, Map<String, String> replacements) {
        String result = value;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace("${" + entry.getKey() + "}", entry.getValue());
        }

        return result;
    }

    private static ArrayNode toArray(List<String> values) {
        ArrayNode array = JSON.createArrayNode();
        for (String value : values) array.add(value);
        return array;
    }
}