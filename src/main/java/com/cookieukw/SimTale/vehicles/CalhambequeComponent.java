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
            .append(new KeyedCodec<>("Speed", Codec.FLOAT),
                    (c, s) -> c.speed = s != null ? s : 0f,
                    c -> c.speed)
            .add()
            .append(new KeyedCodec<>("EngineRunning", Codec.BOOLEAN),
                    (c, s) -> c.engineRunning = s != null ? s : false,
                    c -> c.engineRunning)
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
    public long lastHonkTick = 0L;
    public long lastEngineSoundTick = Long.MIN_VALUE;
    public long lastBrakeSoundTick = Long.MIN_VALUE;
    public String engineSoundMode = null;
    public boolean reverseGearEngaged = false;
    public String currentAnim = null;

    /*
    Not saved: tuning bookkeeping for the physics system. The seats are no longer stored here;
    they come from CalhambequeGeometry for the car's current scale.
    */
    /** CalhambequeGeometry.version() last applied to this car (scale and rider anchors). */
    public int appliedTuneVersion = -1;
    /** Scale last requested through SimNPCFactory.applyModel, so it is not re-sent every tick. */
    public float requestedScale = 0f;
    /** Last movement state sent to the client: 0 parked, 1 forward, 2 reverse (not saved). */
    public int movementState = -1;

    public CalhambequeComponent() {
    }

    public boolean hasDriver() {
        return driverUuid != null;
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
        copy.lastHonkTick = this.lastHonkTick;
        return copy;
    }

    public void clearInputState() {
        acceleratorHeld = false;
        brakeHeld = false;
        steerLeftHeld = false;
        steerRightHeld = false;
        handbrakeHeld = false;
        hornHeld = false;
        steerAngle = 0f;
        engineSoundMode = null;
        reverseGearEngaged = false;
    }
}
