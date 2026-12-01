package org.firstinspires.ftc.teamcode.sim;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.DriverInput;
import org.firstinspires.ftc.teamcode.shared.FieldConstants;
import org.firstinspires.ftc.teamcode.sim.game.Ball;
import org.firstinspires.ftc.teamcode.sim.game.Hive;
import org.firstinspires.ftc.teamcode.sim.log.SimLog;

import java.util.ArrayList;
import java.util.List;

/**
 * Simülasyonun durumunu AdvantageScope'a yazar.
 * Pedro koordinatları (inç, köşe orijin) -> AdvantageScope FTC sahası (metre, merkez orijin).
 */
public final class SimVisualizer {
    private static final double IN = 0.0254;

    private SimVisualizer() {}

    public static void log(SimLog log, SimRobot sim, DriverInput input, boolean gamepadConnected, double loopDt) {
        Pose pose = sim.follower.pose();

        // ---- Sürüş ----
        putPose2d(log, "Drive/Pose", pose);
        log.putDoubleArray("Drive/PedroPose", new double[]{pose.x(), pose.y(), Math.toDegrees(pose.heading())});
        log.putDoubleArray("Drive/FieldVelocity", sim.physics.fieldVelocity());
        log.putDoubleArray("Drive/WheelPowers", sim.physics.wheelPowers());
        log.putString("Follower/Mode", sim.follower.mode().name());
        log.putBoolean("Follower/Busy", sim.follower.isBusy());
        log.putDouble("Auto/PathIndex", sim.pathIndex());
        if (sim.pathIndex() >= 0 && sim.follower.following()) {
            putPose2d(log, "Follower/ClosestPose", sim.follower.closestPose());
            log.putPose2dArray("Follower/CurrentPath", samplePath(sim.follower.currentPath()));
        }
        log.putBoolean("Teleop/FieldCentric", sim.teleop.isFieldCentric());
        log.putString("Alliance", sim.alliance.name());

        // ---- Toplar (3D sahada nesne olarak) ----
        List<double[]> pollen = new ArrayList<>(), red = new ArrayList<>(), blue = new ArrayList<>();
        List<double[]> inFlight = new ArrayList<>();
        for (Ball b : sim.world.balls()) {
            double[] p = pose3d(b.x, b.y, b.z, 0, 0);
            if (b.type == Ball.Type.POLLEN) pollen.add(p);
            else if (b.type == Ball.Type.NECTAR_RED) red.add(p);
            else blue.add(p);
            if (b.state == Ball.State.AIR) inFlight.add(p);
        }
        log.putPose3dArray("Game/Pollen", pollen.toArray(new double[0][]));
        log.putPose3dArray("Game/NectarRed", red.toArray(new double[0][]));
        log.putPose3dArray("Game/NectarBlue", blue.toArray(new double[0][]));
        log.putPose3dArray("Game/InFlight", inFlight.toArray(new double[0][]));

        // ---- Atış ----
        if (sim.isAiming()) {
            List<double[]> arc = new ArrayList<>();
            for (double[] p : sim.mechanisms.predictedArc(pose, sim.physics.fieldVelocity())) {
                arc.add(pose3d(p[0], p[1], p[2], 0, 0));
            }
            log.putPose3dArray("Shooter/PredictedArc", arc.toArray(new double[0][]));
            double[] t = sim.aimTarget();
            log.putPose3d("Shooter/Target", pose3d(t[0], t[1], FieldConstants.CELL_OPENING_HEIGHT_UP, 0, 0));
        } else {
            log.putPose3dArray("Shooter/PredictedArc", new double[0][]);
        }
        log.putBoolean("Shooter/Aiming", sim.isAiming());
        log.putBoolean("Shooter/Aimed", sim.autoAim.isAimed());
        log.putBoolean("Shooter/InRange", sim.autoAim.inRange());
        log.putDouble("Shooter/DistanceInches", sim.autoAim.distance());
        log.putDouble("Shooter/AimErrorDeg", sim.autoAim.errorDegrees());
        log.putDouble("Flywheel/RPM", sim.mechanisms.flywheel().rpm());
        log.putDouble("Flywheel/TargetRPM", sim.mechanisms.flywheel().target());
        log.putDouble("Flywheel/Power", sim.mechanisms.flywheel().power());
        log.putBoolean("Flywheel/AtSetpoint", sim.mechanisms.flywheel().atSetpoint());
        log.putDouble("Robot/StoredBalls", sim.mechanisms.storedCount());
        log.putBoolean("Robot/IntakeOn", sim.mechanisms.isIntakeOn());
        log.putBoolean("Robot/Feeding", sim.mechanisms.isFeeding());
        log.putDouble("Robot/ShotsFired", sim.mechanisms.shotsFired());

        // ---- HIVE'lar ----
        for (Alliance a : Alliance.values()) {
            Hive h = sim.world.hive(a);
            String k = "Hive/" + (a == Alliance.RED ? "Red" : "Blue") + "/";
            double[] c0 = h.cellPosition(0), c1 = h.cellPosition(1);
            double[] pivot = {FieldConstants.hiveX(a), FieldConstants.CENTER, FieldConstants.HIVE_PIVOT_HEIGHT};
            // Kolu çizgi olarak çiz (Trajectory): CELL 0 -> pivot -> CELL 1
            log.putPose3dArray(k + "Beam", new double[][]{
                    pose3d(c0[0], c0[1], c0[2], 0, 0),
                    pose3d(pivot[0], pivot[1], pivot[2], 0, 0),
                    pose3d(c1[0], c1[1], c1[2], 0, 0)});
            // Kolun eğimi (Axes olarak gösterilebilir)
            log.putPose3d(k + "Pivot", pose3d(pivot[0], pivot[1], pivot[2], h.tiltDeg(), 0));
            double[] up = h.upCell() == 0 ? c0 : c1;
            log.putPose3d(k + "UpCell", pose3d(up[0], up[1], up[2], 0, 0));
            log.putDouble(k + "Tips", h.tips());
            log.putDouble(k + "UpCellWeight", h.upWeight());
            log.putDouble(k + "UpCellIndex", h.upCell());
            log.putDouble(k + "Points", h.points());
        }
        log.putDouble("Score/Red", sim.world.hive(Alliance.RED).points());
        log.putDouble("Score/Blue", sim.world.hive(Alliance.BLUE).points());

        // ---- Sim ----
        log.putBoolean("Sim/GamepadConnected", gamepadConnected);
        log.putDoubleArray("Gamepad/Sticks", new double[]{
                input.leftStickX, input.leftStickY, input.rightStickX, input.rightStickY});
        log.putDouble("Sim/LoopMs", loopDt * 1000.0);
    }

    // ---------------------------------------------------------------- dönüşümler

    /** Pedro (inç) -> saha {x, y} (metre) */
    static double[] toFieldXY(double x, double y) {
        double fx = (x - FieldConstants.CENTER) * IN, fy = (y - FieldConstants.CENTER) * IN;
        double r = Math.toRadians(SimConfig.PEDRO_TO_FIELD_ROTATION_DEG);
        return new double[]{fx * Math.cos(r) - fy * Math.sin(r), fx * Math.sin(r) + fy * Math.cos(r)};
    }

    /**
     * Pose3d {x, y, z, qw, qx, qy, qz}: Pedro konumu (inç) + Pedro X ekseni etrafında eğim
     * (HIVE kolu için) + yaw.
     */
    static double[] pose3d(double x, double y, double z, double tiltAboutXDeg, double yaw) {
        double[] f = toFieldXY(x, y);
        double r = Math.toRadians(SimConfig.PEDRO_TO_FIELD_ROTATION_DEG) + yaw;
        double half = Math.toRadians(tiltAboutXDeg) / 2;
        // q = qz(r) * qx(tilt)
        double zw = Math.cos(r / 2), zz = Math.sin(r / 2);
        double xw = Math.cos(half), xx = Math.sin(half);
        double qw = zw * xw;
        double qx = zw * xx;
        double qy = zz * xx;
        double qz = zz * xw;
        return new double[]{f[0], f[1], z * IN, qw, qx, qy, qz};
    }

    static void putPose2d(SimLog log, String key, Pose p) {
        double[] f = toFieldXY(p.x(), p.y());
        double h = MecanumPhysics.normalize(p.heading() + Math.toRadians(SimConfig.PEDRO_TO_FIELD_ROTATION_DEG));
        log.putPose2d(key, f[0], f[1], h);
    }

    static double[][] samplePath(Path path) {
        int n = 30;
        double[][] out = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            Pose p = path.get(i / (double) n);
            double[] f = toFieldXY(p.x(), p.y());
            out[i] = new double[]{f[0], f[1],
                    MecanumPhysics.normalize(p.heading() + Math.toRadians(SimConfig.PEDRO_TO_FIELD_ROTATION_DEG))};
        }
        return out;
    }

    static double[][] sampleRoute(List<Path> paths) {
        List<double[]> all = new ArrayList<>();
        for (Path p : paths) for (double[] pt : samplePath(p)) all.add(pt);
        return all.toArray(new double[0][]);
    }
}
