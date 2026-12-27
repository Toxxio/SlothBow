package me.sloth;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

public final class Wings {
    private static final int FEATHERS = 6;
    private final SlothPlugin plugin;
    private final Map<UUID, List<Model>> wings = new HashMap<>();
    private int tick;

    public Wings(SlothPlugin plugin) { this.plugin = plugin; }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, 1L, 2L);
    }

    private void update() {
        tick += 2;
        Set<UUID> active = new HashSet<>();

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR
                    || p.hasPotionEffect(PotionEffectType.INVISIBILITY)
                    || !SlothBow.is(p.getInventory().getItemInMainHand())) continue;
            active.add(p.getUniqueId());

            double yaw = Math.toRadians(p.getBodyYaw());
            Vector forward = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
            Location root = p.getLocation().add(0, p.isSneaking() ? 1.0 : 1.3, 0)
                    .subtract(forward.clone().multiply(0.35));

            List<Model> models = wings.get(p.getUniqueId());
            boolean fresh = models == null || models.isEmpty();
            if (fresh) models = new ArrayList<>();

            int i = 0;
            for (int side : new int[]{-1, 1}) {
                for (int f = 0; f < FEATHERS; f++, i++) {
                    double angle = Math.toRadians(55 - f * 18 + Math.sin(tick * 0.12) * 10);
                    Vector dir = right.clone().multiply(side * Math.cos(angle))
                            .add(new Vector(0, Math.sin(angle), 0))
                            .subtract(forward.clone().multiply(0.3))
                            .normalize();
                    float size = 1.15f - f * 0.09f;
                    Location tip = root.clone()
                            .add(right.clone().multiply(side * 0.15))
                            .add(dir.clone().multiply(1.45 * size));
                    if (fresh) models.add(new Model(tip, dir, size));
                    else models.get(i).move(tip, dir);
                }
            }
            wings.put(p.getUniqueId(), models);

            p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 1, 0), 4, 0.5, 0.8, 0.5,
                    new Particle.DustOptions(Color.fromRGB(150, 230, 255), 0.8f));
        }

        wings.entrySet().removeIf(entry -> {
            if (active.contains(entry.getKey())) return false;
            entry.getValue().forEach(Model::remove);
            return true;
        });
    }
}
