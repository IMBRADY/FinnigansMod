package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Anything Morvane conjures or binds to himself - pylons, courtiers, lanterns, chains, echoes. They
 * never harm one another or him, and they all go when he does.
 */
public interface MorvaneMinion {
    @Nullable UUID getOwnerUUID();

    /** The Regent this belongs to, if he's loaded. Server only; null on the client. */
    @Nullable
    default MorvaneEntity findOwner(Level level) {
        UUID id = getOwnerUUID();
        if (id == null || !(level instanceof ServerLevel server)) return null;
        Entity owner = server.getEntity(id);
        return owner instanceof MorvaneEntity morvane && morvane.isAlive() ? morvane : null;
    }

    /** Whether {@code other} is Morvane or one of his own. */
    static boolean ofTheCourt(@Nullable Entity other) {
        return other instanceof MorvaneEntity || other instanceof MorvaneMinion;
    }
}
