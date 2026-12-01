package org.firstinspires.ftc.teamcode.sim.game;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.FieldConstants;

/** Sahadaki bir top (POLLEN ya da NECTAR). Konumlar Pedro koordinatlarında, inç. */
public class Ball {
    public enum Type {
        // Ağırlıklar kılavuzdaki HIVE kalibrasyonundan çıkarıldı:
        // 7 POLLEN devirmez, 8 devirir; 3 NECTAR + 2 POLLEN devirmez, 3 NECTAR + 3 POLLEN devirir.
        // POLLEN = 1, eşik = 8  =>  NECTAR 5/3 ile 2 arasında olmalı -> 1.8
        POLLEN(1.0, FieldConstants.POLLEN_DIAMETER),
        NECTAR_RED(1.8, FieldConstants.NECTAR_DIAMETER),
        NECTAR_BLUE(1.8, FieldConstants.NECTAR_DIAMETER);

        public final double weight;
        public final double diameter;

        Type(double weight, double diameter) {
            this.weight = weight;
            this.diameter = diameter;
        }

        public double radius() {
            return diameter / 2.0;
        }

        public static Type nectar(Alliance alliance) {
            return alliance == Alliance.RED ? NECTAR_RED : NECTAR_BLUE;
        }
    }

    public enum State {
        /** Yerde duruyor ya da yuvarlanıyor */
        FLOOR,
        /** Havada (atıldı, sekiyor ya da HIVE'dan döküldü) */
        AIR,
        /** Robotun içinde */
        HELD,
        /** Bir CELL'in içinde */
        IN_CELL
    }

    public final Type type;
    public State state;
    public double x, y, z;
    public double vx, vy, vz;
    /** Atıldıysa, hangi atış (yay çizimi için) */
    public int shotId = -1;

    public Ball(Type type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = type.radius();
        this.state = State.FLOOR;
    }

    public double radius() {
        return type.radius();
    }
}
