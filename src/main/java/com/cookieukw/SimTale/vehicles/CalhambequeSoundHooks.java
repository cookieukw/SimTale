package com.cookieukw.SimTale.vehicles;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.universe.world.World;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Audio integration for the Calhambeque.
 *
 * <p>The supplied files are registered as Hytale sound events. Engine loops are played as
 * one-second segments and refreshed before they end; this avoids leaving an uncontrollable
 * client-side loop running after the engine is switched off. The horn uses the same overlap-safe
 * pulse while the native H action remains held.</p>
 */
public final class CalhambequeSoundHooks {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final int HORN_REPEAT_TICKS = 9;
    private static final int ENGINE_REFRESH_TICKS = 19;
    private static final int BRAKE_REPEAT_TICKS = 40;
    private static final float ENGINE_START_FAILURE_CHANCE = 0.15f;

    private CalhambequeSoundHooks() {
    }

    /**
     * Attempts to start the engine.
     *
     * @return true when the engine started, false when the starter cranked but the engine did not
     * fire
     */
    public static boolean tryStartEngine(Store<EntityStore> store, Ref<EntityStore> carRef,
                                         CalhambequeComponent car) {
        if (ThreadLocalRandom.current().nextFloat() < ENGINE_START_FAILURE_CHANCE) {
            play("EngineFailedStart", store, carRef);
            car.lastEngineSoundTick = Long.MIN_VALUE;
            return false;
        }

        play("EngineStart", store, carRef);
        // Let the next physics tick layer the low-volume idle under the ignition tail.
        car.lastEngineSoundTick = Long.MIN_VALUE;
        return true;
    }

    public static void engineStopped(Store<EntityStore> store, Ref<EntityStore> carRef,
                                     CalhambequeComponent car) {
        play("EngineStop", store, carRef);
        car.lastEngineSoundTick = Long.MIN_VALUE;
    }

    public static void hornPressed(Store<EntityStore> store, Ref<EntityStore> carRef,
                                   CalhambequeComponent car) {
        car.hornHeld = true;
        play("Horn", store, carRef);
        car.lastHonkTick = tick(store);
    }

    public static void hornReleased(CalhambequeComponent car) {
        car.hornHeld = false;
    }

    /**
     * Refreshes engine, horn, brake and gear audio from the same authoritative physics state as
     * the HUD. Called once per vehicle tick, not once per network input packet.
     */
    public static void updateDrivingAudio(Store<EntityStore> store, Ref<EntityStore> carRef,
                                          CalhambequeComponent car) {
        if (store == null || carRef == null || car == null || !carRef.isValid()) return;
        long now = tick(store);

        if (car.hornHeld && now - car.lastHonkTick >= HORN_REPEAT_TICKS) {
            play("Horn", store, carRef);
            car.lastHonkTick = now;
        }

        if (car.engineRunning) {
            if (car.lastEngineSoundTick == Long.MIN_VALUE
                    || now - car.lastEngineSoundTick >= ENGINE_REFRESH_TICKS) {
                String mode = engineMode(car);
                play("Engine" + capitalize(mode), store, carRef);
                car.lastEngineSoundTick = now;
            }
        } else {
            car.lastEngineSoundTick = Long.MIN_VALUE;
        }

        if (car.handbrakeHeld != car.handbrakeSoundActive) {
            play(car.handbrakeHeld ? "HandbrakeOn" : "HandbrakeOff", store, carRef);
            if (car.handbrakeHeld && Math.abs(car.speed) > 3.0f) play("BrakeHard", store, carRef);
            car.handbrakeSoundActive = car.handbrakeHeld;
        }
        boolean serviceBraking = car.brakeHeld && car.speed > 0.25f
                || car.acceleratorHeld && car.speed < -0.25f;
        if (serviceBraking && !car.handbrakeHeld && (car.lastBrakeSoundTick == Long.MIN_VALUE
                || now - car.lastBrakeSoundTick >= BRAKE_REPEAT_TICKS)) {
            play("BrakeSoft", store, carRef);
            car.lastBrakeSoundTick = now;
        }

        boolean reverse = car.isReversing();
        if (reverse != car.reverseGearEngaged) {
            play(reverse ? "ReverseGear" : "GearShift", store, carRef);
            car.reverseGearEngaged = reverse;
        }
    }

    private static String engineMode(CalhambequeComponent car) {
        float speed = Math.abs(car.speed);
        if (speed >= 10.0f) return "high";
        if (speed >= 5.0f) return "medium";
        if (car.acceleratorHeld || speed > 0.25f) return "low";
        return "idle";
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static long tick(Store<EntityStore> store) {
        World world = store != null ? store.getExternalData().getWorld() : null;
        return world != null ? world.getTick() : 0L;
    }

    private static void play(String soundEventId, Store<EntityStore> store, Ref<EntityStore> carRef) {
        if (soundEventId == null || store == null || carRef == null || !carRef.isValid()) return;
        try {
            if (SoundEvent.getAssetMap() == null) return;
            int soundIndex = SoundEvent.getAssetMap().getIndex(soundEventId);
            if (soundIndex <= 0) {
                LOGGER.atWarning().atMostEvery(1, TimeUnit.MINUTES)
                        .log("SimTale: vehicle sound event %s is missing", soundEventId);
                return;
            }
            TransformComponent transform =
                    store.getComponent(carRef, TransformComponent.getComponentType());
            if (transform == null) return;
            // The vehicle is mounted through a custom packet, so the client does not always treat
            // the NPC as a sound source. Send directly to the riders; this also makes engine and
            // horn effects reliable at the driver's seat.
            CalhambequeComponent car = store.getComponent(
                    carRef, com.cookieukw.SimTale.SimTale.CALHAMBEQUE_COMPONENT_TYPE);
            var driver = car == null ? null : playToRider(car.driverUuid, soundIndex, store);
            var passenger = car == null ? null : playToRider(car.passengerUuid, soundIndex, store);
            var position = transform.getPosition();
            SoundUtil.playSoundEvent3d(soundIndex, SoundCategory.SFX, position.x, position.y, position.z,
                    listener -> !listener.equals(driver) && !listener.equals(passenger), store);
        } catch (RuntimeException exception) {
            LOGGER.atWarning().atMostEvery(1, TimeUnit.MINUTES).withCause(exception)
                    .log("SimTale: could not play vehicle sound %s", soundEventId);
        }
    }

    private static Ref<EntityStore> playToRider(java.util.UUID uuid, int soundIndex,
                                                Store<EntityStore> store) {
        if (uuid == null) return null;
        Ref<EntityStore> riderRef = store.getExternalData().getRefFromUUID(uuid);
        if (riderRef == null || !riderRef.isValid()) return null;
        PlayerRef playerRef = store.getComponent(riderRef, PlayerRef.getComponentType());
        if (playerRef == null) return null;
        // 2D-to-player is deliberate: the rider is attached by a custom MountNPC packet and
        // therefore does not always have a server transform at the car's sound-source position.
        SoundUtil.playSoundEvent2dToPlayer(playerRef, soundIndex, SoundCategory.SFX);
        return riderRef;
    }
}
