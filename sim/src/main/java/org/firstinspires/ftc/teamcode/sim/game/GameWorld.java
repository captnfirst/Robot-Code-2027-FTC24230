package org.firstinspires.ftc.teamcode.sim.game;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.FieldConstants;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Sahadaki tüm oyun elemanları ve HIVE'lar.
 * Basit model: toplar yerçekimiyle uçar, yerde sekip yuvarlanarak durur, duvarlardan seker.
 * Topların birbirine çarpması modellenmez.
 */
public class GameWorld {
    public static final double GRAVITY = 386.09; // inç/s²
    public static double BOUNCE_RESTITUTION = 0.35;
    public static double WALL_RESTITUTION = 0.4;
    public static double ROLLING_DECEL = 45.0; // inç/s²
    /** Devrilince dökülen topların dışa doğru hızı (inç/s). */
    public static double DUMP_SPEED = 70.0;

    /** HIVE çerçevesinin tabandaki ayak izi (robot giremez). */
    public static double HIVE_BASE_HALF_X = 49.46 / 2.0;
    public static double HIVE_BASE_HALF_Y = 38.95 / 2.0;

    /** VARSAYIM: LOADING ZONE köşeleri (kılavuzda konum net değil). Açılan NECTAR buraya düşer. */
    public static double[] RED_LOADING_ZONE = {14, 8};
    public static double[] BLUE_LOADING_ZONE = {130, 8};

    private final List<Ball> balls = new ArrayList<>();
    private final Map<Alliance, Hive> hives = new EnumMap<>(Alliance.class);
    private final Random random = new Random(24230);
    private int nextShotId = 0;
    private final List<String> events = new ArrayList<>();

    public GameWorld() {
        hives.put(Alliance.RED, new Hive(Alliance.RED));
        hives.put(Alliance.BLUE, new Hive(Alliance.BLUE));
        reset();
    }

    public List<Ball> balls() { return balls; }
    public Hive hive(Alliance a) { return hives.get(a); }

    /** Bu döngüde olan olayları (devrilme, CELL'e giriş) döndürür ve listeyi temizler. */
    public List<String> drainEvents() {
        List<String> copy = new ArrayList<>(events);
        events.clear();
        return copy;
    }

    /**
     * Başlangıç dizilimi. VARSAYIM: POLLEN'lerin maç başı yerleri kılavuzda bulunamadı;
     * 36 POLLEN dört köşeye 3x3 öbek olarak konuldu, 4 POLLEN robotta.
     */
    public void reset() {
        balls.clear();
        for (Hive h : hives.values()) h.reset();
        double[][] clusters = {{30, 30}, {114, 30}, {30, 114}, {114, 114}};
        for (double[] c : clusters) {
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    balls.add(new Ball(Ball.Type.POLLEN, c[0] - 4 + i * 4, c[1] - 4 + j * 4));
                }
            }
        }
    }

    public Ball spawn(Ball.Type type, double x, double y) {
        Ball b = new Ball(type, clamp(x, 3, 141), clamp(y, 3, 141));
        balls.add(b);
        return b;
    }

    public int newShotId() {
        return nextShotId++;
    }

    public void update(double dt) {
        for (Hive h : hives.values()) h.update(dt);

        // İndeksle dön: devrilme sırasında yeni NECTAR listeye eklenebilir
        for (int i = 0; i < balls.size(); i++) {
            Ball b = balls.get(i);
            if (b.state == Ball.State.AIR) {
                double prevZ = b.z;
                b.vz -= GRAVITY * dt;
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                b.z += b.vz * dt;

                // CELL'e giriş: yukarı bakan CELL'in ağız düzlemini aşağı doğru geçti mi?
                Hive entered = cellEntry(b, prevZ);
                if (entered != null) {
                    int cell = entered.upCell();
                    double weight = entered.upWeight() + b.type.weight;
                    List<Ball> dumped = entered.addBall(b);
                    events.add(String.format("%s -> %s HIVE (cell %d, agirlik %.1f/%.0f)",
                            b.type, entered.alliance, cell, weight, Hive.TIP_THRESHOLD));
                    if (!dumped.isEmpty()) {
                        events.add(String.format("%s HIVE DEVRILDI! (%d. devrilme, %d top dokuldu)",
                                entered.alliance, entered.tips(), dumped.size()));
                        dumpBalls(dumped, cell);
                        unlockNectar(entered.alliance);
                    }
                    continue;
                }
                wallBounce(b);
                if (b.z <= b.radius()) {
                    b.z = b.radius();
                    if (Math.abs(b.vz) > 25) {
                        b.vz = -b.vz * BOUNCE_RESTITUTION;
                        b.vx *= 0.8;
                        b.vy *= 0.8;
                    } else {
                        b.vz = 0;
                        b.state = Ball.State.FLOOR;
                    }
                }
            } else if (b.state == Ball.State.FLOOR) {
                double speed = Math.hypot(b.vx, b.vy);
                if (speed > 0) {
                    double newSpeed = Math.max(0, speed - ROLLING_DECEL * dt);
                    b.vx *= newSpeed / speed;
                    b.vy *= newSpeed / speed;
                    b.x += b.vx * dt;
                    b.y += b.vy * dt;
                    wallBounce(b);
                }
                b.z = b.radius();
            }
        }
    }

    /** Robotun gövdesi yerdeki topları iter (topları ezip geçmesin). */
    public void pushBallsFromRobot(double rx, double ry, double radius) {
        for (Ball b : balls) {
            if (b.state != Ball.State.FLOOR) continue;
            double dx = b.x - rx, dy = b.y - ry;
            double d = Math.hypot(dx, dy);
            double min = radius + b.radius();
            if (d < min) {
                if (d < 1e-6) { dx = 1; dy = 0; d = 1; }
                b.x = rx + dx / d * min;
                b.y = ry + dy / d * min;
                wallBounce(b);
            }
        }
    }

    /** Topun bu adımda bir HIVE'ın yukarı bakan CELL ağzından içeri girip girmediği. */
    private Hive cellEntry(Ball b, double prevZ) {
        double h = FieldConstants.CELL_OPENING_HEIGHT_UP;
        if (!(prevZ >= h && b.z < h && b.vz < 0)) return null;
        for (Hive hive : hives.values()) {
            if (!hive.isSettled()) continue;
            double[] c = FieldConstants.cellCenter(hive.alliance, hive.upCell());
            double halfW = FieldConstants.CELL_OPENING_WIDTH / 2 - b.radius();
            double halfD = FieldConstants.CELL_OPENING_DEPTH / 2 - b.radius();
            if (Math.abs(b.x - c[0]) <= halfW && Math.abs(b.y - c[1]) <= halfD) return hive;
        }
        return null;
    }

    private void dumpBalls(List<Ball> dumped, int cellThatWentDown) {
        double dirY = cellThatWentDown == 0 ? -1 : 1; // pivottan dışarı doğru
        for (Ball b : dumped) {
            b.state = Ball.State.AIR;
            b.z = FieldConstants.HIVE_PIVOT_HEIGHT - 12;
            b.vx = (random.nextDouble() - 0.5) * 40;
            b.vy = dirY * DUMP_SPEED * (0.7 + 0.6 * random.nextDouble());
            b.vz = 10 + random.nextDouble() * 20;
            b.shotId = -1;
        }
    }

    /** Her devrilme ittifakın bölgesinde bir NECTAR açar. */
    private void unlockNectar(Alliance alliance) {
        double[] p = alliance == Alliance.RED ? RED_LOADING_ZONE : BLUE_LOADING_ZONE;
        spawn(Ball.Type.nectar(alliance), p[0] + (random.nextDouble() - 0.5) * 6, p[1] + random.nextDouble() * 4);
        events.add(alliance + " icin yeni NECTAR acildi");
    }

    private void wallBounce(Ball b) {
        double r = b.radius();
        if (b.x < r) { b.x = r; b.vx = Math.abs(b.vx) * WALL_RESTITUTION; }
        if (b.x > 144 - r) { b.x = 144 - r; b.vx = -Math.abs(b.vx) * WALL_RESTITUTION; }
        if (b.y < r) { b.y = r; b.vy = Math.abs(b.vy) * WALL_RESTITUTION; }
        if (b.y > 144 - r) { b.y = 144 - r; b.vy = -Math.abs(b.vy) * WALL_RESTITUTION; }
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
