package org.firstinspires.ftc.teamcode.sim;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.AutoAim;
import org.firstinspires.ftc.teamcode.shared.AutoPaths;
import org.firstinspires.ftc.teamcode.shared.DriverInput;
import org.firstinspires.ftc.teamcode.shared.FieldConstants;
import org.firstinspires.ftc.teamcode.shared.PedroTuning;
import org.firstinspires.ftc.teamcode.shared.TeleopDrive;
import org.firstinspires.ftc.teamcode.sim.game.GameWorld;
import org.firstinspires.ftc.teamcode.sim.game.RobotMechanisms;

import java.util.List;

/**
 * Simüle edilen robot + saha. Bir döngüde ne olacağını step() belirler;
 * SimMain bunu gerçek zamanlı çalıştırır, testler ise sahte kumanda girdisiyle.
 *
 * Kumanda:
 *   Sol çubuk / sağ çubuk : sürüş (TeleopDrive)
 *   RT (basılı)           : intake
 *   RB (basılı)           : otomatik nişan + atış (robot kendi HIVE'ına döner, RPM'i mesafeden seçer)
 *   X                     : robotun önüne 4 POLLEN bırak (antrenman)
 *   Y                     : robotu ve sahayı sıfırla
 *   A / B                 : örnek otonomu başlat / iptal et
 *   D-pad sol / sağ       : kırmızı / mavi ittifak
 */
public class SimRobot {
    /** Atış yapmıyorken flywheel'in bekleme hızı (Superstructure.flywheelIdleRPM ile aynı). */
    public static double FLYWHEEL_IDLE_RPM = 2800.0;

    public final MecanumPhysics physics;
    public final SimDrivetrain drivetrain;
    public final Follower follower;
    public final TeleopDrive teleop = new TeleopDrive();
    public final AutoAim autoAim = new AutoAim();
    public final GameWorld world = new GameWorld();
    public final RobotMechanisms mechanisms = new RobotMechanisms(world);

    public Alliance alliance;
    private final List<Path> auto = AutoPaths.exampleAuto();
    private int pathIndex = -1;
    private boolean aiming = false;
    /** Otonomda atış aşaması: >0 iken robot yerinde durup atar */
    private double autoShootTime = -1;
    private double autoEmptyTime = 0;
    /** Otonomda bir atış aşaması en fazla bu kadar sürer (s) */
    public static double AUTO_SHOOT_TIMEOUT = 3.0;

    public SimRobot(Alliance alliance) {
        this.alliance = alliance;
        Pose start = AutoPaths.START;
        physics = new MecanumPhysics(start);
        drivetrain = new SimDrivetrain(physics);
        follower = new Follower(new SimLocalizer(physics), drivetrain, new Foresight(PedroTuning.foresightConfig));
        follower.setPose(start);
        mechanisms.preload(start);
    }

    public List<Path> autoPaths() { return auto; }
    public int pathIndex() { return pathIndex; }
    public boolean isAiming() { return aiming; }

    /** Kendi HIVE'ımızın şu an yukarı bakan CELL'inin merkezi. */
    public double[] aimTarget() {
        return FieldConstants.cellCenter(alliance, world.hive(alliance).upCell());
    }

    public void resetAll() {
        Pose start = AutoPaths.START;
        physics.setPose(start);
        follower.setPose(start);
        world.reset();
        mechanisms.dropAll();
        mechanisms.preload(start);
        pathIndex = -1;
    }

    public void startAuto() {
        resetAll();
        pathIndex = 0;
        autoShootTime = -1;
        follower.follow(auto.get(0));
    }

    private void nextAutoPath() {
        autoShootTime = -1;
        pathIndex++;
        if (pathIndex < auto.size()) follower.follow(auto.get(pathIndex));
        else pathIndex = -1;
    }

    /**
     * Bir döngü.
     * @param autoOnly true ise kumanda yok sayılır ve otonom sürekli tekrarlanır
     * @return bu döngüde olan önemli olaylar (konsola yazmak için)
     */
    public List<String> step(DriverInput in, double dt, boolean autoOnly) {
        // --- Tuşlar ---
        if (in.dpadLeftPressed()) alliance = Alliance.RED;
        if (in.dpadRightPressed()) alliance = Alliance.BLUE;
        if (in.yPressed()) resetAll();
        if (in.xPressed()) dropPollenInFront(4);
        if (in.aPressed() || (autoOnly && pathIndex < 0)) startAuto();
        if (pathIndex >= 0 && !autoOnly && (in.bPressed() || in.sticksActive(0.2))) pathIndex = -1;

        // --- Sürüş ---
        Pose pose = follower.pose();
        aiming = false;
        double flywheelTarget = FLYWHEEL_IDLE_RPM;
        boolean allowFeed = false;

        boolean autoIntake = false;
        if (pathIndex >= 0) {
            autoIntake = AutoPaths.contains(AutoPaths.INTAKE_DURING, pathIndex);
            if (autoShootTime >= 0) {
                // Atış aşaması: follower son noktayı tutar, shooter mesafeye göre atar
                aiming = true;
                autoShootTime += dt;
                autoAim.update(pose, aimTarget(), dt);
                flywheelTarget = autoAim.targetRpm();
                double[] v = physics.fieldVelocity();
                boolean stopped = Math.hypot(v[0], v[1]) < 2.0 && Math.abs(v[2]) < 0.1;
                allowFeed = autoAim.isAimed() && autoAim.inRange() && stopped;
                autoEmptyTime = mechanisms.storedCount() == 0 ? autoEmptyTime + dt : 0;
                if (autoEmptyTime > 0.5 || autoShootTime > AUTO_SHOOT_TIMEOUT) nextAutoPath();
            } else if (!follower.isBusy()) {
                if (AutoPaths.contains(AutoPaths.SHOOT_AFTER, pathIndex)) {
                    autoShootTime = 0;
                    autoEmptyTime = 0;
                } else {
                    nextAutoPath();
                }
            } else if (AutoPaths.contains(AutoPaths.SHOOT_AFTER, pathIndex)) {
                // Atış noktasına giderken flywheel'i önceden hızlandır
                flywheelTarget = autoAim.targetRpm() > 0 ? autoAim.targetRpm() : FLYWHEEL_IDLE_RPM;
            }
        } else if (!autoOnly) {
            Double turnOverride = null;
            if (in.rightBumper) {
                aiming = true;
                turnOverride = autoAim.update(pose, aimTarget(), dt);
                flywheelTarget = autoAim.targetRpm();
                allowFeed = autoAim.isAimed() && autoAim.inRange();
            } else {
                autoAim.reset();
            }
            teleop.update(follower, in, turnOverride);
        }

        // --- Pedro + fizik + oyun ---
        follower.update(dt);
        int steps = Math.max(1, (int) Math.round(dt / SimConfig.PHYSICS_STEP));
        for (int i = 0; i < steps; i++) {
            physics.step(dt / steps);
            world.update(dt / steps);
        }
        pose = physics.pose();
        world.pushBallsFromRobot(pose.x(), pose.y(), SimConfig.ROBOT_HALF_SIZE);
        boolean intake = pathIndex >= 0 ? autoIntake : (!autoOnly && in.rightTrigger > 0.3);
        mechanisms.update(pose, physics.fieldVelocity(), intake, flywheelTarget, allowFeed, dt);

        return world.drainEvents();
    }

    private void dropPollenInFront(int count) {
        Pose p = follower.pose();
        double cos = Math.cos(p.heading()), sin = Math.sin(p.heading());
        for (int i = 0; i < count; i++) {
            double forward = 24, left = (i - (count - 1) / 2.0) * 5;
            world.spawn(org.firstinspires.ftc.teamcode.sim.game.Ball.Type.POLLEN,
                    p.x() + forward * cos - left * sin, p.y() + forward * sin + left * cos);
        }
    }
}
