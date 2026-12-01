package org.firstinspires.ftc.teamcode.sim;

import org.firstinspires.ftc.teamcode.shared.Alliance;
import org.firstinspires.ftc.teamcode.shared.DriverInput;
import org.firstinspires.ftc.teamcode.sim.log.SimLog;

import java.io.File;

/**
 * Robotsuz simülatör: sürüş + intake + atış + HIVE devrilme, AdvantageScope'ta canlı.
 *
 * Gerçek Pedro Follower'ı robottaki Foresight katsayılarıyla, robottaki TeleopDrive /
 * AutoAim / ShotCalculator koduyla çalıştırır. Motorlar, Pinpoint ve toplar simüle edilir.
 * AdvantageScope: File > Connect to Simulator > RLOG Server (port 5800)
 *
 * Argümanlar:
 *   --auto            Kumanda olmadan örnek otonomu sürekli tekrarla
 *   --alliance blue   Mavi ittifakla başla (varsayılan kırmızı)
 *   --seconds N       N saniye sonra kapan (test için)
 */
public class SimMain {

    public static void main(String[] args) throws Exception {
        boolean autoOnly = false;
        double runSeconds = Double.POSITIVE_INFINITY;
        Alliance alliance = Alliance.RED;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--auto")) autoOnly = true;
            if (args[i].equals("--seconds") && i + 1 < args.length) runSeconds = Double.parseDouble(args[++i]);
            if (args[i].equals("--alliance") && i + 1 < args.length)
                alliance = args[++i].equalsIgnoreCase("blue") ? Alliance.BLUE : Alliance.RED;
        }

        SimRobot sim = new SimRobot(alliance);
        DriverInput input = new DriverInput();

        // ---- Kayıt ----
        SimLog log = new SimLog();
        log.startServer(SimConfig.RLOG_PORT);
        if (SimConfig.WRITE_LOG_FILE) {
            File f = log.startFile(new File("logs"));
            System.out.println("[Sim] Log dosyasi: " + f.getAbsolutePath());
        }
        log.putPose2dArray("Auto/FullRoute", SimVisualizer.sampleRoute(sim.autoPaths()));

        // ---- Kumanda ----
        DesktopGamepad gamepad = autoOnly ? null : DesktopGamepad.tryCreate();
        if (!autoOnly && gamepad == null) {
            System.out.println("[Sim] Kumanda yok, --auto modunda devam ediliyor.");
            autoOnly = true;
        }
        printHelp(autoOnly, alliance);
        Runtime.getRuntime().addShutdownHook(new Thread(log::close));

        // ---- Döngü ----
        final long startNanos = System.nanoTime();
        long lastNanos = startNanos;
        long nextLoop = startNanos;
        boolean wasConnected = false;
        boolean hintShown = false;
        Alliance lastAlliance = alliance;
        int lastPathIndex = -1;

        while (true) {
            long now = System.nanoTime();
            double t = (now - startNanos) / 1e9;
            double dt = Math.min(0.1, (now - lastNanos) / 1e9);
            lastNanos = now;
            if (t > runSeconds) break;

            boolean connected = gamepad != null && gamepad.read(input);
            if (connected && !wasConnected) System.out.println("[Sim] Surmeye hazirsin.");
            if (!connected && !autoOnly && !hintShown && t > 1.0) {
                System.out.println("[Sim] Kumanda takili degil. Takinca otomatik baglanir."
                        + " Kumandasiz otonom izlemek icin: --args=\"--auto\"");
                hintShown = true;
            }
            wasConnected = connected;

            for (String event : sim.step(input, dt, autoOnly)) {
                System.out.printf("[Sim %6.1fs] %s%n", t, event);
            }
            if (sim.alliance != lastAlliance) {
                System.out.println("[Sim] Ittifak: " + sim.alliance);
                lastAlliance = sim.alliance;
            }
            if (sim.pathIndex() != lastPathIndex) {
                if (sim.pathIndex() == 0) System.out.println("[Sim] Otonom basladi.");
                if (sim.pathIndex() < 0 && lastPathIndex >= 0) System.out.printf("[Sim] Otonom bitti/iptal (%.1f s).%n", t);
                lastPathIndex = sim.pathIndex();
            }

            log.beginCycle(t);
            SimVisualizer.log(log, sim, input, connected, dt);
            log.endCycle();

            input.endCycle();

            nextLoop += (long) (SimConfig.LOOP_PERIOD * 1e9);
            long sleep = nextLoop - System.nanoTime();
            if (sleep > 0) {
                Thread.sleep(sleep / 1_000_000L, (int) (sleep % 1_000_000L));
            } else {
                nextLoop = System.nanoTime();
            }
        }

        if (gamepad != null) gamepad.close();
        log.close();
        System.out.println("[Sim] Kapandi.");
    }

    private static void printHelp(boolean autoOnly, Alliance alliance) {
        System.out.println();
        System.out.println("==================== FTC 24230 SIMULATOR ====================");
        System.out.println(" AdvantageScope: File > Connect to Simulator > RLOG Server  (port "
                + SimConfig.RLOG_PORT + ")");
        System.out.println(" Ittifak: " + alliance + "  (D-pad sol: RED, sag: BLUE)");
        if (autoOnly) {
            System.out.println(" Mod: OTONOM (kumanda yok). Ornek otonom surekli tekrarlanir.");
        } else {
            System.out.println(" Sol cubuk: sur | Sag cubuk: don | LB: yavas | Back: field-centric");
            System.out.println(" RT: intake | RB: otomatik nisan + atis");
            System.out.println(" X: onune 4 POLLEN birak | Y: robotu ve sahayi sifirla");
            System.out.println(" A: otonomu baslat | B: iptal");
        }
        System.out.println(" Kapatmak icin: Ctrl+C");
        System.out.println("=============================================================");
        System.out.println();
    }
}
