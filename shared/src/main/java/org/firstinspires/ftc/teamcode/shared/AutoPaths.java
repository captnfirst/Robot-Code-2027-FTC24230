package org.firstinspires.ftc.teamcode.shared;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import java.util.Arrays;
import java.util.List;

/**
 * Otonom pathleri. Robottaki otonom OpMode'u ve simülasyon aynı pathleri kullanır,
 * yani path'i burada değiştirip önce bilgisayarda deneyebilirsin.
 *
 * Koordinatlar Pedro koordinatlarıdır: inç, 0..144, açı radyan.
 * Sahanın ortasındaki HIVE çerçevesinin tabanı (x 47..97, y 52..92) robotun giremeyeceği alan.
 */
public final class AutoPaths {
    private AutoPaths() {}

    public static final Pose START = new Pose(56, 8, Math.toRadians(90));

    /** Atış noktası: kırmızı HIVE'ın arka CELL'ine ~76 inç, ön yüz hedefe dönük. */
    private static final Pose SHOOT = new Pose(56, 12, Math.toRadians(86.2));
    private static final Pose PICKUP_START = new Pose(30, 16, Math.toRadians(90));
    private static final Pose PICKUP_END = new Pose(30, 44, Math.toRadians(90));
    private static final Pose PARK = new Pose(36, 30, Math.toRadians(90));

    /** Bu indeksli path bittikten sonra atış yapılır (simde otomatik). */
    public static final int[] SHOOT_AFTER = {0, 3};
    /** Bu indeksli path boyunca intake açık. */
    public static final int[] INTAKE_DURING = {2};

    /** Örnek otonom: ön yükü at, köşedeki POLLEN'leri topla, tekrar at, park et. */
    public static List<Path> exampleAuto() {
        return Arrays.asList(
                Paths.line(START, SHOOT).linear(START, SHOOT),                       // 0: atış noktasına
                Paths.line(SHOOT, PICKUP_START).linear(SHOOT, PICKUP_START),         // 1: POLLEN öbeğinin önüne
                Paths.line(PICKUP_START, PICKUP_END).constant(PICKUP_START),         // 2: intake açık ilerle
                Paths.line(PICKUP_END, SHOOT).linear(PICKUP_END, SHOOT),             // 3: tekrar atış noktasına
                Paths.line(SHOOT, PARK).linear(SHOOT, PARK)                          // 4: park
        );
    }

    public static boolean contains(int[] list, int value) {
        for (int v : list) if (v == value) return true;
        return false;
    }
}
