package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.lifecycle.PregnancyManager;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;

import org.joml.Vector3d;
import org.joml.Vector3i;
import com.cookieukw.SimTale.core.SimLog;

import com.hypixel.hytale.server.npc.role.support.StateSupport;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import java.util.Objects;

public class NPCMovementHelper {
    private static final SimLog LOGGER = SimLog.forClass(NPCMovementHelper.class);
    private static final double LEASH_UPDATE_THRESHOLD_SQ = 0.5 * 0.5;
    /**
     * State the NPC roles enter to walk to their leash point.
     * <p>
     * This must match a state the role actually declares. It used to be {@code "Moving"},
     * which no SimTale role defined — every call logged
     * {@code "State 'Moving.null' ... does not exist and was set by an external call"} and the
     * NPC kept its idle animation while the leash dragged it around ("sliding on ice").
     * <p>
     * {@code ReturnHome} is vanilla Hytale's own name for this behaviour — see the state of the
     * same name in {@code _Core/Templates/Template_Intelligent.json}, which pairs a
     * {@code Leash} sensor with a pathfinding {@code Seek}. The SimTale roles gained an
     * equivalent block via {@code scripts/add_returnhome_state.py}; renaming this constant
     * without re-running that script will break NPC movement again.
     */
    public static final String STATE_MOVING = "ReturnHome";

    public static void moveTo(Ref<EntityStore> ref, RoutineAIComponent ai, World world, Vector3d targetPos) {
        /* Without the NPC's name here, this line is useless for telling two NPCs' movement
        apart in a busy log — which one is dragging around near (X,Y,Z) was previously a
        guessing game whenever more than one NPC was active at once.
        */
        SimNPCComponent npc = ref.getStore().getComponent(ref, SimTale.SIM_NPC_COMPONENT_TYPE);

        Vector3d effectiveTarget = targetPos;
        /* AUDITORIA.md #4.1 workaround: there is no public API to set an NPC's real movement
        speed (see PregnancyManager.isPausedTick for why), so a pregnant NPC's slowdown is
        simulated here by periodically re-pinning the leash to her own current position
        instead of the real target — reads as a stutter/waddle, not a real speed change.
        Visual approximation only; not yet confirmed in a live game.
        */
        if (npc != null && PregnancyManager.isPausedTick(npc.pregnancy, world.getTick())) {
            TransformComponent transform = ref.getStore().getComponent(ref, TransformComponent.getComponentType());
            if (transform != null) {
                effectiveTarget = new Vector3d(transform.getPosition());
            }
        }

        boolean needsUpdate;

        if (ai.lastLeashPos == null) {
            needsUpdate = true;
        } else {
            double d2 = ai.lastLeashPos.distanceSquared(effectiveTarget);
            needsUpdate = d2 > LEASH_UPDATE_THRESHOLD_SQ;
        }

        if (needsUpdate) {
            /* currentTask alongside the name: nine different call sites across five helper
            classes all funnel through here, and a moveTo firing for a task the caller wasn't
            expecting (e.g. an interrupt nobody logged) was previously invisible.
            */
            LOGGER.debug("[SimTale] moveTo({}, task={}) updating leash point to ({},{},{})",
                    npc != null ? npc.name : "?", ai.currentTask, effectiveTarget.x, effectiveTarget.y, effectiveTarget.z);
            ai.lastLeashPos = new Vector3d(effectiveTarget);
            ai.lastLeashTick = world.getTick();
            
            NPCComponent npcEntity = ref.getStore().getComponent(ref, Objects.requireNonNull(NPCComponent.getComponentType()));
            if (npcEntity != null) {
                npcEntity.setLeashPoint(new Vector3d(effectiveTarget.x, effectiveTarget.y, effectiveTarget.z));
                StateSupport stateSupport = StateSupport.get(ref, ref.getStore());
                stateSupport.setState(ref, STATE_MOVING, null, ref.getStore());
            }
        }
    }

    /**
     * Pins the leash at an explicit position, without altering role state.
     *
     * <p>Exists because of a subtle distinction from {@link #clearMoveTarget}: that one
     * locks the leash where the NPC currently <em>is</em> and forces the {@code Idle} state.
     * This works for an NPC who just arrived at a destination on foot, but not for one about
     * to be teleported immediately afterwards — nor for one that needs a distinct state like {@code Sleep}.
     *
     * <p>The concrete case is the bed. The NPC walks to the block <em>next to</em> the bed,
     * clearMoveTarget pins the leash there, and only then is the NPC teleported onto the mattress.
     * The leash continued pointing to the neighbor block, so the role's own AI pulled the NPC
     * right back: sliding off the bed onto the floor all night.
     */
    public static void pinLeashAt(Ref<EntityStore> npcRef, RoutineAIComponent ai, Vector3d pos) {
        if (npcRef == null || pos == null) return;

        if (ai != null) {
            /* Kept in sync with the actual leash, otherwise the next moveTo compares against an
            old value and may conclude that nothing needs updating.
            */
            ai.lastLeashPos = new Vector3d(pos);
        }

        NPCComponent npcEntity = npcRef.getStore().getComponent(npcRef, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npcEntity != null) {
            npcEntity.setLeashPoint(new Vector3d(pos));
        }
    }

    public static void clearMoveTarget(Ref<EntityStore> npcRef, RoutineAIComponent ai) {
        ai.lastLeashPos = null;
        ai.lastLeashTick = 0;

        NPCComponent npcEntity = npcRef.getStore().getComponent(npcRef, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npcEntity != null) {
            TransformComponent transform = npcRef.getStore().getComponent(npcRef, TransformComponent.getComponentType());
            if (transform != null) {
                npcEntity.setLeashPoint(new Vector3d(transform.getPosition().x, transform.getPosition().y, transform.getPosition().z));
            }
            StateSupport stateSupport = StateSupport.get(npcRef, npcRef.getStore());
            stateSupport.setState(npcRef, "Idle", null, npcRef.getStore());
        }
    }

    /**
     * Removes whatever clip is pinned in an animation slot.
     *
     * <p>{@code AnimationUtils.stopAnimation} stops playback but leaves the slot's entry in
     * {@link ActiveAnimationComponent}. For the Movement slot that is the difference between a
     * walking NPC and one whose legs are frozen while the pathfinder drags the body: the client
     * keeps playing the last slot entry until the entry itself is cleared (see
     * {@code NPCInteractionPage.releaseMovementAnimation}). The same applies to a Status clip
     * such as Sleep, which is why follow also clears Status instead of replacing it with a new
     * Idle clip.
     */
    public static void clearAnimationSlot(Ref<EntityStore> ref, AnimationSlot slot,
                                          Store<EntityStore> store) {
        ActiveAnimationComponent animComp =
                store.getComponent(ref, ActiveAnimationComponent.getComponentType());
        if (animComp != null) {
            animComp.getActiveAnimations()[slot.ordinal()] = null;
        }
        AnimationUtils.playAnimation(ref, slot, null, store);
    }

    /**
     * Keeps the movement flags and the leg animation aligned for commanded follow movement.
     *
     * <p>This mirrors what vanilla's {@code MotionControllerBase.updateMovingStates} does for any
     * NPC that walks on its own. The previous version set {@code walking = running}, so a follower
     * walking normally (under 12 blocks, i.e. most of the time) went out with {@code walking=false}
     * and {@code idle=true} while the pathfinder was still dragging it forward. The client then
     * played the idle clip during displacement, which is exactly the "sliding on ice" look.
     *
     * <p>Walking and running are mutually exclusive in Hytale: {@code walking = !running}. Setting
     * both at once made the engine prefer one of them inconsistently.
     *
     * @param moving whether the NPC is actually being moved this tick
     * @param running when moving, whether it should use the run clip instead of the walk clip
     */
    public static void setFollowMovementState(Ref<EntityStore> ref, Store<EntityStore> store,
                                              boolean moving, boolean running) {
        MovementStatesComponent component = store.getComponent(ref, MovementStatesComponent.getComponentType());
        if (component == null) return;
        MovementStates states = component.getMovementStates();
        states.idle = !moving;
        states.horizontalIdle = !moving;
        states.walking = moving && !running;
        states.running = moving && running;
        states.sprinting = false;
    }

    public static void playAnim(Ref<EntityStore> ref, String anim, String name, Store<EntityStore> store) {
        playAnim(ref, AnimationSlot.Action, anim, name, store);
    }

    public static void playAnim(Ref<EntityStore> ref, AnimationSlot slot, String anim, String name, Store<EntityStore> store) {
        /* This used to forward (anim, name) straight into AnimationUtils.playAnimation, which
        resolves by type to the (itemAnimationsId, animationId, ComponentAccessor) overload --
        putting the real clip path in itemAnimationsId (meant for held-item view animations,
        unrelated here) and the short debug label in animationId, the field the engine actually
        uses to pick the clip.

        The correct value for animationId depends on the slot:
         - Face/Movement/Status/ServerAction: AnimationUtils.playAnimation checks the call against
           model.getAnimationSetMap(), so animationId must be a SET NAME registered on the model
           (own or inherited via "Parent", e.g. "Walk"/"Idle"/"Sleep" come from the base Player
           model) -- that's `name` here, not the raw clip path.
         - Action/Emote: the engine skips that registry check for these two slots (its own
           comment says combat/charging get custom client handling), so there is no registered
           name to match -- `anim`, the real .blockyanim path, is what should go out instead.
        */
        if (slot == AnimationSlot.Action && ("Walk".equals(name) || "Idle".equals(name))) {
            return;
        }
        boolean usesModelRegistry = slot != AnimationSlot.Action && slot != AnimationSlot.Emote;
        LOGGER.debug("[NPCMovementHelper] Playing '{}' ({}) on slot {}", name, anim, slot);
        AnimationUtils.playAnimation(ref, slot, usesModelRegistry ? name : anim, store);
    }

    /**
     * Variant without {@link CommandBuffer}, for use outside of a tick system (commands).
     * <p>
     * {@code store.getComponent} returns the live instance, so mutating fields already alters
     * the component. The {@code replaceComponent} of the full overload exists to signal the
     * update, not for the write itself — and commands have no CommandBuffer to invoke.
     */
    public static void setSleepingState(Ref<EntityStore> ref, Store<EntityStore> store, boolean sleeping) {
        setSleepingState(ref, store, null, sleeping);
    }

    public static void setSleepingState(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer, boolean sleeping) {
        MovementStatesComponent msc = store.getComponent(ref, MovementStatesComponent.getComponentType());
        if (msc == null) return;
        MovementStates ms = msc.getMovementStates();
        ms.idle = true;
        ms.horizontalIdle = true;
        ms.walking = false;
        ms.running = false;
        ms.sprinting = false;
        ms.jumping = false;
        ms.falling = false;
        ms.mantling = false;
        ms.sliding = false;
        /* sitting is a SEPARATE flag from sleeping, and was left untouched here. If anything
        enabled it prior, it stayed enabled throughout sleep — and the body was drawn sitting
        instead of lying down. Clearing in both directions is worthwhile: when sleeping and waking,
        we never want the NPC sitting.

        This is not just pose: ModelSystems$UpdateMovementStateBoundingBox derives the collision
        box from these flags, so incorrect sitting/sleeping gives the wrong hitbox — which is
        precisely the cause of the lateral push on the bed.
        */
        ms.sitting = false;
        ms.mounting = sleeping;
        ms.sleeping = sleeping;
        /* Null when invoked from a command (see overload above). Fields have already been
        modified on the live instance; replaceComponent merely signals the change.
        */
        if (commandBuffer != null) {
            commandBuffer.replaceComponent(ref, MovementStatesComponent.getComponentType(), msc);
        }
    }

    public static void setSittingState(Ref<EntityStore> ref, Store<EntityStore> store, boolean sitting) {
        setSittingState(ref, store, null, sitting);
    }

    public static void setSittingState(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer, boolean sitting) {
        MovementStatesComponent msc = store.getComponent(ref, MovementStatesComponent.getComponentType());
        if (msc == null) return;
        MovementStates ms = msc.getMovementStates();
        ms.idle = true;
        ms.horizontalIdle = true;
        ms.walking = false;
        ms.running = false;
        ms.sprinting = false;
        ms.jumping = false;
        ms.falling = false;
        ms.mantling = false;
        ms.sliding = false;
        ms.sitting = sitting;
        ms.mounting = sitting;
        ms.sleeping = false;
        if (commandBuffer != null) {
            commandBuffer.replaceComponent(ref, MovementStatesComponent.getComponentType(), msc);
        }
    }

    /**
     * A spot beside a furniture block the NPC can stand on, or null when there is none.
     *
     * <p>Only the four orthogonal neighbours of the anchor used to be considered. A bed spans six
     * blocks, so the neighbours along the bed's own axis are its filler blocks and never standable
     * — which leaves very few options, and a bed pushed against a wall can leave none at all.
     * Diagonals and the row one block further out are searched too.
     */
    public static Vector3i findStandableBeside(Vector3i furniturePos, TransformComponent transform, World world) {
        Vector3i[] candidates = {
            // Orthogonal neighbours first: they read as a natural interaction position.
            new Vector3i(furniturePos.x + 1, furniturePos.y, furniturePos.z),
            new Vector3i(furniturePos.x - 1, furniturePos.y, furniturePos.z),
            new Vector3i(furniturePos.x, furniturePos.y, furniturePos.z + 1),
            new Vector3i(furniturePos.x, furniturePos.y, furniturePos.z - 1),
            // Diagonals.
            new Vector3i(furniturePos.x + 1, furniturePos.y, furniturePos.z + 1),
            new Vector3i(furniturePos.x + 1, furniturePos.y, furniturePos.z - 1),
            new Vector3i(furniturePos.x - 1, furniturePos.y, furniturePos.z + 1),
            new Vector3i(furniturePos.x - 1, furniturePos.y, furniturePos.z - 1),
            // Two blocks out, to clear the far end of a large furniture piece.
            new Vector3i(furniturePos.x + 2, furniturePos.y, furniturePos.z),
            new Vector3i(furniturePos.x - 2, furniturePos.y, furniturePos.z),
            new Vector3i(furniturePos.x, furniturePos.y, furniturePos.z + 2),
            new Vector3i(furniturePos.x, furniturePos.y, furniturePos.z - 2)
        };

        Vector3d npcPos = transform.getPosition();
        Vector3i best = null;
        Vector3i bestInterior = null;
        double bestDistSq = Double.MAX_VALUE;
        double bestInteriorDistSq = Double.MAX_VALUE;

        for (Vector3i c : candidates) {
            if (!isStandable(c, world)) continue;
            double dx = (c.x + 0.5) - npcPos.x;
            double dz = (c.z + 0.5) - npcPos.z;
            double d2 = dx * dx + dz * dz;
            if (d2 < bestDistSq) {
                bestDistSq = d2;
                best = c;
            }
            if (HouseManager.isInteriorBlock(world, c) && d2 < bestInteriorDistSq) {
                bestInteriorDistSq = d2;
                bestInterior = c;
            }
        }

        /* For furniture in a registered house the nearest standable side is often the side
         * outside the wall. Prefer a recorded interior tile so Hytale's pathfinder has to use the
         * actual doorway. If no interior tile is recorded (for example a public chest), retain the
         * old nearest-side fallback. */
        return bestInterior != null ? bestInterior : best;
    }

    /**
     * Walk target for reaching the bed. Falls back to the bed itself, which is fine here: this is
     * only a destination to walk toward, and arriving on top of the bed still triggers mounting.
     *
     * <p>Do NOT reuse this for the wake-up teleport — see {@link #findStandableBeside}.
     */
    public static Vector3i getBedApproachPosition(Vector3i bedPos, TransformComponent transform, World world) {
        Vector3i standable = findStandableBeside(bedPos, transform, world);
        return standable != null ? standable : bedPos;
    }

    /**
     * Returns a walkable block beside a storage furniture piece.
     *
     * <p>The storage block itself is not a valid destination: the old food and deposit paths
     * leashed the NPC to the chest centre and considered it arrived using only X/Z distance.
     * That made an NPC stop outside a wall (or inside the chest collision) and still try to read
     * or write the inventory. Use the furniture anchor because a chest/barrel may occupy more
     * than one block.
     */
    public static Vector3i getContainerApproachPosition(World world, Vector3i containerPos,
                                                         TransformComponent transform) {
        if (containerPos == null) return null;
        Vector3i anchor = FurnitureAnchorHelper.anchorOf(world, containerPos);
        return findStandableBeside(anchor, transform, world);
    }

    /**
     * Whether a straight line from {@code from} to the centre of {@code target} is free of solid
     * blocks.
     *
     * <p>Exists because "is the NPC close enough to get into bed?" used to be a flat XZ distance
     * test. An NPC standing outside the house, with nothing but a wall between it and the bed,
     * passed that test and mounted straight through the wall — it looked like the NPC vanished.
     *
     * <p>Deliberately cheap: it samples the segment rather than doing a proper voxel traversal, and
     * ignores the endpoints. It only has to reject a wall, not be exact.
     */
    public static boolean hasClearPath(World world, Vector3d from, Vector3i target) {
        if (world == null) return false;

        // If NPC is already within adjacent reach on similar elevation, path is clear
        double dxDirect = (target.x + 0.5) - from.x;
        double dzDirect = (target.z + 0.5) - from.z;
        double dyDirect = Math.abs((target.y + 0.5) - from.y);
        if ((dxDirect * dxDirect + dzDirect * dzDirect) <= 2.25 && dyDirect <= 1.2) {
            return true;
        }

        double tx = target.x + 0.5;
        double ty = target.y + 0.8; // Torso level to avoid hitting floor voxels
        double tz = target.z + 0.5;

        double fromY = from.y + 0.8; // Torso level

        double dx = tx - from.x;
        double dy = ty - fromY;
        double dz = tz - from.z;

        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int steps = (int) Math.ceil(distance * 2);
        if (steps <= 1) return true;

        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            int bx = (int) Math.floor(from.x + dx * t);
            int by = (int) Math.floor(fromY + dy * t);
            int bz = (int) Math.floor(from.z + dz * t);

            if (bx == target.x && by == target.y && bz == target.z) continue;

            BlockType block = getBlockTypeSafe(world, bx, by, bz);
            if (isPassable(block)) continue;

            return false;
        }
        return true;
    }

    public static BlockType getBlockTypeSafe(World world, int x, int y, int z) {
        if (world == null) return null;
        try {
            ChunkStore chunkStore = world.getChunkStore();
            Ref<ChunkStore> secRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
            if (secRef == null || !secRef.isValid()) return null;
            BlockSection section = secRef.getStore().getComponent(secRef, BlockSection.getComponentType());
            if (section == null) return null;
            int blockId = section.get(x, y, z);
            /* Block id 0 is AIR, not "chunk not loaded". Returning null here made every house
            flood fill stop at the first empty block and report hitUnloaded, which rejected valid
            rooms and prevented new beds from ever becoming houses. A missing section above is the
            only real "not loaded" signal.
            */
            if (blockId == 0) return BlockType.EMPTY;
            return BlockType.getAssetMap().getAsset(blockId);
        } catch (Exception e) {
            return null;
        }
    }

    public static BlockType getBlockTypeSafe(World world, Vector3i pos) {
        if (pos == null) return null;
        return getBlockTypeSafe(world, pos.x, pos.y, pos.z);
    }

    public static boolean setBlockSafe(World world, int x, int y, int z, String blockName, int rotation) {
        if (world == null) return false;
        try {
            ChunkStore chunkStore = world.getChunkStore();
            Ref<ChunkStore> secRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
            if (secRef == null || !secRef.isValid()) return false;
            if (blockName == null || blockName.isEmpty() || "Empty".equalsIgnoreCase(blockName)) {
                return BlockOperations.setBlock(chunkStore, secRef, x, y, z, 0, BlockType.EMPTY, 0, 0, 0);
            }
            int blockId = BlockType.getAssetMap().getIndex(blockName);
            if (blockId == 0) {
                return BlockOperations.setBlock(chunkStore, secRef, x, y, z, 0, BlockType.EMPTY, 0, 0, 0);
            }
            BlockType bt = BlockType.getAssetMap().getAsset(blockId);
            return BlockOperations.setBlock(chunkStore, secRef, x, y, z, blockId, bt, rotation, 0, 0);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean setBlockSafe(World world, int x, int y, int z, String blockName) {
        return setBlockSafe(world, x, y, z, blockName, 0);
    }

    public static void setBlockInteractionStateSafe(World world, int x, int y, int z, BlockType blockType, String state) {
        if (world == null || blockType == null) return;
        try {
            ChunkStore chunkStore = world.getChunkStore();
            Ref<ChunkStore> secRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
            if (secRef == null || !secRef.isValid()) return;
            BlockOperations.setBlockInteractionState(chunkStore, secRef, x, y, z, blockType, state, true);
        } catch (Exception ignored) {}
    }

    public static void setBlockInteractionStateSafe(World world, Vector3i pos, BlockType blockType, String state) {
        if (pos == null) return;
        setBlockInteractionStateSafe(world, pos.x, pos.y, pos.z, blockType, state);
    }

    public static boolean isPassable(BlockType type) {
        if (type == null || type.getId() == null) return true;
        String id = type.getId();
        if (id.equalsIgnoreCase("Empty") || id.equalsIgnoreCase("Air")) return true;
        if (BedRegistry.isBedId(id) || ChairRegistry.isChair(id)) return true;
        String lower = id.toLowerCase();
        return lower.contains("door") || lower.contains("gate") || lower.contains("trapdoor")
                || lower.contains("carpet") || lower.contains("rug") || lower.contains("mat")
                || lower.contains("flower") || lower.contains("grass") || lower.contains("plant")
                || lower.contains("fern");
    }

    private static boolean isAir(BlockType type) {
        if (type == null || type.getId() == null) return false;
        String id = type.getId();
        return !id.equalsIgnoreCase("Empty") && !id.equalsIgnoreCase("Air");
    }

    private static boolean isPassableFloorDecor(BlockType type) {
        if (type == null || type.getId() == null) return true;
        String lower = type.getId().toLowerCase();
        return lower.contains("carpet") || lower.contains("rug") || lower.contains("mat")
                || lower.contains("flower") || lower.contains("grass") || lower.contains("fern");
    }

    public static boolean isStandable(Vector3i pos, World world) {
        BlockType atPos = getBlockTypeSafe(world, pos.x, pos.y, pos.z);
        if (isAir(atPos) && !isPassableFloorDecor(atPos)) {
            return false;
        }

        BlockType above = getBlockTypeSafe(world, pos.x, pos.y + 1, pos.z);
        if (isAir(above)) {
            return false;
        }

        BlockType below = getBlockTypeSafe(world, pos.x, pos.y - 1, pos.z);
        return isAir(below);
    }

    /**
     * Moves a non-farmer resident off a crop tile when the vanilla pathfinder has left her
     * standing on the plant. Farmers deliberately stand on their work target while harvesting or
     * planting, so they are excluded by the caller.
     *
     * @return true when the entity was moved to an adjacent standable tile
     */
    public static boolean recoverFromCropTile(Ref<EntityStore> ref, SimNPCComponent npc,
                                              World world, CommandBuffer<EntityStore> commandBuffer) {
        if (ref == null || npc == null || world == null || commandBuffer == null || !ref.isValid()) return false;
        TransformComponent transform = ref.getStore().getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) return false;

        Vector3d current = transform.getPosition();
        int x = (int) Math.floor(current.x);
        int z = (int) Math.floor(current.z);
        int yTop = (int) Math.floor(current.y);
        Vector3i crop = null;
        for (int y = yTop; y >= yTop - 3; y--) {
            BlockType block = getBlockTypeSafe(world, x, y, z);
            if (block != null && CropRegistry.isCropId(block.getId())) {
                crop = new Vector3i(x, y, z);
                break;
            }
        }
        if (crop == null) return false;

        Vector3i safe = findStandableBeside(crop, transform, world);
        if (safe == null) return false;

        transform.teleportPosition(new Vector3d(safe.x + 0.5, safe.y, safe.z + 0.5));
        commandBuffer.replaceComponent(ref, TransformComponent.getComponentType(), transform);
        LOGGER.warn("[SimTale] NPC '{}' was standing on crop {} — moved beside it to {}",
                npc.name, crop, safe);
        return true;
    }
}
