package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.core.lifecycle.GrowthComponent;
import com.cookieukw.SimTale.core.lifecycle.GrowthStage;
import com.cookieukw.SimTale.core.lifecycle.LifecycleManager;
import com.cookieukw.SimTale.core.lifecycle.LifecycleUtils;
import com.cookieukw.SimTale.logic.ChildDialogue;
import com.cookieukw.SimTale.core.lifecycle.ParentChildBond;
import com.cookieukw.SimTale.core.ThoughtType;
import com.cookieukw.SimTale.config.SimTaleConfig;
import com.cookieukw.SimTale.config.SimTaleConfigManager;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.entity.Frozen;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.cookieukw.SimTale.core.Relationship;
import com.hypixel.hytale.server.core.universe.world.World;
import java.util.*;

import com.cookieukw.SimTale.db.SimBedData.BedPos;
import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.ai.RoutineAIComponent.TaskType;
import com.cookieukw.SimTale.core.Trait;
import com.cookieukw.SimTale.core.WorldUtil;
import com.cookieukw.SimTale.core.SimNPCFactory;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.cookie.runecore.api.EffectHelper;
import com.cookieukw.SimTale.core.Mood;
import com.cookieukw.SimTale.core.NeedsHelper;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.server.core.Message;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;

import org.checkerframework.checker.nullness.compatqual.NullableDecl;
import org.joml.Vector3d;
import org.joml.Vector3i;
import com.cookieukw.SimTale.core.SimLog;

import javax.annotation.Nonnull;

public class RoutineAISystem extends EntityTickingSystem<EntityStore> {

    static final int BATH_SEARCH_COOLDOWN_TICKS = 40;
    /**
     * Deadlines for the "walk somewhere" states. Without them an unreachable target (walled
     * off, across a ravine, chunk unloaded) parked the NPC in that state indefinitely — only
     * the low-energy interrupt could ever drag it out.
     */
    static final int MOVE_TIMEOUT_TICKS = 600;
    /** Bathing restores 1 hygiene per tick, so 100 ticks is already the worst case. */
    static final int BATH_DURATION_LIMIT_TICKS = 200;
    /** Horizontal/vertical half-extent of the water scan. 15x15x5 ≈ 10.500 blocos por varredura. */
    static final int BATH_SEARCH_RADIUS = 15;
    private static final int BATH_SEARCH_HEIGHT = 5;
    /**
     * How long a failed bath search waits before trying again. Longer than the bed retry because
     * a world with no water nearby will keep failing, and the sweep is the most expensive one the
     * routine runs. Ten seconds of strolling between attempts costs nothing and the NPC stays
     * visibly alive.
     */
    static final int BATH_SEARCH_RETRY_COOLDOWN_TICKS = 200;
    static final int BED_SEARCH_RETRY_COOLDOWN_TICKS = 600;
    public static final int SLEEP_DURATION_TICKS = 20 * 120;
    static final int WAKE_ANIM_TICKS = 20;
    static final double BED_REACH_DISTANCE_SQ = 2.5 * 2.5; // Increased to prevent getting stuck on bed collision

    /** Give up walking to a bed after 30 s, so an unreachable one does not trap the NPC. */
    static final int BED_MOVE_TIMEOUT_TICKS = 600;

    /** How long the Reaper stands at the corpse before completing the collection — long enough
     *  for the player to notice, go find an Ingredient_Voidheart, and come plead for the NPC's
     *  life before it's too late. */
    private static final int REAP_PLEAD_WINDOW_TICKS = 20 * 20;

    /**
     * How long after getting up an NPC refuses to go back to bed on schedule. Two real minutes.
     *
     * <p>This is a sanity check, not a second tiredness threshold: it exists so that someone who
     * wakes up inside their own sleeping window — or who changes profession mid-nap and inherits a
     * different shift — does not turn around and walk straight back to bed. Anything longer than the
     * gap between waking and the next window would start suppressing real nights of sleep, so it is
     * deliberately short.
     */
    private static final int WAKE_GRACE_TICKS = 20 * 60 * 2;
    /** Look for a chat partner within 20 blocks. */
    static final double SOCIALIZE_SEARCH_RANGE_SQ = 20.0 * 20.0;
    /** Max distance from home an idle stroll may take the NPC. */
    static final double WANDER_RADIUS = 8.0;
    /** /simtale follow: stop walking once this close to the player. */
    static final double FOLLOW_STOP_DISTANCE_SQ = 2.5 * 2.5;
    /** Follow switches to a run when the player creates a meaningful gap. */
    static final double FOLLOW_RUN_DISTANCE_SQ = 12.0 * 12.0;
    /** /simtale follow: keep pathing while the player is more than this far above/below. */
    static final double FOLLOW_VERTICAL_THRESHOLD = 0.75;
    static final SimLog LOGGER = SimLog.forClass(RoutineAISystem.class);

    /** Anti-spam tracking per player UUID to prevent multiple NPCs greeting simultaneously. */
    private static final Map<UUID, Long> lastPlayerGreetedTickByPlayer = new java.util.concurrent.ConcurrentHashMap<>();
    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return SimTale.SIM_NPC_COMPONENT_TYPE;
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        SimNPCComponent npc = chunk.getComponent(index, SimTale.SIM_NPC_COMPONENT_TYPE);
        if (npc == null) return;
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (npc.entityRef == null || !npc.entityRef.isValid()) {
            npc.entityRef = ref;
        }

        /* Enforce the global default even for NPCs restored by the engine rather than spawned
        through SimNPCFactory, and remove the Hytale marker after an admin enables hostile attacks. */
        SimTaleConfig damageConfig = SimTaleConfigManager.getConfig();
        boolean shouldBeInvulnerable = damageConfig == null || !damageConfig.hostileMobsCanAttackNpcs;
        boolean isInvulnerable = store.getComponent(ref, Invulnerable.getComponentType()) != null;
        if (shouldBeInvulnerable && !isInvulnerable) {
            commandBuffer.addComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
        } else if (!shouldBeInvulnerable && isInvulnerable) {
            commandBuffer.tryRemoveComponent(ref, Invulnerable.getComponentType());
        }

        /* Skip routine AI for babies and toddlers (cared for by parents).
The isEmpty() guard matters: without any children in the world this loop still ran
once per NPC per tick for nothing.
        */
        if (npc.entityId != null && !LifecycleManager.ACTIVE_CHILDREN.isEmpty()) {
            for (GrowthComponent gc : LifecycleManager.ACTIVE_CHILDREN) {
                if (!npc.entityId.equals(gc.childId)) continue;

                if (gc.stage == GrowthStage.BABY) {
                    RoutineAIComponent babyAi = chunk.getComponent(index, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                    if (babyAi != null && (babyAi.currentTask == TaskType.SITTING
                            || babyAi.currentTask == TaskType.MOVING_TO_CHAIR)) {
                        NPCSeatingHelper.exitSitting(ref, store, commandBuffer, npc, babyAi);
                        babyAi.currentTask = TaskType.IDLE;
                    }
                    return;
                }
                // If they are TODDLER, CHILD or TEEN, inherit parent's bed
                if (npc.bedLocation == null) {
                    SimNPCComponent mother = LifecycleUtils.findNPCById(gc.motherId);
                    if (mother != null && mother.bedLocation != null) {
                        npc.bedLocation = mother.bedLocation;
                    } else {
                        SimNPCComponent father = LifecycleUtils.findNPCById(gc.fatherId);
                        if (father != null && father.bedLocation != null) {
                            npc.bedLocation = father.bedLocation;
                        }
                    }
                }
                break;
            }
        }

        RoutineAIComponent ai = chunk.getComponent(index, SimTale.ROUTINE_AI_COMPONENT_TYPE);
        if (ai == null) {
            /* A brand-new component silently resets everything to IDLE/no-target — indistinguishable
            from a genuine state change unless logged here. If this fires for an NPC that
            already had one going (mid-work, mid-social, etc.), that's the actual bug: something
            made the existing RoutineAIComponent invisible to this tick's chunk view.
            */
            LOGGER.info("[SimTale] {} had no RoutineAIComponent this tick — creating a fresh one (state reset to IDLE)", npc.name);
            /* Without this, taskStartTime stays 0 on a fresh component, and the idle ladder's
            stroll fallback (taskStartTime > 0 && tick - taskStartTime > 40) never trips --
            she's then stuck relying on an unbounded ~5%-per-tick dice roll to start moving
            again. Stamping it now gives every reset NPC the same ~2s hard ceiling instead.
            */
            ai = new RoutineAIComponent();
            World freshWorld = WorldUtil.fromEntityRef(ref);
            if (freshWorld != null) {
                ai.taskStartTime = freshWorld.getTick();
            }
            commandBuffer.addComponent(chunk.getReferenceTo(index), SimTale.ROUTINE_AI_COMPONENT_TYPE, ai);
        }

        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        if (transform == null) return;

        /* Was `getWorlds().values().stream().findFirst()`, which allocated a stream per NPC
        per tick.
        */
        World world = WorldUtil.fromEntityRef(ref);
        if (world == null) return;
        if (ai.ladderRoute != null && ai.ladderRoute.task() != ai.currentTask) {
            NPCLadderHelper.stop(ref, ai);
        }
        npc.lastTaskName = ai.currentTask.name();

        /* Being carried by a player suspends the routine entirely.
        This has to come before the mount cleanup below, which exists for beds and would rip a
        carried child straight off the player's shoulders on the very next tick — the NPC is
        mounted and not in a sleep state, which is exactly the condition that block reacts to.
        Standing the AI down matters as much as keeping the mount: a routine that keeps setting
        leash points and walking states on a body pinned to someone's shoulders is how an NPC
        ends up sliding across the floor, which is the failure this project already spent a
        session diagnosing once.
        */
        if (ChildCarryHelper.isBeingCarried(store, npc)) {
            /*
            Topped up rather than set once at pickup: moods decay, and a single HAPPY at the
            moment she was lifted would have faded back to BORED while she was still up there.
            Cheap because it only runs for a carried child, and only every few seconds.
            */
            if (world.getTick() % 40 == 0) {
                npc.setEmotion(Mood.HAPPY, 0.7f, "carried", world.getTick());
            }
            /*
            Re-settled on the same cadence rather than only at pickup: anything that pushes the
            entity — a shove, a fluid, a knockback the carrier walked into — would put velocity
            back and the role would start the walk cycle again with nothing to stop it.
            */
            if (world.getTick() % 40 == 0 && npc.entityRef != null && npc.entityRef.isValid()) {
                ChildCarryHelper.settleMovementStates(store, npc.entityRef);
            }
            /*
            Every tick, not throttled like the two top-ups above: this keeps her own
            TransformComponent tracking the carrier instead of frozen at the pickup spot.
            Nothing about the carry feature itself needs that (the client draws her from
            carrier position + attachmentOffset), but a stale, unmoving Transform is what lets
            UpdateLocationSystems' per-tick chunk-section check eventually decide she's in an
            invalid chunk and hand her a Teleport -- which MountSystems$TeleportMountedEntity
            reacts to by silently stripping her MountedComponent (bytecode-confirmed: it strips
            MountedComponent from ANY entity that receives a Teleport, no exceptions, no
            fallback). That is the root cause behind "child disappears out of nowhere when jumping/flying":
            keeping her position always valid removes the precondition the chunk check needs to
            ever flag her, whatever the exact async timing that trips it.
            */
            if (npc.entityRef != null && npc.entityRef.isValid()) {
                ChildCarryHelper.syncCarriedTransform(store, npc);
            }
            return;
        }

        /* unmounts and clears MountedComponent if the distant NPC is no longer in active sleep or sit state
        or if its bed chunk has been unloaded, avoiding crashes in Hytale's ChunkUnloadingSystem.
        */
        if (ai.currentTask != TaskType.SLEEPING && ai.currentTask != TaskType.ENTERING_BED && ai.currentTask != TaskType.SITTING) {
            if (chunk.getComponent(index, MountedComponent.getComponentType()) != null) {
                commandBuffer.tryRemoveComponent(ref, MountedComponent.getComponentType());
            }
        }

        /* The leash point is where the NPC is actually walking to, which is a far better statement
        of intent than which way its body happens to be turned.
        */
        NPCComponent doorNpcEntity = chunk.getComponent(index, Objects.requireNonNull(NPCComponent.getComponentType()));
        Vector3d doorDestination = doorNpcEntity != null ? doorNpcEntity.getLeashPoint() : null;
        if (doorDestination == null && ai != null) {
            if (ai.lastLeashPos != null) {
                doorDestination = ai.lastLeashPos;
            } else if (ai.targetBlockPosition != null) {
                doorDestination = new Vector3d(ai.targetBlockPosition.x + 0.5, ai.targetBlockPosition.y, ai.targetBlockPosition.z + 0.5);
            }
        }
        NPCDoorHelper.handleNpcDoors(world, npc, transform, doorDestination);


        /* Dialogue lock
        While an interaction page is open the mod's AI stands down entirely and the NPC is
        pinned facing the player, re-applied every tick.
        A single teleportRotation when the page opens is not enough: the Hytale role keeps
        running its own Idle instructions underneath (WanderInCircle, and now the Seek that
        walks to the leash point), and those steer the body continuously. The NPC therefore
        drifted to face wherever the role was taking it — which is why it ended up looking
        off to the side and why the camera framed something different every time.
        
        The death flow is exempt. DYING -> DEAD -> REAPING is a ceremony on a timer that ends by
        despawning both the corpse and the Reaper, and this early return sits above it, so
        opening any page on either of them halted the ritual for as long as the page stayed open
        — and permanently if the page ever failed to fire onDismiss, which is a bug this project
        has already hit once. The result was a Reaper left standing in the world for good. No UI
        should be able to deadlock a state machine that owns entity cleanup.
        */

        boolean inDeathCeremony = ai.currentTask == TaskType.DYING || ai.currentTask == TaskType.DEAD
                || ai.currentTask == TaskType.REAPING;
        if (npc.isInteractingViaUI && !inDeathCeremony) {
            faceConversationPartner(ref, npc, transform, world, store);
            return;
        }

        // Ensure Frozen component is cleared if task changes externally and dialogue is inactive
        boolean hasFrozen = store.getComponent(ref, Frozen.getComponentType()) != null;
        if (ai.currentTask != TaskType.SLEEPING && ai.currentTask != TaskType.ENTERING_BED
                && ai.currentTask != TaskType.WAKING
                && hasFrozen && npc.currentConversationPartner == null && !npc.isInteractingViaUI) {
            commandBuffer.tryRemoveComponent(ref, Frozen.getComponentType());
        }

        /* Keep the engine's seated and sleeping flags mutually exclusive. A BlockMount can
        reassert sitting after mountOnBlock, which left the NPC visibly perched on the mattress
        even though the Sleep animation/task had started. Assert the desired pose while sleeping,
        and clear it when waking or doing anything else. */
        boolean inBedSleepPose = ai.currentTask == TaskType.SLEEPING || ai.currentTask == TaskType.ENTERING_BED;
        boolean wakingFromBed = ai.currentTask == TaskType.WAKING;
        MovementStatesComponent sleepStates = store.getComponent(ref, MovementStatesComponent.getComponentType());
        if (sleepStates != null) {
            boolean sleepingFlag = sleepStates.getMovementStates().sleeping;
            boolean sittingFlag = sleepStates.getMovementStates().sitting;
            if (inBedSleepPose && (!sleepingFlag || sittingFlag)) {
                LOGGER.info("[SimTale] NPC '{}' had a sitting/standing pose while {}; restoring lying pose",
                        npc.name, ai.currentTask);
                NPCMovementHelper.setSleepingState(ref, store, commandBuffer, true);
            } else if (wakingFromBed && (sleepingFlag || sittingFlag)) {
                NPCMovementHelper.setSleepingState(ref, store, commandBuffer, false);
            } else if (!inBedSleepPose && !wakingFromBed && sleepingFlag) {
                LOGGER.info("[SimTale] NPC '{}' was flagged as sleeping while doing {}; clearing", npc.name, ai.currentTask);
                NPCMovementHelper.setSleepingState(ref, store, commandBuffer, false);
            }
        }

        /* Real combat (a player's weapon, anything dealing damage through the engine's own
        health stat) never routed through here at all — SimTale had no hook for it, only for
        /simtale forcekill setting DYING directly. An NPC actually killed in melee kept
        getting ticked by every system below as if nothing happened: RoutineAISystem kept
        walking her around (no death animation exists for that, hence "no walk animation"),
        and since the engine already considers her dead/at 0 HP, further hits on her did
        nothing. Checking health here, for any task that isn't already part of the death flow,
        means any way an NPC reaches 0 HP funnels into the same DYING -> DEAD -> REAPING
        pipeline instead of leaving a broken not-quite-dead entity behind.
        */
        if (ai.currentTask != TaskType.DYING && ai.currentTask != TaskType.DEAD && ai.currentTask != TaskType.REAPING) {
            EntityStatMap statMap = store.getComponent(ref, EntityStatMap.getComponentType());
            if (statMap != null) {
                EntityStatValue healthVal = statMap.get(DefaultEntityStatTypes.getHealth());
                if (healthVal != null && healthVal.get() <= 0f) {
                    SimTaleConfig config = SimTaleConfigManager.getConfig();
                    if (config == null || !config.hostileMobsCanAttackNpcs) {
                        /* Last-resort protection for native/plugin health changes which bypass the
                        DamageEventSystem. Explicit /simtale forcekill already set DYING and skips
                        this check; only the Reaper or that administrator command can kill when
                        hostileMobsCanAttackNpcs is disabled. */
                        statMap.setStatValue(DefaultEntityStatTypes.getHealth(), healthVal.getMax());
                        LOGGER.warn("[SimTale] NPC '{}' reached 0 HP while hostile damage is disabled; restored health",
                                npc.name);
                        return;
                    }
                    if (NPCDamageEventSystem.isInsideVillageSafeZone(transform.getPosition())) {
                        statMap.setStatValue(DefaultEntityStatTypes.getHealth(), healthVal.getMax());
                        npc.lastDamageCause = "protegido pela zona segura da vila";
                        LOGGER.warn("[SimTale] NPC '{}' reached 0 HP inside the village safe zone; restored health",
                                npc.name);
                        return;
                    }
                    LOGGER.info("[SimTale] NPC '{}' reached 0 HP outside of forcekill — routing into the death flow", npc.name);
                    PlumbobSystem.removePlumbob(npc.entityId, commandBuffer);
                    if (ai.currentTask == TaskType.MOVING_TO_BATH || ai.currentTask == TaskType.BATHING) {
                        RoutineTaskHelpers.exitBath(ref, ai, store, commandBuffer);
                    }
                    NPCMovementHelper.clearMoveTarget(ref, ai);
                    ai.currentTask = TaskType.DYING;
                    ai.taskStartTime = world.getTick();
                    String deathCause = npc.lastDamageCause != null ? npc.lastDamageCause : "de causas naturais";
                    Universe.get().getPlayers().forEach(p -> {
                        p.sendMessage(Message.raw("O(A) aldeão(ã) " + npc.name + " morreu " + deathCause + "."));
                    });
                    return;
                }
            }
        }

        /* 1. Evaluation Phase
        Hunger does not kill. An NPC at zero stops working, cries and stays miserable until
        someone feeds it; the DYING flow below is reached only by old age, disease or a command.
        */
        if (ai.currentTask == TaskType.DYING) {
            /* Visual cue that something is wrong, for the ~10s before the Reaper shows up —
            otherwise the NPC just stands there giving no indication anything is happening.
            */
            if (world.getTick() - ai.taskStartTime == 1) {
                /* StatusEffectHelper.applyBleeding only toggles a HUD icon on a connected
                player's own screen (see RuneCore AUDITORIA.md #4.2) — silently does nothing on
                an NPC ref, which is why this warning never actually showed up. applyVisualEffect
                is the generic, player-agnostic half of the same native effect: it puts the real
                "Bleeding" particle effect on the NPC itself, visible to anyone standing nearby.
                10s matches this DYING window (200 ticks) exactly, so it also naturally clears
                itself even if the removeVisualEffect call below is ever skipped.
                */
                EffectHelper.applyVisualEffect(ref, "Bleeding", 10.0f);
            }
            if (world.getTick() - ai.taskStartTime > 200) {
                EffectHelper.removeVisualEffect(ref, "Bleeding");
                ai.currentTask = TaskType.DEAD;
                ai.taskStartTime = world.getTick();

                /* The Reaper is ephemeral — spawned fresh for this specific death and removed
                again once the ritual finishes (REAPING below), rather than needing to already
                exist in the world beforehand. Previously nothing spawned her at all: without
                running /simtale spawn reaper ahead of time (undocumented outside the
                forcekill warning), or if the one Reaper that did exist was already busy with
                a different corpse, the body was stuck in DEAD forever. Spawning is a
                structural write and this runs from inside the Store's own tick, so it has to
                be deferred the same way startExpedition/spawnNPC elsewhere are.
                Offset a few blocks away instead of spawning her exactly on top of the
                corpse — she was clipping straight into the dying NPC, making it awful to
                even see or interact with either of them. REAPING already walks her in from
                wherever she starts if she's more than 2 blocks out, so this also means she
                visibly approaches instead of just appearing glued to the body.
                Copy before offsetting. joml's add(x,y,z) mutates the receiver and returns it,
                and getPosition() hands back the component's live vector — so this was not
                "three blocks from the corpse", it was *moving the corpse three blocks* and
                spawning the Reaper on top of it. From the outside it read as the dying NPC
                teleporting onto Death the moment she appeared.*/
                Vector3d deathPos = new Vector3d(transform.getPosition()).add(3, 0, 3);
                UUID dyingId = npc.entityId;
                WorldUtil.execute(() -> {
                    Ref<EntityStore> reaperRef = SimNPCFactory.spawnNPC(store, deathPos, SimNPCFactory.NPCType.REAPER);
                    RoutineAIComponent reaperAi = store.getComponent(reaperRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                    if (reaperAi == null) {
                        reaperAi = new RoutineAIComponent();
                        store.addComponent(reaperRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, reaperAi);
                    }
                    reaperAi.currentTask = TaskType.REAPING;
                    reaperAi.dyingEntityId = dyingId;
                    reaperAi.reapTimer = REAP_PLEAD_WINDOW_TICKS;
                });
            }
            return;
        }

        if (ai.currentTask == TaskType.DEAD) return;

        // Check low energy to go to bed immediately (interrupts current task)
        float sleepThreshold = npc.personality.traits.contains(Trait.LAZY) ? 60f : 30f;
        /* Without `world.getTick() >= ai.nextBedSearchTick` there is a storm of searches. NPC exhausted -> FINDING_BED -> claimed bed cannot be claimed -> IDLE -> next tick interruption fires again. Because she resets taskStartTime to break the cooldown, this ran every tick. A real log accumulated 3447 rejections of the SAME bed in a few seconds, with the NPC stopped from exhaustion the whole time.
        The clock, not just exhaustion, sends an NPC to bed. Before this a villager with full
        energy simply never slept, and the village stayed busy all night. Guards run the
        opposite shift, so for them this window is the daytime.
        The clock alone is not enough to send someone to bed: they also have to be at least a
        little tired. An NPC with full energy going to sleep looks broken no matter what the
        schedule says — and it produced a real dead end, where a guard switched to another
        // profession mid-nap stayed in bed with 100 energy on its first day in the new job.
        */
        boolean justWokeUp = ai.lastWakeTick != 0
                && world.getTick() - ai.lastWakeTick < WAKE_GRACE_TICKS;
        boolean sleepWindowOpen = NPCSleepHelper.isSleepPeriod(npc, world) && !justWokeUp;
        boolean exhausted = NeedsHelper.getNeed(store, npc.entityRef, NeedsHelper.ENERGY_ID) < sleepThreshold;

        boolean alreadyHeadedToBed = ai.currentTask == TaskType.FINDING_BED
                || ai.currentTask == TaskType.MOVING_TO_BED || ai.currentTask == TaskType.ENTERING_BED
                || ai.currentTask == TaskType.SLEEPING || ai.currentTask == TaskType.WAKING;

        /* Dying is not a task to be interrupted. Neither interrupt excluded it, so a starving NPC
        was pulled straight back out of DYING, the death check re-fired on the next tick, and the
        "is dying" broadcast repeated forever without the NPC ever actually dying.
        EXPEDITION (Hunter/Miner "gone for a while") is protected for a different reason: it
        shrinks the NPC to near-zero scale for the duration, standing in as "not here" without
        an actual invisibility flag (the engine has none). An interrupt yanking the task away
        mid-expedition would leave that shrink permanent — the model never gets restored — so
        this state has to run to completion, same as death does.*/
        boolean inDeathFlow = ai.currentTask == TaskType.DYING || ai.currentTask == TaskType.DEAD
                || ai.currentTask == TaskType.REAPING || ai.currentTask == TaskType.EXPEDITION;

        /* A Guard mid-encounter is no more interruptible than one mid-sleep or mid-meal --
        MOVING_TO_FIGHT/FIGHTING (NPCGuardHelper) simply did not exist yet when the exclusions
        below were written, so neither interrupt knew to skip them. Without this, a Guard whose
        sleep window opens (their window is night -- exactly when hostiles show up) or who gets
        hungry mid-fight was yanked straight to FINDING_BED/FINDING_FOOD, abandoning the
        skeleton she was already engaging. Combined with the combat wiring having been dead
        until 13/09, this is a strong second explanation for "guards never actually fight": the
        rare run where a guard did get wired up and found a hostile could still lose the fight to
        an interrupt before EITHER of the state's own timeouts (30s chase, 3s swing) ever got a
        chance to resolve it. Both states already self-timeout, so nothing needs a manual
        give-up path added here -- they simply join the existing "already busy" exclusions.*/
        boolean inCombat = ai.currentTask == TaskType.MOVING_TO_FIGHT || ai.currentTask == TaskType.FIGHTING;

        /* A child mid tag or hide-and-seek is no more interruptible than a Guard mid-fight, and
        for the same reason: both leave a partner NPC reading this NPC's own currentTask every
        tick (TAG_FLEEING/SEEKING/HIDING all check the other side, see ChildPlayHelper), so an
        interrupt yanking just one of them to bed or off to eat would strand the other mid-game
        instead of ending it cleanly. Both self-timeout already, same as combat, so nothing else
        is needed here beyond joining the exclusion.*/
        boolean inChildPlay = ai.currentTask == TaskType.TAG_CHASING || ai.currentTask == TaskType.TAG_FLEEING
                || ai.currentTask == TaskType.MOVING_TO_HIDE || ai.currentTask == TaskType.HIDING
                || ai.currentTask == TaskType.SEEKING;

        /* A claimed work post (fishing, and future lumberjack/farmer posts) must not outlive the
        NPC that claimed it — otherwise a killed fisherman leaves its post permanently
        reserved, with no one left to release it. releaseWorkPost is a no-op once the claim is
        already gone, so calling it every tick a dying/dead/reaped NPC ticks is harmless.*/
        if (inDeathFlow && ai.claimedWorkPost != null) {
            NPCWorkHelper.releaseWorkPost(ai, npc);
        }

        /* A task set by a debug command outranks the interrupts.
        Without this, /simtale forcework looked broken: it set the task, and on the very next
        tick the sleep interrupt overwrote it with FINDING_BED. Anything that fires from any
        state will win against a one-shot command unless it is told not to — and a debug command
        that cannot override the routine is useless for diagnosing the routine.*/
        boolean forcedByCommand = ai.forcedByDebug;

        if ((sleepWindowOpen || exhausted) && world.getTick() >= ai.nextBedSearchTick
                && !alreadyHeadedToBed && !inDeathFlow && !forcedByCommand && !inCombat && !inChildPlay) {

            if (ai.currentTask == TaskType.SITTING || ai.currentTask == TaskType.MOVING_TO_CHAIR) {
                NPCSeatingHelper.exitSitting(ref, store, commandBuffer, npc, ai);
            } else if (ai.currentTask == TaskType.MOVING_TO_BATH || ai.currentTask == TaskType.BATHING) {
                RoutineTaskHelpers.exitBath(ref, ai, store, commandBuffer);
            }
            ai.currentTask = TaskType.FINDING_BED;
            ai.targetBlockPosition = null;
            ai.taskStartTime = 0; // bypass cooldown
            ai.sleepingOnSchedule = sleepWindowOpen;
            clearAutonomyState(ai, npc, world, store);

            // Stagger bedtime thought: only some NPCs show thought bubble, with individual tick delay
            int npcHash = (npc.entityId != null) ? Math.abs(npc.entityId.hashCode()) : 0;
            if (exhausted || (npcHash % 3 == 0)) {
                int delay = npcHash % 80;
                EmoteBubbleSystem.triggerThoughtWithDelay(npc.entityId, ThoughtType.SLEEPY, delay);
            }
            if (sleepWindowOpen) {
                LOGGER.info("[SimTale] NPC '{}' sleep window opened, heading to bed", npc.name);
            } else {
                LOGGER.info("[SimTale] NPC '{}' is tired (energy={}), interrupting task to find bed immediately", npc.name, NeedsHelper.getNeed(store, npc.entityRef, NeedsHelper.ENERGY_ID));
            }
        }

        /* Very low hunger interrupts the current task, mirroring the sleep interrupt above
        Without this, hunger was only ever checked inside the IDLE branch, so a busy NPC could
        starve with a full larder simply by never running out of things to do. Sleep already
        worked this way; hunger did not, and that asymmetry had no reason behind it.
        The threshold sits well below the IDLE one (50): this is the emergency path, not the
        normal one. Eating takes about three seconds, so interrupting costs little.*/
        if (NeedsHelper.getNeed(store, npc.entityRef, NeedsHelper.HUNGER_ID) < NeedsHelper.HUNGER_INTERRUPT_THRESHOLD
                && world.getTick() >= ai.nextFoodSearchTick
                && ai.currentTask != TaskType.FINDING_FOOD && ai.currentTask != TaskType.MOVING_TO_FOOD
                && ai.currentTask != TaskType.EATING
                && ai.currentTask != TaskType.FINDING_BED && ai.currentTask != TaskType.MOVING_TO_BED
                && ai.currentTask != TaskType.ENTERING_BED && ai.currentTask != TaskType.SLEEPING
                && ai.currentTask != TaskType.WAKING
                && !inDeathFlow && !forcedByCommand && !inCombat && !inChildPlay) {

            if (ai.currentTask == TaskType.SITTING || ai.currentTask == TaskType.MOVING_TO_CHAIR) {
                NPCSeatingHelper.exitSitting(ref, store, commandBuffer, npc, ai);
            } else if (ai.currentTask == TaskType.MOVING_TO_BATH || ai.currentTask == TaskType.BATHING) {
                RoutineTaskHelpers.exitBath(ref, ai, store, commandBuffer);
            }
            ai.currentTask = TaskType.FINDING_FOOD;
            ai.targetBlockPosition = null;
            ai.taskStartTime = world.getTick() - NPCHungerHelper.FOOD_SEARCH_COOLDOWN_TICKS;
            clearAutonomyState(ai, npc, world, store);
            int npcHash = (npc.entityId != null) ? Math.abs(npc.entityId.hashCode()) : 0;
            int delay = npcHash % 40;
            EmoteBubbleSystem.triggerThoughtWithDelay(npc.entityId, ThoughtType.HUNGRY, delay);
            LOGGER.info("[SimTale] NPC '{}' is starving (hunger={}), interrupting task to find food", npc.name, NeedsHelper.getNeed(store, npc.entityRef, NeedsHelper.HUNGER_ID));
        }

        /* Force sleep from command (uses SimNPCComponent flag to survive tick overwrite)*/
        if (npc.forceSleep) {
            npc.forceSleep = false;
            if (ai.currentTask == TaskType.SITTING || ai.currentTask == TaskType.MOVING_TO_CHAIR) {
                NPCSeatingHelper.exitSitting(ref, store, commandBuffer, npc, ai);
            } else if (ai.currentTask == TaskType.MOVING_TO_BATH || ai.currentTask == TaskType.BATHING) {
                RoutineTaskHelpers.exitBath(ref, ai, store, commandBuffer);
            }
            ai.currentTask = TaskType.FINDING_BED;
            ai.targetBlockPosition = null;
            ai.taskStartTime = 0; // bypass cooldown
            clearAutonomyState(ai, npc, world, store);
            LOGGER.info("[SimTale] Force sleep triggered for NPC '{}', entering FINDING_BED", npc.name);
        }

        if (ai.currentTask == TaskType.WANDERING || ai.currentTask == TaskType.IDLE) {
            int npcHash = (npc.entityId != null) ? Math.abs(npc.entityId.hashCode()) : 0;
            if ((world.getTick() + npcHash) % 1200 == 0 && Math.random() < 0.15) {
                EmoteBubbleSystem.triggerSpontaneousThought(npc.entityId, ThoughtType.randomCasual(), world.getTick());
            }
        }

        handleNpcSeparation(ref, npc, transform, ai, store);

        /* /simtale follow: deliberately placed before the IDLE ladder so a follower does not
        pick up a new errand the moment it reaches the player. Needs and sleep still outrank it
        (their interrupts run above); once that errand ends and the NPC returns to IDLE, this
        picks the follow behaviour back up because followPlayerId survives the interruption.
        */
        if (handleFollowing(ref, ai, transform, world, store)) return;

        /* Hostile response must run before sleep/idle handling: a sleeper is allowed to wake and
         * leave the house, while an alarm shelter is deliberately not the same as a bed. */
        if (NPCGuardHelper.handleCivilianDefense(ref, npc, ai, transform, world, store, commandBuffer)) return;

        if (RoutineSleepHelpers.handleIdle(ref, npc, ai, store, commandBuffer, world, transform)) return;

        /* FINDING_BED */
        if (RoutineSleepHelpers.handleFindingBed(ref, npc, ai, store, world, transform)) return;

        /* MOVING_TO_BED: navigate to approach position adjacent to bed */
        if (RoutineSleepHelpers.handleMovingToBed(ref, npc, ai, world, transform)) return;

        /* ENTERING_BED: teleport onto the bed block */
        if (RoutineSleepHelpers.handleEnteringBed(ref, npc, ai, store, commandBuffer, world, transform)) return;

        //SLEEPING: maintain sleep state and recover energy 
        if (RoutineSleepHelpers.handleSleeping(ref, npc, ai, store, commandBuffer, world)) return;

        if (RoutineSleepHelpers.handleWaking(ref, npc, ai, store, commandBuffer, world, transform)) return;

        /* Chest Interaction & Feeding Logic (Delegado ao NPCHungerHelper)
        */
        NPCHungerHelper.tickStarvation(ref, npc, world, store);
        NPCHungerHelper.handleHungerLogic(ref, npc, ai, transform, world, store);

        /* Crop Harvesting & Hunting Logic (Delegado ao NPCWorkHelper) 
        */
        NPCWorkHelper.handleWorkLogic(ref, npc, ai, transform, world, store, commandBuffer);

        /* `forcedByDebug` only means "outrank the sleep/hunger interrupts for the tick a debug
         command just set the task on" — every read site above (the interrupt checks, and
         NPCWorkHelper's own stagger bypass) has already had its chance to see it true this
         tick. Clearing it here, once, unconditionally, replaces a single reset buried inside
         NPCWorkHelper's IDLE+Farmer/Hunter branch, which every OTHER debug command that sets
         the flag (forcekill, forceplant setting MOVING_TO_WORK directly, the SimDebug UI's
         force buttons) never passed through — leaving the flag stuck true forever on any NPC
         those touched, which silently and permanently disabled its sleep and hunger interrupts.
        */
        /* A forced feeding errand keeps the flag until she has actually finished it. Clearing it
        unconditionally on the next tick let the sleep interrupt win at night, so /simtale
        forceeat looked broken: the search cooldown had not even elapsed before she was sent to
        bed. Every other forced debug task still clears on this tick, as before.
        */
        if (ai.currentTask != TaskType.FINDING_FOOD
                && ai.currentTask != TaskType.MOVING_TO_FOOD
                && ai.currentTask != TaskType.EATING) {
            ai.forcedByDebug = false;
        }

        /* Socializing & Wandering (Delegated to NPCSocialHelper) 
        */
        NPCSocialHelper.handleSocialLogic(ref, npc, ai, transform, world, store);

        /* Child play: tag and hide-and-seek between two nearby children (Delegated to
        ChildPlayHelper). Paired up from RoutineSleepHelpers' own IDLE ladder, same place
        NPCSocialHelper picks a chat partner -- everything after that lives here.
        */
        ChildPlayHelper.handleChildPlayLogic(ref, npc, ai, transform, world, store);

        /* Guard combat: detect a hostile mob nearby and deal with it (Delegated to NPCGuardHelper).
        Written the same session Profession.GUARD started meaning anything, but never actually
        wired in here -- the method self-guards on `npc.profession != Profession.GUARD`, so it
        was silently dead for every NPC the whole time. Same call shape as its siblings above.
        */
        NPCGuardHelper.handleGuardLogic(ref, npc, ai, transform, world, store, commandBuffer);

        /* Leisure / Hobby (Delegated to NPCLeisureHelper) 
        */
        NPCLeisureHelper.handleLeisureLogic(ref, npc, ai, transform, world, store);

        /* Seating / Resting on chairs (Delegated to NPCSeatingHelper) 
        */
        NPCSeatingHelper.handleSeatingLogic(ref, npc, ai, transform, world, store, commandBuffer);

        /* Player Proximity Greeting */
        checkPlayerProximityGreeting(ref, npc, ai, transform, world, store);

        /* Face a nearby player while idle (wiki/dev/status.md: "NPC staring at wall") */
        faceNearbyPlayerWhileIdle(ref, npc, ai, transform, world, store);

        /* World-event commentary: NPC notices a sightworthy creature nearby (wiki/dev/status.md:
        "Kweebec spotted")  */
        checkWorldEventCommentary(npc, ai, transform, world, store);

        /* Finding Bath (Optimization)
        */
        if (RoutineTaskHelpers.handleFindingBath(ref, npc, ai, store, world, transform)) return;

        if (RoutineTaskHelpers.handleMovingToBath(ref, npc, ai, store, commandBuffer, world, transform)) return;

        if (RoutineTaskHelpers.handleBathing(ref, npc, ai, store, commandBuffer, world)) return;

        /* REAPING 
        */
        if (RoutineTaskHelpers.handleReaping(ref, npc, ai, store, commandBuffer, world, transform)) return;

        if (RoutineTaskHelpers.handleMovingToConstruction(ref, npc, ai, store, world, transform)) return;

        if (RoutineTaskHelpers.handleBuilding(ref, npc, ai, store, world)) return;

        /* No replaceComponent here on purpose.

        ArchetypeChunk.getComponent() hands back the instance stored in the chunk itself —
        it does not clone — so every `ai.currentTask = ...` above is already visible to
        every other reader. Re-submitting the same instance only mattered if
        Store.replaceComponent had side effects, and its only one is notifying a
        RefChangeSystem registered for the component type; the mod's single RefChangeSystem
        (BedEntityRegistrySystem) is bound to PersistentModel, not to RoutineAIComponent.

        So the call was a per-NPC, per-tick no-op that still allocated a lambda and queued
        an entry on the command buffer. Dropping it also settles the question of the ~10
        early `return`s in this method: they never lost state to begin with.
        */
    }

    /**
     * Sends the Reaper away for good: untracked, plumbob released, entity removed.
     * <p>
     * She is spawned per-death and has no other way out, so every path that ends her involvement
     * has to go through here — the ritual completing, and her target disappearing before it could.
     * Missing either one leaves Death standing in the world permanently.
     * <p>
     * The plumbob matters as much as the entity: untracking only the deceased's left hers
     * registered under a UUID whose entity no longer exists, and the orphan sweep deliberately
     * skips anything still tracked, so it hung in the air at the exact spot of every death.
     */
    static void dismissReaper(SimNPCComponent npc, Ref<EntityStore> ref,
                                      CommandBuffer<EntityStore> commandBuffer) {
        SimTale.untrackNpc(npc);
        if (npc.entityId != null) {
            PlumbobSystem.removePlumbob(npc.entityId);
            EmoteBubbleSystem.removeThought(npc.entityId);
        }
        commandBuffer.removeEntity(ref, RemoveReason.REMOVE);
    }

    @NullableDecl
    static BedPos getBedPos(TransformComponent transform, World world) {
        BedPos bestBed = null;
        double closestDistSq = Double.MAX_VALUE;
        Vector3d myPos = transform.getPosition();

        /* BedPos already implements equals/hashCode over x/y/z, so the set can hold the
        positions directly. Building "x,y,z" strings meant two throwaway allocations per
        bed per lookup, on a path that runs whenever an NPC goes looking for a bed.
        */
        Set<BedPos> claimedBeds = new HashSet<>();
        for (SimNPCComponent otherNpc : SimTale.ACTIVE_NPCS) {
            if (otherNpc.bedLocation != null) {
                claimedBeds.add(otherNpc.bedLocation);
            }
        }

        Set<BedPos> registeredBeds = BedRegistry.registeredBeds(world);
        for (BedPos bp : registeredBeds) {
                if (claimedBeds.contains(bp)) continue;

                double dx = bp.x - myPos.x;
                double dy = bp.y - myPos.y;
                double dz = bp.z - myPos.z;
                double d2 = dx * dx + dy * dy + dz * dz;
                if (d2 < closestDistSq) {
                    closestDistSq = d2;
                    bestBed = bp;
                }
            }

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[SimTale] getBedPos: registry={}, claimed={}, chosen={}",
                    registeredBeds.size(), claimedBeds.size(),
                    bestBed != null ? "(" + bestBed.x + "," + bestBed.y + "," + bestBed.z + ")" : "null");
        }
        return bestBed;
    }


    private void moveTo(Ref<EntityStore> ref, RoutineAIComponent ai, World world, Vector3d targetPos) {
        NPCMovementHelper.moveTo(ref, ai, world, targetPos);
    }

    private void clearMoveTarget(Ref<EntityStore> npcRef, RoutineAIComponent ai) {
        NPCMovementHelper.clearMoveTarget(npcRef, ai);
    }

    void playAnim(Ref<EntityStore> ref, String anim, String name, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, anim, name, store);
    }

    void playAnim(Ref<EntityStore> ref, AnimationSlot slot, String anim, String name, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, slot, anim, name, store);
    }

    private void setSleepingState(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer, boolean sleeping) {
        NPCMovementHelper.setSleepingState(ref, store, commandBuffer, sleeping);
    }

    private Vector3i getBedApproachPosition(Vector3i bedPos, TransformComponent transform, World world) {
        return NPCMovementHelper.getBedApproachPosition(bedPos, transform, world);
    }

    /**
     * Allocation-free {@code id.toLowerCase().contains(needle)}. The bath scan ran this on
     * thousands of block ids per NPC; the lowercase copy alone was the bulk of the garbage.
     *
     * @param needle must already be lowercase.
     */
    private static boolean containsIgnoreCase(String haystack, String needle) {
        if (haystack == null) return false;
        int limit = haystack.length() - needle.length();
        for (int i = 0; i <= limit; i++) {
            if (haystack.regionMatches(true, i, needle, 0, needle.length())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Keeps the NPC turned toward whoever opened its dialogue, and keeps its leash pinned to
     * where it stands so the role's own Seek does not try to walk it away mid-conversation.
     * <p>
     * The yaw formula is the engine's own: {@code PhysicsMath.headingFromDirection} computes
     * {@code atan2(-dx, -dz)}, and {@code Rotation3f(x, y, z)} maps to {@code (pitch, yaw,
     * roll)} — so the heading goes in the second slot.
     */
    private static void faceConversationPartner(Ref<EntityStore> ref, SimNPCComponent npc,
                                                TransformComponent transform, World world,
                                                Store<EntityStore> store) {
        Vector3d myPos = transform.getPosition();

        /* Pin the leash to where the NPC stands, so the injected Idle -> ReturnHome transition
        cannot fire and try to walk it off mid-conversation.
        */
        NPCComponent npcEntity = store.getComponent(ref, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npcEntity != null) {
            npcEntity.setLeashPoint(new Vector3d(myPos.x, myPos.y, myPos.z));
        }

        UUID partnerId = npc.uiInteractionPlayer;
        if (partnerId == null) return;

        Ref<EntityStore> partnerRef = world.getEntityStore().getRefFromUUID(partnerId);
        if (partnerRef == null || !partnerRef.isValid()) return;

        TransformComponent partnerTransform = store.getComponent(partnerRef, TransformComponent.getComponentType());
        if (partnerTransform == null) return;

        Vector3d target = partnerTransform.getPosition();
        double dx = target.x - myPos.x;
        double dz = target.z - myPos.z;
        if (dx * dx + dz * dz < 1e-6) return;

        transform.teleportRotation(new Rotation3f(0f, (float) Math.atan2(-dx, -dz), 0f));
    }

    /**
     * Same 4.5-block radius {@code checkPlayerProximityGreeting} uses to decide who is "close
     * enough to greet" -- reused here so an NPC turns to face someone at exactly the distance
     * it would also consider greeting them from.
     */
    private static final double FACE_NEARBY_PLAYER_RANGE_SQ = 4.5 * 4.5;

    /** How many variants each proximity-greeting line set ships with. */
    private static final int PROXIMITY_LINE_VARIANTS = 3;

    /** Same idea as {@link #PROXIMITY_LINE_VARIANTS}, for the child/teen "young.proximity.*"
     *  voices -- 5 to match every other young.* section (chat, joke), not the adult count. */
    private static final int YOUNG_PROXIMITY_LINE_VARIANTS = 9;

    /**
     * Same random-pick pattern {@code InteractionManager} uses for its own dialogue lines — kept
     * as a small local copy rather than shared, since that one is private to its own package.
     */
    private static Message pickRandomTranslation(String baseKey, int optionsCount) {
        int index = ThreadLocalRandom.current().nextInt(1, optionsCount + 1);
        return Message.translation(baseKey + "." + index);
    }

    /**
     * Same {@code {parent}} resolution {@code InteractionManager.parentAddressTerm} uses for the
     * young-voice chat/joke lines -- small local copy for the same reason this class already
     * keeps its own {@link #pickRandomTranslation} instead of sharing InteractionManager's:
     * that one is private to its own package.
     */
    private static Message parentAddressTerm(SimNPCComponent npc, UUID playerUuid, PlayerRef playerRef) {
        String termKey = ParentChildBond.parentTermKey(npc, playerUuid);
        if (termKey != null) {
            return Message.translation(termKey);
        }
        return Message.raw(playerRef != null ? playerRef.getUsername() : "?");
    }

    /**
     * Checks if a player has walked close to this NPC and performs an ambient greeting (wave + message).
     */
    private void checkPlayerProximityGreeting(Ref<EntityStore> ref, SimNPCComponent npc, RoutineAIComponent ai,
                                              TransformComponent transform, World world, Store<EntityStore> store) {
        if (ai.currentTask == TaskType.SLEEPING || ai.currentTask == TaskType.DYING || ai.currentTask == TaskType.REAPING
                || ai.currentTask == TaskType.SOCIALIZING || npc.isInteractingViaUI) {
            return;
        }

        SimTaleConfig config = SimTaleConfigManager.getConfig();
        if (!config.proximityEnabled) {
            return;
        }

        // NPC-specific cooldown
        long npcCooldownTicks = config.proximityNpcCooldownSeconds * 20L;
        if (world.getTick() - ai.lastPlayerGreetingTick < npcCooldownTicks) {
            return;
        }

        Vector3d npcPos = transform.getPosition();
        double greetRadiusSq = config.proximityRadius * config.proximityRadius;
        long playerAntiSpamTicks = config.proximityPlayerCooldownSeconds * 20L;

        for (PlayerRef pr : Universe.get().getPlayers()) {
            Ref<EntityStore> pRef = pr.getReference();
            if (pRef == null || !pRef.isValid()) continue;

            // Anti-spam per player: if greeted by ANY NPC recently, do not flood the player
            if (world.getTick() - lastPlayerGreetedTickByPlayer.getOrDefault(pr.getUuid(), 0L) < playerAntiSpamTicks) {
                continue;
            }

            TransformComponent pt = store.getComponent(pRef, TransformComponent.getComponentType());
            if (pt == null) continue;

            double d2 = pt.getPosition().distanceSquared(npcPos);
            if (d2 <= greetRadiusSq) {
                ai.lastPlayerGreetingTick = world.getTick();
                lastPlayerGreetedTickByPlayer.put(pr.getUuid(), world.getTick());

                // Turn briefly towards player only if not actively walking
                MovementStatesComponent msc = ref != null ? store.getComponent(ref, MovementStatesComponent.getComponentType()) : null;
                boolean isWalking = msc != null && msc.getMovementStates().walking;
                if (!isWalking) {
                    double dx = pt.getPosition().x - npcPos.x;
                    double dz = pt.getPosition().z - npcPos.z;
                    if (dx * dx + dz * dz > 1e-4) {
                        transform.teleportRotation(new Rotation3f(0f, (float) Math.atan2(-dx, -dz), 0f));
                    }
                }

                /* Play wave and smile -- skipped mid-chase/mid-flight (a full sprint visibly
                interrupted by a wave reads as broken); every other state, including a hiding
                or counting child standing still, still gets it.
                */
                if (ai.currentTask != TaskType.TAG_CHASING && ai.currentTask != TaskType.TAG_FLEEING) {
                    SimTaleJuiceHelper.playGreeting(ref, store);
                }

                // If chat output is enabled, send contextual greeting message
                if (config.proximityChatEnabled) {
                    Relationship rel = npc.getRelationship(pr.getUuid());
                    /* A child's/teen's own voice takes priority over the adult relationship-status
                    lines below -- same precedence InteractionManager already gives the young
                    voice ahead of its own rule tables for the chat/joke intents. This is what
                    makes a child say "Oi, papai!" instead of the generic proximity.friend line
                    when the player walking up happens to be their own parent.
                    A child mid tag/hide-and-seek comments on the game itself instead of greeting
                    normally -- checked ahead of the young/parent voice below for the same reason
                    that one already outranks the adult relationship lines: the more specific,
                    situational line wins. See ChildPlayHelper for the states themselves.
                    */
                    Message playLine = playDialogueLine(ai.currentTask);
                    Message greetingMsg;
                    if (playLine != null) {
                        greetingMsg = playLine;
                    } else {
                        String youngKey = ChildDialogue.keyFor(npc, pr.getUuid(), "proximity");
                        greetingMsg = youngKey != null
                                ? pickRandomTranslation(youngKey, YOUNG_PROXIMITY_LINE_VARIANTS)
                                        .param("parent", parentAddressTerm(npc, pr.getUuid(), pr))
                                : switch (rel.status) {
                                    case MARRIED, PARTNER, ENGAGED, DATING, CRUSH -> pickRandomTranslation("npc-dialogues.proximity.partner", PROXIMITY_LINE_VARIANTS).param("player", pr.getUsername());
                                    case BEST_FRIEND, GOOD_FRIEND, FRIEND -> pickRandomTranslation("npc-dialogues.proximity.friend", PROXIMITY_LINE_VARIANTS).param("player", pr.getUsername());
                                    case ENEMIES -> pickRandomTranslation("npc-dialogues.proximity.enemy", PROXIMITY_LINE_VARIANTS).param("player", pr.getUsername());
                                    default -> pickRandomTranslation("npc-dialogues.proximity.stranger", PROXIMITY_LINE_VARIANTS).param("player", pr.getUsername());
                                };
                    }
                    pr.sendMessage(Message.raw(npc.name + ": ").insert(greetingMsg));
                    LOGGER.debug("[SimTale] NPC '{}' greeted player '{}'", npc.name, pr.getUsername());
                }
                break;
            }
        }
    }

    /**
     * Situational line for a child mid tag/hide-and-seek, or null when the ordinary proximity
     * greeting should run instead. {@code MOVING_TO_HIDE} is deliberately left out -- it's a
     * short enough walk to the hiding spot that the ordinary greeting reads fine for it too.
     */
    private static Message playDialogueLine(TaskType task) {
        return switch (task) {
            case TAG_CHASING -> pickRandomTranslation("npc-dialogues.playing.tag_chasing", 3);
            case TAG_FLEEING -> pickRandomTranslation("npc-dialogues.playing.tag_fleeing", 3);
            case HIDING -> pickRandomTranslation("npc-dialogues.playing.hideseek_hiding", 3);
            case SEEKING -> pickRandomTranslation("npc-dialogues.playing.hideseek_seeking", 3);
            default -> null;
        };
    }

    /**
     * wiki/dev/status.md, "Idle behavior -- NPC staring at wall": an idle NPC
     * kept whatever rotation its last errand left it in -- most visibly, whatever direction it
     * happened to be walking when a wander destination was reached, wall or fence included --
     * because the only place that ever turned it towards a player was
     * {@link #checkPlayerProximityGreeting}, and only inside that method's own 45-second
     * greeting cooldown. A player who walked up outside that window found an NPC facing away
     * (or into a wall) for up to 45 seconds at a stretch.
     * <p>
     * Same {@code atan2(-dx, -dz)} formula as {@link #faceConversationPartner} and
     * {@link #checkPlayerProximityGreeting}, just decoupled from the greeting cooldown and
     * scoped strictly to IDLE (never while WANDERING, which has its own pathfinding orientation).
     * Throttled to roughly twice a second per NPC, staggered by entity id so not every idle NPC
     * re-scans players on the same tick.
     */
    private static void faceNearbyPlayerWhileIdle(Ref<EntityStore> ref, SimNPCComponent npc, RoutineAIComponent ai,
                                                   TransformComponent transform, World world,
                                                   Store<EntityStore> store) {
        if (ai.currentTask != TaskType.IDLE) return;
        if (npc.isInteractingViaUI) return;

        MovementStatesComponent msc = ref != null ? store.getComponent(ref, MovementStatesComponent.getComponentType()) : null;
        if (msc != null && msc.getMovementStates().walking) return;

        long tick = world.getTick();
        int stagger = npc.entityId != null ? (npc.entityId.hashCode() & 0x7fffffff) : 0;
        if ((tick + stagger) % 10 != 0) return;

        Vector3d npcPos = transform.getPosition();
        double bestD2 = FACE_NEARBY_PLAYER_RANGE_SQ;
        Vector3d bestPos = null;
        for (PlayerRef pr : Universe.get().getPlayers()) {
            Ref<EntityStore> pRef = pr.getReference();
            if (pRef == null || !pRef.isValid()) continue;

            TransformComponent pt = store.getComponent(pRef, TransformComponent.getComponentType());
            if (pt == null) continue;

            double d2 = pt.getPosition().distanceSquared(npcPos);
            if (d2 < bestD2) {
                bestD2 = d2;
                bestPos = pt.getPosition();
            }
        }
        if (bestPos == null) return;

        double dx = bestPos.x - npcPos.x;
        double dz = bestPos.z - npcPos.z;
        if (dx * dx + dz * dz < 1e-4) return;

        transform.teleportRotation(new Rotation3f(0f, (float) Math.atan2(-dx, -dz), 0f));
    }

    /** How far a wild creature can be for an idle NPC to notice and comment on it. */
    private static final double WORLD_EVENT_SIGHTING_RANGE_SQ = 15.0 * 15.0;

    /** Same reasoning as {@link NPCGuardHelper}'s hostile snapshot: the sweep visits every
     *  modelled entity in the world, so it is shared across every NPC's check instead of paid
     *  for per NPC. Kept as its own cache rather than reusing that one, which is scoped to a
     *  different keyword set ("hostile") entirely -- not touching that class for this. */
    private static final int WORLD_EVENT_SCAN_PERIOD_TICKS = 20;

    /** Model-id keywords (lowercase) worth a comment. Only the one asked for tonight -- add
     *  more here the same way later if wanted (wiki/dev/status.md). */
    private static final String[] SIGHTWORTHY_MODEL_KEYWORDS = { "kweebec" };

    /** Floor between two sighting comments from the *same* NPC, so one that plants itself near a
     *  Kweebec does not repeat the line forever. Deliberately in-memory only, not a persisted
     *  {@code SimNPCComponent} field -- losing it on restart risks one early repeat at most,
     *  not worth a save-data field for. */
    private static final long WORLD_EVENT_COMMENT_COOLDOWN_TICKS = 20L * 60 * 5; // 5 minutes

    private static final int WORLD_EVENT_LINE_VARIANTS = 3;

    private static final Map<UUID, Long> lastWorldEventCommentTick = new ConcurrentHashMap<>();

    /** A sighting's position only -- raw doubles, not a live {@link Vector3d} reference, so a
     *  cache that outlives several ticks can never alias a transform that has since moved (same
     *  reasoning as {@code NPCGuardHelper.Hostile}). */
    private record WorldEventSighting(double x, double y, double z) {}

    private static volatile List<WorldEventSighting> sightworthyCache = List.of();
    private static volatile World sightworthyCacheWorld = null;
    private static volatile long sightworthyCacheTick = -1L;

    /**
     * World-wide snapshot of every sightworthy creature's position, rebuilt at most once per
     * {@link #WORLD_EVENT_SCAN_PERIOD_TICKS}. Same shape as {@code NPCGuardHelper.hostiles()} --
     * a full {@code PersistentModel} sweep is the only way to find a mob with no dedicated
     * component to query, so it is done once for the world instead of once per idle NPC.
     */
    private static List<WorldEventSighting> sightworthyCreatures(World world, Store<EntityStore> store) {
        long tick = world.getTick();
        if (world == sightworthyCacheWorld && sightworthyCacheTick >= 0
                && tick - sightworthyCacheTick < WORLD_EVENT_SCAN_PERIOD_TICKS) {
            return sightworthyCache;
        }

        List<WorldEventSighting> found = new ArrayList<>();
        store.forEachChunk(PersistentModel.getComponentType(), (chunk, cb) -> {
            for (int i = 0; i < chunk.size(); i++) {
                PersistentModel pm = chunk.getComponent(i, PersistentModel.getComponentType());
                if (pm == null || pm.getModelReference() == null) continue;
                String modelId = pm.getModelReference().getModelAssetId();
                if (modelId == null) continue;
                String lower = modelId.toLowerCase(Locale.ROOT);
                boolean match = false;
                for (String keyword : SIGHTWORTHY_MODEL_KEYWORDS) {
                    if (lower.contains(keyword)) { match = true; break; }
                }
                if (!match) continue;

                TransformComponent t = chunk.getComponent(i, TransformComponent.getComponentType());
                if (t == null) continue;
                Vector3d p = t.getPosition();
                found.add(new WorldEventSighting(p.x, p.y, p.z));
            }
        });

        sightworthyCache = List.copyOf(found);
        sightworthyCacheTick = tick;
        sightworthyCacheWorld = world;
        return sightworthyCache;
    }

    /**
     * Idle/wandering NPC comments when a sightworthy creature (Kweebec, wiki/dev/status.md:
     * "Kweebec avistado") is close enough to notice -- gated by a per-NPC cooldown and a 40%
     * roll so a Kweebec camped nearby is not narrated every single time it comes off cooldown.
     */
    private static void checkWorldEventCommentary(SimNPCComponent npc, RoutineAIComponent ai,
                                                    TransformComponent transform, World world,
                                                    Store<EntityStore> store) {
        if (ai.currentTask != TaskType.IDLE && ai.currentTask != TaskType.WANDERING) return;
        if (npc.isInteractingViaUI) return;

        long tick = world.getTick();
        int stagger = npc.entityId != null ? (npc.entityId.hashCode() & 0x7fffffff) : 0;
        if ((tick + stagger) % WORLD_EVENT_SCAN_PERIOD_TICKS != 0) return;

        Long last = lastWorldEventCommentTick.get(npc.entityId);
        if (last != null && tick - last < WORLD_EVENT_COMMENT_COOLDOWN_TICKS) return;

        Vector3d npcPos = transform.getPosition();
        boolean sawOne = false;
        for (WorldEventSighting s : sightworthyCreatures(world, store)) {
            double dx = s.x() - npcPos.x;
            double dy = s.y() - npcPos.y;
            double dz = s.z() - npcPos.z;
            if (dx * dx + dy * dy + dz * dz <= WORLD_EVENT_SIGHTING_RANGE_SQ) {
                sawOne = true;
                break;
            }
        }
        if (!sawOne) return;

        if (ThreadLocalRandom.current().nextInt(100) >= 40) return;

        lastWorldEventCommentTick.put(npc.entityId, tick);
        Message line = pickRandomTranslation("npc-dialogues.world_event.kweebec_sighted", WORLD_EVENT_LINE_VARIANTS);

        for (PlayerRef pr : Universe.get().getPlayers()) {
            Ref<EntityStore> pRef = pr.getReference();
            if (pRef == null || !pRef.isValid()) continue;
            TransformComponent pt = store.getComponent(pRef, TransformComponent.getComponentType());
            if (pt == null) continue;
            double dx = pt.getPosition().x - npcPos.x;
            double dy = pt.getPosition().y - npcPos.y;
            double dz = pt.getPosition().z - npcPos.z;
            if (dx * dx + dy * dy + dz * dz <= 625.0) { // 25 blocks, same radius MotherAIManager uses
                pr.sendMessage(Message.raw(npc.name + ": ").insert(line));
            }
        }
    }

    /**
     * Drops any pending socialize/wander bookkeeping so an interrupted task cannot leave
     * stale target ids behind.
     * <p>
     * Also releases the reservation this NPC may be holding on a socialize PARTNER, resolving
     * {@code ai.socializeTargetId} and clearing that NPC's own {@code reservedForSocialUuid} --
     * the previous version only ever cleared the fields on the NPC being interrupted, on the
     * (wrong) assumption noted in the old javadoc that "the chat partner times out on its own
     * side." She does not: {@code reservedForSocialUuid} has no timeout of its own anywhere in
     * the codebase, and {@link NPCSocialHelper#isAvailableToTalk} refuses to ever pick a target
     * whose reservation is non-null. Every sleep/hunger interrupt (and force-sleep) that fired
     * on an NPC who was mid-walk to socialize therefore permanently disqualified whoever she was
     * walking towards -- and thanks to how eagerly {@code RoutineSleepHelpers.handleIdle} rolls
     * for a chat partner, that happened often enough to gradually exhaust the whole village's
     * pool of eligible partners, down to nobody ever being left available. This is the actual
     * root cause behind "conversa espontanea nunca observada" (roadmap / testing_checklist.md):
     * the trigger itself fires constantly, but the pool of valid targets only ever shrank.
     */
    /**
     * Keeps a commanded follower walking toward its player. This is intentionally a thin layer
     * over the same leash/pathfinding used by every other errand: the role still owns collision,
     * doors, stairs and small drops, so the follower behaves like any other walking NPC instead
     * of being teleported around.
     *
     * @return true when this NPC's follow state owns the tick and the ordinary routine must not run
     */
    private static boolean handleFollowing(Ref<EntityStore> ref, RoutineAIComponent ai,
                                           TransformComponent transform, World world,
                                           Store<EntityStore> store) {
        if (ai.followPlayerId == null && ai.currentTask != TaskType.FOLLOWING) {
            return false;
        }

        if (ai.followPlayerId == null) {
            stopFollowing(ref, ai);
            return true;
        }

        /* Sleep, hunger and other errands win temporarily. They leave followPlayerId intact, so
        the next time the NPC lands in IDLE this block starts following again automatically.
        */
        if (ai.currentTask != TaskType.FOLLOWING) {
            if (ai.currentTask != TaskType.IDLE && ai.currentTask != TaskType.WANDERING) {
                return false;
            }
            ai.currentTask = TaskType.FOLLOWING;
            ai.targetBlockPosition = null;
            ai.taskStartTime = world.getTick();
        }

        Ref<EntityStore> playerEntityRef = world.getEntityStore().getRefFromUUID(ai.followPlayerId);
        if (playerEntityRef == null || !playerEntityRef.isValid()) {
            stopFollowing(ref, ai);
            return true;
        }

        TransformComponent playerTransform = store.getComponent(playerEntityRef,
                TransformComponent.getComponentType());
        if (playerTransform == null) {
            stopFollowing(ref, ai);
            return true;
        }

        Vector3d target = new Vector3d(playerTransform.getPosition());
        Vector3d myPos = transform.getPosition();
        double dx = target.x - myPos.x;
        double dz = target.z - myPos.z;
        double horizontalSq = dx * dx + dz * dz;

        /* Vertical difference matters: without it a follower would stop underneath a one-block
        ledge because its horizontal distance was already small. Re-targeting makes the native
        pathfinder try the step/jump, exactly as it would for any other destination.
        */
        if (horizontalSq > FOLLOW_STOP_DISTANCE_SQ
                || Math.abs(target.y - myPos.y) > FOLLOW_VERTICAL_THRESHOLD) {
            NPCMovementHelper.setFollowMovementState(ref, store, true,
                    horizontalSq > FOLLOW_RUN_DISTANCE_SQ);
            NPCMovementHelper.moveTo(ref, ai, world, target);
        } else {
            NPCMovementHelper.setFollowMovementState(ref, store, false, false);
            NPCMovementHelper.clearMoveTarget(ref, ai);
        }
        return true;
    }

    /**
     * Starts a follow command from the interaction menu or {@code /simtale follow}. Cancels any
     * pose/errand that would otherwise keep the NPC pinned (bed, chair, work post, dialogue) so
     * the next tick can hand movement back to the role's own pathfinder.
     *
     * @return false when the NPC cannot follow (invalid body or an active death ceremony)
     */
    public static boolean startFollowing(Ref<EntityStore> npcRef, SimNPCComponent npc,
                                         RoutineAIComponent ai, UUID playerId,
                                         Store<EntityStore> store, World world) {
        if (npcRef == null || !npcRef.isValid() || npc == null || ai == null || playerId == null) {
            return false;
        }
        if (ai.currentTask == TaskType.DYING || ai.currentTask == TaskType.DEAD
                || ai.currentTask == TaskType.REAPING) {
            return false;
        }

        NPCSeatingHelper.exitSitting(npcRef, store, null, npc, ai);
        NPCWorkHelper.releaseWorkPost(ai, npc);
        NPCMovementHelper.setSleepingState(npcRef, store, false);
        store.tryRemoveComponent(npcRef, MountedComponent.getComponentType());
        store.tryRemoveComponent(npcRef, Frozen.getComponentType());
        /* Poses from dialogue, sleep, chairs and work animations live in slots that override
        locomotion. StopAnimation alone leaves the slot entry behind, so clear the entries
        explicitly -- otherwise the follower keeps the Idle/Sleep clip and slides while walking.
        */
        NPCMovementHelper.clearAnimationSlot(npcRef, AnimationSlot.Status, store);
        NPCMovementHelper.clearAnimationSlot(npcRef, AnimationSlot.Movement, store);
        NPCMovementHelper.clearAnimationSlot(npcRef, AnimationSlot.Action, store);
        npc.isInteractingViaUI = false;
        npc.uiInteractionPlayer = null;
        npc.currentConversationPartner = null;

        ai.followPlayerId = playerId;
        ai.currentTask = TaskType.FOLLOWING;
        ai.targetBlockPosition = null;
        ai.forcedByDebug = false;
        ai.taskStartTime = world != null ? world.getTick() : 0;
        NPCMovementHelper.clearMoveTarget(npcRef, ai);
        NPCMovementHelper.setFollowMovementState(npcRef, store, false, false);
        return true;
    }

    /** Drops a follow command and leaves the NPC standing where it is, ready for the routine. */
    public static void stopFollowing(Ref<EntityStore> ref, RoutineAIComponent ai) {
        ai.followPlayerId = null;
        ai.currentTask = TaskType.IDLE;
        ai.forcedByDebug = false;
        ai.targetBlockPosition = null;
        NPCMovementHelper.clearMoveTarget(ref, ai);
        NPCMovementHelper.setFollowMovementState(ref, ref.getStore(), false, false);
    }

    private static void clearAutonomyState(RoutineAIComponent ai, SimNPCComponent npc, World world, Store<EntityStore> store) {
        /* A sleep/hunger interrupt changes the task without going through abandonTask; free any
        claimed fishing/lumber/farm post here or it stays reserved until the NPC happens to die. */
        if (npc != null) NPCWorkHelper.releaseWorkPost(ai, npc);
        if (ai.socializeTargetId != null && npc != null && npc.entityId != null && world != null && store != null) {
            Ref<EntityStore> targetRef = world.getEntityStore().getRefFromUUID(ai.socializeTargetId);
            if (targetRef != null && targetRef.isValid()) {
                RoutineAIComponent targetAi = store.getComponent(targetRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                /* Only release it if it is still ours to release -- she may since have been
                legitimately claimed by somebody else's successful approach.
                */
                if (targetAi != null && npc.entityId.equals(targetAi.reservedForSocialUuid)) {
                    targetAi.reservedForSocialUuid = null;
                }
            }
        }

        ai.socializeTargetId = null;
        ai.reservedForSocialUuid = null;
        ai.socializeHost = false;
        ai.socialTalkTimer = 0;
        ai.wanderTimer = 0;
        /* No cross-partner release needed here the way socializeTargetId's has just above --
        every ChildPlayHelper state already re-checks the partner's own currentTask every
        tick and quietly ends itself the moment it stops matching, so clearing just these two
        is enough for a forcibly-interrupted child (e.g. npc.forceSleep, which bypasses
        inChildPlay same as it bypasses inCombat) to leave a clean slate for her next IDLE.
        */
        ai.playPartnerId = null;
        ai.playRoundsLeft = 0;
        if (ai.targetChairPos != null) {
            ChairRegistry.releaseChair(ai.targetChairPos, npc.entityId);
            ai.targetChairPos = null;
        }
    }

    static void startWanderingFallback(Ref<EntityStore> ref, RoutineAIComponent ai, SimNPCComponent npc, TransformComponent transform, Store<EntityStore> store, World world) {
        double centerX = transform.getPosition().x;
        double centerZ = transform.getPosition().z;
        double wanderRadius = WANDER_RADIUS;

        if (npc.bedLocation != null) {
            centerX = npc.bedLocation.x;
            centerZ = npc.bedLocation.z;
        } else {
            VillageManager.Village village = VillageManager.nearest(world, centerX, centerZ);
            if (village != null) {
                centerX = village.centerX();
                centerZ = village.centerZ();
                wanderRadius = village.radius();
            }
        }

        Vector3i wanderTarget = NPCMovementHelper.findWanderTarget(
                world, transform.getPosition(), centerX, centerZ, 2.0, wanderRadius, 24);
        if (wanderTarget == null) {
            ai.currentTask = TaskType.IDLE;
            ai.targetBlockPosition = null;
            NPCMovementHelper.clearMoveTarget(ref, ai);
            return;
        }

        ai.currentTask = TaskType.WANDERING;
        ai.wanderTimer = 0;
        ai.targetBlockPosition = wanderTarget;
        NPCMovementHelper.playAnim(ref, NPCSocialHelper.walkAnimation(), "Walk", store);
    }

    /**
     * Gently repels overlapping NPCs if they are standing too close to one another (<0.7m),
     * preventing them from stacking or clipping inside each other.
     */
    /* Positions of the world's active NPCs, read once per tick and bucketed in 2-block cells (the
    push radius is 1.15, so a cell and its 8 neighbours cover it). The separation pass used to loop
    over every NPC, with a store lookup each, for every NPC on every tick: O(N^2) lookups. One
    snapshot per world thread, so two worlds ticking at once don't share it. */
    private static final double SEP_CELL = 2.0;

    private record SepEntry(SimNPCComponent npc, double x, double y, double z) {}

    private static final class SepSnapshot {
        long tick = Long.MIN_VALUE;
        Store<EntityStore> store;
        final Map<Long, List<SepEntry>> cells = new HashMap<>();
    }

    private static final ThreadLocal<SepSnapshot> SEPARATION = ThreadLocal.withInitial(SepSnapshot::new);

    private static long sepCellKey(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    private static SepSnapshot separationSnapshot(Store<EntityStore> store) {
        SepSnapshot snap = SEPARATION.get();
        long tick = store.getExternalData().getWorld().getTick();
        if (snap.tick == tick && snap.store == store) return snap;
        snap.tick = tick;
        snap.store = store;
        snap.cells.clear();
        for (SimNPCComponent other : SimTale.ACTIVE_NPCS) {
            if (other.entityRef == null || !other.entityRef.isValid() || other.entityId == null) continue;
            if (other.entityRef.getStore() != store) continue;
            TransformComponent ot = store.getComponent(other.entityRef, TransformComponent.getComponentType());
            if (ot == null) continue;
            Vector3d p = ot.getPosition();
            long key = sepCellKey((int) Math.floor(p.x / SEP_CELL), (int) Math.floor(p.z / SEP_CELL));
            snap.cells.computeIfAbsent(key, k -> new ArrayList<>()).add(new SepEntry(other, p.x, p.y, p.z));
        }
        return snap;
    }

    private static void handleNpcSeparation(Ref<EntityStore> ref, SimNPCComponent npc, TransformComponent transform, RoutineAIComponent ai, Store<EntityStore> store) {
        if (ai == null || npc == null || transform == null) return;
        if (ai.ladderRoute != null || ai.currentTask == TaskType.SLEEPING || ai.currentTask == TaskType.ENTERING_BED
                || ai.currentTask == TaskType.SITTING || ai.currentTask == TaskType.MOVING_TO_CHAIR
                || ChildCarryHelper.isBeingCarried(store, npc)) {
            return;
        }

        Vector3d myPos = transform.getPosition();
        double pushX = 0;
        double pushZ = 0;
        int overlapCount = 0;

        SepSnapshot snap = separationSnapshot(store);
        int myCx = (int) Math.floor(myPos.x / SEP_CELL);
        int myCz = (int) Math.floor(myPos.z / SEP_CELL);
        for (int cx = myCx - 1; cx <= myCx + 1; cx++) for (int cz = myCz - 1; cz <= myCz + 1; cz++) {
          List<SepEntry> cell = snap.cells.get(sepCellKey(cx, cz));
          if (cell == null) continue;
          for (SepEntry other : cell) {
            if (other.npc() == npc) continue;
            double dy = Math.abs(myPos.y - other.y());
            if (dy > 1.5) continue;

            double dx = myPos.x - other.x();
            double dz = myPos.z - other.z();
            double distSq = dx * dx + dz * dz;
            if (distSq < 1.15 * 1.15) {
                double dist = Math.sqrt(distSq);
                if (dist < 0.001) {
                    int hash = npc.entityId.hashCode();
                    double angle = (hash & 0xFFFF) * (Math.PI * 2.0 / 65536.0);
                    pushX += Math.cos(angle) * 0.25;
                    pushZ += Math.sin(angle) * 0.25;
                } else {
                    double strength = (1.15 - dist) * 0.15;
                    pushX += (dx / dist) * strength;
                    pushZ += (dz / dist) * strength;
                }
                overlapCount++;
            }
          }
        }

        if (overlapCount > 0) {
            double length = Math.hypot(pushX, pushZ);
            if (length > 0.25) {
                pushX *= 0.25 / length;
                pushZ *= 0.25 / length;
            }
            Vector3d newPos = new Vector3d(myPos.x + pushX, myPos.y, myPos.z + pushZ);
            if (NPCMovementHelper.isEmbeddedInBlock(store.getExternalData().getWorld(), newPos)) return;
            transform.setPosition(newPos);
            if (ai.currentTask == TaskType.IDLE && ai.lastLeashPos == null) {
                NPCComponent npcEntity = store.getComponent(ref, NPCComponent.getComponentType());
                if (npcEntity != null) {
                    npcEntity.setLeashPoint(new Vector3d(newPos));
                }
            }
        }
    }

}
