package me.sloth;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;

public final class Passive implements Listener {
    private final SlothPlugin plugin;

    public Passive(SlothPlugin plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p) || !SlothBow.is(e.getBow())) return;
        if (!(e.getProjectile() instanceof AbstractArrow arrow)) return;

        arrow.setVisibleByDefault(false); // hide the boring arrow
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        Model model = new Model(arrow.getLocation(), arrow.getVelocity(), 1.6f);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 0.7f, 1.6f);

        int[] age = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (++age[0] > 200 || (age[0] > 1 && (!arrow.isValid() || arrow.isInBlock()))) {
                model.remove();
                if (arrow.isValid()) arrow.remove();
                task.cancel();
                return;
            }
            var loc = arrow.getLocation();
            model.move(loc, arrow.getVelocity());
            loc.getWorld().spawnParticle(Particle.DUST, loc, 6, 0.1, 0.1, 0.1,
                    new Particle.DustOptions(Color.AQUA, 1.2f));
            loc.getWorld().spawnParticle(Particle.END_ROD, loc, 1, 0, 0, 0, 0);
        }, 1L, 1L);
    }
}
