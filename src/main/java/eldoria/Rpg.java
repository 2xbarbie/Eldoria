package eldoria;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public class Rpg extends JavaPlugin implements Listener {
    record Quest(String title, String story, String goal, String target, int amount, int xp, String reward, int count) {}

    static final List<Quest> STORY = List.of(
        new Quest("I. The Restless Fields", "The dead are walking, traveller. The Ashen King stirs beneath the mountains. Thin their ranks.", "KILL", "ZOMBIE", 10, 100, "ember_shard", 4),
        new Quest("II. Steel and Ember", "Those embers are pieces of his power. Turn them against him: forge an Embersteel Sword.", "CRAFT", "ember_sword", 1, 150, "ember_shard", 5),
        new Quest("III. Whispers in the Water", "My sister drowned guarding an old secret. Cast your line and find what the lakes remember.", "FISH", "ANY", 8, 150, "tide_scale", 2),
        new Quest("IV. The Warden", "The King's gaoler holds the first seal. Craft a Grave Sigil and destroy the Gravewarden.", "BOSS", "GRAVE", 1, 400, "ember_shard", 8),
        new Quest("V. The Drowned Tyrant", "The second seal lies with what took my sister. Use the Grave Core to call the Tide Tyrant.", "BOSS", "TIDE", 1, 700, "ember_shard", 10),
        new Quest("VI. The Ashen King", "Both seals are broken. Craft the Ashen Sigil and end this. Bring friends.", "BOSS", "ASHEN", 1, 1500, "relic", 3));

    static final List<Quest> BOUNTIES = List.of(
        new Quest("Bounty: Webs", "Clear the spiders.", "KILL", "SPIDER", 8, 80, "ember_shard", 3),
        new Quest("Bounty: Bones", "Silence the archers.", "KILL", "SKELETON", 8, 80, "ember_shard", 3),
        new Quest("Bounty: Feast", "The village is hungry.", "FISH", "ANY", 10, 90, "tide_scale", 2));

    private Items items;
    private Bosses bosses;
    private final Random random = new Random();

    static String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    private static void tell(CommandSender s, String msg) { s.sendMessage(color(msg)); }

    @Override
    public void onEnable() {
        items = new Items(this);
        bosses = new Bosses(this);
        new WorldCreator("eldoria").generator(new Terrain()).createWorld();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() { if (bosses != null) bosses.clear(); }

    // ---------- saved player data ----------
    private NamespacedKey key(String k) { return new NamespacedKey(this, k); }
    private int num(Player p, String k) { return p.getPersistentDataContainer().getOrDefault(key(k), PersistentDataType.INTEGER, 0); }
    private void set(Player p, String k, int v) { p.getPersistentDataContainer().set(key(k), PersistentDataType.INTEGER, v); }
    private int level(Player p) { return 1 + (int) Math.sqrt(num(p, "xp") / 50.0); }

    private void applyLevel(Player p) {
        p.getAttribute(Attribute.MAX_HEALTH).setBaseValue(20 + Math.min(40, (level(p) - 1) * 2));
    }

    private void addXp(Player p, int amount) {
        int before = level(p);
        set(p, "xp", num(p, "xp") + amount);
        if (level(p) > before) { applyLevel(p); tell(p, "&a&lLEVEL UP! &aYou are now level " + level(p)); }
    }

    private void give(Player p, ItemStack item) {
        p.getInventory().addItem(item).values().forEach(left -> p.getWorld().dropItem(p.getLocation(), left));
    }

    // ---------- quests ----------
    private void progress(Player p, String goal, String target) {
        int s = num(p, "story");
        if (num(p, "story_on") == 1 && s < STORY.size() && advance(p, STORY.get(s), "story_n", goal, target)) {
            set(p, "story", s + 1);
            set(p, "story_on", 0);
            tell(p, s + 1 == STORY.size() ? "&6&lThe Ashen King has fallen. Eldoria is free!" : "&eReturn to Elder Maren.");
        }
        int b = num(p, "bounty");
        if (b > 0 && advance(p, BOUNTIES.get(b - 1), "bounty_n", goal, target)) set(p, "bounty", 0);
    }

    private boolean advance(Player p, Quest q, String counter, String goal, String target) {
        if (!q.goal().equals(goal) || !(q.target().equals("ANY") || q.target().equals(target))) return false;
        int n = num(p, counter) + 1;
        set(p, counter, n);
        tell(p, "&7" + q.title() + " " + n + "/" + q.amount());
        if (n < q.amount()) return false;
        set(p, counter, 0);
        ItemStack reward = items.get(q.reward());
        reward.setAmount(q.count());
        give(p, reward);
        addXp(p, q.xp());
        tell(p, "&a&lQuest complete: &f" + q.title());
        return true;
    }

    private void talk(Player p) {
        int s = num(p, "story");
        if (s >= STORY.size()) { tell(p, "&6Elder Maren: &fYou saved us all. Bounties are always open: /rpg bounty 1-3"); return; }
        Quest q = STORY.get(s);
        if (num(p, "story_on") == 0) {
            set(p, "story_on", 1);
            set(p, "story_n", 0);
        }
        tell(p, "&e&l" + q.title());
        tell(p, "&6Elder Maren: &f" + q.story());
    }

    // ---------- events ----------
    @EventHandler
    public void join(PlayerJoinEvent e) {
        applyLevel(e.getPlayer());
        tell(e.getPlayer(), "&6Welcome to Eldoria. Type &e/rpg play &6to begin.");
    }

    @EventHandler
    public void talkNpc(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || !e.getRightClicked().getScoreboardTags().contains("maren")) return;
        e.setCancelled(true);
        talk(e.getPlayer());
    }

    @EventHandler
    public void useSigil(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String id = items.id(e.getItem());
        if (id == null || !id.endsWith("_sigil")) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        Bosses.Type type = Bosses.Type.valueOf(id.replace("_sigil", "").toUpperCase());
        e.getItem().setAmount(e.getItem().getAmount() - 1);
        bosses.spawn(type, p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(5)).add(0, 1, 0));
        Bukkit.broadcastMessage(color("&c" + p.getName() + " has summoned " + type.name + "&c!"));
    }

    @EventHandler
    public void death(EntityDeathEvent e) {
        Player p = e.getEntity().getKiller();
        Bosses.Type boss = bosses.typeOf(e.getEntity());
        if (boss != null) {
            e.getDrops().clear();
            e.getDrops().add(items.get(boss.drop));
            // everyone nearby gets credit, so parties work
            for (Player near : e.getEntity().getWorld().getPlayers()) {
                if (near.getLocation().distanceSquared(e.getEntity().getLocation()) > 1600) continue;
                if (!near.equals(p)) give(near, items.get(boss.drop));
                progress(near, "BOSS", boss.name());
                addXp(near, (int) boss.health);
            }
            return;
        }
        if (p == null || !(e.getEntity() instanceof Monster)) return;
        if (random.nextDouble() < 0.35) e.getDrops().add(items.get("ember_shard"));
        addXp(p, 10);
        progress(p, "KILL", e.getEntityType().name());
    }

    @EventHandler
    public void noSunburn(EntityCombustEvent e) {
        if (bosses.typeOf(e.getEntity()) != null) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void craft(CraftItemEvent e) {
        String id = items.id(e.getRecipe().getResult());
        if (id != null && e.getWhoClicked() instanceof Player p) progress(p, "CRAFT", id);
    }

    @EventHandler(ignoreCancelled = true)
    public void fish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item caught)) return;
        Player p = e.getPlayer();
        double roll = random.nextDouble();
        String id = roll < 0.02 ? "relic" : roll < 0.10 ? "moon_eel" : roll < 0.40 ? "tide_scale" : null;
        if (id != null) { caught.setItemStack(items.get(id)); tell(p, "&bYou reeled in something special!"); }
        addXp(p, id == null ? 8 : 25);
        progress(p, "FISH", "ANY");
    }

    @EventHandler
    public void eat(PlayerItemConsumeEvent e) {
        if ("moon_eel".equals(items.id(e.getItem()))) addXp(e.getPlayer(), 100);
    }

    // ---------- commands ----------
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p) || args.length == 0) return false;
        switch (args[0].toLowerCase()) {
            case "play" -> {
                World w = Bukkit.getWorld("eldoria");
                p.teleport(w.getSpawnLocation());
                p.setRespawnLocation(w.getSpawnLocation(), true);
            }
            case "stats" -> tell(p, "&aLevel " + level(p) + " &7| XP " + num(p, "xp") + " | Story " + num(p, "story") + "/" + STORY.size());
            case "quests" -> {
                int s = num(p, "story");
                if (s < STORY.size()) tell(p, num(p, "story_on") == 1 ? "&e" + STORY.get(s).title() + " " + num(p, "story_n") + "/" + STORY.get(s).amount() : "&eSpeak to Elder Maren.");
                int b = num(p, "bounty");
                if (b > 0) tell(p, "&e" + BOUNTIES.get(b - 1).title() + " " + num(p, "bounty_n") + "/" + BOUNTIES.get(b - 1).amount());
            }
            case "bounty" -> {
                int b = args.length > 1 ? "123".indexOf(args[1]) + 1 : 0;
                if (args.length < 2 || args[1].length() != 1 || b == 0) { tell(p, "&e1: 8 spiders, 2: 8 skeletons, 3: 10 catches. Use /rpg bounty <number>"); return true; }
                set(p, "bounty", b);
                set(p, "bounty_n", 0);
                tell(p, "&eAccepted " + BOUNTIES.get(b - 1).title());
            }
            case "recipes" -> items.recipes().forEach(r -> tell(p, "&7" + r));
            case "npc" -> {
                if (!p.isOp()) return true;
                Villager v = (Villager) p.getWorld().spawnEntity(p.getLocation(), EntityType.VILLAGER);
                v.setCustomName(color("&6Elder Maren"));
                v.setCustomNameVisible(true);
                v.setAI(false);
                v.setInvulnerable(true);
                v.setRemoveWhenFarAway(false);
                v.addScoreboardTag("maren");
            }
            case "give" -> {
                if (p.isOp() && args.length > 1 && items.exists(args[1])) give(p, items.get(args[1]));
            }
            default -> { return false; }
        }
        return true;
    }
}
