package net.tutla.tums.neoforge;

import net.minecraft.world.entity.player.Player;
import net.tutla.tums.tums.objects.TumsPlayer;

/** A player on NeoForge */
public class NeoForgePlayer extends TumsPlayer {
    public NeoForgePlayer(String name, Player player) {
        super(name, player);
    }

    /** NeoForge lets mods give flight with an attribute too */
    @Override
    public Boolean canFly() {
        return player().mayFly();
    }
}
