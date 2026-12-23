package com.cookieukw.SimTale.vehicles;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.UUID;

/**
 * Component holding state and physics variables for the 1930s Calhambeque vintage car.
 */
public class CalhambequeComponent implements Component<EntityStore> {

    public static final BuilderCodec<CalhambequeComponent> CODEC = BuilderCodec.builder(CalhambequeComponent.class, CalhambequeComponent::new)
            /* Read and dropped, never written. A driver saved with the world came back after a
            reload with nobody actually mounted on the client, and the physics system kept pulling
            that player into the seat every tick with no way out. Riding does not survive a save;
            the player just gets in again. The key stays so older saves still decode. */
            .append(new KeyedCodec<>("DriverUuid", Codec.STRING),
                    (c, s) -> c.driverUuid = null,
                    c -> null)
            .add()
            // A world reload leaves the car parked with nobody at the wheel.
            .append(new KeyedCodec<>("Speed", Codec.FLOAT),
                    (c, s) -> c.speed = 0f,
                    c -> null)
            .add()
            .append(new KeyedCodec<>("EngineRunning", Codec.BOOLEAN),
                    (c, s) -> c.engineRunning = false,
                    c -> null)
            .add()
            .build();

    public UUID driverUuid;
    public UUID passengerUuid;
    public float speed = 0f;
    public float steerAngle = 0f;
    public float velocityY = 0f;
    public boolean engineRunning = false;
    public boolean headlightsOn = false;
    /** Held native input state; deliberately not persisted across a save/reload. */
    public boolean acceleratorHeld = false;
    public boolean brakeHeld = false;
    public boolean steerLeftHeld = false;
    public boolean steerRightHeld = false;
    public boolean handbrakeHeld = false;
    public boolean hornHeld = false;
    public boolean nativePedals;
    public boolean nativeSteering;
    public boolean nativeHandbrake;
    public boolean handbrakeSoundActive;
    public long lastHonkNanos = Long.MIN_VALUE;
    public long engineSoundStartedNanos;
    public long engineSoundDurationNanos;
    public boolean engineStopSoundPending;
    public long lastBrakeSoundTick = Long.MIN_VALUE;
    public boolean reverseGearEngaged = false;

    /*
    Not saved: tuning bookkeeping for the physics system. The seats are no longer stored here;
    they come from CalhambequeGeometry for the car's current scale.
    */
    /** CalhambequeGeometry.version() last applied to this car (scale and rider anchors). */
    public int appliedTuneVersion = -1;
    /** Scale last requested through SimNPCFactory.applyModel, so it is not re-sent every tick. */
    public float requestedScale = 0f;

    public CalhambequeComponent() {
    }

    public boolean hasDriver() {
        return driverUuid != null;
    }

    public boolean isReversing() {
        return speed < 0f || (speed == 0f && engineRunning
                && brakeHeld && !acceleratorHeld && !handbrakeHeld);
    }

    @Override
    public Component<EntityStore> clone() {
        CalhambequeComponent copy = new CalhambequeComponent();
        copy.driverUuid = this.driverUuid;
        copy.passengerUuid = this.passengerUuid;
        copy.speed = this.speed;
        copy.steerAngle = this.steerAngle;
        copy.velocityY = this.velocityY;
        copy.engineRunning = this.engineRunning;
        copy.headlightsOn = this.headlightsOn;
        copy.acceleratorHeld = this.acceleratorHeld;
        copy.brakeHeld = this.brakeHeld;
        copy.steerLeftHeld = this.steerLeftHeld;
        copy.steerRightHeld = this.steerRightHeld;
        copy.handbrakeHeld = this.handbrakeHeld;
        copy.hornHeld = this.hornHeld;
        copy.nativePedals = this.nativePedals;
        copy.nativeSteering = this.nativeSteering;
        copy.nativeHandbrake = this.nativeHandbrake;
        copy.handbrakeSoundActive = this.handbrakeSoundActive;
        copy.lastHonkNanos = this.lastHonkNanos;
        copy.engineSoundStartedNanos = this.engineSoundStartedNanos;
        copy.engineSoundDurationNanos = this.engineSoundDurationNanos;
        copy.engineStopSoundPending = this.engineStopSoundPending;
        copy.lastBrakeSoundTick = this.lastBrakeSoundTick;
        copy.reverseGearEngaged = this.reverseGearEngaged;
        copy.appliedTuneVersion = this.appliedTuneVersion;
        copy.requestedScale = this.requestedScale;
        return copy;
    }

    public void clearInputState() {
        acceleratorHeld = false;
        brakeHeld = false;
        steerLeftHeld = false;
        steerRightHeld = false;
        handbrakeHeld = false;
        hornHeld = false;
        nativePedals = false;
        nativeSteering = false;
        nativeHandbrake = false;
        handbrakeSoundActive = false;
        steerAngle = 0f;
        lastBrakeSoundTick = Long.MIN_VALUE;
        reverseGearEngaged = false;
    }
}
