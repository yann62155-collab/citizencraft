package fr.citizen.citizencraft.client;

/**
 * Categories du Livre des Recettes (ordre d'affichage).
 */
public enum CraftCategory {
    ALL("Tout"),
    REGLES("Règles & Métiers"),
    PECHE("Pêche"),
    ARTEFACTS("Artefacts"),
    BOUCHERIE("Chasse & Boucherie"),
    ANIMAUX("Animaux"),
    FORGE("Forge & Armures"),
    ARCS("Arcs & Flèches"),
    RUNES("Runes"),
    ARTISANAT("Artisanat"),
    NOURRITURE("Nourriture & Bière"),
    POTIONS("Potions & Magie"),
    MEDECINE("Médecine"),
    COURRIER("Courrier"),
    AFFICHES("Affiches"),
    MENUISERIE("Menuiserie"),
    ECONOMIE("Économie"),
    MINECRAFT("Minecraft"),
    AUTRES("Autres mods");

    public final String label;

    CraftCategory(String label) {
        this.label = label;
    }
}
