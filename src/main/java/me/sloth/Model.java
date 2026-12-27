package me.sloth;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A 3D arrow built from block displays, so it always points exactly where it flies. */
public final class Model {
    private static final Set<Model> ALIVE = new HashSet<>();

    private record Part(BlockDisplay display, Vector3f center, Vector3f size) {}

    private final List<Part> parts = new ArrayList<>();

    public Model(Location tip, Vector dir, float s) {
        add(tip, s, 0, 0, -0.04f, 0.05f, 0.05f, 0.08f, Material.SEA_LANTERN);
        add(tip, s, 0, 0, -0.12f, 0.13f, 0.04f, 0.08f, Material.DIAMOND_BLOCK);
        add(tip, s, 0, 0, -0.20f, 0.22f, 0.04f, 0.08f, Material.DIAMOND_BLOCK);
        add(tip, s, 0, 0, -0.80f, 0.05f, 0.05f, 1.20f, Material.STRIPPED_PALE_OAK_LOG);
        add(tip, s, 0, 0, -1.28f, 0.28f, 0.02f, 0.28f, Material.WHITE_STAINED_GLASS);
        add(tip, s, 0, 0, -1.28f, 0.02f, 0.28f, 0.28f, Material.WHITE_STAINED_GLASS);
        ALIVE.add(this);
        move(tip, dir);
    }

    private void add(Location at, float s, float x, float y, float z,
                     float w, float h, float d, Material mat) {
        Location spawn = at.clone();
        spawn.setYaw(0);
        spawn.setPitch(0);
        BlockDisplay display = at.getWorld().spawn(spawn, BlockDisplay.class, e -> {
            e.setBlock(mat.createBlockData());
            e.setPersistent(false);
            e.setTeleportDuration(2);
            e.setInterpolationDuration(2);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setViewRange(3f);
        });
        parts.add(new Part(display, new Vector3f(x, y, z).mul(s), new Vector3f(w, h, d).mul(s)));
    }

    public void move(Location tip, Vector dir) {
        Vector3f forward = dir.toVector3f();
        if (forward.lengthSquared() < 1.0e-6f) forward.set(0, -1, 0);
        Quaternionf rot = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), forward.normalize());

        Location loc = tip.clone();
        loc.setYaw(0);
        loc.setPitch(0);
        for (Part p : parts) {
            Vector3f corner = new Vector3f(p.size()).mul(-0.5f).add(p.center());
            rot.transform(corner);
            p.display().teleport(loc);
            p.display().setInterpolationDelay(0);
            p.display().setTransformation(new Transformation(
                    corner, new Quaternionf(rot), new Vector3f(p.size()), new Quaternionf()));
        }
    }

    public void remove() {
        parts.forEach(p -> p.display().remove());
        ALIVE.remove(this);
    }

    public static void removeAll() {
        new ArrayList<>(ALIVE).forEach(Model::remove);
    }
}
