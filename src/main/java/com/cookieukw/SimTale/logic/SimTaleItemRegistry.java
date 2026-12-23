package com.cookieukw.SimTale.logic;

import com.cookieukw.SimTale.db.SimTaleLifecyclePersistence;


import java.util.function.Consumer;
import java.util.Comparator;
import com.cookie.runecore.api.RuneCoreItemManager;
import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.SimNPCFactory;
import com.cookieukw.SimTale.core.Profession;
import com.cookieukw.SimTale.core.WorldUtil;
import com.cookieukw.SimTale.config.SimTaleConfigManager;
import com.cookieukw.SimTale.systems.BedRegistry;
import com.cookieukw.SimTale.systems.HouseBlueprintHelper;
import com.cookieukw.SimTale.systems.HouseManager;
import com.cookieukw.SimTale.core.HouseBlockPos;
import com.cookieukw.SimTale.systems.NPCMovementHelper;
import com.cookieukw.SimTale.db.SimBedData.BedPos;
import com.cookieukw.SimTale.systems.VillageManager;
import com.cookieukw.SimTale.systems.InspectorJournalHelper;
import com.cookieukw.SimTale.systems.SimTaleEventHandler;
import com.cookieukw.SimTale.systems.SimTaleJuiceHelper;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import org.joml.Vector3d;

import com.cookieukw.SimTale.core.Mood;
import com.cookieukw.SimTale.core.NeedsHelper;
import com.cookieukw.SimTale.core.lifecycle.GrowthComponent;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.protocol.SoundCategory;

public class SimTaleItemRegistry {
    
    private static long lastBellTimeMs = 0;


    public static void init() {
        RuneCoreItemManager.register("SimTale_PiggyBank", SimTaleItemRegistry::openPiggyBank);

        RuneCoreItemManager.register("SimTaleGuide", (player, playerRef) ->
                openPage(player, playerRef, (_, _) -> new SimTaleGuidePage(playerRef, player)));

        RuneCoreItemManager.register("TownBell", (player, playerRef) -> {
            long now = System.currentTimeMillis();
            if (now < lastBellTimeMs + 300000) { // 5 minute cooldown (1/4 ingame day)
                playerRef.sendMessage(Message.raw("[SimTale] The bell is still echoing... (cooldown active)"));
                return;
            }
            lastBellTimeMs = now;

            Ref<EntityStore> pRef = playerRef.getReference();
            if (pRef == null || !pRef.isValid()) return;
            Store<EntityStore> store = pRef.getStore();
            TransformComponent transform = store.getComponent(pRef, TransformComponent.getComponentType());
            if (transform == null) return;

            InventoryComponent.Hotbar hotbar = store.getComponent(pRef, InventoryComponent.Hotbar.getComponentType());
            if (hotbar != null) {
                ItemStack bellItem = InventoryComponent.getItemInHand(store, pRef);
                if (bellItem != null && "TownBell".equals(bellItem.getItemId())) {
                    String usesStr = bellItem.getFromMetadataOrNull("simtale_uses_left", Codec.STRING);
                    int usesLeft = 3;
                    if (usesStr != null) {
                        try {
                            usesLeft = Integer.parseInt(usesStr);
                        } catch (NumberFormatException ignored) {}
                    }
                    usesLeft--;
                    
                    if (usesLeft <= 0) {
                        hotbar.getInventory().removeItemStackFromSlot(hotbar.getActiveSlot(), 1);
                        playerRef.sendMessage(Message.translation("general.bell.broke"));
                    } else {
                        ItemStack newBell = bellItem.withMetadata("simtale_uses_left", Codec.STRING, String.valueOf(usesLeft));
                        hotbar.getInventory().removeItemStackFromSlot(hotbar.getActiveSlot(), 1);
                        hotbar.getInventory().addItemStack(newBell);
                        playerRef.sendMessage(Message.translation("general.bell.uses_left").param("count", usesLeft));
                    }
                    int soundIndex = SoundEvent.getAssetMap().getIndex("SimTale/TownBell");
                    SoundUtil.playSoundEvent3dToPlayer(pRef, soundIndex, SoundCategory.UI, transform.getPosition(), store);
                }
            }

            Vector3d pPos = transform.getPosition();
            int count = 0;
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;

                TransformComponent npcTransform = store.getComponent(npc.entityRef, TransformComponent.getComponentType());
                if (npcTransform == null) continue;

                double distSq = npcTransform.getPosition().distanceSquared(pPos);
                if (distSq > 50.0 * 50.0) continue;

                npc.forceSleep = true;
                count++;
            }

            if (count > 0) {
                playerRef.sendMessage(Message.translation("general.bell.rang").param("count", count));
            } else {
                playerRef.sendMessage(Message.translation("general.bell.rang_none"));
            }
        });
        
        /* The three lenses below replace placeholder handlers that only printed a line of hardcoded
        Portuguese with an emoji the client renders as "??".
        */
        RuneCoreItemManager.register("InspectorsJournal", (_, playerRef) ->
                withPlayerPosition(playerRef, pos ->
                        InspectorJournalHelper.inspect(worldOf(playerRef), playerRef, pos)));

        RuneCoreItemManager.register("InnkeepersLedger", (player, playerRef) ->
                openPage(player, playerRef, (_, _) ->
                        new SimBedDebugPage(playerRef, player, 0, true)));

        RuneCoreItemManager.register("HouseBlueprint", (_, playerRef) ->
                withPlayerPosition(playerRef, pos ->
                        HouseBlueprintHelper.inspect(worldOf(playerRef), playerRef, pos)));
        
        RuneCoreItemManager.register("ImmigrationContract", (_, playerRef) -> {
            if (playerRef.getReference() == null || !playerRef.getReference().isValid()) {
                return;
            }
            Ref<EntityStore> pRef = playerRef.getReference();
            Store<EntityStore> store = pRef.getStore();
            TransformComponent transform = store.getComponent(pRef, TransformComponent.getComponentType());
            if (transform == null) {
                return;
            }

            Vector3d pos = new Vector3d(transform.getPosition()).add(2, 0, 2);
            InventoryComponent.Hotbar hotbar = store.getComponent(pRef, InventoryComponent.Hotbar.getComponentType());
            World world = WorldUtil.fromEntityRef(pRef);
            if (hotbar == null || world == null) return;
            var slot = hotbar.getActiveSlot();
            world.execute(() -> inviteResident(world, pRef, playerRef, pos, slot));
        });
        
        /* Was entirely missing — Baby.json points its Secondary interaction at
        "RuneCore_GenericItemUse" same as every other custom item here, but with no matching
        register() call RuneCoreGenericItemInteraction always logged "No handler registered
        for item: Baby" and the interaction just failed.
        */
        RuneCoreItemManager.register("Baby", (player, playerRef) -> {
            if (playerRef.getReference() == null || !playerRef.getReference().isValid()) {
                return;
            }
            Ref<EntityStore> pRef = playerRef.getReference();
            Store<EntityStore> store = pRef.getStore();
            TransformComponent transform = store.getComponent(pRef, TransformComponent.getComponentType());
            if (transform == null) {
                return;
            }
            ItemStack heldItem = InventoryComponent.getItemInHand(store, pRef);
            if (heldItem == null || !"Baby".equals(heldItem.getItemId())) {
                return;
            }

            /* No target block available from this interaction (unlike a raycasted click) — same
            "just in front of the player" placement ImmigrationContract above uses.
            */
            Vector3d spawnPos = new Vector3d(transform.getPosition()).add(2, 0, 2);

            /* Structural write (spawnNPC -> Store.addEntity) from inside the interaction's own
            processing window — same deferral ImmigrationContract needs above.
            */
            WorldUtil.execute(() -> SimTaleEventHandler.placeBabyFromHeldItem(store, pRef, playerRef, heldItem, spawnPos));
        });

        /* Blueprint_TavernHouse is a real placeable block now (BedPlaceBlockEventSystem/
        BedBlockEventSystem react to it being placed/broken, and SimTaleEventHandler reacts to
        it being right-clicked), not an item interaction — see those classes for why: a
        live-following hologram (tried first) turned out to cost a full obstruction re-scan of
        the whole prefab on every rotation, which was expensive enough to bog down the server
        for the one active preview alone. Nothing to register here anymore.
        */

        RuneCoreItemManager.register("QuartermastersGlass", (player, playerRef) ->
                openPage(player, playerRef, (_, _) ->
                        new SimChestDebugPage(playerRef, player, 0, true)));

        RuneCoreItemManager.register("BirthdayCake", (_, playerRef) -> {
            Ref<EntityStore> pRef = playerRef.getReference();
            if (pRef == null || !pRef.isValid()) return;
            Store<EntityStore> store = pRef.getStore();
            TransformComponent playerTransform = store.getComponent(pRef, TransformComponent.getComponentType());
            if (playerTransform == null) return;

            SimNPCComponent nearestNpc = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;

                TransformComponent npcTransform = store.getComponent(npc.entityRef, TransformComponent.getComponentType());
                if (npcTransform == null) continue;

                double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                if (distSq < minDistance && distSq <= 36.0) { // Within 6 blocks
                    minDistance = distSq;
                    nearestNpc = npc;
                }
            }

            if (nearestNpc == null) {
                playerRef.sendMessage(Message.translation("general.cake.no_npc_nearby"));
                return;
            }

            InventoryComponent.Hotbar hotbar = store.getComponent(pRef, InventoryComponent.Hotbar.getComponentType());
            if (hotbar != null) {
                hotbar.getInventory().removeItemStackFromSlot(hotbar.getActiveSlot(), 1);
            }

            // Fill hunger and fun needs
            NeedsHelper.setNeed(store, nearestNpc.entityRef, NeedsHelper.HUNGER_ID, 100f);
            NeedsHelper.setNeed(store, nearestNpc.entityRef, NeedsHelper.FUN_ID, 100f);

            // Boost relationship
            com.cookieukw.SimTale.core.Relationship rel = nearestNpc.getRelationship(playerRef.getUuid());
            if (rel != null) {
                rel.addAffinity(15);
                rel.addFriendship(15);
            }

            // If child with BabyNeeds, grant affection and feed bonus
            if (nearestNpc.entityId != null) {
                GrowthComponent gc = SimTaleLifecyclePersistence.load("child_" + nearestNpc.entityId, GrowthComponent.class);
                if (gc != null && gc.babyNeeds != null) {
                    gc.babyNeeds.showAffection(30f);
                    gc.babyNeeds.feed(30f);
                    SimTaleLifecyclePersistence.save("child_" + gc.childId, gc);
                }
            }

            long tick = WorldUtil.tick();
            nearestNpc.setEmotion(Mood.EXCITED, 1.0f, "birthday_cake", tick);
            SimTaleJuiceHelper.spawnHeartParticles(playerTransform.getPosition(), store);
            SimTaleJuiceHelper.playSoundSafe("SimTale/BirthdayCheer", playerTransform.getPosition(), store);

            playerRef.sendMessage(Message.translation("general.cake.celebrated")
                    .param("name", nearestNpc.name));
        });
        
        /* The ring's real behaviour lives in the gift path (InteractionManager); this only fires
        when it is used on nothing.
        */
        RuneCoreItemManager.register("WeddingRing", (_, playerRef) ->
                playerRef.sendMessage(Message.translation("general.ring.holding")));
    }

    /**
     * Runs {@code action} with the player's current position, or does nothing if it cannot be read.
     * <p>
     * RuneCore's callback hands over the player and nothing else — no target block, no target
     * entity. Items that need to know "which bed" or "which villager" therefore have to work from
     * where the player is standing.
     */
    private static synchronized void inviteResident(World world, Ref<EntityStore> player,
                                                     PlayerRef playerRef, Vector3d pos, short slot) {
        if (!player.isValid()) return;
        Store<EntityStore> store = player.getStore();
        InventoryComponent.Hotbar hotbar = store.getComponent(player, InventoryComponent.Hotbar.getComponentType());
        if (hotbar == null) return;
        ItemStack contract = hotbar.getInventory().getItemStack(slot);
        if (contract == null || contract.isEmpty() || !"ImmigrationContract".equals(contract.getItemId())) return;

        int limit = SimTaleConfigManager.getConfig().immigrationServerLimit;
        long active = SimTale.ACTIVE_NPCS.stream().filter(npc -> !npc.isReaper).count();
        if (limit > 0 && active >= limit) {
            playerRef.sendMessage(Message.translation("general.contract.village_full")
                    .param("active", (int) active).param("limit", limit));
            return;
        }

        var localSims = SimTale.ACTIVE_NPCS.stream()
                .filter(npc -> npc.entityRef != null && npc.entityRef.isValid()
                        && npc.entityRef.getStore() == store)
                .toList();
        var residents = localSims.stream()
                .filter(npc -> !npc.isReaper && npc.profession != Profession.MERCHANT)
                .toList();
        boolean hasLocalHome = residents.stream().anyMatch(npc -> npc.bedLocation != null
                && nearContract(pos, npc.bedLocation.x, npc.bedLocation.z));
        long residentsWithoutBeds = residents.stream().filter(npc -> {
            if (npc.bedLocation != null || InteractionManager.isNpcAChild(npc)) return false;
            TransformComponent transform = store.getComponent(npc.entityRef, TransformComponent.getComponentType());
            return transform != null && nearContract(pos, transform.getPosition().x, transform.getPosition().z);
        }).count();
        boolean established = hasLocalHome || residentsWithoutBeds > 0;

        BedPos bed = BedRegistry.registeredBeds(world).stream()
                .filter(candidate -> nearContract(pos, candidate.x, candidate.z))
                .filter(candidate -> localSims.stream().noneMatch(npc -> npc.bedLocation != null
                        && npc.bedLocation.x == candidate.x && npc.bedLocation.y == candidate.y
                        && npc.bedLocation.z == candidate.z))
                .sorted(Comparator.comparingDouble(candidate ->
                        pos.distanceSquared(candidate.x + 0.5, candidate.y, candidate.z + 0.5)))
                .filter(candidate -> {
                    var block = NPCMovementHelper.getBlockTypeSafe(world, candidate.x, candidate.y, candidate.z);
                    return block != null && BedRegistry.isBedId(block.getId())
                            && HouseManager.checkFullCompatibility(world,
                                    new HouseBlockPos(candidate.x, candidate.y, candidate.z),
                                    playerRef.getUuid()).fullyCompatible();
                })
                .skip(residentsWithoutBeds)
                .findFirst().orElse(null);
        if (established && bed == null) {
            playerRef.sendMessage(Message.translation("general.contract.no_housing"));
            return;
        }

        SimNPCFactory.NPCType type = Math.random() < 0.5
                ? SimNPCFactory.NPCType.HUMAN_MALE : SimNPCFactory.NPCType.HUMAN_FEMALE;
        Ref<EntityStore> npcRef = SimNPCFactory.spawnNPC(store, pos, type);
        hotbar.getInventory().removeItemStackFromSlot(slot, 1);
        SimNPCComponent npc = store.getComponent(npcRef, SimTale.SIM_NPC_COMPONENT_TYPE);
        if (npc != null && bed != null) HouseManager.validateAndClaimBed(world, bed, npc);
        playerRef.sendMessage(npc != null
                ? Message.translation("general.contract.arrived").param("name", npc.name)
                : Message.translation("general.contract.arrived_unnamed"));
    }

    private static boolean nearContract(Vector3d pos, double x, double z) {
        double dx = pos.x - x;
        double dz = pos.z - z;
        return dx * dx + dz * dz <= VillageManager.LINK_DISTANCE * VillageManager.LINK_DISTANCE;
    }

    private static void withPlayerPosition(PlayerRef playerRef, Consumer<Vector3d> action) {
        Ref<EntityStore> pRef = playerRef.getReference();
        if (pRef == null || !pRef.isValid()) return;

        TransformComponent transform = pRef.getStore()
                .getComponent(pRef, TransformComponent.getComponentType());
        if (transform == null) return;

        action.accept(new Vector3d(transform.getPosition()));
    }

    /** Resolves the world that owns the player instead of assuming the first loaded world. */
    private static World worldOf(PlayerRef playerRef) {
        Ref<EntityStore> ref = playerRef != null ? playerRef.getReference() : null;
        World world = ref != null && ref.isValid() ? WorldUtil.fromEntityRef(ref) : null;
        return world != null ? world : WorldUtil.first();
    }

    /**
     * Opens a custom page from an item interaction.
     * <p>
     * Deferred onto the world thread for the same reason every other structural operation in this
     * class is: item interactions run inside the store's processing window.
     */
    private static void openPage(Player player, PlayerRef playerRef, PageFactory factory) {
        Ref<EntityStore> pRef = playerRef.getReference();
        if (pRef == null || !pRef.isValid()) return;

        Store<EntityStore> store = pRef.getStore();
        WorldUtil.execute(() -> {
            if (!pRef.isValid()) return;
            player.getPageManager().openCustomPage(pRef, store, factory.create(pRef, store));
        });
    }

    public static void openPiggyBank(Player player, PlayerRef playerRef) {
        openPage(player, playerRef, (_, _) -> new PiggyBankPage(playerRef, player));
    }

    @FunctionalInterface
    private interface PageFactory {
        InteractiveCustomUIPage<String> create(Ref<EntityStore> playerRef, Store<EntityStore> store);
    }
}
