package me.sloth;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class Abilities implements Listener {
    private final SlothPlugin plugin;
    private final NamespacedKey freezeKey;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, LivingEntity> frozen = new HashMap<>();
    private final Map<UUID, Boolean> oldAI = new HashMap<>();

    public Abilities(SlothPlugin plugin) {
        this.plugin = plugin;
        this.freezeKey = new NamespacedKey(plugin, "freeze");
    }

    // ---------- triggers ----------

    @EventHandler
    public void onLeftClick(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.LEFT_CLICK_AIR && e.getAction() != Action.LEFT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (!p.isSneaking() || !SlothBow.is(e.getItem())) return;
        e.setCancelled(true);
        slumber(p, findTarget(p));
    }

    @EventHandler
    public void onHitEntity(PrePlayerAttackEntityEvent e) {
        Player p = e.getPlayer();
        if (!p.isSneaking() || !SlothBow.is(p.getInventory().getItemInMainHand())) return;
        e.setCancelled(true);
        slumber(p, e.getAttacked() instanceof LivingEntity l && valid(p, l) ? l : findTarget(p));
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (!p.isSneaking() || !SlothBow.is(p.getInventory().getItemInMainHand())) return;
        e.setCancelled(true);
        swarm(p, findTarget(p));
    }

    // ---------- targeting ----------

    private boolean valid(Player p, Entity e) {
        if (!(e instanceof LivingEntity l) || e.equals(p) || e instanceof ArmorStand) return false;
        if (l.isDead() || l.isInvulnerable()) return false;
        if (e instanceof Player t) {
            return t.getGameMode() == GameMode.SURVIVAL || t.getGameMode() == GameMode.ADVENTURE;
        }
        return true;
    }

    private LivingEntity findTarget(Player p) {
        double range = plugin.getConfig().getDouble("target-range");
        var hit = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(),
                range, 1.5, e -> valid(p, e) && p.hasLineOfSight(e));
        return hit == null ? null : (LivingEntity) hit.getHitEntity();
    }

    private boolean ready(Player p, LivingEntity target, String ability) {
        if (target == null) {
            p.sendActionBar(Component.text("No one to put to sleep...", NamedTextColor.GRAY));
            return false;
        }
        String key = p.getUniqueId() + ability;
        long now = System.currentTimeMillis();
        long left = cooldowns.getOrDefault(key, 0L) - now;
        if (left > 0) {
            p.sendActionBar(Component.text("☾ " + ability + " recharging: " + (left / 1000 + 1) + "s",
                    NamedTextColor.RED));
            return false;
        }
        cooldowns.put(key, now + plugin.getConfig().getLong("cooldown-seconds") * 1000);
        p.sendActionBar(Component.text("☾ " + ability.toUpperCase(Locale.ROOT) + " ☽", NamedTextColor.AQUA));
        return true;
    }

    // ---------- ability 1: Eternal Slumber ----------

    private void slumber(Player caster, LivingEntity target) {
        if (!ready(caster, target, "Eternal Slumber")) return;

        var cfg = plugin.getConfig();
        int duration = cfg.getInt("slumber.freeze-seconds") * 20;
        int strikeAt = cfg.getInt("slumber.strike-after-seconds") * 20;
        float size = (float) cfg.getDouble("slumber.giant-size");

        freeze(target);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_BELL_RESONATE, 2f, 0.6f);

        Model[] giant = {null};
        int[] t = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            int tick = t[0]++;
            boolean gone = target.isDead() || !target.isValid();
            if (tick >= duration || gone) {
                if (giant[0] != null) giant[0].remove();
                unfreeze(target);
                task.cancel();
                return;
            }

            Location base = target.getLocation();
            World world = base.getWorld();
            var random = ThreadLocalRandom.current();
            target.setFreezeTicks(target.getMaxFreezeTicks() - 1);
            target.setVelocity(new Vector(0, Math.min(0, target.getVelocity().getY()), 0));

            // feathers everywhere
            ItemStack feather = new ItemStack(Material.FEATHER);
            for (int i = 0; i < 12; i++) {
                Location at = base.clone().add(random.nextDouble(-8, 8),
                        random.nextDouble(3, 8), random.nextDouble(-8, 8));
                world.spawnParticle(Particle.ITEM, at, 0, 0, -1, 0, 0.08, feather);
            }
            world.spawnParticle(Particle.SNOWFLAKE, base.clone().add(0, 1, 0), 5, 0.5, 0.8, 0.5, 0.01);

            // magic circle
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12 + tick * 0.1;
                world.spawnParticle(Particle.DUST, base.clone().add(Math.cos(a) * 2.5, 0.1, Math.sin(a) * 2.5),
                        1, new Particle.DustOptions(Color.AQUA, 1.3f));
            }

            // the colossal arrow: hovers, then drops in 10 ticks
            Vector down = new Vector(0, -1, 0);
            if (tick == 10) {
                giant[0] = new Model(base.clone().add(0, 18, 0), down, size);
                world.playSound(base, Sound.BLOCK_END_PORTAL_SPAWN, 1f, 1.4f);
            }
            if (giant[0] != null) {
                int fall = tick - strikeAt;
                double height = fall < 0 ? 18 : Math.max(0.2, 18 - fall * 1.8);
                giant[0].move(base.clone().add(0, height, 0), down);
                world.spawnParticle(Particle.END_ROD, base.clone().add(0, height + 2, 0), 8, 1, 2, 1, 0.02);
                if (fall == 10) strike(caster, target);
                if (fall >= 40) {
                    giant[0].remove();
                    giant[0] = null;
                }
            }
        }, 0L, 1L);
    }

    private void strike(Player caster, LivingEntity target) {
        Location loc = target.getLocation();
        World world = loc.getWorld();
        world.spawnParticle(Particle.EXPLOSION_EMITTER, loc, 2);
        world.spawnParticle(Particle.END_ROD, loc.clone().add(0, 1, 0), 150, 0.3, 0.3, 0.3, 0.6);
        world.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
        world.playSound(loc, Sound.ITEM_TRIDENT_THUNDER, 2f, 0.8f);

        // STARVE ignores armor, shields, Protection and Resistance, but totems still work
        DamageSource source = DamageSource.builder(DamageType.STARVE)
                .withCausingEntity(caster).withDirectEntity(caster).build();

        var gear = target.getEquipment();
        boolean totem = gear != null
                && (gear.getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
                || gear.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING);

        double damage = plugin.getConfig().getDouble("slumber.true-damage");
        if (totem && plugin.getConfig().getBoolean("slumber.force-totem-pop")) damage = 10_000;

        target.setNoDamageTicks(0);
        target.damage(damage, source);
    }

    // ---------- ability 2: Thousand Naps ----------

    private void swarm(Player caster, LivingEntity target) {
        if (!ready(caster, target, "Thousand Naps")) return;

        int count = plugin.getConfig().getInt("swarm.arrows");
        double damage = plugin.getConfig().getDouble("swarm.damage-per-arrow");
        for (int i = 0; i < count; i++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> launch(caster, target, damage), i * 2L);
        }
    }

    private void launch(Player caster, LivingEntity target, double damage) {
        if (!caster.isOnline() || target.isDead() || !target.isValid()
                || !caster.getWorld().equals(target.getWorld())) return;

        var random = ThreadLocalRandom.current();
        Location pos = caster.getEyeLocation().add(random.nextDouble(-3, 3),
                random.nextDouble(0, 3), random.nextDouble(-3, 3));
        Vector[] vel = {new Vector(random.nextDouble(-.5, .5), .7, random.nextDouble(-.5, .5))};
        Model model = new Model(pos, vel[0], 1.2f);
        pos.getWorld().playSound(pos, Sound.ENTITY_ARROW_SHOOT, 1f, 1.5f);

        int[] age = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (target.isDead() || !target.isValid() || !pos.getWorld().equals(target.getWorld())) {
                model.remove();
                task.cancel();
                return;
            }
            Vector to = target.getBoundingBox().getCenter().subtract(pos.toVector());
            double speed = Math.min(2.5, 0.6 + age[0] * 0.06);

            // cannot miss: close enough, or out of patience
            if (to.length() <= speed || ++age[0] > 80) {
                target.setNoDamageTicks(0);
                target.damage(damage, DamageSource.builder(DamageType.MAGIC)
                        .withCausingEntity(caster).withDirectEntity(caster).build());
                target.getWorld().spawnParticle(Particle.CRIT,
                        target.getBoundingBox().getCenter().toLocation(target.getWorld()),
                        20, 0.3, 0.5, 0.3, 0.3);
                model.remove();
                task.cancel();
                return;
            }
            double steer = Math.min(1, age[0] / 20.0);
            vel[0] = vel[0].multiply(1 - steer).add(to.normalize().multiply(speed * steer));
            pos.add(vel[0]);
            model.move(pos, vel[0]);
            pos.getWorld().spawnParticle(Particle.END_ROD, pos, 1, 0, 0, 0, 0);
        }, 1L, 1L);
    }

    // ---------- freezing ----------

    private void freeze(LivingEntity target) {
        frozen.put(target.getUniqueId(), target);
        for (Attribute attribute : List.of(Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH)) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(freezeKey);
            instance.addTransientModifier(new AttributeModifier(
                    freezeKey, -1.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
        if (target instanceof Mob mob) {
            oldAI.putIfAbsent(mob.getUniqueId(), mob.hasAI());
            mob.setAI(false);
        }
    }

    private void unfreeze(LivingEntity target) {
        frozen.remove(target.getUniqueId());
        for (Attribute attribute : List.of(Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH)) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance != null) instance.removeModifier(freezeKey);
        }
        Boolean ai = oldAI.remove(target.getUniqueId());
        if (ai != null && target instanceof Mob mob) mob.setAI(ai);
        target.setFreezeTicks(0);
    }

    public void unfreezeAll() {
        new ArrayList<>(frozen.values()).forEach(this::unfreeze);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (!frozen.containsKey(e.getPlayer().getUniqueId())) return;
        Location to = e.getTo().clone();
        to.setX(e.getFrom().getX());
        to.setZ(e.getFrom().getZ());
        to.setY(Math.min(to.getY(), e.getFrom().getY())); // can fall, can't rise
        e.setTo(to);
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        var cause = e.getCause();
        if (frozen.containsKey(e.getPlayer().getUniqueId())
                && (cause == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || cause == PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (frozen.containsKey(e.getPlayer().getUniqueId())) unfreeze(e.getPlayer());
    }
}
