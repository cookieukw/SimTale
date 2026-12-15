package com.cookieukw.SimTale.vehicles;

import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/** Small driving overlay showing only the live vehicle speed. */
public final class CalhambequeHud extends CustomUIHud {

    public static final String KEY = "simtale:calhambeque-driving";

    private float speed;
    private boolean engineRunning;
    private boolean acceleratorHeld;
    private boolean brakeHeld;
    private boolean steerLeftHeld;
    private boolean steerRightHeld;
    private boolean handbrakeHeld;

    public CalhambequeHud(@Nonnull PlayerRef playerRef) {
        super(playerRef, KEY, 20);
    }

    @Override
    protected void build(@Nonnull UICommandBuilder builder) {
        builder.append("Calhambeque/CalhambequeHud.ui");
        setValues(builder);
    }

    public void updateState(CalhambequeComponent car) {
        if (car == null) return;
        speed = car.speed;
        engineRunning = car.engineRunning;
        acceleratorHeld = car.acceleratorHeld;
        brakeHeld = car.brakeHeld;
        steerLeftHeld = car.steerLeftHeld;
        steerRightHeld = car.steerRightHeld;
        handbrakeHeld = car.handbrakeHeld;

        UICommandBuilder builder = new UICommandBuilder();
        setValues(builder);
        update(false, builder);
    }

    private void setValues(UICommandBuilder builder) {
        builder.set("#CarSpeed.Text", Math.round(Math.abs(speed) * 3.6f) + " km/h");
        boolean steeringLeft = steerLeftHeld && !steerRightHeld;
        boolean steeringRight = steerRightHeld && !steerLeftHeld;
        boolean reversing = speed < -0.05f
                || (engineRunning && brakeHeld && Math.abs(speed) <= 0.05f);
        builder.set("#SteeringWheelCenter.Visible", !steeringLeft && !steeringRight);
        builder.set("#SteeringWheelLeft.Visible", steeringLeft);
        builder.set("#SteeringWheelRight.Visible", steeringRight);
        builder.set("#GearShifterDrive.Visible", !reversing);
        builder.set("#GearShifterReverse.Visible", reversing);
        builder.set("#BrakePedalNormal.Visible", !brakeHeld);
        builder.set("#BrakePedalPressed.Visible", brakeHeld);
        builder.set("#AcceleratorPedalNormal.Visible", !acceleratorHeld);
        builder.set("#AcceleratorPedalPressed.Visible", acceleratorHeld);
        builder.set("#HandbrakeNormal.Visible", !handbrakeHeld);
        builder.set("#HandbrakePressed.Visible", handbrakeHeld);
    }
}
