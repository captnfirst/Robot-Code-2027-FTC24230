package org.firstinspires.ftc.teamcode.subsystems;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.subsystems.feeder.Feeder;
import org.firstinspires.ftc.teamcode.subsystems.flywheel.Flywheel;
import org.firstinspires.ftc.teamcode.subsystems.intake.Intake;

@Config
public class Superstructure {
    public static final Flywheel flywheel = new Flywheel();
    public static final Feeder feeder = new Feeder();
    public static final Intake intake = new Intake();
    public static double RPM = 0.0;
    private static boolean isShooting = false;
    public static boolean flywheelIdleMode = true;
    public static double flywheelIdleRPM = 1500.0;

    public static void init(HardwareMap hardwareMap) {
        flywheel.init(hardwareMap);
        feeder.init(hardwareMap);
        intake.init(hardwareMap);
    }

    public static void periodic() {
//        if (flywheelIdleMode && !isShooting) {
//            flywheel.setSetpointRPM(flywheelIdleRPM);
//        }

        flywheel.periodic();
        feeder.periodic();
        intake.periodic();
    }

    public static void read() {
        flywheel.read();
        feeder.read();
        intake.read();
    }

    public static void write() {
//        flywheel.write();
        feeder.write();
        intake.write();
    }

    public static void reset() {
        flywheel.reset();
        feeder.reset();
        intake.reset();
        flywheelIdleMode = true;
        isShooting = false;
    }

    public static void setShootSystem(){
        isShooting = true;
//        if(flywheel.IsAtSetpoint()){
//            feeder.setFeederMotor(0.9);
//            intake.setIntakeMotor(0.9);
//        }else{
//            feeder.setFeederMotor(0.0);
//            intake.setIntakeMotor(0.0);
//        }
//        flywheel.setSetpointRPM(RPM);
        flywheel.setpower(1.0);
        feeder.setFeederMotor(1.0);
        intake.setIntakeMotor(1.0);
    }

    public static void stopShooting(){
        isShooting = false;
//        flywheel.setSetpointRPM(0.0);
        flywheel.setpower(0.0);
        feeder.setFeederMotor(0.0);
        intake.setIntakeMotor(0.0);
    }
}