package org.firstinspires.ftc.teamcode.shared;

/**
 * BIOBUZZ saha ölçüleri (Pedro koordinatları: inç, saha 0..144, orijin köşe).
 *
 * Kılavuzdan (Bölüm 9) alınan değerler:
 *   - HIVE yapısı sahanın ortasında, pivot ekseni yerden 43.95 inç yukarıda
 *   - Çerçeve genişliği 49.46 inç, tabanda derinlik 38.95 inç
 *   - CELL ağzı yaklaşık 20 x 12 inç (14 inç yüksek), aynı HIVE'ın iki CELL'i arası ~18.8 inç
 *   - POLLEN ~2.8 inç, NECTAR ~3.6 inç
 *   - Kırmızı ALLIANCE AREA seyirciden bakınca solda
 *
 * VARSAYIMLAR (kılavuzda net değil, sahayı görünce düzelt):
 *   - Seyirci y = 0 tarafında, kırmızı x'in küçük olduğu tarafta.
 *   - HIVE kolları seyirci-arka (y) yönünde uzanıyor; kırmızı HIVE solda, mavi sağda.
 *   - Yukarı bakan CELL'in ağzı yerden ~52 inç yükseklikte.
 */
public final class FieldConstants {
    private FieldConstants() {}

    public static final double FIELD_SIZE = 144.0;
    public static final double CENTER = FIELD_SIZE / 2.0;

    // ---- HIVE ----
    public static double HIVE_PIVOT_HEIGHT = 43.95;
    /** HIVE'ların sahanın ortasından x yönündeki uzaklığı. */
    public static double HIVE_X_OFFSET = 11.0;
    /** Bir HIVE'ın iki CELL merkezinin pivottan uzaklığı (y yönünde). 18.8/2 + 12/2 */
    public static double CELL_CENTER_OFFSET = 15.4;
    /** CELL ağzının boyutları: x yönünde genişlik, y yönünde derinlik. */
    public static double CELL_OPENING_WIDTH = 20.0;
    public static double CELL_OPENING_DEPTH = 12.0;
    /** Yukarı bakan CELL'in ağız düzleminin yerden yüksekliği. */
    public static double CELL_OPENING_HEIGHT_UP = 52.0;
    /** HIVE kolunun devrikken yatayla yaptığı açı (derece). */
    public static double HIVE_TILT_DEG = 18.0;

    // ---- Oyun elemanları ----
    public static final double POLLEN_DIAMETER = 2.8;
    public static final double NECTAR_DIAMETER = 3.6;

    /** HIVE merkezinin x koordinatı. */
    public static double hiveX(Alliance alliance) {
        return alliance == Alliance.RED ? CENTER - HIVE_X_OFFSET : CENTER + HIVE_X_OFFSET;
    }

    /**
     * CELL merkezinin yatay konumu {x, y}.
     * cell = 0: seyirci tarafındaki CELL (y küçük), cell = 1: arka taraftaki CELL.
     */
    public static double[] cellCenter(Alliance alliance, int cell) {
        double y = cell == 0 ? CENTER - CELL_CENTER_OFFSET : CENTER + CELL_CENTER_OFFSET;
        return new double[]{hiveX(alliance), y};
    }
}
