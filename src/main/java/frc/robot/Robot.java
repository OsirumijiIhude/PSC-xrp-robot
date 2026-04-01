
// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.
package frc.robot;

import edu.wpi.first.wpilibj.Joystick;
import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj.xrp.XRPMotor;
import edu.wpi.first.wpilibj.xrp.XRPOnBoardIO;
import edu.wpi.first.wpilibj.xrp.XRPRangefinder;
import edu.wpi.first.wpilibj.xrp.XRPServo;

public class Robot extends TimedRobot {
    private static final String kDefaultAuto = "Default";
    private static final String kCustomAuto = "My Auto";
    private String m_autoSelected;
    private final SendableChooser<String> m_chooser = new SendableChooser<>();

    private final XRPMotor leftDrive = new XRPMotor(0);
    private final XRPMotor rightDrive = new XRPMotor(1);
    private final XRPServo servo = new XRPServo(4);
    private final XRPRangefinder rangeFinder = new XRPRangefinder();
    private final XRPOnBoardIO onboardIO = new XRPOnBoardIO();
    private final Joystick joystick = new Joystick(0);

    private double speedMultiplier = 1.0;
    private double servoPosition = 0.5;

    private boolean reversed = false;
    private boolean button6Pressed = false;

    private boolean fineMode = false;
    private boolean button8Pressed = false;

    private int beepTimer = 0;
    private boolean beepOn = false;

    public Robot() {
        m_chooser.setDefaultOption("Default Auto", kDefaultAuto);
        m_chooser.addOption("My Auto", kCustomAuto);
        SmartDashboard.putData("Auto choices", m_chooser);
    }

    @Override
    public void robotPeriodic() {}

    @Override
    public void autonomousInit() {
        m_autoSelected = m_chooser.getSelected();
        System.out.println("Auto selected: " + m_autoSelected);
    }

    @Override
    public void autonomousPeriodic() {
        switch (m_autoSelected) {
            case kCustomAuto:
                break;
            case kDefaultAuto:
            default:
                leftDrive.set(0.5);
                rightDrive.set(0.5);
                break;
        }
    }

    @Override
    public void teleopInit() {
        speedMultiplier = 1.0;
        servoPosition = 0.5;
        reversed = false;
        fineMode = false;
        button8Pressed = false;
        beepTimer = 0;
        beepOn = false;
        servo.setAngle(servoPosition * 180);
    }

    @Override
    public void teleopPeriodic() {
        double distance = rangeFinder.getDistanceMeters() * 100; // convert to cm

        // --- Proximity beeping (flashes onboard LED) ---
        if (distance <= 7.5) {
            beepOn = true;
            beepTimer = 0;
        } else if (distance < 15) {
            beepTimer++;
            if (beepTimer >= 5) {
                beepOn = !beepOn;
                beepTimer = 0;
            }
        } else if (distance < 50) {
            beepTimer++;
            if (beepTimer >= 25) {
                beepOn = !beepOn;
                beepTimer = 0;
            }
        } else {
            beepOn = false;
            beepTimer = 0;
        }
        onboardIO.setLed(beepOn);
        SmartDashboard.putNumber("Distance (cm)", distance);
        SmartDashboard.putBoolean("Proximity Alert", beepOn);

        // --- Joystick: single stick, Y=forward, X=turn ---
        double forward = -joystick.getY();
        double turn = joystick.getX();

        // --- Button 6: Toggle forward/back ---
        boolean button6Now = joystick.getRawButton(6);
        if (button6Now && !button6Pressed) {
            reversed = !reversed;
        }
        button6Pressed = button6Now;

        if (reversed) {
            forward = -forward;
        }

        // --- Button 8: Toggle fine servo mode ---
        boolean button8Now = joystick.getRawButton(8);
        if (button8Now && !button8Pressed) {
            fineMode = !fineMode;
        }
        button8Pressed = button8Now;
        SmartDashboard.putBoolean("Fine Mode", fineMode);

        // --- Block forward movement if too close to obstacle ---
        if (distance <= 10 && forward > 0) {
            forward = 0;
        }

        // --- Speed modes ---
        if (joystick.getRawButton(1)) speedMultiplier = 0.35;
        if (joystick.getRawButton(2)) speedMultiplier = 0.7;
        if (joystick.getRawButton(3)) speedMultiplier = 1.0;

        // --- Button 4: Stop ---
        if (joystick.getRawButton(4)) {
            leftDrive.set(0);
            rightDrive.set(0);
            return;
        }

        // --- Servo movement ---
        double servoStep = fineMode ? 0.002 : 0.02;

        if (joystick.getRawButton(5)) {
            servoPosition = Math.min(1.0, servoPosition + servoStep);
            servo.setAngle(servoPosition * 180);
        }
        if (joystick.getRawButton(7)) {
            servoPosition = Math.max(0.0, servoPosition - servoStep);
            servo.setAngle(servoPosition * 180);
        }

        leftDrive.set((forward + turn) * speedMultiplier);
        rightDrive.set(-(forward - turn) * speedMultiplier);
    }

    @Override
    public void disabledInit() {}

    @Override
    public void disabledPeriodic() {}

    @Override
    public void testInit() {}

    @Override
    public void testPeriodic() {}
}