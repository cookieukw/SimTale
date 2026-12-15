package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.logic.SimTaleItemRegistry;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/** Opens the piggy-bank page when a player uses a placed SimTale piggy bank. */
public final class PiggyBankUseSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    public PiggyBankUseSystem() {
        super(UseBlockEvent.Pre.class);
    }

    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull UseBlockEvent.Pre event) {
        BlockType blockType = event.getBlockType();
        if (blockType == null || !"SimTale_PiggyBank".equals(blockType.getId())) {
            return;
        }

        Player player = chunk.getComponent(index, Player.getComponentType());
        Ref<EntityStore> playerRef = chunk.getReferenceTo(index);
        if (player == null || !playerRef.isValid()) {
            return;
        }

        PlayerRef playerRefComponent =
                store.getComponent(playerRef, Universe.get().getPlayerRefComponentType());
        if (playerRefComponent == null) {
            return;
        }

        event.setCancelled(true);
        SimTaleItemRegistry.openPiggyBank(player, playerRefComponent);
    }
}
