package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.core.AssetIds;

import com.cookieukw.SimTale.core.SimLog;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.World;
import org.joml.Vector3d;
import org.joml.Vector3i;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fishing posts: place {@code Tool_Fishing_Trap} near water and the mod resolves and stores the
 * nearest water block once, at placement time — the same trade a bed makes (register once, read
 * many times) instead of every fisherman NPC scanning outward for water on every work cycle.
 */
public final class FishingPostRegistry {
    private FishingPostRegistry() {}

    private static final SimLog LOGGER = SimLog.forClass(FishingPostRegistry.class);

    /** How far from the post to look for water, horizontally and vertically. */
    private static final int WATER_SEARCH_XZ = 8;
    private static final int WATER_SEARCH_Y = 3;

    public record FishingPost(String worldName, int postX, int postY, int postZ,
                              int waterX, int waterY, int waterZ) {}

    public static final Set<FishingPost> POSTS = Collections.synchronizedSet(new HashSet<>());

    /** Post marker position (encoded "x,y,z") -> claiming NPC's UUID. One worker per post. */
    private static final Map<String, UUID> CLAIMED_BY = new ConcurrentHashMap<>();

    private static String key(String worldName, int x, int y, int z) {
        return worldName + ":" + x + "," + y + "," + z;
    }

    /* Was equalsIgnoreCase, which is the same trap the blueprint marker fell into: a rotation or
    state variant comes back decorated and equality silently stops matching.
    */
    public static boolean isFishingPostId(String id) {
        return AssetIds.matchesAsset(id, "Tool_Fishing_Trap");
    }

    private static boolean isWater(BlockType type) {
        if (type == null || type.getId() == null) return false;
        return type.getId().toLowerCase(Locale.ROOT).startsWith("fluid_water");
    }

    /** Runtime ids for the filled trap carry the {@code StageFinal} state decoration. */
    public static boolean isReadyToHarvestId(String id) {
        return isFishingPostId(id) && AssetIds.containsAny(id, "stagefinal");
    }

    /** Whether the trap block at {@code pos} is currently in a harvestable state. */
    public static boolean isReadyToHarvest(World world, int x, int y, int z) {
        BlockType type = NPCMovementHelper.getBlockTypeSafe(world, x, y, z);
        return type != null && isReadyToHarvestId(type.getId());
    }

    /**
     * Finds a dry, standable bank tile for a fisherman instead of sending the pathfinder into
     * the water block. Prefers a tile with a clear straight-line approach from the NPC; falls
     * back to the nearest valid shore tile when walls or corners hide every candidate.
     */
    public static Vector3i findBankApproach(World world, FishingPost post, Vector3d fromPos) {
        if (world == null || post == null || fromPos == null) return null;
        int radius = 6;
        Vector3i bestVisible = null;
        double bestVisibleDistSq = Double.MAX_VALUE;
        Vector3i bestAny = null;
        double bestAnyDistSq = Double.MAX_VALUE;
        for (int dy : new int[]{0, 1, -1, 2, -2}) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radius * radius) continue;
                    Vector3i candidate = new Vector3i(post.postX() + dx, post.postY() + dy, post.postZ() + dz);
                    if (!NPCMovementHelper.isStandable(candidate, world)) continue;
                    BlockType block = NPCMovementHelper.getBlockTypeSafe(world, candidate);
                    if (block == null || NPCMovementHelper.isLiquidId(block.getId())) continue;
                    double ddx = candidate.x + 0.5 - fromPos.x;
                    double ddy = candidate.y - fromPos.y;
                    double ddz = candidate.z + 0.5 - fromPos.z;
                    double distSq = ddx * ddx + ddy * ddy + ddz * ddz;
                    if (distSq < bestAnyDistSq) {
                        bestAnyDistSq = distSq;
                        bestAny = candidate;
                    }
                    if (NPCMovementHelper.hasClearPath(world, fromPos, candidate) && distSq < bestVisibleDistSq) {
                        bestVisibleDistSq = distSq;
                        bestVisible = candidate;
                    }
                }
            }
            if (bestVisible != null) return bestVisible;
        }
        return bestAny;
    }

    /** Registers a post at (x,y,z), resolving its water target now. No-ops if already registered. */
    public static void registerAt(World world, int x, int y, int z) {
        String worldName = world != null ? world.getName() : "";
        synchronized (POSTS) {
            for (FishingPost p : POSTS) {
                if (p.worldName().equals(worldName) && p.postX() == x && p.postY() == y && p.postZ() == z) return;
            }
        }

        Vector3i water = findNearestWater(world, x, y, z);
        if (water == null) {
            LOGGER.warn("[SimTale] Fishing post placed at ({},{},{}) but no water found within {} blocks — not registered.",
                    x, y, z, WATER_SEARCH_XZ);
            return;
        }

        synchronized (POSTS) {
            POSTS.add(new FishingPost(world.getName(), x, y, z, water.x, water.y, water.z));
        }
        LOGGER.info("[SimTale] Fishing post registered at ({},{},{}), water at ({},{},{})",
                x, y, z, water.x, water.y, water.z);
    }

    public static void removeAt(World world, int x, int y, int z) {
        String worldName = world != null ? world.getName() : "";
        synchronized (POSTS) {
            POSTS.removeIf(p -> p.worldName().equals(worldName)
                    && p.postX() == x && p.postY() == y && p.postZ() == z);
        }
        CLAIMED_BY.remove(key(worldName, x, y, z));
    }

    /**
     * How far an NPC will look for a fishing post to work at.
     *
     * <p>Same fix as {@code FarmPostRegistry.CLAIM_SEARCH_RADIUS}: without a limit,
     * {@code claimNearest} took the nearest unclaimed post anywhere in the world, so a fisherman
     * could claim a post on the far side of the map and never arrive (MOVING_TO_WORK times out
     * after 30s). Applied here too during the 13/09 optimization pass, alongside the identical
     * lumberjack case.
     */
    private static final double CLAIM_SEARCH_RADIUS = 48.0;

    /**
     * Nearest post not already claimed by another NPC (or already claimed by this same one, so
     * re-evaluating mid-work doesn't bounce the NPC off its own post). Returns null if every
     * post within reach is taken — the caller should just wait for IDLE's next retry instead of
     * queueing, matching how a bed search behaves when nothing is free.
     */
    public static FishingPost claimNearest(World world, double x, double y, double z, UUID npcId) {
        String worldName = world != null ? world.getName() : "";
        FishingPost chosen = null;
        double closestDistSq = CLAIM_SEARCH_RADIUS * CLAIM_SEARCH_RADIUS;
        synchronized (POSTS) {
            for (FishingPost original : new HashSet<>(POSTS)) {
                FishingPost p = original;
                if (!p.worldName().equals(worldName)) continue;

                /* An unloaded chunk is unknown, not a removed trap. Skipping avoids deleting a
                valid post merely because its chunk was not resident during a scan/claim. */
                BlockType trapBlock = NPCMovementHelper.getBlockTypeSafe(world, p.postX(), p.postY(), p.postZ());
                if (trapBlock == null) continue;
                if (!isFishingPostId(trapBlock.getId())) {
                    POSTS.remove(original);
                    CLAIMED_BY.remove(key(worldName, p.postX(), p.postY(), p.postZ()));
                    continue;
                }

                /* Water is mutable. Re-resolve the target before sending a fisherman out so a
                * drained pond or edited river does not leave the post pointing at stale air. */
                BlockType waterBlock = NPCMovementHelper.getBlockTypeSafe(world, p.waterX(), p.waterY(), p.waterZ());
                if (waterBlock == null) continue;
                if (!isWater(waterBlock)) {
                    Vector3i replacement = findNearestWater(world, p.postX(), p.postY(), p.postZ());
                    POSTS.remove(original);
                    CLAIMED_BY.remove(key(worldName, p.postX(), p.postY(), p.postZ()));
                    if (replacement == null) continue;
                    p = new FishingPost(worldName, p.postX(), p.postY(), p.postZ(),
                            replacement.x, replacement.y, replacement.z);
                    POSTS.add(p);
                    LOGGER.info("[SimTale] Fishing post at ({},{},{}) retargeted to water at ({},{},{})",
                            p.postX(), p.postY(), p.postZ(), p.waterX(), p.waterY(), p.waterZ());
                }

                UUID holder = CLAIMED_BY.get(key(worldName, p.postX(), p.postY(), p.postZ()));
                /* A holder that no longer exists (died, forgotten, respawned under a new UUID)
                never calls release(), so its claim would lock the post forever. */
                if (holder != null && !holder.equals(npcId) && !ChairRegistry.isStale(holder)) continue;

                double dx = p.postX() + 0.5 - x;
                double dy = p.postY() - y;
                double dz = p.postZ() + 0.5 - z;
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    chosen = p;
                }
            }
        }
        if (chosen != null) {
            CLAIMED_BY.put(key(worldName, chosen.postX(), chosen.postY(), chosen.postZ()), npcId);
        }
        return chosen;
    }

    /** Releases a claim, but only if it actually belongs to {@code npcId} — never steal someone
     *  else's release call by accident. */
    public static void release(World world, int postX, int postY, int postZ, UUID npcId) {
        if (npcId == null) return;
        String worldName = world != null ? world.getName() : "";
        CLAIMED_BY.remove(key(worldName, postX, postY, postZ), npcId);
    }

    public static boolean isClaimed(World world, int postX, int postY, int postZ) {
        String worldName = world != null ? world.getName() : "";
        return CLAIMED_BY.containsKey(key(worldName, postX, postY, postZ));
    }

    private static Vector3i findNearestWater(World world, int cx, int cy, int cz) {
        Vector3i closest = null;
        int closestDistSq = Integer.MAX_VALUE;
        for (int dx = -WATER_SEARCH_XZ; dx <= WATER_SEARCH_XZ; dx++) {
            for (int dz = -WATER_SEARCH_XZ; dz <= WATER_SEARCH_XZ; dz++) {
                for (int dy = -WATER_SEARCH_Y; dy <= WATER_SEARCH_Y; dy++) {
                    int x = cx + dx, y = cy + dy, z = cz + dz;
                    if (isWater(NPCMovementHelper.getBlockTypeSafe(world, x, y, z))) {
                        int distSq = dx * dx + dy * dy + dz * dz;
                        if (distSq < closestDistSq) {
                            closestDistSq = distSq;
                            closest = new Vector3i(x, y, z);
                        }
                    }
                }
            }
        }
        return closest;
    }
}
