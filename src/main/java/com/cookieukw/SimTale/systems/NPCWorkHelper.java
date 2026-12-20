package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.SimTale;
import com.hypixel.hytale.builtin.adventure.farming.FarmingUtil;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.ai.RoutineAIComponent.TaskType;
import com.cookieukw.SimTale.core.lifecycle.WorkEligibility;
import com.cookieukw.SimTale.core.AssetIds;
import com.cookieukw.SimTale.core.HouseBlockPos;
import com.cookieukw.SimTale.core.Profession;
import com.cookieukw.SimTale.core.NeedsHelper;
import com.cookieukw.SimTale.core.Mood;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.SimNPCFactory;
import com.cookieukw.SimTale.core.WorldUtil;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.asset.type.model.config.Model.ModelReference;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.joml.Vector3d;
import org.joml.Vector3i;
import com.cookieukw.SimTale.core.SimLog;

public class NPCWorkHelper {

    private static final SimLog LOGGER = SimLog.forClass(NPCWorkHelper.class);

    private static final int GATHER_WORK_DURATION_TICKS = 40; // 2 seconds
    private static final double WORK_REACH_DISTANCE_SQ = 2.5 * 2.5;

    /**
     * Give up walking to a crop/animal/chest after 30s. None of the MOVING_* states had a
     * deadline, so an unreachable target parked the NPC permanently in that state.
     */
    private static final int MOVE_TIMEOUT_TICKS = 600;

    /** Guards the deferred repair so one stranded miner does not queue a model swap every tick. */
    private static final Set<UUID> EXPEDITION_SCALE_REPAIRS = ConcurrentHashMap.newKeySet();

    private static final String ANIM_WALK = "Characters/Animations/Actions/Walk.blockyanim";
    private static final String ANIM_SMITH = "Characters/Animations/Actions/Smith.blockyanim";
    private static final String ANIM_IDLE = "Characters/Animations/Actions/Idle.blockyanim";
    private static final String ANIM_TILL = "Characters/Animations/Items/Main_Handed/Hoe/Attacks/Till/Till.blockyanim";
    private static final String ANIM_CHOP = "Characters/Animations/Items/Main_Handed/Hatchet/Attacks/Chop/Chop.blockyanim";
    private static final String ANIM_LOOK_AROUND = "Characters/Animations/Flavor/Look_Around.blockyanim";

    /* keyword -> value, checked in insertion order; falls back to the first entry's value if nothing matches.

    NOTE: Hytale item ids carry no namespace — `item_ids.txt` lists 3690 entries and not one
    uses a "hytale:" prefix. Every id below used to be prefixed, so none of them resolved:
    harvesting handed out a nonexistent item and planting placed a nonexistent block. The
    food ids were doubly wrong ("food_carrot" does not exist in any casing); the real
    harvested crop is `Plant_Crop_<Name>_Item`.
    */
    private static final Map<String, String> CROP_TO_FOOD = orderedMap(
            "carrot", "Plant_Crop_Carrot_Item",
            "wheat", "Plant_Crop_Wheat_Item",
            "tomato", "Plant_Crop_Tomato_Item",
            "corn", "Plant_Crop_Corn_Item"
    );

    private static final Map<String, String> CROP_TO_SEED = orderedMap(
            "carrot", "Plant_Seeds_Carrot",
            "wheat", "Plant_Seeds_Wheat",
            "tomato", "Plant_Seeds_Tomato",
            "corn", "Plant_Seeds_Corn"
    );

    private static final Map<String, String> SEED_TO_CROP_BLOCK = orderedMap(
            "carrot", "Plant_Crop_Carrot_Block",
            "wheat", "Plant_Crop_Wheat_Block",
            "tomato", "Plant_Crop_Tomato_Block",
            "corn", "Plant_Crop_Corn_Block"
    );

    /** Hunt expedition reward table — no real animal is tracked anymore, so this is just a
     *  weighted roll instead of a model-id lookup. */
    private static final String[] HUNT_ITEMS = {
            "Food_Pork_Raw", "Food_Beef_Raw", "Food_Chicken_Raw", "Food_Wildmeat_Raw"
    };

    /** Mining expedition reward table, ordered common to rare. */
    private static final String[] ORE_ITEMS = {
            "Ore_Copper", "Ore_Copper", "Ore_Copper",
            "Ore_Iron", "Ore_Iron", "Ore_Iron",
            "Ore_Silver", "Ore_Silver",
            "Ore_Gold",
            "Ore_Cobalt",
            "Ore_Mithril",
            "Ore_Thorium",
            "Ore_Adamantite"
    };

    /** Block id used to clear a position, matching the convention in ConstructionSystem. */
    private static final String EMPTY_BLOCK = "Empty";

    /** Fish catch table, ordered common to rare — see {@link #rollFish()}. */
    private static final String[] FISH_ITEMS = {
            "Food_Fish_Raw", "Food_Fish_Raw", "Food_Fish_Raw",
            "Food_Fish_Raw_Uncommon", "Food_Fish_Raw_Uncommon",
            "Food_Fish_Raw_Rare",
            "Food_Fish_Raw_Epic"
    };

    /** Weighted random catch — mostly common fish, occasionally something better. */
    private static String rollFish() {
        return FISH_ITEMS[(int) (Math.random() * FISH_ITEMS.length)];
    }

    private static String rollHunt() {
        return HUNT_ITEMS[(int) (Math.random() * HUNT_ITEMS.length)];
    }

    private static String rollOre() {
        return ORE_ITEMS[(int) (Math.random() * ORE_ITEMS.length)];
    }

    /** How long an EXPEDITION lasts — long enough to read as "went out and came back", short
     *  enough not to seriously delay sleep even though the state is protected from interruption. */
    private static final int EXPEDITION_DURATION_TICKS = 2400; // ~2 minutes

    /** Scale swapped in for the duration — there is no invisibility flag on the engine, so a
     *  near-zero model stands in for "not here" instead. */
    private static final float EXPEDITION_SCALE = 0.001f;
    private static final float NORMAL_NPC_SCALE = 1.0f;

    /**
     * True while this NPC is away on an expedition, and therefore should not be drawn anywhere.
     * <p>
     * "Away" is faked by shrinking the model to {@link #EXPEDITION_SCALE}, because the engine has
     * no invisibility flag — so anything that renders <em>next to</em> the model rather than as
     * part of it survives the trick and gives the position away. The plumbob and the map marker
     * both did: a mood crystal hovering over nothing, and an arrow pointing at an NPC the player
     * cannot see. Both ask this instead of repeating the task check, so a future third one only
     * has to find this method.
     *
     * @param ref may be null, in which case the answer is false
     */
    public static boolean isAwayOnExpedition(Store<EntityStore> store, Ref<EntityStore> ref) {
        if (store == null || ref == null || !ref.isValid()) return false;
        SimNPCComponent npc = store.getComponent(ref, SimTale.SIM_NPC_COMPONENT_TYPE);
        /* MobsAndMates jobs use SimNPCComponent.isAway and move the NPC to Y=1000 instead of
        entering our EXPEDITION task. Both mechanisms mean exactly the same thing to overlays:
        the resident is temporarily absent from the village. The old check only covered the
        miner/hunter expedition path, so a job departure left the plumbob and map marker behind
        at the hidden NPC's stale position. */
        if (npc != null && npc.isAway) return true;
        RoutineAIComponent ai = store.getComponent(ref, SimTale.ROUTINE_AI_COMPONENT_TYPE);
        return ai != null && ai.currentTask == TaskType.EXPEDITION;
    }

    /**
     * Hunter and Miner share this: no real-time chase/dig, no risk of the NPC wandering into a
     * hostile mob or falling down a hole — it just leaves for a while and comes back with
     * something. Doesn't start right as the sleep window is opening, so it can't seriously delay
     * bedtime; once started it runs to completion (protected in RoutineAISystem's interrupt
     * check), because an interrupt mid-expedition would leave the shrink applied permanently.
     */
    private static void startExpedition(Ref<EntityStore> ref, RoutineAIComponent ai, SimNPCComponent npc,
                                       World world, Store<EntityStore> store,
                                       CommandBuffer<EntityStore> commandBuffer) {
        if (NPCSleepHelper.isSleepPeriod(npc, world)) return;

        PersistentModel pm = store.getComponent(ref, PersistentModel.getComponentType());
        if (pm != null) {
            ModelReference oldRef = pm.getModelReference();
            /* replaceComponent is a structural write — same "Store is currently processing!"
            issue as spawnNPC. This runs from inside RoutineAISystem's own tick, so it has to be
            deferred, not called straight from here.

            Attachments are carried over now, and applyModel writes the drawn component too:
            rewriting only PersistentModel left the shrink invisible, so "away on an expedition"
            was an NPC standing there at full size with her plumbob and map marker on.
            */
            WorldUtil.execute(() -> SimNPCFactory.applyModel(
                    store, ref, oldRef.getModelAssetId(), EXPEDITION_SCALE, oldRef.getRandomAttachmentIds()));
        }

        NPCMovementHelper.clearMoveTarget(ref, ai);
        ai.currentTask = TaskType.EXPEDITION;
        ai.taskStartTime = world.getTick();
        PlumbobSystem.removePlumbob(npc.entityId, commandBuffer);
        SimTaleMarkerProvider.requestRefresh();
        HytaleLogger.forEnclosingClass().atInfo().log("SimTale: " + npc.name
                + " left on a " + (npc.profession == Profession.MINER ? "mining" : "hunting")
                + " expedition.");
    }

    /** Repairs a saved expedition scale that outlived the expedition task (usually after reload). */
    private static void restoreStrandedExpeditionModel(Ref<EntityStore> ref, SimNPCComponent npc,
                                                        RoutineAIComponent ai, Store<EntityStore> store) {
        if (npc.entityId == null || ai.currentTask == TaskType.EXPEDITION
                || (npc.profession != Profession.MINER && npc.profession != Profession.HUNTER)
                || !WorkEligibility.canWork(npc)) return;

        PersistentModel persistent = store.getComponent(ref, PersistentModel.getComponentType());
        if (persistent == null || persistent.getModelReference() == null) return;
        ModelComponent drawn = store.getComponent(ref, ModelComponent.getComponentType());
        boolean persistedTiny = persistent.getModelReference().getScale() <= EXPEDITION_SCALE * 2f;
        boolean drawnTiny = drawn != null && drawn.getModel() != null
                && drawn.getModel().getScale() <= EXPEDITION_SCALE * 2f;
        if (!persistedTiny && !drawnTiny) return;
        if (!EXPEDITION_SCALE_REPAIRS.add(npc.entityId)) return;

        String modelId = persistent.getModelReference().getModelAssetId();
        Map<String, String> attachments = persistent.getModelReference().getRandomAttachmentIds();
        WorldUtil.execute(() -> {
            try {
                SimNPCFactory.applyModel(store, ref, modelId, NORMAL_NPC_SCALE, attachments);
                SimTaleMarkerProvider.requestRefresh();
                HytaleLogger.forEnclosingClass().atWarning().log("SimTale: restored stranded expedition model for "
                        + npc.name + " (" + npc.entityId + ").");
            } finally {
                EXPEDITION_SCALE_REPAIRS.remove(npc.entityId);
            }
        });
    }

    /**
     * Mood payoff for finishing a task. An NPC whose hobby lines up with its profession
     * genuinely enjoys the work and gets a little {@code fun} out of it; one whose hobby has
     * nothing to do with the job just gets it over with.
     * <p>
     * This is the only place where the two systems meet — before it, an NPC could spend its
     * whole life farming while its rolled hobby said it would rather be fishing, and nothing
     * in the simulation noticed.
     */
    private static void applyWorkSatisfaction(SimNPCComponent npc, long tick) {
        /* wiki/dev/status.md, "Reputacao por profissao": every one of this method's 5 call sites
        is a finished unit of work (harvest, planting, catch, chop, hunter/miner expedition),
        so this one line is the whole counter -- no per-profession duplication needed.
        */
        npc.jobsCompleted++;

        // Work naturally drops fun, unless it's a good mood/traits combo
        if (npc.activeEmotion == Mood.HAPPY) {
            NeedsHelper.setNeed(null, npc.entityRef, NeedsHelper.FUN_ID, Math.min(100f, NeedsHelper.getNeed(null, npc.entityRef, NeedsHelper.FUN_ID) + 6f));
        } else {
            NeedsHelper.setNeed(null, npc.entityRef, NeedsHelper.FUN_ID, Math.max(0f, NeedsHelper.getNeed(null, npc.entityRef, NeedsHelper.FUN_ID) - 1.5f));
        }
    }

    public static void handleWorkLogic(
            Ref<EntityStore> ref,
            SimNPCComponent npc,
            RoutineAIComponent ai,
            TransformComponent transform,
            World world,
            Store<EntityStore> store,
            CommandBuffer<EntityStore> commandBuffer
    ) {
        /* Too young for this particular job — see WorkEligibility. Checked before the state
        machine rather than inside it so a child never enters a work state at all, instead of
        entering one and being pulled out mid-way with a claimed post or a shrunken model.
        */
        if (!WorkEligibility.canWork(npc)) return;

        restoreStrandedExpeditionModel(ref, npc, ai, store);

        /* Evaluate Transition to Work/Deposit from IDLE
        reservedForSocialUuid: same reasoning as RoutineSleepHelpers.handleIdle -- this is a
        second, independent path into a new task from IDLE, and needs the same guard so a
        reserved NPC does not get pulled into a work errand before her suitor arrives.
        */
        if (ai.currentTask == TaskType.IDLE && !NPCSocialHelper.isReservedAndActive(ai, world.getTick())
                && (npc.profession == Profession.FARMER || npc.profession == Profession.HUNTER
                || npc.profession == Profession.FISHERMAN || npc.profession == Profession.LUMBERJACK
                || npc.profession == Profession.MINER)) {
            ItemContainer inventory = getInventory(store, ref);
            boolean hasItemsToDeposit = hasAnyDepositableItem(inventory);

            if (hasItemsToDeposit) {
                // Find a chest owned by NPC or communal village chest to deposit items
                HouseBlockPos depositChest = VillageStockManager.findDepositChest(npc, world);
                if (depositChest != null) {
                    ai.targetBlockPosition = new Vector3i(depositChest.x, depositChest.y, depositChest.z);
                    ai.currentTask = TaskType.MOVING_TO_DEPOSIT;
                    // Stamp the entry tick; the state had no deadline of its own before.
                    ai.taskStartTime = world.getTick();
                    playWalk(ref, store);
                    return;
                }
            }

            /* Stagger scans (e.g. random chance or time check). Bypassed immediately when a debug
            command just forced this NPC — reset centrally in RoutineAISystem right after this
            call returns, not here, so every caller of the flag gets cleared, not just this one.
            */
            /* Offset by the NPC's id so every worker keeps the same 100-tick cadence but they no
            longer all scan on the same tick (the farmland registry is world-wide). */
            int stagger = npc.entityId != null ? npc.entityId.hashCode() : 0;
            if (Math.floorMod(world.getTick() + stagger, 100) == 0 || ai.forcedByDebug) {
                if (npc.profession == Profession.FARMER) {
                    /* A registered Deco_Scarecrow is what makes a patch of ground "the farm", the
                    same way a bed is what makes a room a house. No scarecrow, no farming.

                    There used to be a fallback that scanned 15 blocks around the NPC herself
                    whenever no post was claimed, so that farming worked without placing one.
                    That fallback was the bug: FarmlandRegistry is global and the boot scan sweeps
                    the loaded world for tilled soil — one real world reported 16.873 entries, all
                    of it terrain the generator made. "Nearby farmland" therefore meant any
                    world-generated soil the NPC happened to wander past, which is exactly what
                    "planting outside the farm" looked like. Children showed it first because
                    they stroll further than an adult with a bed to go home to.
                    */
                    Vector3d npcPos = transform.getPosition();
                    FarmPostRegistry.FarmPost claimedPost = FarmPostRegistry.claimNearest(world, npcPos.x, npcPos.y, npcPos.z, npc.entityId);

                    /* Scoped rather than returned: this runs inside the IDLE branch, and an early
                    return would also skip the MOVING_TO_WORK / PLANTING handling further down
                    for every farmer with no plot — including one already walking to a plot she
                    claimed on an earlier tick.
                    */
                    if (claimedPost != null) {
                    Vector3d scanCenter = new Vector3d(
                                claimedPost.postX() + 0.5, claimedPost.postY(), claimedPost.postZ() + 0.5);
                        double scanRadius = FARM_POST_WORK_RADIUS;

                        // Try to harvest first
                        Vector3i cropPos = scanForCrops(scanCenter, scanRadius, world, npc.entityId);
                        if (cropPos != null) {
                            ai.targetBlockPosition = cropPos;
                            ai.claimedWorkPost = new Vector3i(claimedPost.postX(), claimedPost.postY(), claimedPost.postZ());
                            ai.currentTask = TaskType.MOVING_TO_WORK;
                            ai.taskStartTime = world.getTick();
                            playWalk(ref, store);
                        } else {
                            String seed = findSeedInInventory(inventory);
                            Vector3i farmPos = seed != null ? scanForFarmland(scanCenter, scanRadius, world, npc.entityId) : null;
                            if (farmPos != null) {
                                ai.targetBlockPosition = farmPos;
                                ai.claimedWorkPost = new Vector3i(claimedPost.postX(), claimedPost.postY(), claimedPost.postZ());
                                ai.currentTask = TaskType.MOVING_TO_WORK;
                                ai.taskStartTime = world.getTick();
                                playWalk(ref, store);
                            } else if (seed == null) {
                                /* Out of seeds and nothing to harvest — go restock from a chest she
                                can open, instead of standing at the claimed post doing nothing.
                                */
                                HouseBlockPos seedChest = findSeedChest(npc, world);
                                if (seedChest != null) {
                                    ai.targetBlockPosition = new Vector3i(seedChest.x, seedChest.y, seedChest.z);
                                    /* Release the plot claim — fetching seeds may take a while and
                                    another farmer shouldn't be blocked from using it meanwhile.
                                    */
                                    FarmPostRegistry.release(world, claimedPost.postX(), claimedPost.postY(), claimedPost.postZ(), npc.entityId);
                                    ai.currentTask = TaskType.MOVING_TO_SEEDS;
                                    ai.taskStartTime = world.getTick();
                                    playWalk(ref, store);
                                } else {
                                    FarmPostRegistry.release(world, claimedPost.postX(), claimedPost.postY(), claimedPost.postZ(), npc.entityId);
                                }
                            } else {
                                /* Nothing to do at this plot right now — don't sit on the claim,
                                another farmer (or this one, next cycle) might find work there.
                                */
                                FarmPostRegistry.release(world, claimedPost.postX(), claimedPost.postY(), claimedPost.postZ(), npc.entityId);
                            }
                        }
                    }
                } else if (npc.profession == Profession.HUNTER || npc.profession == Profession.MINER) {
                    startExpedition(ref, ai, npc, world, store, commandBuffer);
                } else if (npc.profession == Profession.FISHERMAN) {
                    /* Water was already resolved once, when the fishing post was placed — no
                    scan needed here, just look the post up. One NPC per post at a time.
                    */
                    Vector3d pos = transform.getPosition();
                    FishingPostRegistry.FishingPost post = FishingPostRegistry.claimNearest(world, pos.x, pos.y, pos.z, npc.entityId);
                    if (post != null) {
                        Vector3i bank = FishingPostRegistry.findBankApproach(world, post, pos);
                        if (bank != null) {
                            ai.targetBlockPosition = bank;
                            ai.claimedWorkPost = new Vector3i(post.postX(), post.postY(), post.postZ());
                            ai.currentTask = TaskType.MOVING_TO_WORK;
                            ai.taskStartTime = world.getTick();
                            playWalk(ref, store);
                        } else {
                            /* No dry bank around the trap: release it so another spot (or a later
                            terrain edit) is not blocked by a worker who could never arrive. */
                            FishingPostRegistry.release(world, post.postX(), post.postY(), post.postZ(), npc.entityId);
                            LOGGER.debug("[SimTale] NPC {} found fishing post ({},{},{}) with no standable bank nearby",
                                    npc.name, post.postX(), post.postY(), post.postZ());
                        }
                    }
                } else if (npc.profession == Profession.LUMBERJACK) {
                    /* Same trade as fishing: the tree was already found when the lumbermill was
                    placed, so this is a lookup, not a scan.
                    */
                    Vector3d pos = transform.getPosition();
                    LumberPostRegistry.LumberPost post = LumberPostRegistry.claimNearest(world, pos.x, pos.y, pos.z, npc.entityId);
                    if (post != null) {
                        ai.targetBlockPosition = new Vector3i(post.treeX(), post.treeY(), post.treeZ());
                        ai.claimedWorkPost = new Vector3i(post.postX(), post.postY(), post.postZ());
                        ai.currentTask = TaskType.MOVING_TO_WORK;
                        ai.taskStartTime = world.getTick();
                        playWalk(ref, store);
                    }
                }
            }
        }

        // MOVING_TO_WORK
        if (ai.currentTask == TaskType.MOVING_TO_WORK) {
            if (world.getTick() - ai.taskStartTime > MOVE_TIMEOUT_TICKS) {
                LOGGER.debug("[SimTale] NPC {} desistiu de chegar ao alvo de trabalho", npc.name);
                abandonTask(ref, ai, npc);
                return;
            }
            Vector3d npcPos = transform.getPosition();
            if (npc.profession == Profession.FARMER) {
                if (ai.targetBlockPosition == null) {
                    /* Previously silent — an NPC could drop from MOVING_TO_WORK straight to IDLE
                    (and from there get picked up by the 2% WANDERING roll seconds later) with
                    no trace in the log of why the target it had just been given vanished.
                    */
                    LOGGER.debug("[SimTale] Farmer NPC {} lost its work target mid-walk (targetBlockPosition null), tick={}", npc.name, world.getTick());
                    ai.currentTask = TaskType.IDLE;
                    return;
                }
                if (isNearWorkTarget(world, npcPos, ai.targetBlockPosition)) {
                    NPCMovementHelper.clearMoveTarget(ref, ai);
                    /* Determine if harvesting or planting. Ripeness (not mere crop presence)
                    decides FARMING — otherwise a target reached while its crop was still
                    growing (e.g. re-checked after someone else got there first) got harvested
                    immediately regardless of stage.
                    */
                    BlockType blockType = NPCMovementHelper.getBlockTypeSafe(world, ai.targetBlockPosition.x, ai.targetBlockPosition.y, ai.targetBlockPosition.z);
                    String blockId = blockType != null ? blockType.getId() : null;
                    boolean isEmpty = blockId == null || blockId.equalsIgnoreCase(EMPTY_BLOCK);
                    if (CropRegistry.isReadyToHarvest(blockId)) {
                        ai.currentTask = TaskType.FARMING;
                        ai.taskStartTime = world.getTick();
                        LOGGER.debug("[SimTale] Farmer NPC {} arrived at target {} (blockId='{}') -> entering FARMING", npc.name, ai.targetBlockPosition, blockId);
                    } else if (isEmpty) {
                        ai.currentTask = TaskType.PLANTING;
                        ai.taskStartTime = world.getTick();
                        LOGGER.debug("[SimTale] Farmer NPC {} arrived at target {} (blockId='{}') -> entering PLANTING", npc.name, ai.targetBlockPosition, blockId);
                    } else {
                        // Occupied by a still-growing crop — nothing to do here yet.
                        LOGGER.debug("[SimTale] Farmer NPC {} arrived at target {} (blockId='{}') but it's neither ripe nor empty — looking for other work", npc.name, ai.targetBlockPosition, blockId);
                        continueOrFinishFarmWork(ai, npc, world, ref, store);
                    }
                } else {
                    NPCMovementHelper.moveTo(ref, ai, world, new Vector3d(ai.targetBlockPosition.x + 0.5, ai.targetBlockPosition.y, ai.targetBlockPosition.z + 0.5));
                }
            } else if (npc.profession == Profession.FISHERMAN) {
                if (ai.targetBlockPosition == null) {
                    abandonTask(ref, ai, npc);
                    return;
                }
                // The claim stores a dry bank tile; the trap itself stays in claimedWorkPost.
                if (isNearWorkTarget(world, npcPos, ai.targetBlockPosition)) {
                    NPCMovementHelper.clearMoveTarget(ref, ai);
                    ai.currentTask = TaskType.FISHING;
                    ai.taskStartTime = world.getTick();
                } else {
                    NPCMovementHelper.moveTo(ref, ai, world, new Vector3d(ai.targetBlockPosition.x + 0.5, ai.targetBlockPosition.y, ai.targetBlockPosition.z + 0.5));
                }
            } else if (npc.profession == Profession.LUMBERJACK) {
                if (ai.targetBlockPosition == null) {
                    abandonTask(ref, ai, npc);
                    return;
                }
                if (isNearWorkTarget(world, npcPos, ai.targetBlockPosition)) {
                    NPCMovementHelper.clearMoveTarget(ref, ai);
                    ai.currentTask = TaskType.CHOPPING;
                    ai.taskStartTime = world.getTick();
                } else {
                    NPCMovementHelper.moveTo(ref, ai, world, new Vector3d(ai.targetBlockPosition.x + 0.5, ai.targetBlockPosition.y, ai.targetBlockPosition.z + 0.5));
                }
            }
        }

        // FARMING State
        if (ai.currentTask == TaskType.FARMING) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (world.getTick() - ai.taskStartTime == 1) {
                playFarmTill(ref, store);
            }

            if (world.getTick() - ai.taskStartTime >= GATHER_WORK_DURATION_TICKS) {
                Vector3i cropPos = ai.targetBlockPosition;
                BlockType blockType = NPCMovementHelper.getBlockTypeSafe(world, cropPos.x, cropPos.y, cropPos.z);
                if (blockType != null && CropRegistry.isReadyToHarvest(blockType.getId())) {
                    String cropId = blockType.getId();
                    // Replace with empty
                    NPCMovementHelper.setBlockSafe(world, cropPos.x, cropPos.y, cropPos.z, EMPTY_BLOCK);
                    CropRegistry.removeAt(cropPos.x, cropPos.y, cropPos.z);

                    // Map to food item & seed item
                    String meatOrVeg = lookup(CROP_TO_FOOD, cropId, "Plant_Crop_Carrot_Item");
                    String seedItem = lookup(CROP_TO_SEED, cropId, "Plant_Seeds_Carrot");
                    ItemContainer inv = getInventory(store, ref);
                    if (inv != null) {
                        /* Checked, not blind-added: an add into a full inventory silently drops
                        the item while this log line still claimed success every time.
                        */
                        ItemStack produce = new ItemStack(meatOrVeg, 1);
                        if (inv.canAddItemStack(produce)) {
                            inv.addItemStack(produce);
                        } else {
                            LOGGER.debug("[SimTale] Farmer NPC {} harvested {} but inventory is full — lost", npc.name, meatOrVeg);
                        }

                        // 100% chance to drop 1-2 seeds
                        int seedAmount = 1 + (int)(Math.random() * 2);
                        ItemStack seeds = new ItemStack(seedItem, seedAmount);
                        if (inv.canAddItemStack(seeds)) {
                            inv.addItemStack(seeds);
                        } else {
                            LOGGER.debug("[SimTale] Farmer NPC {} harvested {} seeds but inventory is full — lost", npc.name, seedAmount);
                        }

                        LOGGER.debug("[SimTale] Farmer NPC {} harvested crop {} (gained {} seeds)", npc.name, cropId, seedAmount);
                    }
                }
                applyWorkSatisfaction(npc, world.getTick());
                continueOrFinishFarmWork(ai, npc, world, ref, store);
            }
        }

        // PLANTING State
        if (ai.currentTask == TaskType.PLANTING) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (world.getTick() - ai.taskStartTime == 1) {
                playFarmTill(ref, store);
            }

            if (world.getTick() - ai.taskStartTime >= GATHER_WORK_DURATION_TICKS) {
                Vector3i plantPos = ai.targetBlockPosition;
                ItemContainer inv = getInventory(store, ref);
                if (inv != null) {
                    String seed = findSeedInInventory(inv);
                    if (seed != null) {
                        short slot = findSeedSlot(inv, seed);
                        if (slot != -1) {
                            inv.removeItemStackFromSlot(slot, 1);
                            String cropBlock = getCropBlockFromSeed(seed);
                            NPCMovementHelper.setBlockSafe(world, plantPos.x, plantPos.y, plantPos.z, cropBlock);
                            /* world.setBlock is a raw storage write with no event dispatch —
                            unlike a hand-placed crop (registered by BedPlaceBlockEventSystem
                            reacting to the engine's PlaceBlockEvent), this block is invisible
                            to CropRegistry unless registered here explicitly. Without this,
                            the plot was farmland (empty tile) right up until the NPC's own
                            planting made it neither farmland nor a trackable crop — permanently
                            dead after the first auto-replant.
                            */
                            CropRegistry.add(plantPos.x, plantPos.y, plantPos.z);
                            LOGGER.debug("[SimTale] Farmer NPC {} planted {} at {}", npc.name, cropBlock, plantPos);
                        } else {
                            LOGGER.debug("[SimTale] Farmer NPC {} PLANTING failed at {}: findSeedInInventory returned '{}' but findSeedSlot could not locate it", npc.name, plantPos, seed);
                        }
                    } else {
                        LOGGER.debug("[SimTale] Farmer NPC {} PLANTING failed at {}: no seed found in inventory", npc.name, plantPos);
                    }
                } else {
                    LOGGER.debug("[SimTale] Farmer NPC {} PLANTING failed at {}: getInventory returned null", npc.name, plantPos);
                }
                applyWorkSatisfaction(npc, world.getTick());
                continueOrFinishFarmWork(ai, npc, world, ref, store);
            }
        }


        // FISHING State
        if (ai.currentTask == TaskType.FISHING) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (ai.claimedWorkPost != null) {
                BlockType trap = NPCMovementHelper.getBlockTypeSafe(world, ai.claimedWorkPost);
                if (trap == null || !FishingPostRegistry.isFishingPostId(trap.getId())) {
                    releaseWorkPost(ai, npc);
                    ai.targetBlockPosition = null;
                    ai.currentTask = TaskType.IDLE;
                    playIdleAnim(ref, store);
                    return;
                }
            }
            if (world.getTick() - ai.taskStartTime == 1) {
                playFish(ref, store);
            }

            if (world.getTick() - ai.taskStartTime >= GATHER_WORK_DURATION_TICKS) {
                boolean harvestedTrap = false;
                if (ai.claimedWorkPost != null
                        && FishingPostRegistry.isReadyToHarvest(world, ai.claimedWorkPost.x,
                                ai.claimedWorkPost.y, ai.claimedWorkPost.z)) {
                    try {
                        /* Use Hytale's own harvest path: it gives the trap's native fish/junk
                        drops directly to the NPC and restarts its growth cycle. */
                        harvestedTrap = FarmingUtil.harvest(world.getChunkStore().getStore(), store, ref, ai.claimedWorkPost);
                    } catch (RuntimeException exception) {
                        LOGGER.debug("[SimTale] Fishing trap harvest failed for NPC {} at {}: {}",
                                npc.name, ai.claimedWorkPost, exception.toString());
                    }
                }
                if (harvestedTrap) {
                    LOGGER.debug("[SimTale] Fisherman NPC {} harvested fishing trap at {}", npc.name, ai.claimedWorkPost);
                } else {
                    String fishId = rollFish();
                    ItemContainer inv = getInventory(store, ref);
                    if (inv != null) {
                        ItemStack fish = new ItemStack(fishId, 1);
                        if (inv.canAddItemStack(fish)) {
                            inv.addItemStack(fish);
                            LOGGER.debug("[SimTale] Fisherman NPC {} caught {}", npc.name, fishId);
                        } else {
                            LOGGER.debug("[SimTale] Fisherman NPC {} caught {} but inventory is full — lost", npc.name, fishId);
                        }
                    }
                }
                applyWorkSatisfaction(npc, world.getTick());
                releaseWorkPost(ai, npc);
                ai.targetBlockPosition = null;
                ai.currentTask = TaskType.IDLE;
                playIdleAnim(ref, store);
            }
        }

        // CHOPPING State
        if (ai.currentTask == TaskType.CHOPPING) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (world.getTick() - ai.taskStartTime == 1) {
                playChop(ref, store);
            }

            if (world.getTick() - ai.taskStartTime >= GATHER_WORK_DURATION_TICKS) {
                Vector3i treePos = ai.targetBlockPosition;
                BlockType blockType = NPCMovementHelper.getBlockTypeSafe(world, treePos.x, treePos.y, treePos.z);
                if (LumberPostRegistry.isTreeTrunk(blockType)) {
                    /* The trunk block id doubles as the item id — no CROP_TO_FOOD-style lookup
                    table exists per species, and none is needed.
                    */
                    String logId = blockType.getId();
                    NPCMovementHelper.setBlockSafe(world, treePos.x, treePos.y, treePos.z, EMPTY_BLOCK);
                    /* The post this NPC used pointed at exactly this trunk; it's gone now, so the
                    post moves on to the nearest trunk left in range (removed only if none is).
                    */
                    LumberPostRegistry.retargetFromTree(world, treePos.x, treePos.y, treePos.z);

                    ItemContainer inv = getInventory(store, ref);
                    if (inv != null) {
                        ItemStack log = new ItemStack(logId, 1);
                        if (inv.canAddItemStack(log)) {
                            inv.addItemStack(log);
                            LOGGER.debug("[SimTale] Lumberjack NPC {} chopped {}", npc.name, logId);
                        } else {
                            LOGGER.debug("[SimTale] Lumberjack NPC {} chopped {} but inventory is full — lost", npc.name, logId);
                        }
                    }
                } else {
                    /* Someone else got here first (player, or another lumberjack before the
                    registry caught up) — nothing to chop, just stop cleanly.
                    */
                    LOGGER.debug("[SimTale] Lumberjack NPC {} arrived at ({},{},{}) but it wasn't a tree anymore", npc.name, treePos.x, treePos.y, treePos.z);
                }
                applyWorkSatisfaction(npc, world.getTick());
                releaseWorkPost(ai, npc);
                ai.currentTask = TaskType.IDLE;
                playIdleAnim(ref, store);
            }
        }

        // EXPEDITION State — Hunter/Miner, see startExpedition() for why there's no travel here.
        if (ai.currentTask == TaskType.EXPEDITION) {
            if (world.getTick() - ai.taskStartTime >= EXPEDITION_DURATION_TICKS) {
                PersistentModel pm = store.getComponent(ref, PersistentModel.getComponentType());
                if (pm != null) {
                    ModelReference oldRef = pm.getModelReference();
                    WorldUtil.execute(() -> SimNPCFactory.applyModel(
                            store, ref, oldRef.getModelAssetId(), NORMAL_NPC_SCALE, oldRef.getRandomAttachmentIds()));
                }

                String rewardId = npc.profession == Profession.MINER ? rollOre() : rollHunt();
                ItemContainer inv = getInventory(store, ref);
                if (inv != null) {
                    ItemStack reward = new ItemStack(rewardId, 1);
                    if (inv.canAddItemStack(reward)) {
                        inv.addItemStack(reward);
                        LOGGER.debug("[SimTale] NPC {} returned from expedition with {}", npc.name, rewardId);
                    } else {
                        LOGGER.debug("[SimTale] NPC {} returned from expedition with {} but inventory is full — lost", npc.name, rewardId);
                    }
                    HytaleLogger.forEnclosingClass().atInfo().log("SimTale: " + npc.name
                            + " returned from an expedition with " + rewardId + ".");
                }
                applyWorkSatisfaction(npc, world.getTick());
                ai.currentTask = TaskType.IDLE;
                playIdleAnim(ref, store);
                // The NPC's scale has been queued back to normal; capture a fresh marker after
                // the transition so the expedition presence disappears/returns with the entity.
                SimTaleMarkerProvider.requestRefresh();
            }
        }

        // MOVING_TO_DEPOSIT
        if (ai.currentTask == TaskType.MOVING_TO_DEPOSIT) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (world.getTick() - ai.taskStartTime > MOVE_TIMEOUT_TICKS) {
                LOGGER.debug("[SimTale] NPC {} desistiu de chegar ao bau de deposito", npc.name);
                abandonTask(ref, ai, npc);
                return;
            }
            Vector3d npcPos = transform.getPosition();
            Vector3i chestPos = FurnitureAnchorHelper.anchorOf(world, ai.targetBlockPosition);
            Vector3i approach = NPCMovementHelper.getContainerApproachPosition(world, chestPos, transform);
            if (approach == null) {
                LOGGER.debug("[SimTale] NPC {} não encontrou posição acessível para depositar no baú {}",
                        npc.name, chestPos);
                abandonTask(ref, ai, npc);
                return;
            }
            double dx = approach.x + 0.5 - npcPos.x;
            double dy = approach.y + 0.5 - npcPos.y;
            double dz = approach.z + 0.5 - npcPos.z;
            if (dx * dx + dz * dz < WORK_REACH_DISTANCE_SQ
                    && Math.abs(dy) <= 2.0
                    && NPCMovementHelper.hasClearPath(world, npcPos, approach)) {
                NPCMovementHelper.clearMoveTarget(ref, ai);

                // Deposit items to chest
                ItemContainerBlock cb = BlockModule.getComponent(ItemContainerBlock.getComponentType(), world, chestPos.x, chestPos.y, chestPos.z);
                if (cb != null) {
                    ItemContainer chestInv = cb.getItemContainer();
                    ItemContainer npcInv = getInventory(store, ref);
                    if (npcInv != null) {
                        int moved = 0;
                        for (short slot = 0; slot < npcInv.getCapacity(); slot++) {
                            ItemStack item = npcInv.getItemStack(slot);
                            if (item == null || item.isEmpty()) continue;
                            // Seeds are supplies she's keeping for herself, not loot.
                            if (isSeed(item.getItemId())) continue;

                            /* Copy first and check the chest has room, then clear the NPC slot.
                            The old order removed the item from the NPC and handed the
                            now-emptied reference to the chest, destroying the loot whenever
                            the chest was full.
                            */
                            ItemStack toDeposit = new ItemStack(item.getItemId(), item.getQuantity());
                            if (!chestInv.canAddItemStack(toDeposit)) continue;

                            chestInv.addItemStack(toDeposit);
                            npcInv.removeItemStackFromSlot(slot, item.getQuantity());
                            moved++;
                        }
        LOGGER.debug("[SimTale] NPC {} deposited {} stack(s) into chest at {}", npc.name, moved, chestPos);
                    }
                }
                ai.currentTask = TaskType.IDLE;
            } else {
                NPCMovementHelper.moveTo(ref, ai, world,
                        new Vector3d(approach.x + 0.5, approach.y, approach.z + 0.5));
            }
        }

        // MOVING_TO_SEEDS
        if (ai.currentTask == TaskType.MOVING_TO_SEEDS) {
            if (ai.targetBlockPosition == null) { ai.currentTask = TaskType.IDLE; return; }
            if (world.getTick() - ai.taskStartTime > MOVE_TIMEOUT_TICKS) {
                LOGGER.debug("[SimTale] NPC {} desistiu de chegar ao bau de sementes", npc.name);
                abandonTask(ref, ai, npc);
                return;
            }
            Vector3d npcPos = transform.getPosition();
            Vector3i chestPos = FurnitureAnchorHelper.anchorOf(world, ai.targetBlockPosition);
            Vector3i approach = NPCMovementHelper.getContainerApproachPosition(world, chestPos, transform);
            if (approach == null) {
                LOGGER.debug("[SimTale] NPC {} não encontrou posição acessível para buscar sementes no baú {}",
                        npc.name, chestPos);
                abandonTask(ref, ai, npc);
                return;
            }
            double dx = approach.x + 0.5 - npcPos.x;
            double dy = approach.y + 0.5 - npcPos.y;
            double dz = approach.z + 0.5 - npcPos.z;
            if (dx * dx + dz * dz < WORK_REACH_DISTANCE_SQ
                    && Math.abs(dy) <= 2.0
                    && NPCMovementHelper.hasClearPath(world, npcPos, approach)) {
                NPCMovementHelper.clearMoveTarget(ref, ai);

                ItemContainerBlock cb = BlockModule.getComponent(ItemContainerBlock.getComponentType(), world, chestPos.x, chestPos.y, chestPos.z);
                if (cb != null) {
                    ItemContainer chestInv = cb.getItemContainer();
                    ItemContainer npcInv = getInventory(store, ref);
                    if (npcInv != null) {
                        /* Re-check on arrival: another farmer may have emptied the chest during
                        the walk over.
                        */
                        String seedId = findSeedInInventory(chestInv);
                        if (seedId != null) {
                            short slot = findSeedSlot(chestInv, seedId);
                            if (slot != -1) {
                                ItemStack chestStack = chestInv.getItemStack(slot);
                                assert chestStack != null;
                                int take = Math.min(chestStack.getQuantity(), 10);
                                ItemStack toTake = new ItemStack(seedId, take);
                                if (npcInv.canAddItemStack(toTake)) {
                                    chestInv.removeItemStackFromSlot(slot, take);
                                    npcInv.addItemStack(toTake);
                                    LOGGER.debug("[SimTale] NPC {} took {}x{} from seed chest at {}", npc.name, take, seedId, chestPos);
                                }
                            }
                        }
                    }
                }
                ai.currentTask = TaskType.IDLE;
            } else {
                NPCMovementHelper.moveTo(ref, ai, world,
                        new Vector3d(approach.x + 0.5, approach.y, approach.z + 0.5));
            }
        }
    }

    /** Called after a Farmer finishes one tile (harvest or plant). Looks for more work within
     *  {@link #FARM_POST_WORK_RADIUS} of the claimed scarecrow post — harvest before replanting,
     *  same as a real farmer would — before giving up and going IDLE. Without this she did
     *  exactly one tile per visit to the plot and wandered off, leaving the rest of the patch
     *  untouched even when it was still full of ready crops. */
    private static void continueOrFinishFarmWork(RoutineAIComponent ai, SimNPCComponent npc, World world, Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ai.claimedWorkPost != null) {
            Vector3d postCenter = new Vector3d(ai.claimedWorkPost.x + 0.5, ai.claimedWorkPost.y, ai.claimedWorkPost.z + 0.5);

            Vector3i cropPos = scanForCrops(postCenter, FARM_POST_WORK_RADIUS, world, npc.entityId);
            if (cropPos != null) {
                ai.targetBlockPosition = cropPos;
                ai.currentTask = TaskType.MOVING_TO_WORK;
                ai.taskStartTime = world.getTick();
                playWalk(ref, store);
                return;
            }

            String seed = findSeedInInventory(getInventory(store, ref));
            if (seed != null) {
                Vector3i farmPos = scanForFarmland(postCenter, FARM_POST_WORK_RADIUS, world, npc.entityId);
                if (farmPos != null) {
                    ai.targetBlockPosition = farmPos;
                    ai.currentTask = TaskType.MOVING_TO_WORK;
                    ai.taskStartTime = world.getTick();
                    playWalk(ref, store);
                    return;
                }
            }

            // Patch is clear (or she's out of seeds) — free the claim for the next visit/farmer.
            FarmPostRegistry.release(WorldUtil.fromEntityRef(npc.entityRef), ai.claimedWorkPost.x,
                    ai.claimedWorkPost.y, ai.claimedWorkPost.z, npc.entityId);
            ai.claimedWorkPost = null;
        }
        ai.currentTask = TaskType.IDLE;
        playIdleAnim(ref, store);
    }

    /** Drops the current movement goal and returns the NPC to IDLE. */
    private static void abandonTask(Ref<EntityStore> ref, RoutineAIComponent ai, SimNPCComponent npc) {
        NPCMovementHelper.clearMoveTarget(ref, ai);
        ai.targetBlockPosition = null;
        ai.workTargetEntityId = null;
        releaseWorkPost(ai, npc);
        ai.currentTask = TaskType.IDLE;
    }

    /** Releases whatever work post this NPC is holding, if any — called on both give-up and
     *  successful completion so a claimed post never outlives the task that claimed it. Also
     *  called from {@code RoutineAISystem} the moment an NPC enters the death flow, so a killed
     *  fisherman doesn't leave its post permanently reserved. */
    public static void releaseWorkPost(RoutineAIComponent ai, SimNPCComponent npc) {
        if (ai.claimedWorkPost == null) return;
        if (npc != null && npc.entityId != null) {
            /* claimedWorkPost doesn't record which registry it came from, and release() on the
            wrong one is a harmless no-op (it only removes an entry that matches both the exact
            position and this NPC's id) — simpler than threading the profession through here.
            */
            FishingPostRegistry.release(WorldUtil.fromEntityRef(npc.entityRef), ai.claimedWorkPost.x,
                    ai.claimedWorkPost.y, ai.claimedWorkPost.z, npc.entityId);
            LumberPostRegistry.release(WorldUtil.fromEntityRef(npc.entityRef), ai.claimedWorkPost.x,
                    ai.claimedWorkPost.y, ai.claimedWorkPost.z, npc.entityId);
            FarmPostRegistry.release(WorldUtil.fromEntityRef(npc.entityRef), ai.claimedWorkPost.x,
                    ai.claimedWorkPost.y, ai.claimedWorkPost.z, npc.entityId);
        }
        ai.claimedWorkPost = null;
    }

    // ── Animation shortcuts ──────────────────────────────────────────────────

    private static void playWalk(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_WALK, "Walk", store);
    }

    private static void playSmith(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_SMITH, "Smith", store);
    }

    private static void playFarmTill(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_TILL, "Till", store);
    }

    private static void playChop(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_CHOP, "Chop", store);
    }

    private static void playFish(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_LOOK_AROUND, "Fish", store);
    }

    private static void playIdleAnim(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCMovementHelper.playAnim(ref, ANIM_IDLE, "Idle", store);
    }

    // ── Inventory / proximity helpers ────────────────────────────────────────

    /** NPCs spawned by the engine's own NPCPlugin get a Storage component backed by
     *  EmptyItemContainer (capacity 0) — fine for vanilla mobs, useless for a profession that
     *  needs to carry seeds/tools/harvest. SimNPCFactory now allocates real capacity for NPCs
     *  created from here on, but existing NPCs (persisted entities from before that fix, or ones
     *  created some other way) keep whatever Storage they were spawned with. Self-heal it here
     *  the same way BedWorldBootstrap self-heals the work-post registries. */
    public static ItemContainer getInventory(Store<EntityStore> store, Ref<EntityStore> ref) {
        InventoryComponent.Storage storage = store.getComponent(ref, InventoryComponent.Storage.getComponentType());
        if (storage == null) return null;
        ItemContainer inv = storage.getInventory();
        if (inv != null && inv.getCapacity() <= 0) {
            InventoryComponent.Storage fixed = new InventoryComponent.Storage((short) 20);
            WorldUtil.execute(() -> store.replaceComponent(ref, InventoryComponent.Storage.getComponentType(), fixed));
            LOGGER.debug("[SimTale] Healed zero-capacity inventory for entity {}", ref);
            return fixed.getInventory();
        }
        return inv;
    }

    private static boolean hasAnyItem(ItemContainer container) {
        if (container == null) return false;
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack item = container.getItemStack(slot);
            if (item != null && !item.isEmpty()) return true;
        }
        return false;
    }

    /**
     * Whether an item is planting stock rather than harvest.
     *
     * <p>The rule was written out three separate times as
     * {@code getItemId().toLowerCase(Locale.ROOT).contains("plant_seeds_")}. Three copies of a
     * classification is how the id checks drifted apart everywhere else in this project, and this
     * one is load-bearing: get it wrong in one place and the Farmer deposits the seeds she was
     * about to plant.
     */
    private static boolean isSeed(String itemId) {
        return AssetIds.containsAny(itemId, "plant_seeds");
    }

    /** Same as {@link #hasAnyItem}, but ignores seeds — those are supplies a Farmer is holding
     *  on to for her own work, not loot to hand off. Without this, the very seeds just given by
     *  {@code forceplant} or fetched via {@code MOVING_TO_SEEDS} get immediately deposited back
     *  into the chest the moment she's IDLE again, before she ever gets to plant them. */
    private static boolean hasAnyDepositableItem(ItemContainer container) {
        if (container == null) return false;
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack item = container.getItemStack(slot);
            if (item != null && !item.isEmpty() && !isSeed(item.getItemId())) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     */
    private static boolean isNear(Vector3d pos, double targetX, double targetZ) {
        double dx = targetX - pos.x;
        double dz = targetZ - pos.z;
        return dx * dx + dz * dz < NPCWorkHelper.WORK_REACH_DISTANCE_SQ;
    }

    /** Work arrival also needs line of sight to the approach tile, so a wall between the
     * NPC and the block cannot let her gather/plant through it. */
    private static boolean isNearWorkTarget(World world, Vector3d pos, Vector3i target) {
        double dx = target.x + 0.5 - pos.x;
        double dz = target.z + 0.5 - pos.z;
        double dy = target.y - pos.y;
        if (dx * dx + dz * dz >= WORK_REACH_DISTANCE_SQ || Math.abs(dy) > 2.0) return false;
        return NPCMovementHelper.hasClearPath(world, pos, target);
    }

    // ── Crop / seed / animal keyword lookups ─────────────────────────────────

    private static Map<String, String> orderedMap(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    /** Returns the value of the first entry whose key is contained in {@code id} (case-insensitive), or {@code fallback}. */
    private static String lookup(Map<String, String> table, String id, String fallback) {
        String lower = id.toLowerCase();
        for (Map.Entry<String, String> entry : table.entrySet()) {
            if (lower.contains(entry.getKey())) return entry.getValue();
        }
        return fallback;
    }

    // ── Scanning helpers ──────────────────────────────────────────────────────

    private static HouseBlockPos findHomeChest(SimNPCComponent npc) {
        synchronized (ChestRegistry.CHESTS) {
            for (HouseBlockPos cp : ChestRegistry.CHESTS) {
                if (HouseManager.canOpenChest(npc.entityId, cp)) {
                    return cp;
                }
            }
        }
        return null;
    }

    /** Same idea as {@link #findHomeChest}, but only returns a chest she can open that actually
     *  has seeds in it right now — so a Farmer with an empty pouch can go restock instead of
     *  standing around forever waiting for the player to hand-feed her. */
    private static HouseBlockPos findSeedChest(SimNPCComponent npc, World world) {
        for (HouseBlockPos cp : ChestRegistry.registeredChests(world)) {
                if (!HouseManager.canOpenChest(world, npc.entityId, cp)) continue;
                ItemContainerBlock cb = BlockModule.getComponent(ItemContainerBlock.getComponentType(), world, cp.x, cp.y, cp.z);
                if (cb == null) continue;
                ItemContainer chestInv = cb.getItemContainer();
                if (findSeedInInventory(chestInv) != null) {
                    return cp;
                }
            }
        return null;
    }

    /** Radius, in blocks, a Farmer works within once a Deco_Scarecrow plot is claimed — she
     *  should clear and replant the whole patch around the post, not just the single nearest
     *  tile, before wandering off. */
    private static final double FARM_POST_WORK_RADIUS = 6.0;

    /** Only matches crops the live world reports as fully grown ({@link CropRegistry#isReadyToHarvest})
     *  — a registry entry alone just means "a crop is planted here", not "ready to pick". Without
     *  this check she'd target (and immediately harvest) her own just-planted seedling. */
    private static Vector3i scanForCrops(Vector3d center, double radius, World world, UUID selfId) {
        Vector3i closest = null;
        double minDistSq = radius * radius;
        synchronized (CropRegistry.CROPS) {
            for (HouseBlockPos cp : CropRegistry.CROPS) {
                /* Distance first: the registry is world-wide, and the block lookup and the claim
                check (a loop over every NPC) are the expensive part. */
                double dx = cp.x - center.x;
                double dy = cp.y - center.y;
                double dz = cp.z - center.z;
                double distSq = dx*dx + dy*dy + dz*dz;
                if (distSq >= minDistSq) continue;
                BlockType type = NPCMovementHelper.getBlockTypeSafe(world, cp.x, cp.y, cp.z);
                if (type == null || !CropRegistry.isReadyToHarvest(type.getId())) continue;
                Vector3i candidate = new Vector3i(cp.x, cp.y, cp.z);
                if (isTileClaimedByAnotherNpc(candidate, selfId)) continue;
                minDistSq = distSq;
                closest = candidate;
            }
        }
        return closest;
    }

    public static Vector3i scanForFarmland(Vector3d center, World world) {
        return scanForFarmland(center, 15.0, world);
    }

    /** Debug/command-console entry point only (see SimTaleCommand) -- no caller identity to
     *  check claims against, so it skips the per-tile claim check entirely. The real per-tick
     *  scans go through the 4-arg overload below. */
    public static Vector3i scanForFarmland(Vector3d center, double radius, World world) {
        return scanForFarmland(center, radius, world, null);
    }

    /**
     * Same scan as above, but also skips a tile another active NPC already has as its
     * {@code targetBlockPosition} while walking to work ({@code selfId} excludes the caller
     * itself). {@link FarmPostRegistry} only ever reserved the scarecrow post, never the
     * individual crop/farmland tile inside its work radius -- two farmers whose posts were
     * close enough for their radii to overlap could both scan, both land on the same nearest
     * tile, and both walk to it: that's the "NPCs stuck inside each other" report. selfId ==
     * null (the debug-command overload above) skips the check entirely.
     */
    public static Vector3i scanForFarmland(Vector3d center, double radius, World world, UUID selfId) {
        Vector3i closest = null;
        double minDistSq = radius * radius;

        synchronized (FarmlandRegistry.FARMLAND) {
            for (HouseBlockPos fp : FarmlandRegistry.FARMLAND) {
                /* Distance first, as in scanForCrops: the join sweep registers every grass/dirt
                block nearby (vanilla planting accepts them), so this set holds thousands of tiles
                and only the few inside the radius deserve a block lookup and a claim check. */
                double dx = fp.x + 0.5 - center.x;
                double dy = fp.y + 1.5 - center.y;
                double dz = fp.z + 0.5 - center.z;
                double distSq = dx*dx + dy*dy + dz*dz;
                if (distSq >= minDistSq) continue;
                // Check if block above is empty (so we can plant something)
                BlockType above = NPCMovementHelper.getBlockTypeSafe(world, fp.x, fp.y + 1, fp.z);
                if (above == null || above.getId() == null || above.getId().equalsIgnoreCase(EMPTY_BLOCK)) {
                    Vector3i candidate = new Vector3i(fp.x, fp.y + 1, fp.z);
                    if (selfId != null && isTileClaimedByAnotherNpc(candidate, selfId)) continue;
                    minDistSq = distSq;
                    closest = candidate;
                }
            }
        }
        return closest;
    }

    /**
     * True when another active NPC already has this exact tile as the destination it is
     * walking to (or working). Mirrors the claim pattern beds/posts/chests use, at the one
     * granularity {@link FarmPostRegistry} does not cover: the individual tile inside a
     * claimed post's work radius.
     */
    private static boolean isTileClaimedByAnotherNpc(Vector3i tile, UUID selfId) {
        for (SimNPCComponent other : SimTale.ACTIVE_NPCS) {
            if (other.entityId == null || other.entityId.equals(selfId)) continue;
            if (other.entityRef == null || !other.entityRef.isValid()) continue;
            RoutineAIComponent otherAi = other.entityRef.getStore().getComponent(other.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (otherAi == null || otherAi.targetBlockPosition == null) continue;
            if (otherAi.currentTask == TaskType.MOVING_TO_WORK && otherAi.targetBlockPosition.equals(tile)) {
                return true;
            }
        }
        return false;
    }

    public static String findSeedInInventory(ItemContainer container) {
        if (container == null) return null;
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack item = container.getItemStack(slot);
            if (item != null && !item.isEmpty()) {
                String id = item.getItemId();
                if (isSeed(id)) {
                    return id;
                }
            }
        }
        return null;
    }

    public static short findSeedSlot(ItemContainer container, String seedId) {
        if (container == null || seedId == null) return -1;
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack item = container.getItemStack(slot);
            if (item != null && !item.isEmpty() && item.getItemId().equals(seedId)) {
                return slot;
            }
        }
        return -1;
    }

    /** Kept public: called from outside this class. */
    public static String getCropBlockFromSeed(String seedId) {
        return lookup(SEED_TO_CROP_BLOCK, seedId, "Plant_Crop_Carrot_Block");
    }
}
