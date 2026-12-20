package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.vehicles.CalhambequePhysicsSystem;
import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.MovementControllerType;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerProcessMovementSystem;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSystems;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import org.joml.Vector3f;

import com.hypixel.hytale.server.core.modules.entity.system.TransformSystems;
import com.hypixel.hytale.server.npc.systems.SteeringSystem;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nonnull;

public class PlumbobSystem extends EntityTickingSystem<EntityStore> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    // Cache of scaled Plumbob models per mood to avoid recreating and parsing models on every mood change
    private static final Map<String, Model> SCALED_MODEL_CACHE = new ConcurrentHashMap<>();

    // Maps Player/NPC UUID to Plumbob Entity Ref
    private static final Map<UUID, Ref<EntityStore>> playerPlumbobs = Collections.synchronizedMap(new HashMap<>());
    /**
     * Reverse index of {@link #playerPlumbobs}. The orphan check used
     * {@code playerPlumbobs.containsValue(ref)}, which scans the entire map under its lock for
     * every plumbob on every tick.
     */
    private static final Set<Ref<EntityStore>> trackedPlumbobRefs =
            ConcurrentHashMap.newKeySet();
    /**
     * Refs already queued for removal by {@link #despawnPlumbob} or {@link #removePlumbob}.
     */
    private static final Set<Ref<EntityStore>> pendingDespawns = ConcurrentHashMap.newKeySet();

    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return Query.or(
                SimTale.SIM_NPC_COMPONENT_TYPE,
                Player.getComponentType(),
                PersistentModel.getComponentType()
        );
    }

    @Override
    @Nonnull
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(
                new SystemDependency<>(Order.AFTER, PlayerProcessMovementSystem.class),
                new SystemDependency<>(Order.AFTER, PlayerSystems.ProcessPlayerInput.class),
                new SystemDependency<>(Order.AFTER, SteeringSystem.class),
                new SystemDependency<>(Order.AFTER, RoutineAISystem.class),
                new SystemDependency<>(Order.BEFORE, TransformSystems.EntityTrackerUpdate.class),
                new SystemDependency<>(Order.AFTER, CalhambequePhysicsSystem.class)
        );
    }

    private static Model getOrCreateScaledModel(String moodModelName) {
        return SCALED_MODEL_CACHE.computeIfAbsent(moodModelName, name -> {
            ModelAsset modelAsset = ModelAsset.getAssetMap().getAsset(name);
            if (modelAsset == null) {
                modelAsset = ModelAsset.getAssetMap().getAsset("Plumbob");
            }
            if (modelAsset != null) {
                return Model.createScaledModel(modelAsset, 0.9f);
            }
            return null;
        });
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        
        UUIDComponent uuidComp = chunk.getComponent(index, UUIDComponent.getComponentType());
        if (uuidComp == null) return;
        
        PersistentModel pm = chunk.getComponent(index, PersistentModel.getComponentType());
        if (pm != null && pm.getModelReference().getModelAssetId() != null && pm.getModelReference().getModelAssetId().startsWith("Plumbob")) {
            Ref<EntityStore> thisRef = chunk.getReferenceTo(index);
            if (pendingDespawns.contains(thisRef)) {
                return;
            }
            if (!trackedPlumbobRefs.contains(thisRef)) {
                if (queueDespawn(thisRef, commandBuffer)) {
                    LOGGER.atFine().log("[SimTale] Limpando Plumbob orfao do mundo: " + uuidComp.getUuid());
                }
            }
            return;
        }
        
        boolean isPlayer = chunk.getComponent(index, Player.getComponentType()) != null;
        Ref<EntityStore> owner = chunk.getReferenceTo(index);
        SimNPCComponent npcHere = chunk.getComponent(index, SimTale.SIM_NPC_COMPONENT_TYPE);
        boolean isNpc = npcHere != null;

        if (!isPlayer && !isNpc) return;

        UUID entityUuid = uuidComp.getUuid();
        if (npcHere != null && npcHere.isReaper) {
            despawnPlumbob(entityUuid, commandBuffer);
            return;
        }

        if (npcHere != null && NPCWorkHelper.isAwayOnExpedition(store, chunk.getReferenceTo(index))) {
            despawnPlumbob(entityUuid, commandBuffer);
            return;
        }

        if (chunk.getComponent(index, MountedComponent.getComponentType()) != null) {
            despawnPlumbob(entityUuid, commandBuffer);
            return;
        }

        /* A player in a Calhambeque has no MountedComponent (NPC mounts work differently), and the
        crystal trailed behind the car, then glitched after getting out. Hidden while riding; a
        fresh one spawns over the player once out. */
        if (isPlayer && com.cookieukw.SimTale.vehicles.CalhambequeManager.isRiding(entityUuid)) {
            despawnPlumbob(entityUuid, commandBuffer);
            return;
        }

        TransformComponent entityTransform = chunk.getComponent(index, TransformComponent.getComponentType());
        if (entityTransform == null) return;
        
        World world = store.getExternalData().getWorld();
        if (world == null) return;

        Ref<EntityStore> plumbobRef = getPlumbobForStore(entityUuid, store);
        // Get Mood
        String moodModelName = "Plumbob"; // Default fallback
        if (isNpc) {
            SimNPCComponent npc = chunk.getComponent(index, SimTale.SIM_NPC_COMPONENT_TYPE);
            if (npc != null && npc.getMood() != null) {
                moodModelName = "Plumbob_" + npc.getMood().name();
            }
        }

        double height = 2.2;
        BoundingBox box = chunk.getComponent(index, BoundingBox.getComponentType());
        if (box != null) {
            height = box.getBoundingBox().height() + 0.35;
        }
        boolean attachToPlayer = isPlayer && chunk.getComponent(index, NetworkId.getComponentType()) != null;

        boolean needsNewPlumbob = false;
        if (plumbobRef == null || !plumbobRef.isValid()) {
            needsNewPlumbob = true;
        } else {
            // Check if the plumbob still exists
            TransformComponent plumbobTransform = store.getComponent(plumbobRef, TransformComponent.getComponentType());
            if (plumbobTransform == null) {
                needsNewPlumbob = true;
            } else {
                if (attachToPlayer) {
                    MountedComponent mount = store.getComponent(plumbobRef, MountedComponent.getComponentType());
                    if (mount == null || !owner.equals(mount.getMountedToEntity())
                            || Math.abs(mount.getAttachmentOffset().y() - height) > 0.01) {
                        commandBuffer.putComponent(plumbobRef, MountedComponent.getComponentType(),
                                playerAttachment(owner, height));
                    }
                }
                if (store.getComponent(plumbobRef, Intangible.getComponentType()) == null) {
                    commandBuffer.putComponent(plumbobRef, Intangible.getComponentType(), Intangible.INSTANCE);
                }
                // Keep the world position current for visibility tracking. The client renders a
                // mounted crystal from its parent's position, including local player prediction.
                Vector3d entityPos = entityTransform.getPosition();
                plumbobTransform.getPosition().set(entityPos.x, entityPos.y + height, entityPos.z);
                
                // Update rotation in-place without rotation allocation
                float yaw = (float) ((world.getTick() * 0.04f) % (2.0f * Math.PI));
                plumbobTransform.getRotation().set(0f, yaw, 0f);
                commandBuffer.replaceComponent(plumbobRef, TransformComponent.getComponentType(), plumbobTransform);
                
                // Update Model if mood changed using cached model
                PersistentModel currPm = store.getComponent(plumbobRef, PersistentModel.getComponentType());
                if (currPm != null && !moodModelName.equals(currPm.getModelReference().getModelAssetId())) {
                    Model model = getOrCreateScaledModel(moodModelName);
                    if (model != null) {
                        commandBuffer.replaceComponent(plumbobRef, PersistentModel.getComponentType(), new PersistentModel(model.toReference()));
                        commandBuffer.replaceComponent(plumbobRef, ModelComponent.getComponentType(), new ModelComponent(model));
                    }
                }
            }
        }

        if (needsNewPlumbob) {
            Model model = getOrCreateScaledModel(moodModelName);
            if (model != null) {
                Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();
                Vector3d entityPos = entityTransform.getPosition();
                holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(new Vector3d(entityPos.x, entityPos.y + height, entityPos.z), new Rotation3f()));
                holder.addComponent(PersistentModel.getComponentType(), new PersistentModel(model.toReference()));
                holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
                holder.addComponent(Intangible.getComponentType(), Intangible.INSTANCE);
                if (attachToPlayer) {
                    holder.addComponent(MountedComponent.getComponentType(), playerAttachment(owner, height));
                }
                /* Hytale's NPC avoidance iterates modelled entities and assumes every one has a
                Velocity component. A plumbob without it caused a NullPointerException in
                GroupSteeringAccumulator and removed the whole world. Cosmetics are stationary,
                but the zero vector is what keeps that engine path safe.
                */
                holder.addComponent(Velocity.getComponentType(), new Velocity());
                /* Deliberately no BoundingBox and Intangible attached: this is a purely cosmetic
                floating icon, so raycasts (mining, interacting, attacking) must pass straight through it.
                */
                holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
                holder.ensureComponent(UUIDComponent.getComponentType());
                
                Ref<EntityStore> newPlumbob = commandBuffer.addEntity(holder, AddReason.SPAWN);
                trackPlumbob(entityUuid, newPlumbob);
                LOGGER.atFine().log("[SimTale] Spawned Plumbob for entity " + entityUuid);
            } else {
                LOGGER.atWarning().log("[SimTale-ERROR] Plumbob ModelAsset not found!");
            }
        }
    }

    static MountedComponent playerAttachment(Ref<EntityStore> owner, double height) {
        // The crystal is a passive passenger; the player gets no mount or input component.
        return MountedComponent.forEntity(owner, 0, null, new Vector3f(0f, (float) height, 0f),
                MovementControllerType.Passenger);
    }

    /** Remove the crystal before the mount tracker can see a missing parent after logout/transfer. */
    public static final class PlayerRemoval extends RefSystem<EntityStore> {
        @Override
        public Query<EntityStore> getQuery() {
            return Query.and(Player.getComponentType(), UUIDComponent.getComponentType());
        }

        @Override
        public void onEntityAdded(Ref<EntityStore> ref, AddReason reason, Store<EntityStore> store,
                                  CommandBuffer<EntityStore> buffer) {
        }

        @Override
        public void onEntityRemove(Ref<EntityStore> ref, RemoveReason reason, Store<EntityStore> store,
                                   CommandBuffer<EntityStore> buffer) {
            UUIDComponent playerId = store.getComponent(ref, UUIDComponent.getComponentType());
            if (playerId == null) return;
            Ref<EntityStore> crystal = playerPlumbobs.get(playerId.getUuid());
            if (crystal != null && crystal.getStore() == store) {
                despawnPlumbob(playerId.getUuid(), crystal, buffer);
            }
        }
    }

    /**
     * A valid ref can still belong to a different world after a portal transfer.
     * Never read it through the destination store. Untracking lets the source
     * world's orphan sweep remove the old crystal on its own world thread.
     */
    static Ref<EntityStore> getPlumbobForStore(UUID entityUuid, Store<EntityStore> store) {
        Ref<EntityStore> ref = playerPlumbobs.get(entityUuid);
        if (ref == null) return null;
        if (ref.getStore() != store || !ref.isValid()) {
            if (playerPlumbobs.remove(entityUuid, ref)) {
                trackedPlumbobRefs.remove(ref);
            }
            return null;
        }
        return ref;
    }

    static void trackPlumbob(UUID entityUuid, Ref<EntityStore> ref) {
        Ref<EntityStore> replaced = playerPlumbobs.put(entityUuid, ref);
        if (replaced != null) {
            trackedPlumbobRefs.remove(replaced);
        }
        trackedPlumbobRefs.add(ref);
    }

    /**
     * Untracks and removes the plumbob owned by an entity, if it has one.
     * <p>
     * Untracking alone would work eventually — the orphan sweep at the top of the tick reaps
     * plumbobs nobody claims — but only once that entity's chunk happens to be ticked again, so the
     * crystal lingers visibly in the meantime. Removing it here makes it disappear on the same tick
     * the NPC does.
     */
    private static void despawnPlumbob(UUID entityUuid, CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> existing = playerPlumbobs.get(entityUuid);
        if (existing != null) despawnPlumbob(entityUuid, existing, commandBuffer);
    }

    private static void despawnPlumbob(UUID entityUuid, Ref<EntityStore> existing,
                                       CommandBuffer<EntityStore> commandBuffer) {
        if (!playerPlumbobs.remove(entityUuid, existing)) return;
        trackedPlumbobRefs.remove(existing);
        // A mount/expedition can hide the marker immediately after a world
        // transfer, before tick() has discarded the cached source-world ref.
        // Leave foreign refs to their owning world's orphan sweep instead of
        // submitting them to this world's command buffer.
        if (existing.getStore() == commandBuffer.getStore()) queueDespawn(existing, commandBuffer);
    }

    private static boolean queueDespawn(Ref<EntityStore> ref, CommandBuffer<EntityStore> buffer) {
        if (!ref.isValid() || !pendingDespawns.add(ref)) return false;
        buffer.removeEntity(ref, RemoveReason.REMOVE);
        buffer.run(ignored -> pendingDespawns.remove(ref));
        return true;
    }

    public static void removePlumbob(UUID entityUuid) {
        Ref<EntityStore> removed = playerPlumbobs.remove(entityUuid);
        if (removed != null) {
            trackedPlumbobRefs.remove(removed);
        }
        LOGGER.atFine().log("[SimTale] Plumbob untracked para a entidade: " + entityUuid);
    }

    /** Removes the current plumbob immediately when a tracked NPC leaves the visible world. */
    public static void removePlumbob(UUID entityUuid, CommandBuffer<EntityStore> commandBuffer) {
        if (entityUuid == null || commandBuffer == null) return;
        despawnPlumbob(entityUuid, commandBuffer);
    }
}
