package eldoria;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.*;

public class Bosses {
    enum Type {
        GRAVE("&5Gravewarden", EntityType.ZOMBIE, 250, 9, "grave_core"),
        TIDE("&3Tide Tyrant", EntityType.DROWNED, 450, 12, "tide_pearl"),
        ASHEN("&cThe Ashen King", EntityType.WITHER_SKELETON, 800, 16, "ashen_heart");

        final String name, drop; final EntityType entity; final double health, damage;
        Type(String name, EntityType entity, double health, double damage, String drop) {
            this.name = name; this.entity = entity; this.health = health; this.damage = damage; this.drop = drop;
        }
    }

    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final NamespacedKey key;
    private int tick;

    public Bosses(Rpg plugin) {
        key = new NamespacedKey(plugin, "boss");
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20, 20);
    }

    public void spawn(Type type, Location at) {
        LivingEntity boss = (LivingEntity) at.getWorld().spawnEntity(at, type.entity);
        boss.getAttribute(Attribute.MAX_HEALTH).setBaseValue(type.health);
        boss.getAttribute(Attribute.ATTACK_DAMAGE).setBaseValue(type.damage);
        boss.setHealth(type.health);
        boss.setCustomName(Rpg.color(type.name));
        boss.setCustomNameVisible(true);
        boss.setPersistent(false);
        boss.getPersistentDataContainer().set(key, PersistentDataType.STRING, type.name());
        bars.put(boss.getUniqueId(), Bukkit.createBossBar(Rpg.color(type.name), BarColor.RED, BarStyle.SEGMENTED_10));
    }

    public Type typeOf(Entity e) {
        String s = e.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return s == null ? null : Type.valueOf(s);
    }

    private void tick() {
        tick++;
        Iterator<Map.Entry<UUID, BossBar>> it = bars.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BossBar> entry = it.next();
            BossBar bar = entry.getValue();
            if (!(Bukkit.getEntity(entry.getKey()) instanceof LivingEntity boss) || boss.isDead()) {
                bar.removeAll();
                it.remove();
                continue;
            }
            Type type = typeOf(boss);
            bar.setProgress(Math.max(0, Math.min(1, boss.getHealth() / type.health)));
            bar.removeAll();
            List<Player> near = new ArrayList<>();
            for (Player p : boss.getWorld().getPlayers())
                if (p.getLocation().distanceSquared(boss.getLocation()) < 1600) { near.add(p); bar.addPlayer(p); }
            if (tick % 8 == 0 && !near.isEmpty()) ability(type, boss, near);
        }
    }

    private void ability(Type type, LivingEntity boss, List<Player> near) {
        World w = boss.getWorld();
        for (Player p : near) {
            switch (type) {
                case GRAVE -> { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 1)); p.sendMessage(Rpg.color("&5The graves grasp at your feet!")); }
                case TIDE -> { p.setVelocity(boss.getLocation().toVector().subtract(p.getLocation().toVector()).multiply(0.15).setY(0.6)); p.sendMessage(Rpg.color("&3The tide drags you in!")); }
                case ASHEN -> { w.strikeLightning(p.getLocation()); p.setFireTicks(100); p.sendMessage(Rpg.color("&cBURN.")); }
            }
        }
        EntityType minion = type == Type.TIDE ? EntityType.DROWNED : type == Type.ASHEN ? EntityType.BLAZE : EntityType.SKELETON;
        for (int i = 0; i < 2; i++) w.spawnEntity(boss.getLocation().add(i * 2 - 1, 0, 1), minion);
    }

    public void clear() {
        bars.forEach((id, bar) -> { bar.removeAll(); Entity e = Bukkit.getEntity(id); if (e != null) e.remove(); });
        bars.clear();
    }
}
