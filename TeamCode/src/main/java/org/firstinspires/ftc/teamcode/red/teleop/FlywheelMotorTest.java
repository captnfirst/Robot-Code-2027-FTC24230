package org.firstinspires.ftc.teamcode.test;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

@TeleOp(name = "FlywheelMotorTest")
public class FlywheelMotorTest extends OpMode {
    DcMotorEx master, slave;
    VoltageSensor vs;
    Telemetry tel;

    @Override
    public void init() {
        tel = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        master = hardwareMap.get(DcMotorEx.class, "masterShooterMotor");
        slave  = hardwareMap.get(DcMotorEx.class, "slaveShooterMotor");
        master.setDirection(DcMotorSimple.Direction.FORWARD);
        slave.setDirection(DcMotorSimple.Direction.REVERSE);
        master.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        slave.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        master.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        slave.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        vs = hardwareMap.voltageSensor.iterator().next();
    }

    @Override
    public void loop() {
        double m = 0, s = 0;
        if (gamepad1.a) { m = 1; }          // A: sadece master
        if (gamepad1.b) { s = 1; }          // B: sadece slave
        if (gamepad1.y) { m = 1; s = 1; }   // Y: ikisi birlikte
        master.setPower(m);
        slave.setPower(s);

        double mt = master.getVelocity(), st = slave.getVelocity();
        tel.addData("Master tick/s", mt);
        tel.addData("Master motor RPM", mt / 28.0 * 60.0);
        tel.addData("Slave tick/s", st);
        tel.addData("Master A", master.getCurrent(CurrentUnit.AMPS));
        tel.addData("Slave A", slave.getCurrent(CurrentUnit.AMPS));
        tel.addData("Batarya V", vs.getVoltage());
        tel.update();
    }
}