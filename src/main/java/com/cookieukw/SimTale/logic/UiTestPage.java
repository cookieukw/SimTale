package com.cookieukw.SimTale.logic;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/**
 * Visual-only host for SimTale layouts. It intentionally registers no UI event bindings,
 * so buttons and controls in the selected layout cannot invoke gameplay actions.
 */
public final class UiTestPage extends InteractiveCustomUIPage<String> {
    private final String uiFile;

    public UiTestPage(@Nonnull PlayerRef playerRef, @Nonnull String uiFile) {
        super(playerRef, CustomPageLifetime.CanDismiss,
                BuilderCodec.builder(String.class, String::new).build());
        this.uiFile = uiFile;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> playerRef, UICommandBuilder commandBuilder,
            @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        commandBuilder.append(this.uiFile);
        // Deliberately do not add event bindings. Dismiss with Escape.
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> playerRef,
            @Nonnull Store<EntityStore> store, @Nonnull String data) {
        // Controls are intentionally inert in this visual test page.
    }
}
