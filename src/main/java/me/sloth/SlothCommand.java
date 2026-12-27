package me.sloth;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public final class SlothCommand implements BasicCommand {
    private final Gate gate;

    public SlothCommand(Gate gate) { this.gate = gate; }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player p)) {
            source.getSender().sendMessage("Only players can awaken the Sloth.");
            return;
        }
        if (!p.isOp()) {
            p.sendMessage(Component.text("🦥 Your laziness is not enough, mortal...", NamedTextColor.DARK_RED));
            p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 1f, 0.5f);
            return;
        }
        gate.open(p);
    }
}
