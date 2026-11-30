package fr.citizen.citizencraft.network;

import fr.citizen.citizencraft.CitizenCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

/**
 * Paquet serveur -> client : "ouvre le Livre des Recettes".
 * Les recettes sont deja synchronisees par Minecraft ; le paquet transporte en plus les fichiers de config
 * du serveur utiles a l'affichage (citizenmetiers.json, realisme.json, citizennourriture.json).
 */
public record OpenCraftPayload(Map<String, String> configs) implements CustomPacketPayload {

    public static final String METIERS = "metiers";
    public static final String REALISME = "realisme";
    public static final String NOURRITURE = "nourriture";

    private static final int MAX_FILE = 262_144;

    public static final CustomPacketPayload.Type<OpenCraftPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CitizenCraft.MOD_ID, "open_craft"));

    public static final StreamCodec<ByteBuf, OpenCraftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(64), ByteBufCodecs.stringUtf8(MAX_FILE), 16),
            OpenCraftPayload::configs,
            OpenCraftPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenCraftPayload payload, IPayloadContext context) {
        // Code client uniquement : ClientHooks n'est jamais charge sur le serveur dedie.
        context.enqueueWork(() -> fr.citizen.citizencraft.client.ClientHooks.openCraftScreen(payload.configs()));
    }
}
