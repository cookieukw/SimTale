package com.cookieukw.SimTale.logic;

import com.cookieukw.SimTale.core.Currency;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;

/** Deposit and withdraw screen opened by clicking a placed piggy bank. */
public final class PiggyBankPage extends InteractiveCustomUIPage<String> {
    private static final long MAX_SELECTION = 999_999L;

    private final PlayerRef playerRef;
    private final Player player;
    private long copperSelection = 100L;
    private long thoriumSelection = 100L;
    private long goldSelection = 100L;
    private Message status = Message.raw("");

    public PiggyBankPage(@Nonnull PlayerRef playerRef, @Nonnull Player player) {
        super(playerRef, CustomPageLifetime.CanDismiss,
                BuilderCodec.builder(String.class, String::new).build());
        this.playerRef = playerRef;
        this.player = player;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> playerRef, UICommandBuilder cmd,
                      @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        cmd.append("SimTale/PiggyBank.ui");
        World world = store.getExternalData().getWorld();
        UUID playerId = this.playerRef.getUuid();
        long balance = PiggyBankService.balance(world, playerId);
        long gold = balance / Currency.GOLD_VALUE;
        long remainder = balance % Currency.GOLD_VALUE;
        long thorium = remainder / Currency.THORIUM_VALUE;
        long copper = remainder % Currency.THORIUM_VALUE;

        cmd.set("#Title.TextSpans", Message.translation("ui.piggy.title"));
        cmd.set("#BalanceHeading.TextSpans", Message.translation("ui.piggy.saved"));
        cmd.set("#CopperBalance.TextSpans", Message.raw(Long.toString(copper)));
        cmd.set("#ThoriumBalance.TextSpans", Message.raw(Long.toString(thorium)));
        cmd.set("#GoldBalance.TextSpans", Message.raw(Long.toString(gold)));
        cmd.set("#WithdrawHeading.TextSpans", Message.translation("ui.piggy.withdraw"));
        cmd.set("#DepositHeading.TextSpans", Message.translation("ui.piggy.deposit.heading"));
        cmd.set("#DepositLabel.TextSpans", Message.translation("ui.piggy.deposit"));
        cmd.set("#WithdrawCopperLabel.TextSpans", Message.translation("ui.piggy.withdraw.copper"));
        cmd.set("#WithdrawThoriumLabel.TextSpans", Message.translation("ui.piggy.withdraw.thorium"));
        cmd.set("#WithdrawGoldLabel.TextSpans", Message.translation("ui.piggy.withdraw.gold"));
        cmd.set("#CloseLabel.TextSpans", Message.translation("ui.piggy.close"));
        cmd.set("#CopperAmount.TextSpans", Message.raw(Long.toString(copperSelection)));
        cmd.set("#ThoriumAmount.TextSpans", Message.raw(Long.toString(thoriumSelection)));
        cmd.set("#GoldAmount.TextSpans", Message.raw(Long.toString(goldSelection)));
        cmd.set("#Status.TextSpans", status);

        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnDepositAll",
                new EventData().append("button", "DepositAll"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CopperMinus",
                new EventData().append("button", "CopperMinus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CopperPlus",
                new EventData().append("button", "CopperPlus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#ThoriumMinus",
                new EventData().append("button", "ThoriumMinus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#ThoriumPlus",
                new EventData().append("button", "ThoriumPlus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GoldMinus",
                new EventData().append("button", "GoldMinus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GoldPlus",
                new EventData().append("button", "GoldPlus"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnWithdrawCopper",
                new EventData().append("button", "WithdrawCopper"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnWithdrawThorium",
                new EventData().append("button", "WithdrawThorium"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnWithdrawGold",
                new EventData().append("button", "WithdrawGold"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnClose",
                new EventData().append("button", "Close"), false);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> playerRef, @Nonnull Store<EntityStore> store,
                                @Nonnull String data) {
        if (data.contains("Close")) {
            player.getPageManager().setPage(playerRef, store, Page.None);
            return;
        }

        if (data.contains("CopperMinus") || data.contains("CopperPlus")) {
            copperSelection = adjust(copperSelection, data.contains("CopperPlus"));
            this.rebuild();
            return;
        }
        if (data.contains("ThoriumMinus") || data.contains("ThoriumPlus")) {
            thoriumSelection = adjust(thoriumSelection, data.contains("ThoriumPlus"));
            this.rebuild();
            return;
        }
        if (data.contains("GoldMinus") || data.contains("GoldPlus")) {
            goldSelection = adjust(goldSelection, data.contains("GoldPlus"));
            this.rebuild();
            return;
        }

        World world = store.getExternalData().getWorld();
        UUID playerId = this.playerRef.getUuid();
        CombinedItemContainer inventory = InventoryComponent.getCombined(store, playerRef,
                InventoryComponent.HOTBAR_FIRST);
        if (inventory == null) return;

        if (data.contains("DepositAll")) {
            long deposited = PiggyBankService.depositAll(inventory, world, playerId);
            if (deposited <= 0L) {
                status = Message.translation("ui.piggy.status.no_coins");
            } else {
                status = Message.translation("ui.piggy.status.deposited");
            }
            this.rebuild();
            return;
        }

        String coinId;
        long selection;
        String coinNameKey;
        if (data.contains("WithdrawCopper")) {
            coinId = Currency.COPPER_ID;
            selection = copperSelection;
            coinNameKey = "ui.piggy.coin.copper";
        } else if (data.contains("WithdrawThorium")) {
            coinId = Currency.THORIUM_ID;
            selection = thoriumSelection;
            coinNameKey = "ui.piggy.coin.thorium";
        } else if (data.contains("WithdrawGold")) {
            coinId = Currency.GOLD_ID;
            selection = goldSelection;
            coinNameKey = "ui.piggy.coin.gold";
        } else {
            return;
        }
        long withdrawn = PiggyBankService.withdrawCoins(inventory, world, playerId, coinId, selection);
        if (withdrawn == PiggyBankService.INVENTORY_FULL) {
            status = Message.translation("ui.piggy.status.inventory_full");
        } else if (withdrawn <= 0L) {
            status = Message.translation("ui.piggy.status.empty_coin").param("coin",
                    Message.translation(coinNameKey));
        } else {
            status = Message.translation("ui.piggy.status.withdrawn_coins")
                    .param("amount", Long.toString(withdrawn))
                    .param("coin", Message.translation(coinNameKey));
        }
        this.rebuild();
    }

    private static long adjust(long current, boolean increase) {
        if (increase) return Math.min(MAX_SELECTION, current + 100L);
        return Math.max(100L, current - 100L);
    }
}
