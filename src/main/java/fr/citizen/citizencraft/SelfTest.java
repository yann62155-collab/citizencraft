package fr.citizen.citizencraft;

import com.mojang.logging.LogUtils;
import fr.citizen.citizencraft.client.MetiersRules;
import fr.citizen.citizencraft.network.OpenCraftPayload;
import fr.citizen.citizencraft.server.ServerConfigs;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Set;

/**
 * Autotest lance par GitHub Actions (-Dcitizencraft.selftest=true) : demarre un vrai serveur NeoForge 21.1.215,
 * verifie le mod cote serveur (commandes, paquet reseau, regles des metiers), puis arrete le serveur.
 * MetiersRules ne depend d'aucune classe client : on peut le tester ici.
 */
public final class SelfTest {

    private static final Logger LOG = LogUtils.getLogger();

    private SelfTest() {}

    private static boolean check(String what, boolean ok) {
        LOG.info("[test] {} : {}", what, ok ? "OK" : "ERREUR");
        return ok;
    }

    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("citizencraft.selftest")) return;
        MinecraftServer server = event.getServer();
        boolean ok = true;
        try {
            for (String cmd : new String[]{"craft", "recettes"}) {
                ok &= check("commande /" + cmd, server.getCommands().getDispatcher().getRoot().getChild(cmd) != null);
            }
            ok &= check("configuration", CraftConfig.JOIN_MESSAGE_ENABLED.get() != null);

            // Paquet : aller-retour encodage / decodage avec une config de test
            Map<String, String> configs = new java.util.HashMap<>(ServerConfigs.read());
            configs.put("test", "{\"regles\":[]}");
            ByteBuf buf = Unpooled.buffer();
            OpenCraftPayload.STREAM_CODEC.encode(buf, new OpenCraftPayload(configs));
            OpenCraftPayload back = OpenCraftPayload.STREAM_CODEC.decode(buf);
            ok &= check("paquet open_craft (aller-retour)", back.configs().equals(configs));

            // Regles des metiers (valeurs par defaut de Citizen Metiers)
            MetiersRules r = MetiersRules.load(null, null);
            ok &= check("armure -> forgeron", r.allowedFor(new ItemStack(Items.IRON_CHESTPLATE)).equals(Set.of("forgeron")));
            ok &= check("arc -> menuisier", r.allowedFor(new ItemStack(Items.BOW)).equals(Set.of("menuisier")));
            ok &= check("pain -> restaurant/taverne", r.allowedFor(new ItemStack(Items.BREAD)).equals(Set.of("restaurant", "taverne")));
            ok &= check("baton -> libre", r.allowedFor(new ItemStack(Items.STICK)).isEmpty());
            ok &= check("morue cuite -> poissonnier", r.allowedFor(new ItemStack(Items.COOKED_COD)).contains("poissonnier"));
            ok &= check("bloc fumoir reserve", r.blockRule("minecraft:smoker") != null);
            ok &= check("table de craft -> libre", r.allowedFor(new ItemStack(Items.CRAFTING_TABLE)).isEmpty());

            // Meme chose avec un fichier JSON (format de citizenmetiers.json)
            MetiersRules j = MetiersRules.load("{\"metiers\":{\"forgeron\":{\"nom\":\"Forge\"}},"
                    + "\"regles\":[{\"nom\":\"Armures\",\"metiers\":[\"forgeron\"],\"categories\":[\"armure\"]}],\"blocs\":[]}", null);
            ok &= check("lecture citizenmetiers.json", j.fromServer
                    && j.names(j.allowedFor(new ItemStack(Items.IRON_HELMET))).equals(java.util.List.of("Forge")));

            // Mods entiers reserves (modsReserves, ex. Create -> concessionnaire)
            MetiersRules m = MetiersRules.load("{\"modsReserves\":[{\"nom\":\"Test\",\"metiers\":[\"concessionnaire\"],"
                    + "\"mods\":[\"minecraft\"]}]}", null);
            ok &= check("modsReserves (mod entier)", m.allowedFor(new ItemStack(Items.STICK)).contains("concessionnaire"));
            ok &= check("defauts : concessionnaire connu", r.metierNames.containsKey("concessionnaire"));
        } catch (Throwable t) {
            LOG.error("[test] exception", t);
            ok = false;
        }
        LOG.info(ok ? "SELFTEST OK" : "SELFTEST ECHEC");
        server.halt(false);
    }
}
