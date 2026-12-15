package com.cookieukw.SimTale;

import com.cookieukw.SimTale.logic.UiTestPage;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Opens a production UI layout without binding any of its controls. */
final class UiTestCommand extends AbstractPlayerCommand {
    private static final Map<String, String> UI_FILES = Map.ofEntries(
            Map.entry("npcinteraction", "NPCInteraction/NPCInteraction.ui"),
            Map.entry("npcpregnancy", "NPCPregnancy/NPCPregnancy.ui"),
            Map.entry("playerpregnancy", "NPCPregnancy/NPCPregnancy.ui"),
            Map.entry("playergender", "PlayerGender/PlayerGender.ui"),
            Map.entry("merchanttrade", "MerchantTrade/MerchantTrade.ui"),
            Map.entry("piggybank", "SimTale/PiggyBank.ui"),
            Map.entry("simgraveyard", "SimGraveyard/SimGraveyard.ui"),
            Map.entry("simbathdebug", "SimBathDebug/SimBathDebug.ui"),
            Map.entry("simbeddebug", "SimBedDebug/SimBedDebug.ui"),
            Map.entry("simchestdebug", "SimChestDebug/SimChestDebug.ui"),
            Map.entry("simdebug", "SimDebug/SimDebug.ui"),
            Map.entry("simtaleguide", "SimTaleGuide.ui"),
            Map.entry("calhambequehud", "Calhambeque/CalhambequeHud.ui"));

    private final OptionalArg<String> screenArg;

    UiTestCommand() {
        super("uitest", "Opens a SimTale interface for visual inspection only");
        this.setPermissionGroups("Adventure");
        this.screenArg = this.withOptionalArg("screen", "Screen name or list", ArgTypes.STRING);
    }

    @Override
    protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        String requested = ctx.get(this.screenArg);
        if (requested == null || requested.isBlank() || requested.equalsIgnoreCase("list")) {
            String screens = UI_FILES.keySet().stream().sorted().collect(Collectors.joining(", "));
            ctx.sendMessage(Message.raw("[SimTale] Available screens: " + screens));
            ctx.sendMessage(Message.raw("[SimTale] Usage: /simtale uitest --screen=<screen>. "
                    + "Press Esc to close; controls are visual only."));
            return;
        }

        String key = requested.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        String uiFile = UI_FILES.get(key);
        if (uiFile == null) {
            ctx.sendMessage(Message.raw("[SimTale] Unknown screen: " + requested
                    + ". Use /simtale uitest --screen=list."));
            return;
        }

        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) {
            ctx.sendMessage(Message.raw("[SimTale] Could not find the player."));
            return;
        }

        player.getPageManager().openCustomPage(ref, store, new UiTestPage(playerRef, uiFile));
    }
}
