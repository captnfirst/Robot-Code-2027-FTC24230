package org.firstinspires.ftc.teamcode.sim.game;

/**
 * Flywheel: robottaki Flywheel.java / WVelocityGroup ile AYNI kontrol yasası ve kazançlar
 *   volt = kS*sign(hedef) + kV*hedef + kP*(hedef - hız),  güç = volt / 12  (-1..1)
 * ve bunun sürdüğü basit bir motor modeli.
 *
 * Flywheel.java'daki kazançları değiştirirsen buradakileri de aynı yap.
 */
public class FlywheelSim {
    // ---- Flywheel.java'daki kazançlar ----
    public static double KP = 0.03;
    public static double KS = 0.000366;
    public static double KV = 0.0024;
    /**
     * Feeder'ın top vermesi için flywheel'in hedefe ne kadar yakın olması gerektiği (RPM).
     * DİKKAT: Robottaki Flywheel.IsAtSetpoint() 100 kullanıyor. Simde 100 ile atış hedefin
     * altındaki bir RPM'de başlıyor ve özellikle ilk toplar CELL'in önüne kısa düşüyor;
     * 40 ile isabet belirgin artıyor. Bunu gerçek robotta da dene.
     */
    public static double SETPOINT_TOLERANCE = 40.0;

    // ---- Fiziksel model ----
    /** Gerçek motor sabiti (V / flywheel RPM). KV ile birebir aynı değil: P kazancı işe yarasın. */
    public static double MOTOR_KV = 0.00248;
    /** Hızlanma zaman sabiti (s): ağır flywheel = büyük değer */
    public static double TIME_CONSTANT = 0.5;
    /** Her atışta flywheel'in kaybettiği hız oranı */
    public static double SHOT_SPEED_LOSS = 0.06;

    private double rpm = 0;
    private double target = 0;
    private double power = 0;

    public void setTarget(double rpm) {
        target = rpm;
    }

    public void update(double dt) {
        double sign = Math.signum(target);
        double volts = KS * (sign == 0 ? 1.0 : sign) + KV * target + KP * (target - rpm);
        power = Math.max(-1, Math.min(1, volts / 12.0));
        double steady = power * 12.0 / MOTOR_KV;
        rpm += (steady - rpm) * (1 - Math.exp(-dt / TIME_CONSTANT));
    }

    public void onShot() {
        rpm *= 1 - SHOT_SPEED_LOSS;
    }

    public boolean atSetpoint() {
        return Math.abs(rpm - target) <= SETPOINT_TOLERANCE;
    }

    public double rpm() { return rpm; }
    public double target() { return target; }
    public double power() { return power; }
}
