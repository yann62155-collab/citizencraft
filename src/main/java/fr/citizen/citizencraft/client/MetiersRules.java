package fr.citizen.citizencraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Regles de Citizen Metiers (fabrications reservees aux entreprises), reprises de son Rules.java.
 * Le serveur envoie son config/citizenmetiers.json a l'ouverture de /craft ; sans fichier, on utilise
 * les regles par defaut du mod (MetiersConfig.defaults, version 6).
 */
public final class MetiersRules {

    public record Rule(String nom, List<String> metiers, List<String> categories, List<String> objets,
                       List<String> exceptions, List<String> donnees) {}

    /** Mods entiers reserves a un metier (modsReserves, ex. Create -> concessionnaire). */
    public record ModRule(String nom, List<String> metiers, List<String> mods) {}

    public record BlockRule(String nom, List<String> metiers, List<String> blocs, String mode) {}

    private static final Map<String, Pattern> GLOBS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final TagKey<Item> C_ARMORS = tag("c:armors");
    private static final TagKey<Item> C_RAW_FISH = tag("c:foods/raw_fish");
    private static final TagKey<Item> C_COOKED_FISH = tag("c:foods/cooked_fish");

    public final Map<String, String> metierNames = new LinkedHashMap<>();
    public final List<Rule> rules = new ArrayList<>();
    public final List<BlockRule> blocks = new ArrayList<>();
    public final List<ModRule> modRules = new ArrayList<>();
    /** Metiers autorises pour les plats de Citizen Nourriture (citizennourriture.json > metiersAutorises). */
    public List<String> nourritureMetiers = List.of("taverne");
    /** true si les regles viennent du fichier du serveur (et pas des valeurs par defaut). */
    public boolean fromServer;

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    // =====================================================================
    //  Chargement
    // =====================================================================

    public static MetiersRules load(String metiersJson, String nourritureJson) {
        MetiersRules r = new MetiersRules();
        boolean ok = false;
        if (metiersJson != null && !metiersJson.isBlank()) {
            try {
                r.parse(JsonParser.parseString(metiersJson).getAsJsonObject());
                ok = !r.rules.isEmpty() || !r.blocks.isEmpty() || !r.modRules.isEmpty();
                r.fromServer = ok;
            } catch (Exception ignored) {
                r.metierNames.clear();
                r.rules.clear();
                r.blocks.clear();
                r.modRules.clear();
            }
        }
        if (!ok) r.defaults();
        if (nourritureJson != null && !nourritureJson.isBlank()) {
            try {
                JsonObject o = JsonParser.parseString(nourritureJson).getAsJsonObject();
                List<String> m = strings(o.get("metiersAutorises"));
                if (!m.isEmpty()) r.nourritureMetiers = m;
            } catch (Exception ignored) {
            }
        }
        return r;
    }

    private void parse(JsonObject o) {
        if (o.has("metiers") && o.get("metiers").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("metiers").entrySet()) {
                String nom = e.getValue().isJsonObject() && e.getValue().getAsJsonObject().has("nom")
                        ? e.getValue().getAsJsonObject().get("nom").getAsString() : e.getKey();
                metierNames.put(e.getKey(), nom);
            }
        }
        if (o.has("regles") && o.get("regles").isJsonArray()) {
            for (JsonElement el : o.getAsJsonArray("regles")) {
                if (!el.isJsonObject()) continue;
                JsonObject j = el.getAsJsonObject();
                rules.add(new Rule(str(j, "nom"), strings(j.get("metiers")), strings(j.get("categories")),
                        strings(j.get("objets")), strings(j.get("exceptions")), strings(j.get("donnees"))));
            }
        }
        if (o.has("modsReserves") && o.get("modsReserves").isJsonArray()) {
            for (JsonElement el : o.getAsJsonArray("modsReserves")) {
                if (!el.isJsonObject()) continue;
                JsonObject j = el.getAsJsonObject();
                modRules.add(new ModRule(str(j, "nom"), strings(j.get("metiers")), strings(j.get("mods"))));
            }
        }
        if (o.has("blocs") && o.get("blocs").isJsonArray()) {
            for (JsonElement el : o.getAsJsonArray("blocs")) {
                if (!el.isJsonObject()) continue;
                JsonObject j = el.getAsJsonObject();
                blocks.add(new BlockRule(str(j, "nom"), strings(j.get("metiers")), strings(j.get("blocs")), str(j, "mode")));
            }
        }
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
    }

    private static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e instanceof JsonArray a) {
            for (JsonElement x : a) if (x.isJsonPrimitive()) out.add(x.getAsString());
        }
        return out;
    }

    /** Copie de MetiersConfig.defaults() (Citizen Metiers, format version 7 : + concessionnaire). */
    private void defaults() {
        metierNames.put("forgeron", "Forgeron");
        metierNames.put("menuisier", "Menuisier");
        metierNames.put("restaurant", "Restaurant");
        metierNames.put("taverne", "Taverne");
        metierNames.put("potionniste", "Potionniste");
        metierNames.put("poissonnier", "Poissonnier");
        metierNames.put("concessionnaire", "Concessionnaire");
        modRules.add(new ModRule("Create et véhicules", List.of("concessionnaire"),
                List.of("create", "create_new_age", "createaddition", "aeronautics", "simulated", "offroad")));
        rules.add(new Rule("Fabrication Immersive Aircraft", List.of("concessionnaire"), List.of(),
                List.of("immersive_aircraft:*"), List.of(), List.of()));
        rules.add(new Rule("Armures", List.of("forgeron"), List.of("armure"), List.of(), List.of(), List.of()));
        rules.add(new Rule("Arcs et flèches", List.of("menuisier"), List.of("arc", "fleche"), List.of(), List.of(), List.of()));
        rules.add(new Rule("Sacs, tonneaux et verres à bière", List.of("menuisier"), List.of(),
                List.of("sophisticatedbackpacks:*backpack", "drinkbeer:beer_barrel", "drinkbeer:empty_beer_mug"), List.of(),
                List.of("citizenrealisme_sac")));
        rules.add(new Rule("Beuglantes et cartons", List.of("forgeron", "menuisier"), List.of(),
                List.of("hiboupostal:blank_beuglante", "hiboupostal:beuglante", "hiboupostal:parcel", "hiboupostal:sealed_parcel"),
                List.of(), List.of()));
        rules.add(new Rule("Portes a cle, cles et outils de menuiserie", List.of("menuisier"), List.of(),
                List.of("citizenmenuiserie:*"), List.of(), List.of()));
        rules.add(new Rule("Nourriture et boissons", List.of("restaurant", "taverne"), List.of("nourriture"),
                List.of("drinkbeer:*"), List.of("*raw*", "drinkbeer:beer_barrel", "drinkbeer:empty_beer_mug"), List.of()));
        rules.add(new Rule("Preparation du poisson", List.of("poissonnier", "restaurant", "taverne"), List.of("poisson"),
                List.of(), List.of(), List.of()));
        rules.add(new Rule("Potions et totems", List.of("potionniste"), List.of("potion"),
                List.of("minecraft:totem_of_undying", "*totem*", "minecraft:tipped_arrow"), List.of(), List.of()));

        List<String> cuisine = List.of("restaurant", "taverne", "poissonnier");
        blocks.add(new BlockRule("Fours de forgeron", List.of("forgeron"),
                List.of("citizenforgerons:*", "citizenfonderie:*", "*fonderie*", "*forge_furnace*", "*smith*furnace*", "*forgeron*"), "toujours"));
        blocks.add(new BlockRule("Alambic", List.of("potionniste"), List.of("minecraft:brewing_stand"), "toujours"));
        blocks.add(new BlockRule("Ustensiles de cuisine", cuisine, List.of("minecraft:smoker", "farmersdelight:cooking_pot",
                "farmersdelight:skillet", "farmersdelight:stove", "farmersdelight:cutting_board", "drinkbeer:*"), "toujours"));
        blocks.add(new BlockRule("Feux de camp", cuisine, List.of("minecraft:campfire", "minecraft:soul_campfire"), "nourriture_en_main"));
    }

    // =====================================================================
    //  Calcul
    // =====================================================================

    public String name(String metierId) {
        return metierNames.getOrDefault(metierId, metierId);
    }

    public List<String> names(Set<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) out.add(name(id));
        return out;
    }

    /** Identifiants des metiers autorises a fabriquer cet objet (vide = libre). */
    public Set<String> allowedFor(ItemStack stack) {
        Set<String> out = new LinkedHashSet<>();
        if (stack == null || stack.isEmpty()) return out;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

        // Plats de la taverne (Citizen Nourriture) : seulement les metiers autorises par ce mod
        if (id.startsWith("citizennourriture:") && stack.has(DataComponents.FOOD)) {
            out.addAll(nourritureMetiers);
            return out;
        }

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            CompoundTag t = data.copyTag();
            boolean marked = false;
            for (Rule r : rules) {
                if (r.donnees().isEmpty() || r.metiers().isEmpty()) continue;
                for (String d : r.donnees()) {
                    if (d == null || d.isBlank()) continue;
                    int eq = d.indexOf('=');
                    String key = eq < 0 ? d : d.substring(0, eq);
                    String value = eq < 0 ? null : d.substring(eq + 1);
                    if (!t.contains(key)) continue;
                    if (value != null && !value.equals(t.getString(key))) continue;
                    out.addAll(r.metiers());
                    marked = true;
                    break;
                }
            }
            if (marked) return out;
        }

        String ns = id.substring(0, id.indexOf(':'));
        for (ModRule m : modRules) {
            if (m.metiers().isEmpty()) continue;
            for (String mod : m.mods()) if (mod != null && mod.equalsIgnoreCase(ns)) out.addAll(m.metiers());
        }

        Item item = stack.getItem();
        ItemStack def = item.getDefaultInstance();
        for (Rule r : rules) {
            if (r.metiers().isEmpty()) continue;
            if (hits(r, item, def, id)) out.addAll(r.metiers());
        }
        return out;
    }

    private static boolean hits(Rule r, Item item, ItemStack stack, String id) {
        if (matchesAny(id, r.exceptions())) return false;
        if (matchesAny(id, r.objets())) return true;
        for (String c : r.categories()) if (inCategory(c, item, stack, id)) return true;
        return false;
    }

    private static boolean inCategory(String cat, Item item, ItemStack stack, String id) {
        String path = id.toLowerCase(Locale.ROOT);
        switch (cat == null ? "" : cat.toLowerCase(Locale.ROOT)) {
            case "armure", "armures", "armor":
                return item instanceof ArmorItem || stack.is(C_ARMORS);
            case "nourriture", "food":
                return stack.has(DataComponents.FOOD);
            case "poisson", "fish":
                if (stack.is(ItemTags.FISHES) || stack.is(C_RAW_FISH) || stack.is(C_COOKED_FISH)) return true;
                return stack.has(DataComponents.FOOD) && (path.contains("fish") || path.contains("cod") || path.contains("salmon")
                        || path.contains("sushi") || path.contains("poisson"));
            case "arc", "arcs", "bow":
                return item instanceof BowItem;
            case "fleche", "fleches", "arrow":
                return item instanceof ArrowItem;
            case "potion", "potions":
                return item instanceof PotionItem || path.contains("potion");
            default:
                return false;
        }
    }

    /** Regle de bloc qui s'applique a ce bloc (ex. "minecraft:smoker"), ou null. */
    public BlockRule blockRule(String blockId) {
        for (BlockRule r : blocks) {
            if (!r.metiers().isEmpty() && matchesAny(blockId, r.blocs())) return r;
        }
        return null;
    }

    /** Metiers concernes par une regle, pour l'onglet Regles : metier -> noms de regles. */
    public Map<String, List<String>> rulesByMetier() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (String m : metierNames.keySet()) out.put(m, new ArrayList<>());
        for (Rule r : rules) for (String m : r.metiers()) out.computeIfAbsent(m, k -> new ArrayList<>()).add(r.nom());
        for (BlockRule b : blocks) for (String m : b.metiers()) {
            String suffix = "nourriture_en_main".equals(b.mode()) ? " (avec de la nourriture en main)" : "";
            out.computeIfAbsent(m, k -> new ArrayList<>()).add("Utiliser : " + b.nom() + suffix);
        }
        for (ModRule mr : modRules) for (String m : mr.metiers()) {
            out.computeIfAbsent(m, k -> new ArrayList<>()).add(mr.nom() + " (tous les objets des mods " + String.join(", ", mr.mods()) + ")");
        }
        if (!nourritureMetiers.isEmpty()) {
            for (String m : nourritureMetiers) out.computeIfAbsent(m, k -> new ArrayList<>()).add("Plats de la taverne (Citizen Nourriture)");
        }
        return out;
    }

    static boolean matchesAny(String id, List<String> globs) {
        if (globs == null) return false;
        String lid = id.toLowerCase(Locale.ROOT);
        for (String g : globs) {
            if (g == null || g.isBlank()) continue;
            if (!g.contains("*")) {
                if (g.equalsIgnoreCase(id)) return true;
                continue;
            }
            Pattern p = GLOBS.computeIfAbsent(g.toLowerCase(Locale.ROOT), k -> {
                StringBuilder sb = new StringBuilder();
                String[] parts = k.split("\\*", -1);
                for (int i = 0; i < parts.length; i++) {
                    if (i > 0) sb.append(".*");
                    sb.append(Pattern.quote(parts[i]));
                }
                return Pattern.compile(sb.toString());
            });
            if (p.matcher(lid).matches()) return true;
        }
        return false;
    }
}
