package me.sloth;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class SlothPlugin extends JavaPlugin {
    private Abilities abilities;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        SlothBow.init(this);
        abilities = new Abilities(this);

        var pm = getServer().getPluginManager();
        pm.registerEvents(abilities, this);
        pm.registerEvents(new Passive(this), this);

        new Wings(this).start();

        registerCommand("sloth", "Summon the Sloth bow", List.of("Sloth"),
                new SlothCommand(new Gate(this)));
    }

    @Override
    public void onDisable() {
        if (abilities != null) abilities.unfreezeAll();
        Model.removeAll();
    }
}
