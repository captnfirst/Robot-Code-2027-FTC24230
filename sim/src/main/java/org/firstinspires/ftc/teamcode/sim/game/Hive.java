package org.firstinspires.ftc.teamcode.sim.game;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.FieldConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * Bir ittifakın HIVE'ı: pivot üzerinde iki CELL, her an biri yukarı bakar (çift kararlı).
 * Yukarı bakan CELL'e giren topların ağırlığı eşiği geçince HIVE devrilir,
 * aşağı dönen CELL'deki toplar sahaya dökülür.
 */
public class Hive {
    /** POLLEN = 1 ağırlıkla devirme eşiği (8 POLLEN devirir, 7 devirmez). */
    public static double TIP_THRESHOLD = 8.0;
    /** Devrilme animasyonu süresi (s). */
    public static double TIP_DURATION = 0.45;
    public static int TIP_POINTS = 20;
    public static int CELL_ELEMENT_POINTS = 2;

    public final Alliance alliance;
    private int upCell = 1;
    private final List<List<Ball>> cells = new ArrayList<>();
    private int tips = 0;

    /** Kolun eğimi (derece). Pozitif: cell 1 (arka) yukarıda. */
    private double tiltDeg;
    private double tiltTargetDeg;

    public Hive(Alliance alliance) {
        this.alliance = alliance;
        cells.add(new ArrayList<>());
        cells.add(new ArrayList<>());
        tiltTargetDeg = targetTilt();
        tiltDeg = tiltTargetDeg;
    }

    public int upCell() { return upCell; }
    public int tips() { return tips; }
    public double tiltDeg() { return tiltDeg; }
    public List<Ball> cellContents(int cell) { return cells.get(cell); }

    public double upWeight() {
        double w = 0;
        for (Ball b : cells.get(upCell)) w += b.type.weight;
        return w;
    }

    /** Devrilme bitmediyse yeni top kabul edilmez (top kenardan seker). */
    public boolean isSettled() {
        return Math.abs(tiltDeg - tiltTargetDeg) < 0.5;
    }

    /** Toplam puan: devrilmeler + (maç sonunda) CELL'lerde kalan elemanlar. */
    public int points() {
        return tips * TIP_POINTS + (cells.get(0).size() + cells.get(1).size()) * CELL_ELEMENT_POINTS;
    }

    /**
     * Top yukarı bakan CELL'e girdi. Devrilme olduysa dökülen topları döndürür
     * (çağıran onları sahaya bırakır), yoksa boş liste.
     */
    public List<Ball> addBall(Ball ball) {
        ball.state = Ball.State.IN_CELL;
        ball.vx = ball.vy = ball.vz = 0;
        cells.get(upCell).add(ball);
        if (upWeight() >= TIP_THRESHOLD) return tip();
        return new ArrayList<>();
    }

    private List<Ball> tip() {
        int wentDown = upCell;
        upCell = 1 - upCell;
        tips++;
        tiltTargetDeg = targetTilt();
        List<Ball> dumped = new ArrayList<>(cells.get(wentDown));
        cells.get(wentDown).clear();
        return dumped;
    }

    private double targetTilt() {
        return upCell == 1 ? FieldConstants.HIVE_TILT_DEG : -FieldConstants.HIVE_TILT_DEG;
    }

    public void update(double dt) {
        double rate = 2 * FieldConstants.HIVE_TILT_DEG / TIP_DURATION;
        double diff = tiltTargetDeg - tiltDeg;
        double step = rate * dt;
        tiltDeg = Math.abs(diff) <= step ? tiltTargetDeg : tiltDeg + Math.signum(diff) * step;
        layoutBalls();
    }

    /** CELL merkezinin 3D konumu {x, y, z} (kolun o anki eğimine göre). */
    public double[] cellPosition(int cell) {
        double[] c = FieldConstants.cellCenter(alliance, 0);
        double sign = cell == 0 ? -1 : 1;
        double t = Math.toRadians(tiltDeg);
        double y = FieldConstants.CENTER + sign * FieldConstants.CELL_CENTER_OFFSET * Math.cos(t);
        double z = FieldConstants.HIVE_PIVOT_HEIGHT + sign * FieldConstants.CELL_CENTER_OFFSET * Math.sin(t);
        return new double[]{c[0], y, z};
    }

    /** CELL içindeki topları görünür şekilde dizer. */
    private void layoutBalls() {
        for (int cell = 0; cell < 2; cell++) {
            double[] p = cellPosition(cell);
            List<Ball> list = cells.get(cell);
            for (int i = 0; i < list.size(); i++) {
                Ball b = list.get(i);
                int col = i % 4, row = (i / 4) % 2, layer = i / 8;
                b.x = p[0] - 6 + col * 4;
                b.y = p[1] - 2 + row * 4;
                b.z = p[2] + layer * 3.5;
            }
        }
    }

    public void reset() {
        cells.get(0).clear();
        cells.get(1).clear();
        upCell = 1;
        tips = 0;
        tiltTargetDeg = targetTilt();
        tiltDeg = tiltTargetDeg;
    }
}
