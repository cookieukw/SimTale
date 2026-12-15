package com.cookieukw.SimTale.vehicles;

import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.core.SimNPCFactory;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentDisplayName;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.ApplyLookType;
import com.hypixel.hytale.protocol.AttachedToType;
import com.hypixel.hytale.protocol.CanMoveType;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.PositionDistanceOffsetType;
import com.hypixel.hytale.protocol.PositionType;
import com.hypixel.hytale.protocol.RotationType;
import com.hypixel.hytale.protocol.ServerCameraSettings;
import com.hypixel.hytale.protocol.packets.interaction.Dismount;
import com.hypixel.hytale.protocol.packets.interaction.MountNPC;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import it.unimi.dsi.fastutil.Pair;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles spawning, player mounting, and passenger logic for the 1930s Calhambeque vintage car.
 *
 * <p><b>How riding works.</b> The car is an ordinary NPC moved by {@link CalhambequePhysicsSystem}.
 * Getting in sends the client a {@code MountNPC} with the seat as anchor, which is what attaches
 * the player to the car on screen. The engine's own NPC-mount bookkeeping
 * ({@code NPCMountComponent}, {@code Player.mountEntityId}) is deliberately not used: it swaps the
 * NPC to {@code Empty_Role} and lets the client move it, which would fight the car physics.
 *
 * <p><b>Getting out.</b> The pre-release {@code SimTale_CarExit} action handles F directly in
 * Java. Crouching (Shift), right-clicking the car again and {@code /simtale carexit} remain
 * fallbacks. We do not treat the generic jump/dismount packet as an exit because Space is now the
 * handbrake action.
 */
public class CalhambequeManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    /** Who is sitting in which car (driver or passenger), for input actions and exits. */
    private static final Map<UUID, Ref<EntityStore>> RIDING = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<com.hypixel.hytale.protocol.packets.interface_.HudComponent>>
            PREVIOUS_HUD = new ConcurrentHashMap<>();
    /** Drivers whose camera is currently looking toward the rear of the car. */
    private static final Set<UUID> REVERSE_CAMERA = ConcurrentHashMap.newKeySet();

    private static final float REVERSE_CAMERA_DISTANCE = 6.0f;
    private static final float REVERSE_CAMERA_YAW_OFFSET = (float) Math.PI;

    public static final String ACTION_ACCELERATE = "SimTale_CarAccelerate";
    public static final String ACTION_BRAKE = "SimTale_CarBrake";
    public static final String ACTION_STEER_LEFT = "SimTale_CarSteerLeft";
    public static final String ACTION_STEER_RIGHT = "SimTale_CarSteerRight";
    public static final String ACTION_ENGINE = "SimTale_CarEngine";
    public static final String ACTION_HANDBRAKE = "SimTale_CarHandbrake";
    public static final String ACTION_HORN = "SimTale_CarHorn";
    public static final String ACTION_LIGHTS = "SimTale_CarLights";
    public static final String ACTION_EXIT = "SimTale_CarExit";

    /** The item a car is placed from (and given back by {@link #pickUp}). */
    public static final String ITEM_ID = "SimTale_Calhambeque";

    private static boolean isCrouching(Store<EntityStore> store, Ref<EntityStore> playerRef) {
        MovementStatesComponent msc = store.getComponent(playerRef, MovementStatesComponent.getComponentType());
        return msc != null && msc.getMovementStates() != null && msc.getMovementStates().crouching;
    }

    /**
     * Spawns a new Calhambeque vintage car in the world.
     */
    public static Ref<EntityStore> spawnCalhambeque(Store<EntityStore> store, Vector3d position, float yaw) {
        if (store == null || position == null) return null;

        try {
            Rotation3f rotation = new Rotation3f();
            rotation.setYaw(yaw);

            // Spawn base entity with dedicated vehicle role and interaction instructions
            Pair<Ref<EntityStore>, ?> result = NPCPlugin.get().spawnNPC(
                    store,
                    "SimTale_Calhambeque",
                    null,
                    position,
                    rotation
            );

            if (result == null || result.left() == null) {
                LOGGER.atWarning().log("SimTale: Falha ao instanciar entidade para o Calhambeque");
                return null;
            }

            Ref<EntityStore> carRef = result.left();

            // Attach Calhambeque component
            CalhambequeComponent carComp = new CalhambequeComponent();
            carComp.requestedScale = CalhambequeGeometry.scale();
            carComp.appliedTuneVersion = CalhambequeGeometry.version();
            store.putComponent(carRef, SimTale.CALHAMBEQUE_COMPONENT_TYPE, carComp);

            // Apply the 3D model at the current car scale (hitbox and eye height scale with it)
            SimNPCFactory.applyModel(store, carRef, CalhambequeGeometry.MODEL_ID, CalhambequeGeometry.scale(), null);

            // Ensure Interactable so right-click is detected
            store.ensureComponent(carRef, Interactable.getComponentType());

            // No name tag over the car (the role gives NPCs one)
            hideNameplate(store, carRef);

            LOGGER.atInfo().log("SimTale: Calhambeque Vintage dos Anos 1930 instanciado em " + position);
            return carRef;
        } catch (Exception e) {
            LOGGER.atWarning().log("SimTale: Erro ao instanciar Calhambeque: " + e.getMessage());
            return null;
        }
    }

    /** The car's current model scale (what the player sees), or the tuned default. */
    public static float carScale(Store<EntityStore> store, Ref<EntityStore> carRef) {
        if (store != null && carRef != null && carRef.isValid()) {
            ModelComponent model = store.getComponent(carRef, ModelComponent.getComponentType());
            if (model != null && model.getModel() != null && model.getModel().getScale() > 0f) {
                return model.getModel().getScale();
            }
        }
        return CalhambequeGeometry.scale();
    }

    /**
     * Handles right-click interaction on the car: mounts the player as driver or passenger.
     */
    public static void handleInteract(Store<EntityStore> store, Ref<EntityStore> carRef,
                                      CalhambequeComponent car, Ref<EntityStore> playerRef, PlayerRef playerRefComp) {
        if (store == null || carRef == null || car == null || playerRef == null || playerRefComp == null) return;

        UUID playerUuid = playerRefComp.getUuid();

        // Crouch + interact on a car you are not in: put it back in the inventory
        if (!playerUuid.equals(car.driverUuid) && !playerUuid.equals(car.passengerUuid)
                && !RIDING.containsKey(playerUuid) && isCrouching(store, playerRef)) {
            pickUp(store, carRef, car, playerRef, playerRefComp);
            return;
        }

        // Already inside: the same click gets you out
        if (playerUuid.equals(car.driverUuid)) {
            dismountDriver(store, carRef, car, playerRef, playerRefComp);
            return;
        }
        if (playerUuid.equals(car.passengerUuid)) {
            dismountPassenger(store, carRef, car, playerRef, playerRefComp);
            return;
        }

        // Sitting in another car: get out of that one first
        Ref<EntityStore> other = RIDING.get(playerUuid);
        if (other != null && other.isValid() && !other.equals(carRef)) {
            playerRefComp.sendMessage(Message.raw("[Calhambeque] Desça do outro carro primeiro."));
            return;
        }

        // If car has no driver, mount as driver
        if (!car.hasDriver()) {
            mountDriver(store, carRef, car, playerRefComp);
            return;
        }

        // Already has driver: mount as passenger if empty
        if (car.passengerUuid == null) {
            mountPassenger(store, carRef, car, playerRefComp);
            return;
        }

        playerRefComp.sendMessage(Message.raw("[Calhambeque] O veículo já está com lotação máxima!"));
    }

    /**
     * Mounts the player into the driver seat (left side, behind the steering wheel).
     */
    public static void mountDriver(Store<EntityStore> store, Ref<EntityStore> carRef,
                                   CalhambequeComponent car, PlayerRef playerRefComp) {
        int netId = networkId(store, carRef);
        if (netId == 0) return;

        car.driverUuid = playerRefComp.getUuid();
        car.engineRunning = CalhambequeSoundHooks.tryStartEngine(store, carRef, car);
        car.clearInputState();
        if (!car.engineRunning) {
            playerRefComp.sendMessage(Message.raw(
                    "[Calhambeque] O motor falhou. Pressione a tecla do motor para tentar novamente."));
        }
        RIDING.put(car.driverUuid, carRef);

        sendMount(playerRefComp, CalhambequeGeometry.driverSeat(carScale(store, carRef)), netId);
        showDrivingHud(store, playerRefComp);

        playerRefComp.sendMessage(Message.raw("[Calhambeque 1930s] Você está no volante."));
    }

    /**
     * Mounts the player into the passenger seat (right side of the bench).
     */
    public static void mountPassenger(Store<EntityStore> store, Ref<EntityStore> carRef,
                                      CalhambequeComponent car, PlayerRef playerRefComp) {
        int netId = networkId(store, carRef);
        if (netId == 0) return;

        car.passengerUuid = playerRefComp.getUuid();
        RIDING.put(car.passengerUuid, carRef);

        sendMount(playerRefComp, CalhambequeGeometry.passengerSeat(carScale(store, carRef)), netId);

        playerRefComp.sendMessage(Message.raw("[Calhambeque 1930s] Você sentou no banco do passageiro!"
                + " Para descer: F, Shift ou /simtale carexit."));
    }

    /**
     * Re-sends the seat anchors to whoever is in the car (after /simtale carscale or carseat).
     * Takes the scale explicitly: right after a resize the model component still holds the old one.
     */
    public static void refreshRiders(Store<EntityStore> store, Ref<EntityStore> carRef, CalhambequeComponent car,
                                     float scale) {
        if (car.driverUuid == null && car.passengerUuid == null) return;
        int netId = networkId(store, carRef);
        if (netId == 0) return;
        PlayerRef driver = playerRefOf(store, car.driverUuid);
        if (driver != null) sendMount(driver, CalhambequeGeometry.driverSeat(scale), netId);
        PlayerRef passenger = playerRefOf(store, car.passengerUuid);
        if (passenger != null) sendMount(passenger, CalhambequeGeometry.passengerSeat(scale), netId);
    }

    /**
     * Takes the driver out to the left (driver's) side of the car.
     * Safe to call from inside a system: the teleport is queued on the world thread.
     */
    public static void dismountDriver(Store<EntityStore> store, Ref<EntityStore> carRef,
                                      CalhambequeComponent car, Ref<EntityStore> playerRef, PlayerRef playerRefComp) {
        if (car.driverUuid == null) return;
        UUID uuid = car.driverUuid;
        car.driverUuid = null;
        car.speed = 0f;
        leave(store, carRef, uuid, playerRef, playerRefComp, +1, "[Calhambeque 1930s] Você desceu do veículo.");
        car.engineRunning = false;
        car.headlightsOn = false;
        car.clearInputState();
        resetDrivingCamera(playerRefComp);
        hideDrivingHud(store, playerRefComp);
    }

    /** Takes the passenger out to the right-hand side. Safe to call from inside a system. */
    public static void dismountPassenger(Store<EntityStore> store, Ref<EntityStore> carRef,
                                         CalhambequeComponent car, Ref<EntityStore> playerRef, PlayerRef playerRefComp) {
        if (car.passengerUuid == null) return;
        UUID uuid = car.passengerUuid;
        car.passengerUuid = null;
        leave(store, carRef, uuid, playerRef, playerRefComp, -1, "[Calhambeque 1930s] Você desceu do banco do passageiro.");
    }

    /**
     * Gets the player out of whatever car they are in. Must run on the world thread outside a
     * system (commands, world.execute). Returns false when they were not in a car.
     */
    public static boolean exitCar(Store<EntityStore> store, Ref<EntityStore> playerRef, PlayerRef playerRefComp) {
        if (playerRefComp == null) return false;
        UUID uuid = playerRefComp.getUuid();
        Ref<EntityStore> carRef = RIDING.get(uuid);
        if (carRef == null || !carRef.isValid() || !playerRef.isValid()) {
            RIDING.remove(uuid);
            return false;
        }
        CalhambequeComponent car = store.getComponent(carRef, SimTale.CALHAMBEQUE_COMPONENT_TYPE);
        if (car == null) {
            RIDING.remove(uuid);
            return false;
        }
        if (uuid.equals(car.driverUuid)) {
            dismountDriver(store, carRef, car, playerRef, playerRefComp);
            return true;
        }
        if (uuid.equals(car.passengerUuid)) {
            dismountPassenger(store, carRef, car, playerRef, playerRefComp);
            return true;
        }
        RIDING.remove(uuid);
        return false;
    }

    /** Forget a rider whose entity went away (logout, world change). */
    public static void forgetRider(UUID uuid) {
        if (uuid != null) {
            RIDING.remove(uuid);
            PREVIOUS_HUD.remove(uuid);
            REVERSE_CAMERA.remove(uuid);
        }
    }

    /**
     * Receives the pre-release Server Input Actions callbacks. Started sets held controls and
     * Completed/Canceled clears them; one-shot actions are handled only on Started.
     */
    public static void handleInputAction(PlayerRef playerRefComp, String actionId,
                                         boolean pressed, boolean started) {
        if (playerRefComp == null || actionId == null) return;
        Ref<EntityStore> playerRef = playerRefComp.getReference();
        if (playerRef == null || !playerRef.isValid()) return;
        Store<EntityStore> store = playerRef.getStore();
        World world = store.getExternalData().getWorld();
        Runnable task = () -> applyInputAction(store, playerRef, playerRefComp, actionId, pressed, started);
        if (world != null) world.execute(task); else task.run();
    }

    private static void applyInputAction(Store<EntityStore> store, Ref<EntityStore> playerRef,
                                         PlayerRef playerRefComp, String actionId, boolean pressed,
                                         boolean started) {
        Ref<EntityStore> carRef = RIDING.get(playerRefComp.getUuid());
        if (carRef == null || !carRef.isValid()) return;
        CalhambequeComponent car = store.getComponent(carRef, SimTale.CALHAMBEQUE_COMPONENT_TYPE);
        if (car == null) return;

        if (ACTION_HORN.equals(actionId)) {
            if (!playerRefComp.getUuid().equals(car.driverUuid)) return;
            if (pressed && started) {
                CalhambequeSoundHooks.hornPressed(store, carRef, car);
            } else if (!pressed) {
                CalhambequeSoundHooks.hornReleased(car);
            }
            return;
        }

        if (ACTION_ENGINE.equals(actionId) || ACTION_LIGHTS.equals(actionId)) {
            if (!started || !playerRefComp.getUuid().equals(car.driverUuid)) return;
            if (ACTION_ENGINE.equals(actionId)) {
                if (car.engineRunning) {
                    car.engineRunning = false;
                    CalhambequeSoundHooks.engineStopped(store, carRef, car);
                } else {
                    car.engineRunning = CalhambequeSoundHooks.tryStartEngine(store, carRef, car);
                    if (!car.engineRunning) {
                        playerRefComp.sendMessage(Message.raw(
                                "[Calhambeque] O motor falhou. Tente ligar novamente."));
                    }
                }
            } else if (ACTION_LIGHTS.equals(actionId)) {
                car.headlightsOn = !car.headlightsOn;
                CalhambequeSoundHooks.headlightsToggled(car, car.headlightsOn);
            }
            return;
        }

        if (ACTION_EXIT.equals(actionId)) {
            if (started) exitCar(store, playerRef, playerRefComp);
            return;
        }
        if (!playerRefComp.getUuid().equals(car.driverUuid)) return;

        if (ACTION_ACCELERATE.equals(actionId)) car.acceleratorHeld = pressed;
        else if (ACTION_BRAKE.equals(actionId)) car.brakeHeld = pressed;
        else if (ACTION_STEER_LEFT.equals(actionId)) car.steerLeftHeld = pressed;
        else if (ACTION_STEER_RIGHT.equals(actionId)) car.steerRightHeld = pressed;
        else if (ACTION_HANDBRAKE.equals(actionId)) {
            if (pressed && !car.handbrakeHeld) {
                CalhambequeSoundHooks.handbrakeOn(store, carRef, car);
            } else if (!pressed && car.handbrakeHeld) {
                CalhambequeSoundHooks.handbrakeOff(store, carRef);
            }
            car.handbrakeHeld = pressed;
        }
    }

    /** The exit action is kept separate from the held-control table for clarity in callbacks. */
    private static void showDrivingHud(Store<EntityStore> store, PlayerRef playerRefComp) {
        UUID uuid = playerRefComp.getUuid();
        Ref<EntityStore> playerRef = playerRefComp.getReference();
        if (playerRef == null || !playerRef.isValid()) return;
        Player player = store.getComponent(playerRef, Player.getComponentType());
        if (player == null) return;

        Set<com.hypixel.hytale.protocol.packets.interface_.HudComponent> previous =
                new HashSet<>(player.getHudManager().getVisibleHudComponents());
        PREVIOUS_HUD.put(uuid, previous);
        // Zero visible components means no vanilla HUD: hotbar, status, reticle, chat, compass, etc.
        player.getHudManager().setVisibleHudComponents(playerRefComp);
        CalhambequeHud hud = new CalhambequeHud(playerRefComp);
        hud.show();
    }

    private static void hideDrivingHud(Store<EntityStore> store, PlayerRef playerRefComp) {
        if (playerRefComp == null) return;
        Ref<EntityStore> playerRef = playerRefComp.getReference();
        if (playerRef == null || !playerRef.isValid()) return;
        Player player = store.getComponent(playerRef, Player.getComponentType());
        if (player == null) return;
        player.getHudManager().removeCustomHud(playerRefComp, CalhambequeHud.KEY);
        Set<com.hypixel.hytale.protocol.packets.interface_.HudComponent> previous =
                PREVIOUS_HUD.remove(playerRefComp.getUuid());
        if (previous == null) {
            player.getHudManager().resetVisibleHudComponents(playerRefComp);
        } else {
            player.getHudManager().setVisibleHudComponents(playerRefComp, previous);
        }
    }

    /** Updates the visible vehicle overlay without rebuilding it. */
    public static void updateDrivingHud(PlayerRef playerRefComp, CalhambequeComponent car) {
        if (playerRefComp == null || car == null) return;
        Ref<EntityStore> playerRef = playerRefComp.getReference();
        if (playerRef == null || !playerRef.isValid()) return;
        Player player = playerRef.getStore().getComponent(playerRef, Player.getComponentType());
        if (player == null) return;
        com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud custom =
                player.getHudManager().getCustomHud(CalhambequeHud.KEY);
        if (custom instanceof CalhambequeHud hud) hud.updateState(car);
    }

    /**
     * Turns the driver's camera toward the rear only while the car is actually moving backward.
     *
     * <p>The camera is attached to the car entity rather than the player. This matters because the
     * rider's server-side transform is kept at the seat for mounting/range purposes and does not
     * carry the car's heading. A {@code RotationOffset} of PI therefore remains aligned with the
     * vehicle even as the driver steers.
     */
    public static void updateDrivingCamera(PlayerRef playerRefComp, Ref<EntityStore> carRef,
                                           CalhambequeComponent car) {
        if (playerRefComp == null || carRef == null || car == null) return;
        UUID uuid = playerRefComp.getUuid();
        boolean reversing = car.speed < -0.05f;
        boolean alreadyReversed = REVERSE_CAMERA.contains(uuid);

        if (reversing == alreadyReversed) return;

        if (reversing) {
            int carNetId = networkId(carRef.getStore(), carRef);
            if (carNetId == 0) return;
            REVERSE_CAMERA.add(uuid);
            showReverseCamera(playerRefComp, carNetId);
        } else {
            resetDrivingCamera(playerRefComp);
        }
    }

    private static void showReverseCamera(PlayerRef playerRefComp, int carNetId) {
        ServerCameraSettings settings = new ServerCameraSettings();
        settings.positionLerpSpeed = 0.2f;
        settings.rotationLerpSpeed = 0.2f;
        settings.distance = REVERSE_CAMERA_DISTANCE;
        settings.isFirstPerson = false;
        settings.displayCursor = false;
        settings.displayReticle = false;
        settings.hideHeldItem = true;
        settings.allowPitchControls = false;

        // Follow the moving vehicle and look from its rear, without changing player movement.
        settings.attachedToType = AttachedToType.EntityId;
        settings.attachedToEntityId = carNetId;
        settings.followAttachedEntity = true;
        settings.eyeOffset = true;
        settings.positionDistanceOffsetType = PositionDistanceOffsetType.DistanceOffset;
        settings.positionType = PositionType.AttachedToPlusOffset;
        settings.rotationType = RotationType.AttachedToPlusOffset;
        settings.rotationOffset = new Direction(REVERSE_CAMERA_YAW_OFFSET, 0f, 0f);
        settings.applyLookType = ApplyLookType.Rotation;
        settings.canMoveType = CanMoveType.AttachedToLocalPlayer;

        playerRefComp.getPacketHandler().writeNoCache(
                new SetServerCamera(ClientCameraView.Custom, true, settings)
        );
    }

    /** Restores the normal client camera after leaving reverse or leaving the car. */
    private static void resetDrivingCamera(PlayerRef playerRefComp) {
        if (playerRefComp == null) return;
        REVERSE_CAMERA.remove(playerRefComp.getUuid());
        playerRefComp.getPacketHandler().writeNoCache(
                new SetServerCamera(ClientCameraView.Custom, false, null)
        );
    }

    /**
     * Shared exit: tell the client, then move the player next to the car on the chosen side
     * (-1 left/driver, +1 right/passenger), falling back to the other side, behind the car and
     * finally the roof when blocks are in the way.
     */
    private static void leave(Store<EntityStore> store, Ref<EntityStore> carRef, UUID uuid,
                              Ref<EntityStore> playerRef, PlayerRef playerRefComp, int side, String message) {
        RIDING.remove(uuid);
        int carNetId = networkId(store, carRef);
        if (playerRefComp != null) {
            playerRefComp.getPacketHandler().write(new Dismount(carNetId));
        }

        TransformComponent carTransform = store.getComponent(carRef, TransformComponent.getComponentType());
        if (carTransform != null && playerRef != null && playerRef.isValid()) {
            World world = store.getExternalData().getWorld();
            Vector3d exit = exitSpot(world, carTransform.getPosition(), carTransform.getRotation().yaw(),
                    carScale(store, carRef), side);
            TransformComponent playerTransform = store.getComponent(playerRef, TransformComponent.getComponentType());
            Rotation3f look = playerTransform != null ? new Rotation3f(playerTransform.getRotation()) : new Rotation3f();
            /* A Teleport, not TransformComponent.setPosition: player movement is client-side, so a
            bare server-side position change is overwritten by the next movement packet and the
            player stays on the seat. Queued because this can run inside a system (crouch check in
            the physics tick, F-key interaction) where adding a component is not allowed. */
            world.execute(() -> {
                if (playerRef.isValid()) {
                    store.putComponent(playerRef, Teleport.getComponentType(), Teleport.createForPlayer(exit, look));
                }
            });
        }

        if (playerRefComp != null) {
            playerRefComp.sendMessage(Message.raw(message));
        }
    }

    /** A free spot next to the car: two blocks of air above a floor-level position. */
    static Vector3d exitSpot(World world, Vector3d carPos, float yaw, float scale, int side) {
        double out = CalhambequeGeometry.halfWidth(scale) + 0.8;
        double back = CalhambequeGeometry.blocks(-CalhambequeGeometry.seatBack(), scale);
        double behind = -(CalhambequeGeometry.halfLength(scale) + 0.8);
        double[][] candidates = {
                {side * out, back},
                {-side * out, back},
                {0, behind},
        };
        for (double[] c : candidates) {
            double x = CalhambequeGeometry.toWorldX(carPos.x, yaw, c[0], c[1]);
            double z = CalhambequeGeometry.toWorldZ(carPos.z, yaw, c[0], c[1]);
            int bx = (int) Math.floor(x), by = (int) Math.floor(carPos.y + 0.1), bz = (int) Math.floor(z);
            if (!CalhambequePhysicsSystem.isObstacle(world, bx, by, bz)
                    && !CalhambequePhysicsSystem.isObstacle(world, bx, by + 1, bz)) {
                return new Vector3d(x, carPos.y + 0.1, z);
            }
        }
        // Boxed in: stand on the car
        return new Vector3d(carPos.x, carPos.y + CalhambequeGeometry.height(scale) + 0.1, carPos.z);
    }

    private static void sendMount(PlayerRef playerRefComp, Vector3f seat, int carNetId) {
        Vector3f anchor = CalhambequeGeometry.mountAnchor(seat);
        /*
         * pre-release identifies the attachment by node name rather than carrying a raw offset in
         * this packet. The car has no authored mount node, so the nullable anchor means "use the
         * entity mount"; the server-side seat offset remains the source of truth for physics and
         * exit placement.
         */
        playerRefComp.getPacketHandler().write(new MountNPC(null, carNetId));
    }

    /** Whether this player is sitting in a car (the plumbob is hidden meanwhile). */
    public static boolean isRiding(UUID playerUuid) {
        return playerUuid != null && RIDING.containsKey(playerUuid);
    }

    /**
     * Removes the car's name tag. NPCs get one from their role (NameTranslationKey) and the spawn
     * used to set "Calhambeque 1930s" on top. Deferred: this also runs from the physics tick.
     */
    public static void hideNameplate(Store<EntityStore> store, Ref<EntityStore> carRef) {
        if (store == null || carRef == null || !carRef.isValid()) return;
        if (store.getComponent(carRef, Nameplate.getComponentType()) == null
                && store.getComponent(carRef, PersistentDisplayName.getComponentType()) == null) return;
        World world = store.getExternalData().getWorld();
        Runnable task = () -> {
            if (!carRef.isValid()) return;
            store.removeComponentIfExists(carRef, Nameplate.getComponentType());
            store.removeComponentIfExists(carRef, PersistentDisplayName.getComponentType());
        };
        if (world != null) world.execute(task); else task.run();
    }

    /**
     * Puts an empty car back in the player's inventory as the item it was placed from.
     * Crouch + interact, or /simtale carremove.
     *
     * @return false (with a message) when someone is inside or the inventory is full
     */
    public static boolean pickUp(Store<EntityStore> store, Ref<EntityStore> carRef, CalhambequeComponent car,
                                 Ref<EntityStore> playerRef, PlayerRef playerRefComp) {
        if (store == null || carRef == null || !carRef.isValid() || car == null || playerRef == null) return false;
        if (car.driverUuid != null || car.passengerUuid != null) {
            if (playerRefComp != null) {
                playerRefComp.sendMessage(Message.raw("[Calhambeque] Tem alguém dentro do carro."));
            }
            return false;
        }
        ItemStack item = new ItemStack(ITEM_ID, 1);
        CombinedItemContainer inventory = InventoryComponent.getCombined(store, playerRef, InventoryComponent.HOTBAR_FIRST);
        if (inventory == null || !inventory.canAddItemStack(item)) {
            if (playerRefComp != null) {
                playerRefComp.sendMessage(Message.raw("[Calhambeque] Inventário cheio."));
            }
            return false;
        }
        inventory.addItemStack(item);
        World world = store.getExternalData().getWorld();
        Runnable remove = () -> {
            if (carRef.isValid()) store.removeEntity(carRef, RemoveReason.REMOVE);
        };
        if (world != null) world.execute(remove); else remove.run();
        if (playerRefComp != null) {
            playerRefComp.sendMessage(Message.raw("[Calhambeque] Carro guardado no inventário."));
        }
        return true;
    }

    /**
     * The nearest car within {@code radius} blocks of a point, or null.
     */
    public static Ref<EntityStore> nearestCar(Store<EntityStore> store, Vector3d at, double radius) {
        final Ref<EntityStore>[] best = new Ref[1];
        final double[] bestSq = {radius * radius};
        store.forEachChunk(SimTale.CALHAMBEQUE_COMPONENT_TYPE, (chunk, _) -> {
            for (int i = 0; i < chunk.size(); i++) {
                TransformComponent t = chunk.getComponent(i, TransformComponent.getComponentType());
                if (t == null) continue;
                double d = t.getPosition().distanceSquared(at);
                if (d < bestSq[0]) {
                    bestSq[0] = d;
                    best[0] = chunk.getReferenceTo(i);
                }
            }
        });
        return best[0];
    }

    private static int networkId(Store<EntityStore> store, Ref<EntityStore> carRef) {
        NetworkId netId = store.getComponent(carRef, NetworkId.getComponentType());
        return netId != null ? netId.getId() : 0;
    }

    private static PlayerRef playerRefOf(Store<EntityStore> store, UUID uuid) {
        if (uuid == null) return null;
        Ref<EntityStore> ref = store.getExternalData().getRefFromUUID(uuid);
        if (ref == null || !ref.isValid()) return null;
        return store.getComponent(ref, Universe.get().getPlayerRefComponentType());
    }

    /**
     * Spawns a Calhambeque from the held item.
     */
    public static boolean spawnFromHeldItem(Store<EntityStore> store, Ref<EntityStore> playerRef,
                                            PlayerRef playerRefComp, ItemStack heldItem, Vector3d spawnPos) {
        if (store == null || playerRef == null || heldItem == null || spawnPos == null) return false;

        TransformComponent playerTransform = store.getComponent(playerRef, TransformComponent.getComponentType());
        float yaw = playerTransform != null ? playerTransform.getRotation().yaw() : 0f;

        Ref<EntityStore> car = spawnCalhambeque(store, spawnPos, yaw);
        if (car == null) return false;

        // Consume 1 item
        try {
            CombinedItemContainer combinedInventory = InventoryComponent.getCombined(
                    playerRef.getStore(), playerRef, InventoryComponent.HOTBAR_FIRST);
            combinedInventory.removeItemStack(new ItemStack(heldItem.getItemId(), 1));
        } catch (Exception ignored) {
        }

        if (playerRefComp != null) {
            playerRefComp.sendMessage(Message.raw("[Calhambeque] Vrum! Calhambeque Vintage 1930s colocado no mundo!"));
        }
        return true;
    }
}
