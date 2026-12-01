package org.firstinspires.ftc.teamcode.shared;

import com.pedropathing.math.Pose;

/**
 * Otomatik nişan: sürücü robotu sürerken robotun ön yüzünü hedefe çevirir
 * ve mesafeye göre flywheel RPM'ini seçer.
 */
public class AutoAim {
    public static double TURN_KP = 1.6;
    public static double TURN_KD = 0.08;
    public static double MAX_TURN = 0.8;

    private double targetHeading;
    private double error;
    private double rpm;
    private double distance;
    private double lastError = Double.NaN;

    /** Her döngüde çağır. Döndürdüğü değer TeleopDrive'a dönüş komutu olarak verilir. */
    public double update(Pose robot, double[] target, double dt) {
        targetHeading = ShotCalculator.headingTo(robot, target);
        error = ShotCalculator.angleError(targetHeading, robot.heading());
        distance = ShotCalculator.distance(robot, target);
        rpm = ShotCalculator.rpmForDistance(distance);

        double derivative = Double.isNaN(lastError) || dt <= 0 ? 0.0 : (error - lastError) / dt;
        lastError = error;
        double turn = TURN_KP * error + TURN_KD * derivative;
        return Math.max(-MAX_TURN, Math.min(MAX_TURN, turn));
    }

    public void reset() {
        lastError = Double.NaN;
    }

    public boolean isAimed() {
        return Math.abs(Math.toDegrees(error)) < ShotCalculator.AIM_TOLERANCE_DEG;
    }

    public boolean inRange() {
        return distance >= ShotCalculator.MIN_SHOT_DISTANCE;
    }

    public double targetRpm() { return rpm; }
    public double distance() { return distance; }
    public double errorDegrees() { return Math.toDegrees(error); }
}
