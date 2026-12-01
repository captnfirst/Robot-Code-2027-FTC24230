package org.firstinspires.ftc.teamcode.sim.game;

import com.pedropathing.math.Pose;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Robotun intake + depo + feeder + sabit açılı shooter'ı.
 * Intake robotun önünde; içeride en fazla CAPACITY top tutulur.
 */
public class RobotMechanisms {
    // ---- Intake ----
    public static int CAPACITY = 4;
    /** Robot merkezinden intake ağzına kadar (inç) ve ağız genişliği */
    public static double INTAKE_FRONT = 9.0;
    public static double INTAKE_REACH = 4.0;
    public static double INTAKE_HALF_WIDTH = 7.0;
    /** İki top alma arasındaki en kısa süre (s) */
    public static double INTAKE_INTERVAL = 0.12;

    // ---- Shooter (sabit açı) ----
    public static double LAUNCH_ANGLE_DEG = 55.0;
    public static double LAUNCH_HEIGHT = 15.0;
    /** Flywheel tekerlek çapı (inç). 96 mm goBILDA tekerlek ~3.78 */
    public static double WHEEL_DIAMETER = 3.78;
    /** Top çıkış hızı / tekerlek yüzey hızı. Gerçek atışlarla ayarla. */
    public static double EXIT_EFFICIENCY = 0.35;
    /** İki atış arası feeder süresi (s) */
    public static double FEED_PERIOD = 0.22;
    /** Gerçekçilik için atış saçılması: hız (oran) ve yön (derece) standart sapması. 0 = kusursuz. */
    public static double SHOT_SPEED_NOISE = 0.01;
    public static double SHOT_HEADING_NOISE_DEG = 0.6;

    private final java.util.Random random = new java.util.Random(6459);

    private final GameWorld world;
    private final FlywheelSim flywheel = new FlywheelSim();
    private final Deque<Ball> stored = new ArrayDeque<>();
    private double intakeCooldown = 0;
    private double feedCooldown = 0;
    private boolean intakeOn = false;
    private boolean feeding = false;
    private int shotsFired = 0;

    public RobotMechanisms(GameWorld world) {
        this.world = world;
    }

    /** Maç başı: robota 4 POLLEN yükle. */
    public void preload(Pose robot) {
        stored.clear();
        for (int i = 0; i < CAPACITY; i++) {
            Ball b = world.spawn(Ball.Type.POLLEN, robot.x(), robot.y());
            b.state = Ball.State.HELD;
            stored.add(b);
        }
        layoutStored(robot);
    }

    /**
     * @param robot       robot konumu
     * @param fieldVel    robotun saha eksenindeki hızı {vx, vy, omega} (atış topa eklenir)
     * @param intake      intake çalışsın mı
     * @param flywheelRpm flywheel hedef RPM
     * @param allowFeed   feeder top verebilir mi (nişan tamam, menzil uygun)
     */
    public void update(Pose robot, double[] fieldVel, boolean intake, double flywheelRpm, boolean allowFeed, double dt) {
        intakeOn = intake;
        flywheel.setTarget(flywheelRpm);
        flywheel.update(dt);
        intakeCooldown -= dt;
        feedCooldown -= dt;

        if (intakeOn && stored.size() < CAPACITY && intakeCooldown <= 0) {
            Ball picked = findIntakeBall(robot);
            if (picked != null) {
                picked.state = Ball.State.HELD;
                picked.vx = picked.vy = picked.vz = 0;
                stored.add(picked);
                intakeCooldown = INTAKE_INTERVAL;
            }
        }

        feeding = allowFeed && !stored.isEmpty() && flywheel.atSetpoint();
        if (feeding && feedCooldown <= 0) {
            launch(stored.poll(), robot, fieldVel);
            feedCooldown = FEED_PERIOD;
        }

        layoutStored(robot);
    }

    private Ball findIntakeBall(Pose robot) {
        double cos = Math.cos(robot.heading()), sin = Math.sin(robot.heading());
        for (Ball b : world.balls()) {
            if (b.state != Ball.State.FLOOR) continue;
            double dx = b.x - robot.x(), dy = b.y - robot.y();
            double forward = dx * cos + dy * sin;
            double left = -dx * sin + dy * cos;
            if (forward >= INTAKE_FRONT - 1 && forward <= INTAKE_FRONT + INTAKE_REACH + b.radius()
                    && Math.abs(left) <= INTAKE_HALF_WIDTH) {
                return b;
            }
        }
        return null;
    }

    private void launch(Ball b, Pose robot, double[] fieldVel) {
        double speed = exitSpeed(flywheel.rpm()) * (1 + random.nextGaussian() * SHOT_SPEED_NOISE);
        double heading = robot.heading() + Math.toRadians(random.nextGaussian() * SHOT_HEADING_NOISE_DEG);
        double angle = Math.toRadians(LAUNCH_ANGLE_DEG);
        double horizontal = speed * Math.cos(angle);
        b.state = Ball.State.AIR;
        b.x = robot.x();
        b.y = robot.y();
        b.z = LAUNCH_HEIGHT;
        b.vx = horizontal * Math.cos(heading) + fieldVel[0];
        b.vy = horizontal * Math.sin(heading) + fieldVel[1];
        b.vz = speed * Math.sin(angle);
        b.shotId = world.newShotId();
        flywheel.onShot();
        shotsFired++;
    }

    /** Flywheel RPM'inden top çıkış hızı (inç/s). */
    public static double exitSpeed(double rpm) {
        return EXIT_EFFICIENCY * Math.PI * WHEEL_DIAMETER * rpm / 60.0;
    }

    /** Şu anki RPM ile atılsa topun izleyeceği yol: {x, y, z} noktaları (HIVE'a girişi yok sayar). */
    public List<double[]> predictedArc(Pose robot, double[] fieldVel) {
        List<double[]> pts = new ArrayList<>();
        double speed = exitSpeed(flywheel.rpm());
        double angle = Math.toRadians(LAUNCH_ANGLE_DEG);
        double vx = speed * Math.cos(angle) * Math.cos(robot.heading()) + fieldVel[0];
        double vy = speed * Math.cos(angle) * Math.sin(robot.heading()) + fieldVel[1];
        double vz = speed * Math.sin(angle);
        double x = robot.x(), y = robot.y(), z = LAUNCH_HEIGHT;
        double dt = 0.02;
        for (int i = 0; i < 150 && z >= 0; i++) {
            pts.add(new double[]{x, y, z});
            x += vx * dt;
            y += vy * dt;
            vz -= GameWorld.GRAVITY * dt;
            z += vz * dt;
        }
        return pts;
    }

    /** Depodaki topları robotun içinde gösterir. */
    private void layoutStored(Pose robot) {
        double cos = Math.cos(robot.heading()), sin = Math.sin(robot.heading());
        int i = 0;
        for (Ball b : stored) {
            double forward = 4 - i * 3.2;
            b.x = robot.x() + forward * cos;
            b.y = robot.y() + forward * sin;
            b.z = 6 + i * 0.5;
            i++;
        }
    }

    public void dropAll() {
        for (Ball b : stored) {
            b.state = Ball.State.FLOOR;
            b.z = b.radius();
        }
        stored.clear();
    }

    public int storedCount() { return stored.size(); }
    public FlywheelSim flywheel() { return flywheel; }
    public boolean isIntakeOn() { return intakeOn; }
    public boolean isFeeding() { return feeding; }
    public int shotsFired() { return shotsFired; }
}
