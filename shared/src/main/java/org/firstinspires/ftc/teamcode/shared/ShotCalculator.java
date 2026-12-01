package org.firstinspires.ftc.teamcode.shared;

import com.pedropathing.math.Pose;

/**
 * Sabit açılı shooter için nişan hesabı. Robotta da simde de aynı sınıf kullanılır.
 *
 * Mesafe -> RPM tablosu simülasyonun balistik modelinden çıkarıldı (başlangıç değeri).
 * Gerçek robotta atış yaparak tabloyu düzeltmen gerekir; aynı tablo sonra simde de kullanılır.
 */
public final class ShotCalculator {
    private ShotCalculator() {}

    /** Hedefe (CELL merkezine) yatay mesafe (inç) -> flywheel RPM. Mesafeye göre sıralı olmalı. */
    public static double[][] DISTANCE_TO_RPM = {
            {55, 2980},
            {70, 3080},
            {85, 3240},
            {100, 3400},
            {115, 3570},
            {130, 3730},
            {145, 3890},
            {160, 4040}
    };

    /**
     * Bu mesafeden yakında atış güvenilmez: sabit açıda top CELL ağzına neredeyse tepe noktasında
     * ulaşır, RPM'deki küçük bir düşüş bile topu kısa düşürür. (Simde ölçüldü: 62 inçte
     * 100 RPM eksik atış ıskalıyor, 76+ inçte isabet ediyor.)
     */
    public static double MIN_SHOT_DISTANCE = 65.0;

    /** Nişan alırken kabul edilen açı hatası (derece). */
    public static double AIM_TOLERANCE_DEG = 3.0;

    public static double rpmForDistance(double distance) {
        double[][] t = DISTANCE_TO_RPM;
        if (distance <= t[0][0]) return t[0][1];
        for (int i = 1; i < t.length; i++) {
            if (distance <= t[i][0]) {
                double f = (distance - t[i - 1][0]) / (t[i][0] - t[i - 1][0]);
                return t[i - 1][1] + f * (t[i][1] - t[i - 1][1]);
            }
        }
        return t[t.length - 1][1];
    }

    /** Robottan hedef noktaya yatay mesafe (inç). */
    public static double distance(Pose robot, double[] target) {
        return Math.hypot(target[0] - robot.x(), target[1] - robot.y());
    }

    /** Robotun ön yüzünün hedefe bakması için gereken açı (radyan). */
    public static double headingTo(Pose robot, double[] target) {
        return Math.atan2(target[1] - robot.y(), target[0] - robot.x());
    }

    /** -pi..pi aralığında açı farkı. */
    public static double angleError(double target, double current) {
        double e = target - current;
        while (e > Math.PI) e -= 2 * Math.PI;
        while (e < -Math.PI) e += 2 * Math.PI;
        return e;
    }
}
