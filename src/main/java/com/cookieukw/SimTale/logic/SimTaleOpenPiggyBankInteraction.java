package com.cookieukw.SimTale.logic;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/** Block-use interaction that opens the player's piggy-bank page. */
public final class SimTaleOpenPiggyBankInteraction extends SimpleInstantInteraction {

    public static final String ID = "SimTale_OpenPiggyBank";

    public SimTaleOpenPiggyBankInteraction() {
        super(ID);
    }

    @Override
    protected void firstRun(@Nonnull InteractionType type, @Nonnull InteractionContext context,
            @Nonnull CooldownHandler cooldownHandler) {
        Ref<EntityStore> entity = context.getEntity();
        CommandBuffer<EntityStore> commandBuffer = context.getCommandBuffer();
        if (entity == null || commandBuffer == null) {
            context.getState().state = InteractionState.Failed;
            return;
        }

        Player player = commandBuffer.getComponent(entity, Player.getComponentType());
        PlayerRef playerRef = commandBuffer.getComponent(entity, PlayerRef.getComponentType());
        if (player == null || playerRef == null) {
            context.getState().state = InteractionState.Failed;
            return;
        }

        SimTaleItemRegistry.openPiggyBank(player, playerRef);
        context.getState().state = InteractionState.Finished;
    }
}
