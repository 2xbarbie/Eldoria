package eldoria;

import java.util.*;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class Items {
    private final Map<String, ItemStack> items = new LinkedHashMap<>();
    private final List<String> recipeHelp = new ArrayList<>();
    private final Plugin plugin;
    private final NamespacedKey key;

    public Items(Plugin plugin) {
        this.plugin = plugin;
        key = new NamespacedKey(plugin, "item");

        // Materials
        add("ember_shard", Material.BLAZE_POWDER, "&6Ember Shard", "Dropped by monsters");
        add("tide_scale", Material.PRISMARINE_SHARD, "&bTide Scale", "Caught while fishing");
        add("moon_eel", Material.COD, "&dMoon Eel", "A rare catch");
        add("relic", Material.NAUTILUS_SHELL, "&eSunken Relic", "A very rare catch");
        add("grave_core", Material.ECHO_SHARD, "&5Grave Core", "Torn from the Gravewarden");
        add("tide_pearl", Material.HEART_OF_THE_SEA, "&3Tide Pearl", "Torn from the Tide Tyrant");
        add("ashen_heart", Material.NETHER_STAR, "&cAshen Heart", "All that remains of the King");

        // Gear
        gear("ember_sword", Material.IRON_SWORD, "&6Embersteel Sword", Enchantment.SHARPNESS, 4, Enchantment.FIRE_ASPECT, 1);
        gear("ember_pickaxe", Material.IRON_PICKAXE, "&6Embersteel Pickaxe", Enchantment.EFFICIENCY, 5, Enchantment.FORTUNE, 2);
        gear("ember_axe", Material.IRON_AXE, "&6Embersteel Axe", Enchantment.SHARPNESS, 4, Enchantment.EFFICIENCY, 4);
        gear("ember_helmet", Material.IRON_HELMET, "&6Embersteel Helm", Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3);
        gear("ember_chest", Material.IRON_CHESTPLATE, "&6Embersteel Plate", Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3);
        gear("ember_legs", Material.IRON_LEGGINGS, "&6Embersteel Greaves", Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3);
        gear("ember_boots", Material.IRON_BOOTS, "&6Embersteel Boots", Enchantment.PROTECTION, 3, Enchantment.FEATHER_FALLING, 3);
        gear("grave_cleaver", Material.DIAMOND_AXE, "&5Grave Cleaver", Enchantment.SHARPNESS, 6, Enchantment.UNBREAKING, 3);
        gear("tide_rod", Material.FISHING_ROD, "&3Tidecaller Rod", Enchantment.LURE, 3, Enchantment.LUCK_OF_THE_SEA, 3);
        gear("tide_blade", Material.DIAMOND_SWORD, "&3Tideblade", Enchantment.SHARPNESS, 7, Enchantment.LOOTING, 3);
        gear("ashen_crown", Material.NETHERITE_HELMET, "&cCrown of Ash", Enchantment.PROTECTION, 6, Enchantment.THORNS, 3);

        // Boss summoners
        add("grave_sigil", Material.BONE, "&5Grave Sigil", "Right-click: summon the Gravewarden");
        add("tide_sigil", Material.PRISMARINE_CRYSTALS, "&3Tide Sigil", "Right-click: summon the Tide Tyrant");
        add("ashen_sigil", Material.FIRE_CHARGE, "&cAshen Sigil", "Right-click: summon the Ashen King");

        // Recipes
        recipe("ember_sword", new String[]{"E", "E", "S"}, 'E', "ember_shard", 'S', "STICK");
        recipe("ember_pickaxe", new String[]{"EEE", " S ", " S "}, 'E', "ember_shard", 'S', "STICK");
        recipe("ember_axe", new String[]{"EE", "ES", " S"}, 'E', "ember_shard", 'S', "STICK");
        recipe("ember_helmet", new String[]{"EIE", "I I"}, 'E', "ember_shard", 'I', "IRON_INGOT");
        recipe("ember_chest", new String[]{"I I", "EIE", "III"}, 'E', "ember_shard", 'I', "IRON_INGOT");
        recipe("ember_legs", new String[]{"EIE", "I I", "I I"}, 'E', "ember_shard", 'I', "IRON_INGOT");
        recipe("ember_boots", new String[]{"E E", "I I"}, 'E', "ember_shard", 'I', "IRON_INGOT");
        recipe("grave_sigil", new String[]{" E ", "EBE", " E "}, 'E', "ember_shard", 'B', "BONE_BLOCK");
        recipe("grave_cleaver", new String[]{"CD", "DS", " S"}, 'C', "grave_core", 'D', "DIAMOND", 'S', "STICK");
        recipe("tide_sigil", new String[]{" T ", "TCT", " T "}, 'T', "tide_scale", 'C', "grave_core");
        recipe("tide_rod", new String[]{"  S", " ST", "S T"}, 'S', "STICK", 'T', "tide_scale");
        recipe("tide_blade", new String[]{"D", "P", "S"}, 'D', "DIAMOND", 'P', "tide_pearl", 'S', "STICK");
        recipe("ashen_sigil", new String[]{"EOE", "OPO", "EOE"}, 'E', "ember_shard", 'O', "OBSIDIAN", 'P', "tide_pearl");
        recipe("ashen_crown", new String[]{"GHG", "G G"}, 'G', "GOLD_BLOCK", 'H', "ashen_heart");
    }

    private void add(String id, Material m, String name, String lore) {
        ItemStack item = new ItemStack(m);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Rpg.color(name));
        meta.setLore(List.of(Rpg.color("&7" + lore)));
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        items.put(id, item);
    }

    private void gear(String id, Material m, String name, Enchantment a, int al, Enchantment b, int bl) {
        add(id, m, name, "Eldorian gear");
        items.get(id).addUnsafeEnchantment(a, al);
        items.get(id).addUnsafeEnchantment(b, bl);
    }

    private void recipe(String id, String[] shape, Object... pairs) {
        ShapedRecipe r = new ShapedRecipe(new NamespacedKey(plugin, id), get(id));
        r.shape(shape);
        StringBuilder help = new StringBuilder(id + ": [" + String.join("] [", shape) + "]");
        for (int i = 0; i < pairs.length; i += 2) {
            char symbol = (Character) pairs[i];
            String ing = (String) pairs[i + 1];
            if (items.containsKey(ing)) r.setIngredient(symbol, new RecipeChoice.ExactChoice(get(ing)));
            else r.setIngredient(symbol, Material.valueOf(ing));
            help.append(" ").append(symbol).append("=").append(ing);
        }
        Bukkit.addRecipe(r);
        recipeHelp.add(help.toString());
    }

    public ItemStack get(String id) { return items.get(id).clone(); }
    public boolean exists(String id) { return items.containsKey(id); }
    public List<String> recipes() { return recipeHelp; }

    public String id(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }
}
