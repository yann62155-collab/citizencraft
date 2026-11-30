package fr.citizen.citizencraft.server;

import fr.citizen.citizencraft.network.OpenCraftPayload;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Lit les fichiers de config des autres mods Citizen pour que /craft affiche les vraies regles du serveur. */
public final class ServerConfigs {

    private static final long MAX_BYTES = 200_000;

    private ServerConfigs() {}

    public static Map<String, String> read() {
        Map<String, String> out = new HashMap<>();
        Path dir = FMLPaths.CONFIGDIR.get();
        put(out, OpenCraftPayload.METIERS, dir.resolve("citizenmetiers.json"));
        put(out, OpenCraftPayload.REALISME, dir.resolve("citizenrealisme").resolve("realisme.json"));
        put(out, OpenCraftPayload.NOURRITURE, dir.resolve("citizennourriture.json"));
        return out;
    }

    private static void put(Map<String, String> out, String key, Path file) {
        try {
            if (Files.isRegularFile(file) && Files.size(file) <= MAX_BYTES) {
                out.put(key, Files.readString(file, StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
            // fichier illisible : le client utilisera les regles par defaut
        }
    }
}
