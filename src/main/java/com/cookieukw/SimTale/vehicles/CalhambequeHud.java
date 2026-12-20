package com.cookieukw.SimTale.vehicles;

import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/** Driving overlay showing the vehicle's speed and current control positions. */
public final class CalhambequeHud extends CustomUIHud {

    public static final String KEY = "simtale:calhambeque-driving";

    private record Display(int speed, int steering, boolean reverse, boolean brake,
                           boolean accelerator, boolean handbrake) {}

    private Display display = new Display(0, 0, false, false, false, false);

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
        Display next = new Display(Math.round(Math.abs(car.speed) * 3.6f),
                (car.steerRightHeld ? 1 : 0) - (car.steerLeftHeld ? 1 : 0),
                car.isReversing(), car.brakeHeld, car.acceleratorHeld, car.handbrakeHeld);
        if (display.equals(next)) return;
        display = next;

        UICommandBuilder builder = new UICommandBuilder();
        setValues(builder);
        update(false, builder);
    }

    private void setValues(UICommandBuilder builder) {
        builder.set("#CarSpeed.Text", display.speed() + " km/h");
        builder.set("#SteeringWheelCenter.Visible", display.steering() == 0);
        builder.set("#SteeringWheelLeft.Visible", display.steering() < 0);
        builder.set("#SteeringWheelRight.Visible", display.steering() > 0);
        builder.set("#GearShifterDrive.Visible", !display.reverse());
        builder.set("#GearShifterReverse.Visible", display.reverse());
        builder.set("#BrakePedalNormal.Visible", !display.brake());
        builder.set("#BrakePedalPressed.Visible", display.brake());
        builder.set("#AcceleratorPedalNormal.Visible", !display.accelerator());
        builder.set("#AcceleratorPedalPressed.Visible", display.accelerator());
        builder.set("#HandbrakeNormal.Visible", !display.handbrake());
        builder.set("#HandbrakePressed.Visible", display.handbrake());
    }
}
