package org.firstinspires.ftc.teamcode.shared;

/** Kırmızı / mavi ittifak. */
public enum Alliance {
    RED,
    BLUE;

    public Alliance opposite() {
        return this == RED ? BLUE : RED;
    }
}
