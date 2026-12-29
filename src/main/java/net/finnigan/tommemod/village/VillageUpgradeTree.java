package net.finnigan.tommemod.village;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Chief Desk's upgrade tree: what a village can buy with knowledge from its Library on top of
 * the usual goods, laid out like the player's skill trees - three branches, each node opened by the
 * one above it.
 *
 * <ul>
 *   <li><b>Wealth</b> - trade that pays into the bank every morning, and the old Farm Efficiency levels.</li>
 *   <li><b>Military</b> - drilling, marksmanship and veterans' rest for the Warriors, and the old
 *       Healthy Warriors levels.</li>
 *   <li><b>Buildings</b> - upgrades for particular buildings. Placeholders for now: shown so the shape
 *       of the tree is there, not yet for sale.</li>
 * </ul>
 *
 * <p>Farm Efficiency and Healthy Warriors keep their levels where they always were (on
 * {@link VillageManager}, via {@link VillageUpgrade}), so a village that bought them before the tree
 * existed already owns those nodes. Everything else is a set of node ids per village.
 */
public final class VillageUpgradeTree {

    public enum Branch {
        WEALTH("Wealth"), MILITARY("Military"), BUILDINGS("Buildings");

        public final String title;

        Branch(String title) {
            this.title = title;
        }
    }

    public static final String MARKET_DAY = "market_day";
    public static final String TRADE_GUILD = "trade_guild";
    public static final String DRILL_YARD = "drill_yard";
    public static final String MARKSMEN = "marksmen";
    public static final String VETERANS = "veteran_training";

    /** Emeralds into the bank each morning per trade node. */
    public static final int MARKET_DAY_INCOME = 2;
    public static final int TRADE_GUILD_INCOME = 4;

    /**
     * One node. {@code legacy}/{@code legacyLevel} tie it to a level of an existing upgrade instead
     * of a node id. A {@code placeholder} is shown but cannot be bought yet.
     */
    public record Node(String id, String title, String description, Item icon, Branch branch, int x, int y,
                       List<String> parents, int knowledge, @Nullable Item costItem, int costCount,
                       boolean placeholder, @Nullable VillageUpgrade legacy, int legacyLevel) {

        public String costText() {
            if (placeholder) return "Coming in a later update";
            String goods = costItem == null || costCount <= 0 ? "" : costCount + " " + costItem.getDescription().getString();
            return knowledge + " knowledge" + (goods.isEmpty() ? "" : " + " + goods);
        }
    }

    @Nullable
    private static Map<String, Node> nodes;

    private VillageUpgradeTree() {
    }

    public static Map<String, Node> nodes() {
        if (nodes == null) nodes = build();
        return nodes;
    }

    @Nullable
    public static Node node(String id) {
        return nodes().get(id);
    }

    public static boolean owned(VillageManager manager, UUID village, Node node) {
        if (node.legacy() != null) return node.legacy().levelIn(manager, village) >= node.legacyLevel();
        return manager.hasNode(village, node.id());
    }

    /** Why this node can't be bought right now (other than cost), or null if it can. */
    @Nullable
    public static String blocker(VillageManager manager, UUID village, Node node) {
        if (node.placeholder()) return "Not available yet";
        if (owned(manager, village, node)) return "Already unlocked";
        for (String parent : node.parents()) {
            Node p = node(parent);
            if (p != null && !owned(manager, village, p)) return "Unlock " + p.title() + " first";
        }
        return null;
    }

    /** Applies a bought node to the village. */
    public static void grant(VillageManager manager, UUID village, Node node) {
        if (node.legacy() != null) node.legacy().setLevelIn(manager, village, node.legacyLevel());
        else manager.addNode(village, node.id());
    }

    private static Map<String, Node> build() {
        Map<String, Node> out = new LinkedHashMap<>();
        // Wealth
        add(out, new Node(MARKET_DAY, "Market Day", "+" + MARKET_DAY_INCOME + " emeralds into the bank every morning while a Bank stands",
                Items.EMERALD, Branch.WEALTH, -3, 0, List.of(), 10, Items.EMERALD, 16, false, null, 0));
        add(out, new Node(TRADE_GUILD, "Trade Guild", "+" + TRADE_GUILD_INCOME + " more emeralds into the bank every morning",
                Items.EMERALD_BLOCK, Branch.WEALTH, -2, 1, List.of(MARKET_DAY), 25, Items.EMERALD, 32, false, null, 0));
        int farmLevels = Math.min(VillageUpgrade.FARM_EFFICIENCY.maxLevel(), 5);
        String previous = MARKET_DAY;
        for (int level = 1; level <= farmLevels; level++) {
            String id = "farm_efficiency_" + level;
            add(out, new Node(id, "Farm Efficiency " + roman(level), VillageUpgrade.FARM_EFFICIENCY.effectDescription(level),
                    Items.HAY_BLOCK, Branch.WEALTH, -3, level, List.of(previous), 10 + 10 * level,
                    VillageUpgrade.FARM_EFFICIENCY.costItem(), VillageUpgrade.FARM_EFFICIENCY.costOfNextLevel(level - 1),
                    false, VillageUpgrade.FARM_EFFICIENCY, level));
            previous = id;
        }

        // Military
        add(out, new Node(DRILL_YARD, "Drill Yard", "Warriors hit 15% harder", Items.IRON_SWORD, Branch.MILITARY,
                0, 0, List.of(), 15, Items.IRON_INGOT, 16, false, null, 0));
        add(out, new Node(MARKSMEN, "Marksmen", "Warriors' arrows hit 2 harder", Items.BOW, Branch.MILITARY,
                1, 1, List.of(DRILL_YARD), 25, Items.ARROW, 64, false, null, 0));
        add(out, new Node(VETERANS, "Veterans' Rest", "Sleeping Warriors heal twice as fast", Items.RED_BED, Branch.MILITARY,
                1, 2, List.of(MARKSMEN), 40, Items.GOLD_INGOT, 16, false, null, 0));
        int healthLevels = Math.min(VillageUpgrade.HEALTHY_WARRIORS.maxLevel(), 5);
        previous = DRILL_YARD;
        for (int level = 1; level <= healthLevels; level++) {
            String id = "healthy_warriors_" + level;
            add(out, new Node(id, "Healthy Warriors " + roman(level), VillageUpgrade.HEALTHY_WARRIORS.effectDescription(level),
                    Items.COOKED_BEEF, Branch.MILITARY, 0, level, List.of(previous), 10 + 10 * level,
                    VillageUpgrade.HEALTHY_WARRIORS.costItem(), VillageUpgrade.HEALTHY_WARRIORS.costOfNextLevel(level - 1),
                    false, VillageUpgrade.HEALTHY_WARRIORS, level));
            previous = id;
        }

        // Buildings - placeholders
        placeholder(out, "walls_reinforced", "Reinforced Walls", "Tougher wall pieces", Items.STONE_BRICKS, 3, 0);
        placeholder(out, "gatehouse_portcullis", "Portcullis", "Gatehouses that close against raids", Items.IRON_BARS, 4, 0);
        placeholder(out, "observatory_star_charts", "Star Charts", "Observatories reveal more of the land", Items.SPYGLASS, 3, 1);
        placeholder(out, "bank_vault_expansion", "Vault Expansion", "Banks that earn interest", Items.GOLD_BLOCK, 4, 1);
        placeholder(out, "library_archives", "Archives", "Libraries that produce more knowledge", Items.BOOKSHELF, 3, 2);
        placeholder(out, "chapel_consecration", "Consecration", "Chapels that heal the sick", Items.BREWING_STAND, 4, 2);
        placeholder(out, "well_deep_well", "Deep Well", "A well whose gatherings lift spirits further", Items.BELL, 3, 3);
        return out;
    }

    private static void placeholder(Map<String, Node> out, String id, String title, String description, Item icon, int x, int y) {
        add(out, new Node(id, title, description, icon, Branch.BUILDINGS, x, y, List.of(), 0, null, 0, true, null, 0));
    }

    private static void add(Map<String, Node> out, Node node) {
        out.put(node.id(), node);
    }

    /** Knowledge needed to unlock a Village Tier, on top of its emeralds. */
    public static int knowledgeForTier(int tier) {
        return 20 * tier;
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    /** Nodes in a branch, for laying out the screen. */
    public static List<Node> inBranch(Branch branch) {
        List<Node> list = new ArrayList<>();
        for (Node n : nodes().values()) if (n.branch() == branch) list.add(n);
        return list;
    }
}
