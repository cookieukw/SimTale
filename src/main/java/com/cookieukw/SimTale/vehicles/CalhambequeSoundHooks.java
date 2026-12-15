package com.cookieukw.SimTale.vehicles;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.universe.world.World;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Audio integration for the Calhambeque.
 *
 * <p>The supplied files are registered as Hytale sound events. Engine loops are played as
 * short, authored segments and refreshed before they end; this avoids leaving an uncontrollable
 * client-side loop running after the engine is switched off. The horn uses the same overlap-safe
 * pulse while the native H action remains held.</p>
 */
public final class CalhambequeSoundHooks {

    private static final int HORN_REPEAT_TICKS = 6;
    private static final int ENGINE_REFRESH_TICKS = 190;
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
            play("SimTale/EngineFailedStart", store, carRef);
            car.engineSoundMode = null;
            car.lastEngineSoundTick = Long.MIN_VALUE;
            return false;
        }

        play("SimTale/EngineStart", store, carRef);
        // Let the next physics tick layer the low-volume idle under the ignition tail.
        car.engineSoundMode = null;
        car.lastEngineSoundTick = Long.MIN_VALUE;
        return true;
    }

    public static void engineStopped(Store<EntityStore> store, Ref<EntityStore> carRef,
                                     CalhambequeComponent car) {
        play("SimTale/EngineStop", store, carRef);
        car.engineSoundMode = null;
        car.lastEngineSoundTick = Long.MIN_VALUE;
    }

    public static void hornPressed(Store<EntityStore> store, Ref<EntityStore> carRef,
                                   CalhambequeComponent car) {
        car.hornHeld = true;
        play("SimTale/Horn", store, carRef);
        car.lastHonkTick = tick(store);
    }

    public static void hornReleased(CalhambequeComponent car) {
        car.hornHeld = false;
    }

    public static void handbrakeOn(Store<EntityStore> store, Ref<EntityStore> carRef,
                                   CalhambequeComponent car) {
        play("SimTale/HandbrakeOn", store, carRef);
        if (Math.abs(car.speed) > 3.0f) play("SimTale/BrakeHard", store, carRef);
    }

    public static void handbrakeOff(Store<EntityStore> store, Ref<EntityStore> carRef) {
        play("SimTale/HandbrakeOff", store, carRef);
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
            play("SimTale/Horn", store, carRef);
            car.lastHonkTick = now;
        }

        if (car.engineRunning) {
            String mode = engineMode(car);
            if (!mode.equals(car.engineSoundMode)
                    || now - car.lastEngineSoundTick >= ENGINE_REFRESH_TICKS) {
                play("SimTale/Engine" + capitalize(mode), store, carRef);
                car.engineSoundMode = mode;
                car.lastEngineSoundTick = now;
            }
        } else {
            car.engineSoundMode = null;
            car.lastEngineSoundTick = Long.MIN_VALUE;
        }

        if (car.brakeHeld && Math.abs(car.speed) > 0.25f
                && now - car.lastBrakeSoundTick >= BRAKE_REPEAT_TICKS) {
            play("SimTale/BrakeSoft", store, carRef);
            car.lastBrakeSoundTick = now;
        }

        boolean reverse = car.speed < -0.05f
                || (car.engineRunning && car.brakeHeld && Math.abs(car.speed) <= 0.05f);
        if (reverse != car.reverseGearEngaged) {
            play(reverse ? "SimTale/ReverseGear" : "SimTale/GearShift", store, carRef);
            car.reverseGearEngaged = reverse;
        }
    }

    /** Headlight clicks were not supplied, so this remains intentionally silent. */
    public static void headlightsToggled(CalhambequeComponent car, boolean on) {
        // Extension point for a future switch sound.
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
            // IndexedLookupTableAssetMap uses MIN_VALUE for a missing key. Zero is the engine's
            // empty event, but the direct-to-player overload also handles that consistently.
            if (soundIndex == Integer.MIN_VALUE) return;
            TransformComponent transform =
                    store.getComponent(carRef, TransformComponent.getComponentType());
            if (transform == null) return;
            // The vehicle is mounted through a custom packet, so the client does not always treat
            // the NPC as a sound source. Send directly to the riders; this also makes engine and
            // horn effects reliable at the driver's seat.
            CalhambequeComponent car = store.getComponent(
                    carRef, com.cookieukw.SimTale.SimTale.CALHAMBEQUE_COMPONENT_TYPE);
            boolean sentToRider = false;
            if (car != null) {
                sentToRider |= playToRider(car.driverUuid, soundEventId, store);
                sentToRider |= playToRider(car.passengerUuid, soundEventId, store);
            }
            if (!sentToRider) {
                SoundUtil.playSoundEvent3d(soundIndex, SoundCategory.SFX, transform.getPosition(), store);
            }
        } catch (Throwable ignored) {
            // Audio must never break driving physics.
        }
    }

    private static boolean playToRider(java.util.UUID uuid, String soundEventId,
                                       Store<EntityStore> store) {
        if (uuid == null) return false;
        Ref<EntityStore> riderRef = store.getExternalData().getRefFromUUID(uuid);
        if (riderRef == null || !riderRef.isValid()) return false;
        PlayerRef playerRef = store.getComponent(riderRef, PlayerRef.getComponentType());
        if (playerRef == null) return false;
        // 2D-to-player is deliberate: the rider is attached by a custom MountNPC packet and
        // therefore does not always have a server transform at the car's sound-source position.
        SoundUtil.playSoundEvent2dToPlayer(playerRef, soundEventId, SoundCategory.SFX);
        return true;
    }
}
