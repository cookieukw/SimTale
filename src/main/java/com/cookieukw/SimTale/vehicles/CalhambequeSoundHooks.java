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
 * <p>Engine sounds are finite clips. Each clip must finish before the next one starts,
 * regardless of world tick rate or engine speed.</p>
 */
public final class CalhambequeSoundHooks {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final long HORN_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(450);
    private static final int ENGINE_SEGMENT_MS = 1000;
    private static final int ENGINE_START_MS = 3000;
    private static final int ENGINE_STOP_MS = 2000;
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
        long now = System.nanoTime();
        if (ThreadLocalRandom.current().nextFloat() < ENGINE_START_FAILURE_CHANCE) {
            if (engineClipFinished(car, now) && !car.engineStopSoundPending) {
                playEngineClip("EngineFailedStart", ENGINE_STOP_MS, now, store, carRef, car);
            }
            return false;
        }

        car.engineStopSoundPending = false;
        if (engineClipFinished(car, now)) {
            playEngineClip("EngineStart", ENGINE_START_MS, now, store, carRef, car);
        }
        return true;
    }

    public static void engineStopped(Store<EntityStore> store, Ref<EntityStore> carRef,
                                     CalhambequeComponent car) {
        long now = System.nanoTime();
        if (engineClipFinished(car, now)) {
            playEngineClip("EngineStop", ENGINE_STOP_MS, now, store, carRef, car);
        } else {
            car.engineStopSoundPending = true;
        }
    }

    public static void hornPressed(Store<EntityStore> store, Ref<EntityStore> carRef,
                                   CalhambequeComponent car) {
        car.hornHeld = true;
        playHornIfReady(System.nanoTime(), store, carRef, car);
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
        long audioNow = System.nanoTime();
        if (car.hornHeld) playHornIfReady(audioNow, store, carRef, car);
        if (engineClipFinished(car, audioNow)) {
            if (car.engineRunning) {
                playEngineClip(engineEvent(car), ENGINE_SEGMENT_MS, audioNow, store, carRef, car);
            } else if (car.engineStopSoundPending) {
                car.engineStopSoundPending = false;
                playEngineClip("EngineStop", ENGINE_STOP_MS, audioNow, store, carRef, car);
            }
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

    private static boolean engineClipFinished(CalhambequeComponent car, long now) {
        return car.engineSoundDurationNanos == 0
                || now - car.engineSoundStartedNanos >= car.engineSoundDurationNanos;
    }

    private static void playHornIfReady(long now, Store<EntityStore> store, Ref<EntityStore> carRef,
                                       CalhambequeComponent car) {
        if (car.lastHonkNanos != Long.MIN_VALUE && now - car.lastHonkNanos < HORN_INTERVAL_NANOS) return;
        play("Horn", store, carRef);
        car.lastHonkNanos = now;
    }

    private static void playEngineClip(String event, int durationMs, long now, Store<EntityStore> store,
                                       Ref<EntityStore> carRef, CalhambequeComponent car) {
        play(event, store, carRef);
        car.engineSoundStartedNanos = now;
        car.engineSoundDurationNanos = TimeUnit.MILLISECONDS.toNanos(durationMs);
    }

    private static String engineEvent(CalhambequeComponent car) {
        float speed = Math.abs(car.speed);
        if (speed >= 10.0f) return "EngineHigh";
        if (speed >= 5.0f) return "EngineMedium";
        if (car.acceleratorHeld || speed > 0.25f) return "EngineLow";
        return "EngineIdle";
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
