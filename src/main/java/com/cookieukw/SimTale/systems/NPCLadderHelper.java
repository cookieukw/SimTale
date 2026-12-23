package com.cookieukw.SimTale.systems;

import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.ai.RoutineAIComponent.LadderRoute;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import org.joml.Vector3d;
import org.joml.Vector3i;

/** Traverses a nearby continuous ladder when the regular walking route stalls. */
final class NPCLadderHelper {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int MAX_HEIGHT = 16;
    private static final double STEP = 0.10;

    private NPCLadderHelper() {}

    static boolean tryStart(Ref<EntityStore> ref, RoutineAIComponent ai, World world,
                            Vector3d current, Vector3d target) {
        int y = (int) Math.floor(current.y + 0.1);
        int exitY = (int) Math.floor(target.y);
        int height = Math.abs(y - exitY);
        if (height < 2 || height > MAX_HEIGHT || Math.abs(current.y - y) > 0.15) return false;

        int x = (int) Math.floor(current.x);
        int z = (int) Math.floor(current.z);
        if (!NPCMovementHelper.isStandable(new Vector3i(x, y, z), world)) return false;
        LadderRoute best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int[] side : SIDES) {
            int ladderX = x + side[0];
            int ladderZ = z + side[1];
            if (!clearColumn(world, ladderX, ladderZ, y, exitY)) continue;
            for (int[] landing : SIDES) {
                int landingX = ladderX + landing[0];
                int landingZ = ladderZ + landing[1];
                if (!NPCMovementHelper.isStandable(new Vector3i(landingX, exitY, landingZ), world)) continue;
                double distance = target.distanceSquared(landingX + 0.5, exitY, landingZ + 0.5);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new LadderRoute(ladderX, ladderZ, y, exitY, landingX, landingZ, ai.currentTask);
                }
            }
        }
        if (best == null) return false;
        StateSupport state = StateSupport.get(ref, ref.getStore());
        if (state == null) return false;
        ai.ladderRoute = best;
        ai.ladderWaypoint = 0;
        NPCMovementHelper.pinLeashAt(ref, ai, current);
        state.setState(ref, "Idle", null, ref.getStore());
        return advance(ref, ai, world, target);
    }

    static boolean advance(Ref<EntityStore> ref, RoutineAIComponent ai, World world, Vector3d target) {
        LadderRoute route = ai.ladderRoute;
        if (route == null) return false;
        var store = ref.getStore();
        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null || route.task() != ai.currentTask
                || route.exitY() != (int) Math.floor(target.y)
                || !clearColumn(world, route.x(), route.z(), route.entryY(), route.exitY())
                || !NPCMovementHelper.isStandable(new Vector3i(route.exitX(), route.exitY(), route.exitZ()), world)) {
            stop(ref, ai);
            return false;
        }

        Vector3d current = ai.lastLeashPos;
        if (current == null || transform.getPosition().distanceSquared(current) > 1.0) {
            stop(ref, ai);
            return false;
        }
        Vector3d waypoint = switch (ai.ladderWaypoint) {
            case 0 -> new Vector3d(route.x() + 0.5, route.entryY(), route.z() + 0.5);
            case 1 -> new Vector3d(route.x() + 0.5, route.exitY(), route.z() + 0.5);
            default -> new Vector3d(route.exitX() + 0.5, route.exitY(), route.exitZ() + 0.5);
        };
        double distance = current.distance(waypoint);
        boolean reached = distance <= STEP;
        Vector3d position = reached ? waypoint : current.lerp(waypoint, STEP / distance, new Vector3d());
        transform.setPosition(position);
        Velocity velocity = store.getComponent(ref, Velocity.getComponentType());
        if (velocity != null) {
            velocity.setZero();
            velocity.setClient(0, 0, 0);
        }
        setClimbing(ref, true);
        NPCMovementHelper.pinLeashAt(ref, ai, position);
        if (reached && ++ai.ladderWaypoint == 3) stop(ref, ai);
        return true;
    }

    static void stop(Ref<EntityStore> ref, RoutineAIComponent ai) {
        if (ai.ladderRoute == null) return;
        ai.ladderRoute = null;
        ai.ladderWaypoint = 0;
        ai.lastLeashPos = null;
        ai.moveSamplePos = null;
        setClimbing(ref, false);
    }

    private static void setClimbing(Ref<EntityStore> ref, boolean climbing) {
        var states = ref.getStore().getComponent(ref, MovementStatesComponent.getComponentType());
        if (states != null) states.getMovementStates().climbing = climbing;
    }

    private static boolean clearColumn(World world, int x, int z, int startY, int endY) {
        int topY = Math.max(startY, endY);
        for (int y = Math.min(startY, endY); y < topY; y++) {
            var block = NPCMovementHelper.getBlockTypeSafe(world, x, y, z);
            if (block == null || block.getMovementSettings() == null
                    || !block.getMovementSettings().isClimbable()) return false;
        }
        for (int y = topY; y <= topY + 1; y++) {
            var block = NPCMovementHelper.getBlockTypeSafe(world, x, y, z);
            if (block == null || block.getMaterial() != BlockMaterial.Empty
                    || NPCMovementHelper.isLiquidId(block.getId())) return false;
        }
        return true;
    }
}
