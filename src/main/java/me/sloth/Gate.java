package me.sloth;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class Gate {
    private final SlothPlugin plugin;
    private final Set<UUID> busy = new HashSet<>();

    public Gate(SlothPlugin plugin) { this.plugin = plugin; }

    public void open(Player p) {
        if (!busy.add(p.getUniqueId())) return;

        float yaw = p.getLocation().getYaw();
        double rad = Math.toRadians(yaw);
        Vector forward = new Vector(-Math.sin(rad), 0, Math.cos(rad));
        Location center = p.getLocation().add(forward.multiply(6));
        center.setYaw(yaw);
        center.setPitch(0);
        World world = center.getWorld();

        BlockDisplay left = slab(center, Material.CRYING_OBSIDIAN);
        BlockDisplay right = slab(center, Material.CRYING_OBSIDIAN);
        place(left, 0, 0, 2, 5);
        place(right, -2, 0, 2, 5);
        BlockDisplay[] frame = {
                slab(center, Material.POLISHED_BLACKSTONE),
                slab(center, Material.POLISHED_BLACKSTONE),
                slab(center, Material.GILDED_BLACKSTONE)};
        place(frame[0], 2, 0, 0.8f, 5);
        place(frame[1], -2.8f, 0, 0.8f, 5);
        place(frame[2], -2.8f, 5, 5.6f, 0.8f);

        world.playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, 1f, 0.6f);
        ItemDisplay[] bow = {null};
        int[] t = {0};

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            int tick = t[0]++;

            if (!p.isOnline() || p.isDead() || !p.getWorld().equals(world) || tick >= 110) {
                if (p.isOnline() && tick >= 110) award(p);
                left.remove();
                right.remove();
                for (BlockDisplay part : frame) part.remove();
                if (bow[0] != null) bow[0].remove();
                busy.remove(p.getUniqueId());
                task.cancel();
                return;
            }

            if (tick == 20) { // doors slide open
                slide(left, 1.8f, 0.2f);
                slide(right, -2, 0.2f);
                world.playSound(center, Sound.BLOCK_IRON_DOOR_OPEN, 2f, 0.5f);
            }
            if (tick >= 20) {
                world.spawnParticle(Particle.REVERSE_PORTAL, center.clone().add(0, 2.5, 0), 30, 1, 1.5, 1, 0.05);
                world.spawnParticle(Particle.END_ROD, center.clone().add(0, 2.5, 0), 3, 1, 1.5, 1, 0.05);
            }
            if (tick == 45) {
                bow[0] = world.spawn(center.clone().add(0, 2.5, 0), ItemDisplay.class, e -> {
                    e.setItemStack(SlothBow.create());
                    e.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                    e.setPersistent(false);
                    e.setTeleportDuration(2);
                    e.setGlowing(true);
                    e.setGlowColorOverride(Color.AQUA);
                });
            }
            if (bow[0] != null) {
                double progress = Math.min(1, (tick - 45) / 60.0);
                Location from = center.clone().add(0, 2.5, 0);
                Location to = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(1.2));
                Vector step = to.toVector().subtract(from.toVector()).multiply(progress);
                Location at = from.add(step).add(0, Math.sin(tick * 0.2) * 0.15, 0);
                bow[0].teleport(at);
                world.spawnParticle(Particle.END_ROD, at, 2, 0.3, 0.3, 0.3, 0.01);
            }
        }, 0L, 1L);
    }

    private BlockDisplay slab(Location at, Material material) {
        return at.getWorld().spawn(at, BlockDisplay.class, e -> {
            e.setBlock(material.createBlockData());
            e.setPersistent(false);
        });
    }

    private void place(BlockDisplay d, float x, float y, float width, float height) {
        d.setTransformation(new Transformation(new Vector3f(x, y, 0), new Quaternionf(),
                new Vector3f(width, height, 0.4f), new Quaternionf()));
    }

    private void slide(BlockDisplay d, float x, float width) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(30);
        place(d, x, 0, width, 5);
    }

    private void award(Player p) {
        p.getInventory().addItem(SlothBow.create()).values()
                .forEach(item -> p.getWorld().dropItem(p.getLocation(), item));
        if (!p.getInventory().contains(Material.ARROW)) {
            p.getInventory().addItem(new org.bukkit.inventory.ItemStack(Material.ARROW));
        }
        p.showTitle(Title.title(
                Component.text("THE SLOTH HAS CHOSEN YOU", NamedTextColor.AQUA, TextDecoration.BOLD),
                Component.text("Rest now... your enemies will too.", NamedTextColor.GRAY),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1))));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
    }
}
