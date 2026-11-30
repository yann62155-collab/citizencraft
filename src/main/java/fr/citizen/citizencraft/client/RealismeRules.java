package fr.citizen.citizencraft.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;

/**
 * Reprise cote client des regles de craft de Citizen Realisme (CraftRules.java), avec ses REGLAGES PAR DEFAUT.
 * Si config/citizenrealisme/realisme.json est modifie sur le serveur, mettre a jour les constantes ci-dessous.
 */
public final class RealismeRules {

    public static final String MOD_ID = "citizenrealisme";
    public static final String TOOL_KEY = "citizenrealisme_outil";
    public static final String BAG_KEY = "citizenrealisme_sac";
    public static final String MARTEAU = "marteau";
    public static final String SCIE = "scie";
    public static final String AIGUILLE = "aiguille";

    // ---- realisme.json > craft : valeurs par defaut, remplacees par le fichier du serveur a l'ouverture de /craft ----
    private static boolean ACTIF = true;
    private static boolean CONFIG_SERVEUR = false;
    private static int CASES_INSTANTANEES = 2;
    private static int TICKS_PAR_CASE = 8;
    private static int TICKS_AVEC_OUTIL = 20;
    private static int PENALITE_PAR_CASE = 2;
    private static int PENALITE_PAR_INGREDIENT = 3;
    public static int BONUS_OUTIL = 5;
    private static int REUSSITE_MIN = 70;
    private static int REUSSITE_MAX = 99;
    public static int PERTE_POURCENT = 50;
    private static Map<String, String> OUTIL_PAR_OBJET = new HashMap<>(Map.of("minecraft:shield", MARTEAU));
    private static Set<String> SANS_OUTIL = new HashSet<>(Set.of("minecraft:crafting_table"));

    /** Charge la section "craft" du realisme.json envoye par le serveur (null = valeurs par defaut). */
    public static void load(String json) {
        if (json == null || json.isBlank()) return;
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("craft") || !root.get("craft").isJsonObject()) return;
            JsonObject c = root.getAsJsonObject("craft");
            ACTIF = bool(c, "actif", ACTIF);
            CASES_INSTANTANEES = num(c, "casesInstantanees", CASES_INSTANTANEES);
            TICKS_PAR_CASE = num(c, "ticksParCase", TICKS_PAR_CASE);
            TICKS_AVEC_OUTIL = num(c, "ticksAvecOutil", TICKS_AVEC_OUTIL);
            PENALITE_PAR_CASE = num(c, "penaliteParCase", PENALITE_PAR_CASE);
            PENALITE_PAR_INGREDIENT = num(c, "penaliteParIngredient", PENALITE_PAR_INGREDIENT);
            BONUS_OUTIL = num(c, "bonusOutilEnBonEtat", BONUS_OUTIL);
            REUSSITE_MIN = num(c, "reussiteMin", REUSSITE_MIN);
            REUSSITE_MAX = num(c, "reussiteMax", REUSSITE_MAX);
            PERTE_POURCENT = num(c, "pertePourcent", PERTE_POURCENT);
            if (c.has("outilParObjet") && c.get("outilParObjet").isJsonObject()) {
                Map<String, String> m = new HashMap<>();
                for (Map.Entry<String, JsonElement> e : c.getAsJsonObject("outilParObjet").entrySet()) {
                    m.put(e.getKey(), e.getValue().getAsString());
                }
                OUTIL_PAR_OBJET = m;
            }
            if (c.has("sansOutil") && c.get("sansOutil").isJsonArray()) {
                Set<String> set = new HashSet<>();
                for (JsonElement e : c.getAsJsonArray("sansOutil")) set.add(e.getAsString());
                SANS_OUTIL = set;
            }
            CONFIG_SERVEUR = true;
        } catch (Exception ignored) {
            // fichier illisible : on garde les valeurs par defaut
        }
    }

    private static int num(JsonObject o, String k, int def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : def;
    }

    private static boolean bool(JsonObject o, String k, boolean def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsBoolean() : def;
    }

    private static final List<TagKey<Item>> SCIE_TAGS = List.of(
            ItemTags.WOODEN_DOORS, ItemTags.WOODEN_TRAPDOORS, ItemTags.WOODEN_FENCES, ItemTags.FENCE_GATES,
            ItemTags.BOATS, ItemTags.CHEST_BOATS, ItemTags.SIGNS, ItemTags.HANGING_SIGNS,
            ItemTags.WOODEN_STAIRS, ItemTags.WOODEN_SLABS);
    private static final Set<Item> SCIE_ITEMS = Set.of(Items.CHEST, Items.BARREL, Items.BOOKSHELF, Items.CHISELED_BOOKSHELF,
            Items.LADDER, Items.LECTERN, Items.LOOM, Items.CARTOGRAPHY_TABLE, Items.FLETCHING_TABLE, Items.SMITHING_TABLE,
            Items.COMPOSTER, Items.ARMOR_STAND, Items.ITEM_FRAME, Items.PAINTING, Items.JUKEBOX, Items.NOTE_BLOCK);
    private static final Set<Item> AIGUILLE_ITEMS = Set.of(Items.BOOK, Items.WRITABLE_BOOK, Items.LEAD);

    /** Resultat du calcul pour une recette de table de craft. */
    public record Plan(boolean instant, String tool, int rate, int ticks) {}

    private RealismeRules() {}

    public static boolean active() {
        return ACTIF && (CONFIG_SERVEUR || ModList.get().isLoaded(MOD_ID));
    }

    public static String toolName(String id) {
        return switch (id) {
            case MARTEAU -> "Marteau de forgeron";
            case SCIE -> "Scie de menuisier";
            case AIGUILLE -> "Aiguille de couturier";
            default -> id;
        };
    }

    public static String tag(ItemStack stack, String key) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag t = data.copyTag();
        return t.contains(key) ? t.getString(key) : null;
    }

    public static Plan plan(ItemStack result, List<Ingredient> ingredients) {
        int filled = 0;
        Set<Item> kinds = new HashSet<>();
        boolean metal = false;
        for (Ingredient in : ingredients) {
            if (in.isEmpty()) continue;
            filled++;
            ItemStack[] opts = in.getItems();
            if (opts.length > 0) {
                kinds.add(opts[0].getItem());
                if (opts[0].is(Tags.Items.INGOTS)) metal = true;
            }
        }
        String tool = requiredTool(result, metal);
        if (tool == null && filled <= CASES_INSTANTANEES) return new Plan(true, null, 100, 0);
        int rate = 100 - Math.max(0, filled - CASES_INSTANTANEES) * PENALITE_PAR_CASE
                - Math.max(0, kinds.size() - 1) * PENALITE_PAR_INGREDIENT;
        rate = Math.max(REUSSITE_MIN, Math.min(REUSSITE_MAX, rate));
        int ticks = Math.max(10, filled * TICKS_PAR_CASE + (tool != null ? TICKS_AVEC_OUTIL : 0));
        return new Plan(false, tool, rate, ticks);
    }

    public static int rateWithTool(int rate) {
        return Math.max(REUSSITE_MIN, Math.min(REUSSITE_MAX, rate + BONUS_OUTIL));
    }

    private static String requiredTool(ItemStack result, boolean metalIngredient) {
        String id = BuiltInRegistries.ITEM.getKey(result.getItem()).toString();
        String own = tag(result, TOOL_KEY);
        if (own != null) return SCIE.equals(own) ? MARTEAU : null;
        if (tag(result, BAG_KEY) != null) return AIGUILLE;
        if (SANS_OUTIL.contains(id)) return null;
        String forced = OUTIL_PAR_OBJET.get(id);
        if (forced != null) return forced.isBlank() || forced.equals("aucun") ? null : forced;

        Item item = result.getItem();
        if (item instanceof ArmorItem armor) {
            String material = armor.getMaterial().unwrapKey().map(k -> k.location().getPath()).orElse("");
            if (material.equals("leather")) return AIGUILLE;
            if (material.equals("turtle") || material.equals("armadillo")) return null;
            return MARTEAU;
        }
        if (item instanceof TieredItem tiered) {
            Tier tier = tiered.getTier();
            return tier == Tiers.WOOD || tier == Tiers.STONE ? null : MARTEAU;
        }
        if (result.is(ItemTags.BEDS) || result.is(ItemTags.BANNERS) || result.is(ItemTags.WOOL_CARPETS) || AIGUILLE_ITEMS.contains(item)) {
            return AIGUILLE;
        }
        if (SCIE_ITEMS.contains(item)) return SCIE;
        for (TagKey<Item> t : SCIE_TAGS) {
            if (result.is(t)) return SCIE;
        }
        if (metalIngredient && !result.is(Tags.Items.INGOTS) && !result.is(Tags.Items.NUGGETS)
                && !result.is(Tags.Items.STORAGE_BLOCKS)) {
            return MARTEAU;
        }
        return null;
    }

    /** Texte d'aide des objets de Citizen Realisme (outils et sacs). */
    public static String describe(ItemStack stack) {
        String tool = tag(stack, TOOL_KEY);
        if (tool != null) {
            String use = switch (tool) {
                case MARTEAU -> "armes, armures et objets en métal";
                case SCIE -> "portes, trappes, barrières, coffres, tonneaux, bateaux, panneaux, échelles…";
                case AIGUILLE -> "armures en cuir, lits, bannières, tapis, livres, laisses, sacs";
                default -> "";
            };
            String extra = SCIE.equals(tool) ? " Se fabrique avec un marteau dans l'inventaire." : "";
            return "Outil d'artisan pour : " + use + ". À garder dans l'inventaire, il s'use ; en bon état : +"
                    + BONUS_OUTIL + " % de réussite." + extra;
        }
        String bag = tag(stack, BAG_KEY);
        if (bag != null) {
            String stats = "sacados".equals(bag) ? "+18 cases, +45 kg" : "+9 cases, +20 kg";
            return "Sac : " + stats + ". Demande une aiguille. Clic droit pour l'équiper ; "
                    + "/realisme sac retirer pour l'enlever (il doit être vide). Tombe au sol à la mort.";
        }
        return null;
    }
}
