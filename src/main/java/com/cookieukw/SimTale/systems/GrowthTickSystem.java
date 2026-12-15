package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.lifecycle.GrowthComponent;
import com.cookieukw.SimTale.core.lifecycle.GrowthStage;
import com.cookieukw.SimTale.core.lifecycle.LifecycleManager;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.cookieukw.SimTale.core.WorldUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Objects;

/**
 * Tick system for child growth.
 */
public class GrowthTickSystem extends EntityTickingSystem<EntityStore> {

    private static final int TICK_INTERVAL = 100;
    private long lastTick = 0;

    @NullableDecl
    @Override
    public Query<EntityStore> getQuery() {
        // Needs a valid query to be registered.
        return NPCComponent.getComponentType();
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        // Run only once per interval, at the first index
        if (index != 0) return;

        World world = WorldUtil.fromEntityRef(chunk.getReferenceTo(index));
        if (world == null) return;
        long worldTick = world.getTick();

        // Throttle: Only runs every TICK_INTERVAL ticks
        if (worldTick - lastTick < TICK_INTERVAL) return;
        lastTick = worldTick;

        /* Iterate all active children

        One promotion per pass. A batch of records loaded from disk is typically far past due —
        their birthTick is old, so every one of them qualifies to grow the instant the list is
        populated. Promoting them all in a single tick spawned five entities at once, on top of
        each other, and printed five "your baby grew up" lines in the same frame. Spreading them
        across passes costs nothing (this system is already throttled) and keeps a backlog
        looking like a sequence of events rather than one glitch.
        */
        boolean promotedThisPass = false;

        for (int i = LifecycleManager.ACTIVE_CHILDREN.size() - 1; i >= 0; i--) {
            GrowthComponent child = LifecycleManager.ACTIVE_CHILDREN.get(i);

            boolean willPromote = child.wouldChangeStage(worldTick);
            if (willPromote && promotedThisPass) {
                continue;
            }
            if (willPromote) {
                promotedThisPass = true;
            }

            LifecycleManager.tickGrowth(child, worldTick);

            // Proximity AI: Children and teenagers follow their parents
            if (child.stage != GrowthStage.BABY && !child.isAdult()) {
                Ref<EntityStore> childRef = world.getEntityStore().getRefFromUUID(child.childId);
                if (childRef != null && childRef.isValid()) {
                    SimNPCComponent childNpc = store.getComponent(childRef, SimTale.SIM_NPC_COMPONENT_TYPE);
                    RoutineAIComponent ai = store.getComponent(childRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                    // Interaction pages temporarily set the task to IDLE. Do not interpret that
                    // forced idle state as permission to leash the child toward a parent while
                    // the page has frozen them in place.
                    if (childNpc != null && childNpc.isInteractingViaUI) {
                        continue;
                    }
                    /* Same protection RoutineAISystem's own sleep/hunger interrupts already give
                    SITTING/MOVING_TO_CHAIR (exitSitting first) and the child-play states
                    (inChildPlay) -- this system reaches the same RoutineAIComponent from outside
                    that state machine and calls moveTo directly on whatever currentTask she is
                    already in. Skipping only SLEEPING/ENTERING_BED/MOVING_TO_BED protected the
                    bed, but a mid-sit or mid-game child could still be leashed off toward a
                    parent -- mounted on a chair with nothing here ever unmounting her or
                    releasing the chair, or yanked out of a game of tag/hide-and-seek her
                    partner is still waiting on.*/
                    if (ai != null && (ai.currentTask == RoutineAIComponent.TaskType.SLEEPING
                            || ai.currentTask == RoutineAIComponent.TaskType.ENTERING_BED
                            || ai.currentTask == RoutineAIComponent.TaskType.MOVING_TO_BED
                            || ai.currentTask == RoutineAIComponent.TaskType.SITTING
                            || ai.currentTask == RoutineAIComponent.TaskType.MOVING_TO_CHAIR
                            || ai.currentTask == RoutineAIComponent.TaskType.TAG_CHASING
                            || ai.currentTask == RoutineAIComponent.TaskType.TAG_FLEEING
                            || ai.currentTask == RoutineAIComponent.TaskType.MOVING_TO_HIDE
                            || ai.currentTask == RoutineAIComponent.TaskType.HIDING
                            || ai.currentTask == RoutineAIComponent.TaskType.SEEKING
                            || ai.currentTask == RoutineAIComponent.TaskType.WANDERING
                            || ai.currentTask == RoutineAIComponent.TaskType.MOVING_TO_FOOD
                            || ai.currentTask == RoutineAIComponent.TaskType.EATING)) {
                        continue;
                    }

                    Ref<EntityStore> parentRef = world.getEntityStore().getRefFromUUID(child.motherId);
                    if (parentRef == null) {
                        parentRef = world.getEntityStore().getRefFromUUID(child.fatherId);
                    }
                    
                    if (parentRef != null && parentRef.isValid()) {
                        TransformComponent childT = store.getComponent(childRef, TransformComponent.getComponentType());
                        TransformComponent parentT = store.getComponent(parentRef, TransformComponent.getComponentType());
                        if (childT != null && parentT != null) {
                            double distSq = childT.getPosition().distanceSquared(parentT.getPosition());
                            if (distSq > 36.0) { // More than 6 blocks away -> follow parent with individual offset
                                Vector3d targetPos = getVector3d(child, parentT);

                                if (ai != null) {
                                    NPCMovementHelper.moveTo(childRef, ai, world, targetPos);
                                } else {
                                    NPCComponent npcEntity = store.getComponent(childRef, Objects.requireNonNull(NPCComponent.getComponentType()));
                                    if (npcEntity != null) {
                                        npcEntity.setLeashPoint(targetPos);
                                        StateSupport stateSupport = StateSupport.get(childRef, store);
                                        stateSupport.setState(childRef, NPCMovementHelper.STATE_MOVING, null, store);
                                    }
                                }
                            } else if (distSq <= 16.0) { // Within 4 blocks -> arrived, return to idle
                                StateSupport stateSupport = StateSupport.get(childRef, store);
                                stateSupport.getStateName();
                                if (stateSupport.getStateName().startsWith(NPCMovementHelper.STATE_MOVING)) {
                                    if (ai != null) {
                                        if (ai.currentTask == RoutineAIComponent.TaskType.IDLE) {
                                            NPCMovementHelper.clearMoveTarget(childRef, ai);
                                        }
                                    } else {
                                        NPCComponent npcEntity = store.getComponent(childRef, Objects.requireNonNull(NPCComponent.getComponentType()));
                                        if (npcEntity != null) {
                                            npcEntity.setLeashPoint(new Vector3d(childT.getPosition().x, childT.getPosition().y, childT.getPosition().z));
                                            stateSupport.setState(childRef, "Idle", null, store);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            /* If they became an adult, drop them from the list. Remove by identity, not by
            index: onBecameAdult() already removed the child itself, so remove(i) was
            evicting a *different, still-growing* child that had shifted into that slot.
            */
            if (child.isAdult()) {
                LifecycleManager.ACTIVE_CHILDREN.remove(child);
            }
        }

        // Mother AI tick for each mother with children needing care
        for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
            if (npc.entityId == null) continue;
            List<GrowthComponent> needingCare =
                LifecycleManager.findChildrenNeedingCare(npc.entityId);
            for (GrowthComponent baby : needingCare) {
                LifecycleManager.tickMotherAI(npc, baby, worldTick);
            }
        }
    }

    @NonNullDecl
    private static Vector3d getVector3d(GrowthComponent child, TransformComponent parentT) {
        int hash = child.childId != null ? child.childId.hashCode() : 0;
        double angle = (hash & 0xFFFF) * (Math.PI * 2.0 / 65536.0);
        double offsetDist = 2.0 + ((hash >> 16) & 1); // 2 to 3 blocks
        double targetX = parentT.getPosition().x + Math.cos(angle) * offsetDist;
        double targetZ = parentT.getPosition().z + Math.sin(angle) * offsetDist;
        Vector3d targetPos = new Vector3d(targetX, parentT.getPosition().y, targetZ);
        return targetPos;
    }
}
