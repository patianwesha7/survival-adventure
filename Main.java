import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** SURVIVAL ADVENTURE - plane crash, 5 days, find the radio beacon. Java Swing, single file.
 *  Compile: javac Main.java
 *  Package: jar cfe SurvivalAdventure.jar Main Main*.class
 *  Run:     java -jar SurvivalAdventure.jar */
public class Main extends JPanel implements ActionListener, KeyListener {
    enum S { WELCOME, CRASH, TITLE, SELECT, INTRO, GAME, MAZE, MINI, END }
    static final int W = 960, H = 560, HUD = 64;
    static final double SC = 0.60;   // window scale: change this to resize the whole game
    static final Color RED = new Color(225, 60, 60), GRN = new Color(70, 200, 90), YEL = new Color(250, 210, 60), ORG = new Color(240, 140, 40);
    static final String[] DAY_TEXT = {
        "Day 1. You wake among the wreckage. The forest is cold and silent. What will you do?",
        "Day 2. Your muscles ache and a heavy mist hangs between the trees.",
        "Day 3. Wind howls through the branches. Supplies are running thin.",
        "Day 4. Wolves howled all night. Only one day left after this one!",
        "Day 5. THIS IS IT - your last day! Find the beacon before night falls, or all hope is lost!" };

    final Random rnd = new Random();
    final JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
    final SoundEngine sfx = new SoundEngine();
    S state = S.WELCOME;
    int tick, stateTick;
    boolean girl, heard, rain, fire, busy, win, arrive;
    int pdir;
    double health, energy, hunger;
    int food, wood, day, beaconDay, nightTimer = -1, evTick, shake, flash, rainFrames;
    float light = 1f, targetLight = 1f;
    String msg = "", ev = "NONE", endReason = "";
    final List<Pop> pops = new ArrayList<>();
    final List<Spark> sparks = new ArrayList<>();
    final int[] sx = new int[90], sy = new int[90], rx = new int[180], ry = new int[180], farX = new int[18], nearX = new int[12];
    final double[] nearS = new double[12];
    final int[] grassX = new int[55], grassY = new int[55];

    // maze mini-game
    int mc, mr, px, py, tile, ox, oy, mflash;
    int[][] mz; boolean[][] seen; final List<int[]> obs = new ArrayList<>(); String mmsg = "";
    static final String[] OBS_NAME = { "bear", "storm", "bat", "wolf" };
    static final int[] OBS_SPEED = { 16, 11, 7, 9 };

    // choices: an event pauses the day and asks the player what to do
    static class Opt { String t; Runnable r; Opt(String t, Runnable r) { this.t = t; this.r = r; } }
    static Opt o(String t, Runnable r) { return new Opt(t, r); }
    boolean choosing; final List<Opt> chOpts = new ArrayList<>();
    int risky;   // how many of your food items are untested berries

    // mini-games
    enum MG { TIMING, RUNNER, MASH, SEQ, DODGE, CATCH, SIMON }
    static final int READY = 60;
    MG mg = MG.TIMING; String mgTitle = "", mgHelp = "", mgTheme = ""; Runnable mgWin, mgLose;
    int mgTick, mgGoal, mgScore, mgFails, mgMaxFails, mgTime, mgEnd, mgLastKey = -1, mgHitTick = -100, runNext;
    boolean mgDone, mgWon;
    double mgPos, mgSpeed, mgDir = 1, mgZone, mgZoneW, mgMeter, mgDecay, runY, runVy, runSpeed;
    final List<double[]> runObs = new ArrayList<>();
    int[] seq = new int[0]; int seqIdx;
    int catcherX, simonShowUntil, simonStepDelay;
    boolean leftHeld, rightHeld;
    final List<double[]> fallItems = new ArrayList<>(); // {x, y, vx, vy, radius}
    int fallSpawnTimer;

    // ---- embedded sprite sheets (PNG, base64). key, frame count, frame width
    static final Map<String, BufferedImage[]> SP = new HashMap<>();
    static BufferedImage[] sp(String k) { return SP.get(k); }
    static void load(String key, int n, int w, String[] parts) {
        try {
            BufferedImage sheet = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(Base64.getDecoder().decode(String.join("", parts))));
            BufferedImage[] f = new BufferedImage[n];
            for (int i = 0; i < n; i++) f[i] = sheet.getSubimage(i * w, 0, w, sheet.getHeight());
            SP.put(key, f);
        } catch (Exception e) { e.printStackTrace(); }
    }
    static { loadSprites(); }
    static void loadSprites() {
        load("boy_rot", 8, 48, new String[]{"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"});
        load("girl_rot", 8, 48, new String[]{"iVBORw0KGgoAAAANSUhEUgAAAYAAAAAwCAMAAAAvpF1MAAABgFBMVEUAAAABAQI3GxJbNR1aNy8wGSJOd4JLJRknSV4aLEYjDx0lOk7b3csVIjpOd4IaLEYnSV5bNR25AhIxOklrQSQxJS1HKCiaoKJma3K9WUFqdnbv8cdaSyq1jlnTd1fGBBATFiapSTapfDuQlJXei2eDiIxUV2Czt6/KzcBlWzZ4oJ3HZ0s1Vmrv8OyEWTc6MzPnnXU+YXKVQTFmFhX0wojrs1g7iraOGRmmflctb6KedU5WQkSNZjR8Nylfhox/cViECRdCdnL5tAXRQBbOm3b6hwfgrnBlTk2YLyjTTCfNvKXy8rYvfLKbVEvMxKn/PAl7AQp8Z16UjXGwIT+7pHf5gEH65CX47pEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA5gBQPAAAAgHRSTlMA////////////////////////////////////////////////////////////////////////////////////////////////////////////////AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAANvU6kkAABDTSURBVHja7ZwJe9NIEoZTutqSdVmSrfiWz9jETggblhDCMOfOtffu//8tW9Ut+SDsPlQ7uzCsemCwAX+0ut76qlpu++ysHvWoRz3qUY961KMe9ahHPepRj3rUox71qEc96lGPenzWA3B8LjOpo/GFMmZZqek4jgkngnoqIgA4DwDHqVH74mzMskzJmHUCZWBKUsE8RSO1UufUiXxGtvxllbqTHCh9ZeGQlF2mukqQWFaiSE1A90Iun2gip8Jej8c2lJhUY/SDkvZkcM3Usl6an4xUnEjyFBN5Clv+rAL8JC50ihHhmppqTXWXFGPbKymzrJ5uZMwdIGgkr9iAeL7vYb09nojn+Z/Ilj8nxFITzJMIQUSwxJyQc/s1xcA43Ff7voyt2e21MLgpYGjxknyfr0KAJIeA+CwVr4nj0UTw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"});
        load("bear_rot", 8, 48, new String[]{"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"});
        load("bear_atk", 9, 52, new String[]{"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"});
        load("girl_sleep", 9, 68, new String[]{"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"});
    }

    static class Pop { String t; Color c; float x, y; int life = 70; Pop(String t, Color c, float x, float y) { this.t = t; this.c = c; this.x = x; this.y = y; } }
    static class Spark { float x, y, vx, vy, r; int life, maxLife; Color c; Spark(float x, float y, float vx, float vy, float r, int life, Color c) { this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.r = r; this.life = this.maxLife = life; this.c = c; } }

    // ------------------------------------------------------------ procedural 3D-feel audio & music
    static class SoundEngine {
        static final float SR = 22050f;
        final Random arnd = new Random();
        volatile boolean running = true, musicOn = true;
        volatile int mode = 0; // 0=calm/day, 1=tense/night, 2=maze, 3=mini
        SourceDataLine line;
        Thread worker;

        SoundEngine() {
            try {
                AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
                line = AudioSystem.getSourceDataLine(fmt);
                line.open(fmt, 4096);
                line.start();
                worker = new Thread(this::musicLoop, "SurvivalAudio");
                worker.setDaemon(true);
                worker.start();
            } catch (Exception ignored) { line = null; }
        }

        void setMode(int m) { mode = m; }

        private void musicLoop() {
            final double[][] chords = {
                {110.0, 164.81, 196.0},   // Am7
                {87.31, 130.81, 196.0},   // Fmaj9
                {65.41, 98.0, 146.83},    // Csus2
                {73.42, 110.0, 164.81}    // Dm9
            };
            int step = 0;
            while (running) {
                if (line == null || !musicOn) { sleepMs(120); continue; }
                int samples = (mode == 2 || mode == 3) ? (int)(SR * 0.28) : (int)(SR * 0.55);
                byte[] buf = new byte[samples * 2];
                double[] ch = chords[(step / 4) % chords.length];
                double root = ch[0] * (mode == 1 ? 0.75 : 1.0);
                double arp = ch[step % ch.length] * (mode == 2 ? 2.0 : 1.0);
                for (int i = 0; i < samples; i++) {
                    double env = Math.sin(Math.PI * i / (double) samples);
                    double t = i / SR;
                    double pad = 0.045 * Math.sin(2 * Math.PI * root * t) + 0.025 * Math.sin(2 * Math.PI * ch[1] * t);
                    double pluck = 0.055 * env * Math.sin(2 * Math.PI * arp * t);
                    double wind = (mode == 1 || mode == 2) ? (arnd.nextDouble() * 2 - 1) * 0.018 * (0.5 + 0.5 * Math.sin(step * 0.4 + t * 3)) : 0;
                    double sample = Math.max(-0.85, Math.min(0.85, pad + pluck + wind));
                    short s = (short) (sample * Short.MAX_VALUE);
                    buf[i * 2] = (byte) (s & 0xff);
                    buf[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                }
                line.write(buf, 0, buf.length);
                step++;
            }
        }

        private void sleepMs(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }

        void playTone(double freqStart, double freqEnd, int ms, double vol, boolean noise) {
            if (line == null || !musicOn) return;
            new Thread(() -> {
                int n = Math.max(1, (int)(SR * ms / 1000.0));
                byte[] buf = new byte[n * 2];
                double phase = 0;
                for (int i = 0; i < n; i++) {
                    double p = i / (double) n;
                    double env = 1.0 - p;
                    double freq = freqStart + (freqEnd - freqStart) * p;
                    phase += 2 * Math.PI * freq / SR;
                    double wave = noise ? (arnd.nextDouble() * 2 - 1) : Math.sin(phase);
                    short s = (short) (Math.max(-0.9, Math.min(0.9, wave * vol * env)) * Short.MAX_VALUE);
                    buf[i * 2] = (byte) (s & 0xff);
                    buf[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                }
                line.write(buf, 0, buf.length);
            }, "SfxTone").start();
        }

        void click() { playTone(520, 680, 55, 0.14, false); }
        void step() { playTone(135, 85, 65, 0.16, true); }
        void good() { playTone(440, 660, 140, 0.22, false); }
        void bad() { playTone(180, 75, 220, 0.28, true); }
        void beaconBeep() { playTone(980, 980, 90, 0.20, false); }
        void fireBurst() { playTone(240, 95, 190, 0.24, true); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Survival Adventure 3D");
            Main g = new Main();
            f.setLayout(new BorderLayout());
            f.add(g, BorderLayout.CENTER);
            f.add(g.bar, BorderLayout.SOUTH);
            f.pack(); f.setResizable(false); f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setVisible(true); g.requestFocusInWindow();
        });
    }

    Main() {
        setPreferredSize(new Dimension((int) (W * SC), (int) (H * SC))); setFocusable(true); addKeyListener(this);
        bar.setPreferredSize(new Dimension((int) (W * SC), 80)); bar.setBackground(new Color(24, 21, 18));
        for (int i = 0; i < sx.length; i++) { sx[i] = rnd.nextInt(W); sy[i] = rnd.nextInt(310); }
        for (int i = 0; i < rx.length; i++) { rx[i] = rnd.nextInt(W + 120); ry[i] = rnd.nextInt(H); }
        for (int i = 0; i < farX.length; i++) farX[i] = i * 56 + rnd.nextInt(26);
        for (int i = 0; i < nearX.length; i++) { nearX[i] = i * 86 + rnd.nextInt(36); nearS[i] = 0.85 + rnd.nextDouble() * 0.55; }
        for (int i = 0; i < grassX.length; i++) { grassX[i] = rnd.nextInt(W); grassY[i] = 355 + rnd.nextInt(H - 365); }
        newGame(false);
        setState(S.WELCOME);
        new javax.swing.Timer(33, this).start();
    }

    // ------------------------------------------------------------ buttons / states
    void btn(String t, Runnable r) {
        JButton b = new JButton(t); b.setFocusable(false); b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.addActionListener(e -> { sfx.click(); r.run(); requestFocusInWindow(); });
        bar.add(b);
    }
    void showBtns() { for (Component c : bar.getComponents()) c.setEnabled(!busy); bar.revalidate(); bar.repaint(); }

    void setState(S s) {
        state = s; stateTick = 0; bar.removeAll();
        sfx.setMode(s == S.MAZE ? 2 : s == S.MINI ? 3 : (light < 0.45f ? 1 : 0));
        switch (s) {
            case WELCOME: light = targetLight = 0.8f; break;
            case CRASH: light = targetLight = 0.65f; btn("Skip", () -> setState(S.TITLE)); break;
            case TITLE: light = targetLight = 0.4f; btn("Start Game", () -> setState(S.SELECT)); break;
            case SELECT: light = targetLight = 1f;
                btn("Play as Boy", () -> { newGame(false); setState(S.INTRO); });
                btn("Play as Girl", () -> { newGame(true); setState(S.INTRO); }); break;
            case INTRO: btn("Begin Day 1", () -> { light = targetLight = 1f; setState(S.GAME); say(DAY_TEXT[0], "NONE"); }); break;
            case GAME: refreshButtons(); return;
            case MAZE: btn("Retreat (Esc)", () -> leaveMaze("You retreated to camp and caught your breath.")); break;
            case MINI: btn("Give Up (Esc)", () -> mgResult(false)); break;
            case END: busy = false; ev = "NONE"; light = targetLight = win ? 1f : 0.15f;
                btn("Play Again", () -> setState(S.TITLE)); btn("Quit", () -> System.exit(0)); break;
        }
        showBtns();
    }

    void refreshButtons() {
        bar.removeAll();
        if (choosing) {   // an event is waiting on the player's decision
            for (int i = 0; i < chOpts.size(); i++) { final int k = i; btn((i + 1) + ")  " + chOpts.get(i).t, () -> pick(k)); }
            showBtns(); return;
        }
        btn("Forage (-20E -20H)", () -> act("forage"));
        btn("Chop Wood (-20E)", () -> act("chop"));
        btn("Build Fire (-1 Wood -10E)", () -> act("fire"));
        btn("Eat Food", () -> act("eat"));
        btn("Sleep (full energy, ends day)", () -> act("sleep"));
        btn("Explore Deeper (-40E -25H)", () -> act("explore"));
        if (heard) btn("FOLLOW THE BEACON", this::followBeacon);
        btn("Backpack", () -> JOptionPane.showMessageDialog(this, "BACKPACK\n\n" + food + "x food\n" + wood + "x wood", "Inventory", JOptionPane.PLAIN_MESSAGE));
        btn("Give Up", () -> { if (JOptionPane.showConfirmDialog(this, "Really give up?", "Give Up", JOptionPane.YES_NO_OPTION) == 0) end(false, "You gave up. The forest claims another survivor..."); });
        showBtns();
    }

    // ------------------------------------------------------------ game logic
    /** 75% total chance the beacon is hearable on some day 1-5, rising each day. 25% = never. */
    void pickBeaconDay() {
        double[] w = {0.08, 0.12, 0.15, 0.18, 0.22};
        double r = rnd.nextDouble(), c = 0; beaconDay = -1;
        for (int i = 0; i < w.length; i++) { c += w[i]; if (r < c) { beaconDay = i + 1; break; } }
    }
    void newGame(boolean g) {
        girl = g; health = 100; energy = 100; hunger = 80; food = 3; wood = 0; day = 1; pickBeaconDay();
        heard = false; fire = false; rain = false; busy = false; choosing = false; risky = 0; nightTimer = -1; msg = DAY_TEXT[0]; ev = "NONE";
    }
    void say(String m, String e) { msg = m; ev = e; evTick = 0; arrive = false; }
    void pop(String t, Color c) { pops.add(new Pop(t, c, 260 + (pops.size() % 4) * 110, 330)); }
    void emitSparks(float x, float y, int n, Color c, float spread, int life) {
        for (int i = 0; i < n; i++) {
            float a = (float) (rnd.nextDouble() * Math.PI * 2);
            float spd = 0.6f + rnd.nextFloat() * spread;
            sparks.add(new Spark(x, y, (float) Math.cos(a) * spd, (float) Math.sin(a) * spd - 1.2f, 2f + rnd.nextFloat() * 3.5f, life + rnd.nextInt(15), c));
        }
    }

    void fx(int dh, int de, int dhu) {
        health = Math.max(0, Math.min(100, health + dh)); energy = Math.max(0, Math.min(100, energy + de)); hunger = Math.max(0, Math.min(100, hunger + dhu));
        if (dh != 0) pop((dh > 0 ? "+" : "") + dh + " Health", dh > 0 ? GRN : RED);
        if (de != 0) pop((de > 0 ? "+" : "") + de + " Energy", de > 0 ? YEL : ORG);
        if (dhu != 0) pop((dhu > 0 ? "+" : "") + dhu + " Hunger", dhu > 0 ? GRN : ORG);
        if (dh < 0) { flash = 10; sfx.bad(); emitSparks(400, 370, 12, RED, 2.5f, 22); if (dh <= -25) shake = 10; }
        if (dh > 0 || de > 0 || dhu > 0) { if (dh > 0 || dhu > 0) sfx.good(); emitSparks(400, 370, 8, GRN, 1.8f, 24); }
    }
    void inv(int f, int w) {
        food = Math.max(0, food + f); wood = Math.max(0, wood + w); risky = Math.min(risky, food);
        if (f != 0) pop((f > 0 ? "+" : "") + f + " Food", GRN);
        if (w != 0) pop((w > 0 ? "+" : "") + w + " Wood", new Color(200, 140, 80));
    }

    boolean checkEnd() {
        if (health <= 0) { end(false, "Your injuries were too severe. You didn't make it..."); return true; }
        if (energy <= 0) { end(false, "You collapsed from exhaustion and never woke up..."); return true; }
        if (hunger <= 0) { end(false, "You starved in the wilderness..."); return true; }
        return false;
    }
    void end(boolean w, String reason) { win = w; endReason = reason; setState(S.END); }

    boolean warn(String m) {
        return JOptionPane.showConfirmDialog(this, m + "\n\nDo it anyway?", "Warning", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    void act(String a) {
        if (busy || choosing || state != S.GAME) return;
        int cE = 0, cH = 0;
        switch (a) { case "forage": cE = 20; cH = 20; break; case "chop": cE = 20; break; case "fire": cE = 10; break; case "sleep": cH = 10; break; case "explore": cE = 40; cH = 25; break; }
        if (a.equals("fire") && fire) { say("Your fire is already crackling. It will keep you safe tonight.", "NONE"); return; }
        if (a.equals("fire") && wood < 1) { say("You have no wood to burn. Chop or forage for some first!", "NONE"); return; }
        if (energy - cE <= 0 && !warn("This will drain your ENERGY to zero, and you will die of exhaustion.")) return;
        if (hunger - cH <= 0 && !warn("This will drain your HUNGER to zero, and you will starve.")) return;
        if (a.equals("sleep") && day == 5 && !warn("Sleeping ends Day 5. If you haven't found the beacon, rescue never comes.")) return;
        switch (a) {
            case "forage": fx(0, -20, -20); if (checkEnd()) return; forage(); break;
            case "chop": fx(0, -20, 0); if (checkEnd()) return; chop(); break;
            case "fire": fx(0, -10, 0); if (checkEnd()) return; buildFire(); break;
            case "eat": eat(); break;
            case "sleep": sleep(); break;
            case "explore": fx(0, -40, -25); if (checkEnd()) return; explore(); break;
        }
        if (state != S.GAME) return;          // a mini-game took over
        if (a.equals("forage") || a.equals("explore")) arrive = true;
        post();
    }

    /** after any action/choice/mini-game: check for death, then rebuild the buttons */
    void post() { if (state != S.GAME) return; if (checkEnd()) return; refreshButtons(); }

    void choice(String m, String e, Opt... opts) {
        chOpts.clear(); for (Opt p : opts) if (p != null) chOpts.add(p);
        say(m + "  What do you do?", e); choosing = true; refreshButtons();
    }
    void pick(int i) {
        if (!choosing || i < 0 || i >= chOpts.size() || state != S.GAME) return;
        choosing = false; Opt p = chOpts.get(i); chOpts.clear(); p.r.run(); post();
    }

    boolean hearBeacon(String bats, String clear) {
        if (heard || beaconDay < 0 || day < beaconDay) return false;
        heard = true; sfx.beaconBeep();
        if (bats != null && rnd.nextBoolean()) { fx(-15, 0, 0); say(bats, "BATS"); } else say(clear, "BEACON");
        return true;
    }

    // ---------------- forage events
    void forage() {
        if (hearBeacon("You hear the beacon beeping from a secret cave! But a swarm of bats chased you out. (-15 health) You know where it is now - follow the beacon when you have the energy!",
                "You hear the beacon beeping nearby! A secret cave opens in the rocks. Press FOLLOW THE BEACON (you need 30+ energy)."))
            return;
        switch (rnd.nextInt(11)) {
            case 0: bearEncounter(); break;
            case 1: case 2: berries(); break;
            case 3: case 4: inv(0, 4); say("You found a pile of dry branches. (+4 wood)", "WOOD"); break;
            case 5: case 6: inv(2, 2); say("You found wood and some wild nuts! (+2 food, +2 wood)", "WOOD"); break;
            case 7: choice("You tripped on a root and gashed your leg! It's bleeding badly.", "BLEED",
                    o("Bandage it (-10E)", () -> { fx(-5, -10, 0); say("You tore your sleeve into a bandage and stopped the bleeding. (-5 health, -10 energy)", "NONE"); }),
                    o("Ignore it, push on", () -> { if (rnd.nextBoolean()) say("You limp on. Luckily it was shallower than it looked.", "NONE");
                                                     else { fx(-25, 0, 0); say("The wound got dirty and infected! (-25 health)", "BLEED"); } }));
                break;
            case 8: case 9: rabbit(); break;
            default: ledge();
        }
    }

    void bearEncounter() {
        choice("A huge grizzly bear rears up right in front of you!", "BEARSEE",
            o("RUN!", () -> mini(MG.RUNNER, "bear", "OUTRUN THE BEAR!", "SPACE or UP to jump logs, rocks, and brambles. Two hits and it catches you!",
                () -> { fx(0, -10, 0); say("You outran the bear and lost it in the trees! (-10 energy)", "NONE"); },
                () -> { fx(-40, 0, 0); say("The bear caught up and mauled you! (-40 health)", "BEAR"); })),
            o("Play dead", () -> { if (rnd.nextDouble() < 0.55) say("You lie perfectly still. The bear sniffs you... and wanders off. Phew!", "NONE");
                                   else { fx(-35, 0, 0); say("The bear wasn't fooled! It swatted you before leaving. (-35 health)", "BEAR"); } }),
            food > 0 ? o("Toss it food (-1 food)", () -> { inv(-1, 0); say("You toss your food. The bear grabs it and lumbers away.", "NONE"); }) : null);
    }

    void berries() {
        choice("You find a bush heavy with shiny berries. Some berries in this forest are poisonous...", "BERRIES",
            o("Pick them all (+3 food, risky)", () -> { inv(3, 0); risky = Math.min(food, risky + 3); say("You stuff your pack with berries. Hopefully they're all safe to eat... (+3 food)", "NONE"); }),
            o("Only ones you know (+1 food)", () -> { inv(1, 0); say("You carefully pick only the berries you recognize. (+1 food)", "NONE"); }),
            o("Taste one first", () -> { if (rnd.nextDouble() < 0.6) { inv(2, 0); fx(0, 0, 10); say("Sweet and safe! You eat a handful and pack the rest. (+2 food, +10 hunger)", "EAT"); }
                                         else { fx(-15, 0, 0); say("Bitter! You spit it out, but you still feel queasy. (-15 health)", "SICK"); } }));
    }

    void rabbit() {
        choice("A plump rabbit hops out of the brush. Dinner?", "RABBIT",
            o("Hunt it with a spear", () -> mini(MG.TIMING, "spear", "THROW YOUR SPEAR!", "Press SPACE while the marker is in the narrow green zone. Land 3 throws!",
                () -> { inv(2, 0); say("Direct hit! You'll eat well tonight. (+2 food)", "NONE"); },
                () -> { fx(-10, 0, 0); say("The rabbit escaped and you twisted your ankle chasing it. (-10 health)", "BLEED"); })),
            o("Let it go", () -> say("You watch the rabbit hop away into the ferns.", "NONE")));
    }

    void ledge() {
        choice("You spot a chunk of the plane wreck caught on a cliff ledge below. There might be supplies inside!", "LEDGE",
            o("Climb down to it", () -> mini(MG.SIMON, "cliff", "MEMORIZE THE HANDHOLDS!", "Watch the sequence flash, then press the arrow keys in order. 2 mistakes and you fall!",
                () -> { inv(2, 1); fx(25, 0, 0); say("You found a first-aid kit and snacks in the wreckage! (+25 health, +2 food, +1 wood)", "HEAL"); },
                () -> { fx(-25, 0, 0); say("You lost your grip and tumbled down the rocks! (-25 health)", "BLEED"); })),
            o("Too dangerous, leave it", () -> say("You decide it isn't worth the risk and head back to camp.", "NONE")));
    }

    // ---------------- wood & fire
    void chop() {
        mini(MG.MASH, "axe", "CHOP THE FALLEN TREE!", "Alternate LEFT and RIGHT arrows fast! It fights back hard.",
            () -> { inv(0, 3); say("TIMBER! You chopped a big stack of firewood. (+3 wood)", "WOOD"); },
            () -> { if (mgMeter > 55) { inv(0, 1); say("Your arms gave out before you finished. (+1 wood)", "WOOD"); }
                    else say("The trunk was too tough. You got nothing but blisters.", "NONE"); });
    }

    void buildFire() {
        wood = Math.max(0, wood - 1); pop("-1 Wood", new Color(200, 140, 80)); sfx.fireBurst();
        mini(MG.TIMING, "fire", "STRIKE THE FLINT!", "Press SPACE while the marker is in the green zone. 3 sparks light the fire!",
            () -> { fire = true; fx(0, 10, 0); emitSparks(490, 440, 24, YEL, 3.2f, 35); say("The kindling catches - you made a fire! It will keep you warm and keep predators away tonight. (+10 energy)", "FIRE"); },
            () -> { if (rnd.nextBoolean()) { rain = true; rainFrames = 300; if (wood > 0) inv(0, -1); say("The sparks died out, then it started raining. Your wood is soaked! (-1 wood)", "RAIN"); }
                    else { fx(-15, 0, 0); say("A flare-up singed your hands and the fire went out! (-15 health)", "BURN"); } });
    }

    void eat() {
        double r = rnd.nextDouble();
        if (food > 0) {
            boolean berry = risky > 0;
            food--; if (berry) risky--; pop("-1 Food", ORG);
            if (r < (berry ? 0.4 : 0.1)) { fx(-30, 0, 0); say(berry ? "Those untested berries were poisonous! You feel terrible. (-30 health)" : "Something in your pack had gone bad! (-30 health)", "SICK"); }
            else if (r < 0.6 && !berry) { fx(10, 0, 35); say("You found good food in your pack - delicious! (+35 hunger, +10 health)", "EAT"); }
            else { fx(10, 0, 15); say(berry ? "The berries were safe this time. (+15 hunger, +10 health)" : "You ate some food. (+15 hunger, +10 health)", "EAT"); }
        } else if (r < 0.5) { fx(0, 0, -20); say("You searched everywhere but couldn't find any food! (-20 hunger)", "NONE"); }
        else if (r < 0.8) { fx(0, 0, 20); say("You found some good food! (+20 hunger)", "EAT"); }
        else { fx(-30, 0, 0); say("You ate unknown berries and got sick! (-30 health)", "SICK"); }
    }

    // ---------------- explore events
    void explore() {
        if (hearBeacon(null, "You hear the beacon beeping deep in the woods! A tangled maze of thorns, storms and beasts lies ahead. Press FOLLOW THE BEACON (30+ energy).")) return;
        switch (rnd.nextInt(7)) {
            case 0: river(); break;
            case 1: hive(); break;
            case 2: fx(35, 0, 0); say("You found healing plants! (+35 health)", "HEAL"); break;
            case 3: squirrelAttack(); break;
            case 4: campsite(); break;
            case 5: bearEncounter(); break;
            default: say("You wandered for hours but only found more trees...", "NONE");
        }
    }

    void squirrelAttack() {
        mini(MG.DODGE, "acorns", "DODGE THE ACORNS!", "Hold LEFT and RIGHT arrows to dodge falling acorns! 2 hits hurts badly.",
            () -> say("You dodged every single acorn and slipped past the furious squirrel! (+0 damage)", "NONE"),
            () -> { fx(-20, 0, 0); say("A barrage of acorns pelted you before you escaped! (-20 health)", "SQUIRREL"); });
    }

    void river() {
        choice("You discover a rushing river with crystal-clear water.", "RIVER",
            o("Drink from it", () -> { if (rnd.nextDouble() < 0.75) { fx(15, 0, 5); say("Cold and refreshing! (+15 health, +5 hunger)", "NONE"); }
                                       else { fx(-15, 0, 0); say("The water must have been dirty. Your stomach churns. (-15 health)", "SICK"); } }),
            o("Catch fish", () -> mini(MG.TIMING, "fish", "CATCH A FISH!", "Press SPACE while the marker is in the green zone to reel in. 3 tugs lands it!",
                () -> { inv(3, 0); say("You landed a big trout! (+3 food)", "NONE"); },
                () -> say("The fish snapped your line and got away.", "NONE"))),
            o("Cross the stepping stones", () -> mini(MG.SEQ, "stones", "CROSS THE RIVER!", "Type the arrows in order to hop stone to stone. 2 slips and you fall in!",
                () -> { fx(30, 0, 0); say("On the far bank you find a patch of healing herbs! (+30 health)", "HEAL"); },
                () -> { fx(-20, -10, 0); say("SPLASH! You slipped into the icy water. (-20 health, -10 energy)", "SPLASH"); })));
    }

    void hive() {
        choice("You find a beehive dripping with golden honey. The bees haven't noticed you... yet.", "HIVE",
            o("Grab the honey!", () -> { inv(2, 0); mini(MG.RUNNER, "bees", "RUN FROM THE BEES!", "SPACE or UP to jump obstacles. Two hits and the swarm catches you!",
                () -> say("You escaped the swarm with your honey! (+2 food)", "NONE"),
                () -> { fx(-25, 0, 0); say("The bees caught you! Stings everywhere! (-25 health)", "BEES"); }); }),
            o("Sneak away quietly", () -> { if (rnd.nextDouble() < 0.7) say("You tiptoe away without disturbing them.", "NONE");
                                            else { fx(-15, 0, 0); say("You stepped on a twig! A few bees chased you. (-15 health)", "BEES"); } }));
    }

    void campsite() {
        choice("You find an abandoned campsite. A torn tent flaps in the wind.", "CAMP",
            o("Search the tent (-10E)", () -> { fx(0, -10, 0); if (rnd.nextDouble() < 0.6) { inv(2, 2); say("Jackpot! Canned food and dry firewood. (+2 food, +2 wood)", "WOOD"); }
                                                 else { fx(-20, 0, 0); say("A snake was hiding inside and bit you! (-20 health)", "SNAKE"); } }),
            o("Grab cans by the firepit", () -> mini(MG.CATCH, "cans", "CATCH THE FALLING CANS!", "Hold LEFT and RIGHT arrows to catch cans before they hit the ground. Catch 6!",
                () -> { inv(2, 0); say("Clean catch! You rescued two cans of rations. (+2 food)", "NONE"); },
                () -> say("Most of the cans dented and spilled in the dirt.", "NONE"))));
    }

    // ---------------- sleeping (always restores energy to 100)
    void sleep() {
        if (fire || day == 1 || rnd.nextDouble() < 0.5) { doSleep(fire && day > 1 ? "Wolves howled nearby, but your fire kept them away. " : ""); return; }
        targetLight = 0.3f;
        choice("As you lie down, glowing eyes appear in the dark... WOLVES are circling your camp!", "WOLVES",
            o("Climb a tree", () -> mini(MG.SEQ, "tree", "CLIMB THE TREE!", "Type the arrow keys in order to climb. 2 slips and you fall!",
                () -> doSleep("You spent the night safe in the branches. "),
                () -> { fx(-25, 0, 0); doSleep("You slipped, and a wolf bit you before the pack left! (-25 health) "); })),
            wood > 0 ? o("Wave a burning branch (-1 wood)", () -> { inv(0, -1); doSleep("The wolves fled from the flames. "); }) : null,
            o("Shout and throw rocks", () -> { if (rnd.nextBoolean()) doSleep("You scared the wolves off! ");
                                               else { fx(-30, 0, 0); doSleep("One wolf lunged and bit you before the pack fled! (-30 health) "); } }));
    }
    void doSleep(String pre) {
        int hp = fire ? 15 : 5;
        fx(hp, 0, -10);
        int gain = (int) Math.round(100 - energy); energy = 100;
        if (gain > 0) pop("+" + gain + " Energy", YEL);
        say(pre + (fire ? "You slept warmly beside your fire." : "You curled up and slept.") + " Energy fully restored! (+" + hp + " health, -10 hunger)", "SLEEP");
        if (checkEnd()) return;
        startNight();
    }

    void startNight() { busy = true; nightTimer = 220; targetLight = 0.04f; sfx.setMode(1); }
    void newDay() {
        day++;
        if (day > 5) { end(false, "Five days have passed and the beacon was never found. Rescue never came."); return; }
        hunger = Math.max(0, hunger - 5); pop("-5 Hunger (overnight)", ORG);
        fire = false; targetLight = 1f; busy = false; msg = DAY_TEXT[day - 1]; ev = "NONE"; sfx.setMode(0);
        if (checkEnd()) return;
        refreshButtons();
    }

    // ------------------------------------------------------------ mini-games
    void mini(MG type, String theme, String title, String help, Runnable win, Runnable lose) {
        mg = type; mgTheme = theme; mgTitle = title; mgHelp = help; mgWin = win; mgLose = lose;
        mgTick = 0; mgScore = 0; mgFails = 0; mgDone = false; mgLastKey = -1; mgHitTick = -100;
        leftHeld = false; rightHeld = false; fallItems.clear(); fallSpawnTimer = 0;
        int d = day - 1;   // harder every day
        switch (type) {
            case TIMING:
                mgGoal = 3; mgMaxFails = 2; mgTime = 520 - d * 25; mgPos = 0; mgDir = 1;
                mgSpeed = 0.021 + d * 0.0045; newZone(); break;
            case RUNNER:
                mgGoal = 0; mgMaxFails = 2; mgTime = 340 + d * 35; runY = 0; runVy = 0;
                runSpeed = 9.5 + d * 1.3; runObs.clear(); runNext = 28; break;
            case MASH:
                mgMeter = 0; mgMaxFails = 1; mgTime = 210 - d * 10; mgDecay = 0.55 + d * 0.12; break;
            case SEQ:
                mgGoal = 2; mgMaxFails = 2; mgTime = 280 - d * 20; newSeq(); break;
            case DODGE:
                mgGoal = 0; mgMaxFails = 2; mgTime = 280 + d * 25; catcherX = W / 2; break;
            case CATCH:
                mgGoal = 6 + d; mgMaxFails = 3 + (d / 2); mgTime = 300 + d * 20; catcherX = W / 2; break;
            case SIMON:
                mgGoal = 3; mgMaxFails = 2; mgTime = 420; simonStepDelay = Math.max(12, 22 - d * 2); newSimon(); break;
        }
        setState(S.MINI);
    }
    void newZone() {
        mgZoneW = Math.max(0.055, 0.14 - mgScore * 0.022 - (day - 1) * 0.012);
        mgZone = mgZoneW / 2 + rnd.nextDouble() * (1 - mgZoneW);
    }
    void newSeq() {
        seq = new int[5 + day + mgScore];
        for (int i = 0; i < seq.length; i++) seq[i] = rnd.nextInt(4);
        seqIdx = 0;
    }
    void newSimon() {
        int len = 3 + mgScore + (day - 1) / 2;
        seq = new int[len];
        for (int i = 0; i < seq.length; i++) seq[i] = rnd.nextInt(4);
        seqIdx = 0;
        simonShowUntil = mgTick + READY + seq.length * simonStepDelay + 12;
    }
    void mgResult(boolean w) {
        if (mgDone || state != S.MINI) return;
        mgDone = true; mgWon = w; mgEnd = mgTick;
        if (w) sfx.good(); else { sfx.bad(); flash = 8; shake = 6; }
    }
    void finishMini() {
        Runnable r = mgWon ? mgWin : mgLose;
        setState(S.GAME); arrive = false; r.run(); post();
    }

    void updateMini() {
        mgTick++;
        if (mgDone) { if (mgTick - mgEnd > 45) finishMini(); return; }
        if (mgTick < READY) return;
        int t = mgTick - READY;
        int d = day - 1;
        if (mg != MG.RUNNER && mg != MG.DODGE && t > mgTime) { mgResult(false); return; }   // out of time
        switch (mg) {
            case TIMING:
                mgPos += mgSpeed * mgDir;
                if (mgPos > 1) { mgPos = 1; mgDir = -1; }
                if (mgPos < 0) { mgPos = 0; mgDir = 1; }
                break;
            case MASH:
                mgMeter = Math.max(0, mgMeter - mgDecay);
                break;
            case RUNNER:
                runY += runVy; runVy -= 1.15; if (runY <= 0) { runY = 0; runVy = 0; }
                if (--runNext <= 0 && t < mgTime - 45) {
                    runObs.add(new double[]{W + 40, rnd.nextInt(3)});
                    runNext = Math.max(20, 32 + rnd.nextInt(26) - d * 3);
                }
                for (Iterator<double[]> it = runObs.iterator(); it.hasNext(); ) {
                    double[] ob = it.next(); ob[0] -= runSpeed;
                    if (ob[0] < 246 && ob[0] + 40 > 210 && runY < 38) {
                        it.remove(); mgFails++; mgHitTick = mgTick; flash = 6; shake = 5; sfx.bad();
                        if (mgFails >= mgMaxFails) { mgResult(false); return; }
                    } else if (ob[0] < -60) it.remove();
                }
                if (t >= mgTime) mgResult(true);
                break;
            case DODGE: {
                int moveSpd = 8 + d;
                if (leftHeld) catcherX = Math.max(110, catcherX - moveSpd);
                if (rightHeld) catcherX = Math.min(W - 110, catcherX + moveSpd);
                if (--fallSpawnTimer <= 0 && t < mgTime - 30) {
                    double fx0 = 130 + rnd.nextDouble() * (W - 260);
                    double vx = (rnd.nextDouble() - 0.5) * (2.2 + d * 0.5);
                    double vy = 5.5 + rnd.nextDouble() * 2.5 + d * 0.8;
                    fallItems.add(new double[]{fx0, 150, vx, vy, 13});
                    fallSpawnTimer = Math.max(8, 18 - d * 2);
                }
                for (Iterator<double[]> it = fallItems.iterator(); it.hasNext(); ) {
                    double[] itm = it.next();
                    itm[0] += itm[2]; itm[1] += itm[3];
                    if (itm[0] < 110 || itm[0] > W - 110) itm[2] = -itm[2];
                    if (Math.abs(itm[0] - catcherX) < 32 && itm[1] + itm[4] > 410 && itm[1] - itm[4] < 465) {
                        it.remove(); mgFails++; mgHitTick = mgTick; flash = 6; shake = 5; sfx.bad();
                        if (mgFails >= mgMaxFails) { mgResult(false); return; }
                    } else if (itm[1] > 475) it.remove();
                }
                if (t >= mgTime) mgResult(true);
                break;
            }
            case CATCH: {
                int moveSpd = 9 + d;
                if (leftHeld) catcherX = Math.max(120, catcherX - moveSpd);
                if (rightHeld) catcherX = Math.min(W - 120, catcherX + moveSpd);
                if (--fallSpawnTimer <= 0 && t < mgTime - 35) {
                    double fx0 = 140 + rnd.nextDouble() * (W - 280);
                    double vy = 4.5 + rnd.nextDouble() * 2.0 + d * 0.65;
                    fallItems.add(new double[]{fx0, 155, 0, vy, 14});
                    fallSpawnTimer = Math.max(11, 22 - d * 2);
                }
                for (Iterator<double[]> it = fallItems.iterator(); it.hasNext(); ) {
                    double[] itm = it.next();
                    itm[1] += itm[3];
                    if (Math.abs(itm[0] - catcherX) < 46 && itm[1] + itm[4] > 420 && itm[1] - itm[4] < 465) {
                        it.remove(); mgScore++; mgHitTick = mgTick; sfx.click();
                        if (mgScore >= mgGoal) { mgResult(true); return; }
                    } else if (itm[1] > 470) {
                        it.remove(); mgFails++; shake = 4; sfx.bad();
                        if (mgFails >= mgMaxFails) { mgResult(false); return; }
                    }
                }
                break;
            }
            case SIMON:
                break;
            default: break;
        }
    }

    void keyMini(int k) {
        if (k == KeyEvent.VK_ESCAPE) { mgResult(false); return; }
        if (mgDone || mgTick < READY) return;
        switch (mg) {
            case TIMING:
                if (k != KeyEvent.VK_SPACE) return;
                if (Math.abs(mgPos - mgZone) <= mgZoneW / 2) {
                    mgScore++; mgHitTick = mgTick; sfx.click();
                    if (mgScore >= mgGoal) mgResult(true);
                    else { newZone(); mgSpeed = Math.min(0.055, mgSpeed * 1.24); }
                } else {
                    mgFails++; shake = 4; sfx.bad();
                    if (mgFails >= mgMaxFails) mgResult(false);
                }
                break;
            case MASH:
                if ((k == KeyEvent.VK_LEFT || k == KeyEvent.VK_RIGHT) && k != mgLastKey) {
                    mgMeter += 4.2; mgLastKey = k; mgHitTick = mgTick; sfx.step();
                    if (mgMeter >= 100) { mgMeter = 100; mgResult(true); }
                }
                break;
            case RUNNER:
                if ((k == KeyEvent.VK_SPACE || k == KeyEvent.VK_UP) && runY == 0) { runVy = 13.5; sfx.click(); }
                break;
            case DODGE:
            case CATCH:
                if (k == KeyEvent.VK_LEFT) leftHeld = true;
                if (k == KeyEvent.VK_RIGHT) rightHeld = true;
                break;
            case SEQ: {
                int dir = k == KeyEvent.VK_UP ? 0 : k == KeyEvent.VK_RIGHT ? 1 : k == KeyEvent.VK_DOWN ? 2 : k == KeyEvent.VK_LEFT ? 3 : -1;
                if (dir < 0) return;
                if (dir == seq[seqIdx]) {
                    sfx.step();
                    if (++seqIdx >= seq.length) {
                        mgScore++; mgHitTick = mgTick;
                        if (mgScore >= mgGoal) mgResult(true); else newSeq();
                    }
                } else {
                    mgFails++; seqIdx = 0; shake = 4; sfx.bad();
                    if (mgFails >= mgMaxFails) mgResult(false);
                }
                break;
            }
            case SIMON: {
                if (mgTick < simonShowUntil) return;
                int dir = k == KeyEvent.VK_UP ? 0 : k == KeyEvent.VK_RIGHT ? 1 : k == KeyEvent.VK_DOWN ? 2 : k == KeyEvent.VK_LEFT ? 3 : -1;
                if (dir < 0) return;
                if (dir == seq[seqIdx]) {
                    sfx.step();
                    if (++seqIdx >= seq.length) {
                        mgScore++; mgHitTick = mgTick; sfx.good();
                        if (mgScore >= mgGoal) mgResult(true); else newSimon();
                    }
                } else {
                    mgFails++; seqIdx = 0; shake = 5; sfx.bad();
                    if (mgFails >= mgMaxFails) mgResult(false);
                    else simonShowUntil = mgTick + seq.length * simonStepDelay + 12;
                }
                break;
            }
        }
    }

    void drawMini(Graphics2D g) {
        scene(g, false); g.setColor(new Color(0, 0, 0, 175)); g.fillRect(0, 0, W, H);
        center(g, mgTitle, 112, new Font("Serif", Font.BOLD, 42), YEL);
        center(g, mgHelp, 146, new Font("SansSerif", Font.BOLD, 17), new Color(235, 240, 245));
        switch (mg) {
            case TIMING: drawTiming(g); break;
            case MASH: drawMash(g); break;
            case RUNNER: drawRunner(g); break;
            case SEQ: drawSeq(g); break;
            case DODGE: drawDodge(g); break;
            case CATCH: drawCatch(g); break;
            case SIMON: drawSimon(g); break;
        }
        int t = Math.max(0, (mgDone ? mgEnd : mgTick) - READY);
        double frac = (mg == MG.RUNNER || mg == MG.DODGE) ? Math.min(1, t / (double) mgTime) : Math.max(0, 1 - t / (double) mgTime);
        g.setColor(new Color(35, 38, 45)); g.fillRoundRect(180, 505, 600, 14, 8, 8);
        g.setPaint(new GradientPaint(180, 505, (mg == MG.RUNNER || mg == MG.DODGE) ? GRN : frac < 0.25 ? RED : ORG, 780, 505, (mg == MG.RUNNER || mg == MG.DODGE) ? new Color(140, 245, 130) : frac < 0.25 ? new Color(255, 110, 110) : YEL));
        g.fillRoundRect(180, 505, (int) (600 * frac), 14, 8, 8);
        g.setColor(new Color(255, 255, 255, 55)); g.drawRoundRect(180, 505, 600, 14, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 14)); g.setColor(Color.WHITE);
        g.drawString((mg == MG.RUNNER || mg == MG.DODGE) ? "SURVIVE" : "TIME", 112, 517);
        if (mg == MG.CATCH) g.drawString("Caught: " + mgScore + " / " + mgGoal, 790, 517);
        else if (mg == MG.SIMON) g.drawString("Round: " + (mgScore + 1) + " / " + mgGoal, 790, 517);
        else if (mgMaxFails > 1) g.drawString((mg == MG.RUNNER || mg == MG.DODGE ? "Hits: " : "Misses: ") + mgFails + " / " + mgMaxFails, 790, 517);
        if (mgTick < READY) {
            center(g, "GET READY", 280, new Font("SansSerif", Font.BOLD, 34), Color.WHITE);
            center(g, "" + (3 - mgTick / 20), 380, new Font("Serif", Font.BOLD, 110), YEL);
        }
        if (mgDone) center(g, mgWon ? "SUCCESS!" : "FAILED!", 330, new Font("Serif", Font.BOLD, 90), mgWon ? GRN : RED);
    }

    void drawDodge(Graphics2D g) {
        int gy = 455;
        g.setColor(new Color(65, 48, 30)); g.fillRoundRect(100, gy, W - 200, 16, 8, 8);
        for (double[] itm : fallItems) {
            int ix = (int) itm[0], iy = (int) itm[1], r = (int) itm[4];
            g.setColor(new Color(145, 92, 42)); g.fillOval(ix - r, iy - r, r * 2, r * 2 + 4);
            g.setColor(new Color(95, 62, 30)); g.fillArc(ix - r - 1, iy - r - 5, r * 2 + 2, 12, 0, 180);
        }
        boolean blink = mgTick - mgHitTick < 25 && (tick / 3) % 2 == 0;
        if (!blink) {
            BufferedImage[] w = sp((girl ? "girl" : "boy") + "_walk");
            spr(g, w[(tick / 3) % w.length], catcherX, gy + 2, 2.0, rightHeld && !leftHeld);
        }
    }

    void drawCatch(Graphics2D g) {
        int gy = 455;
        g.setColor(new Color(65, 48, 30)); g.fillRoundRect(110, gy, W - 220, 16, 8, 8);
        for (double[] itm : fallItems) {
            int ix = (int) itm[0], iy = (int) itm[1];
            g.setColor(new Color(195, 202, 212)); g.fillRoundRect(ix - 12, iy - 15, 24, 30, 6, 6);
            g.setColor(new Color(215, 70, 55)); g.fillRect(ix - 11, iy - 6, 22, 12);
            g.setColor(Color.WHITE); g.drawRoundRect(ix - 12, iy - 15, 24, 30, 6, 6);
        }
        // basket / player
        g.setColor(new Color(175, 122, 62));
        g.fillRoundRect(catcherX - 42, gy - 22, 84, 22, 8, 8);
        g.setColor(new Color(115, 75, 35));
        g.drawRoundRect(catcherX - 42, gy - 22, 84, 22, 8, 8);
        BufferedImage idle = sp((girl ? "girl" : "boy") + "_rot")[0];
        spr(g, idle, catcherX, gy - 20, 1.8, false);
    }

    void drawSimon(Graphics2D g) {
        boolean watching = mgTick < simonShowUntil;
        int activeIdx = -1;
        if (watching && mgTick >= READY) {
            int step = (mgTick - READY) / simonStepDelay;
            if (step < seq.length && ((mgTick - READY) % simonStepDelay) < simonStepDelay - 3) activeIdx = step;
        }
        center(g, watching ? "WATCH THE PATTERN..." : "REPEAT IT NOW!", 172, new Font("SansSerif", Font.BOLD, 16), watching ? YEL : GRN);
        int n = seq.length, bw = 54, gap = 10, x0 = (W - (n * bw + (n - 1) * gap)) / 2;
        for (int i = 0; i < n; i++) {
            int x = x0 + i * (bw + gap);
            boolean lit = watching ? (i == activeIdx) : (i < seqIdx);
            Color fill = lit ? (watching ? YEL : GRN) : new Color(35, 38, 46);
            Color arrowC = lit ? new Color(20, 24, 28) : (watching ? new Color(140, 145, 155) : Color.WHITE);
            g.setColor(fill); g.fillRoundRect(x, 195, bw, bw, 12, 12);
            g.setColor(!watching && i == seqIdx ? YEL : new Color(130, 135, 145));
            g.setStroke(new BasicStroke(!watching && i == seqIdx ? 4 : 2));
            g.drawRoundRect(x, 195, bw, bw, 12, 12);
            if (!watching || i == activeIdx) drawArrow(g, x + bw / 2, 223, seq[i], 15, arrowC);
        }
        double prog = (mgScore * 1.0 + seqIdx / (double) Math.max(1, n)) / mgGoal;
        BufferedImage me = sp((girl ? "girl" : "boy") + "_rot")[0];
        g.setPaint(new GradientPaint(300, 275, new Color(115, 108, 100), 580, 485, new Color(72, 68, 64)));
        g.fillPolygon(new int[]{300, 520, 560, 540, 580, 300}, new int[]{275, 275, 340, 405, 485, 485}, 6);
        spr(g, me, 520 + prog * 60, 310 + prog * 155, 1.8, false);
    }

    void drawTiming(Graphics2D g) {
        int cx = 480, recent = mgTick - mgHitTick;
        switch (mgTheme) {
            case "fire":
                g.setColor(new Color(90, 55, 30)); g.fillRoundRect(cx - 50, 330, 100, 14, 8, 8); g.fillRoundRect(cx - 40, 318, 80, 14, 8, 8);
                if (mgScore > 0) flame(g, cx, 322, 0.4 + mgScore * 0.3);
                if (recent < 12) { g.setColor(YEL); for (int i = 0; i < 10; i++) g.fillOval(cx + (int) (Math.cos(i * 0.7) * recent * 5), 300 + (int) (Math.sin(i * 1.3) * recent * 4), 5, 5); }
                break;
            case "fish":
                g.setPaint(new GradientPaint(260, 300, new Color(50, 130, 225, 220), 260, 360, new Color(20, 65, 135, 230)));
                g.fillRoundRect(260, 300, 440, 60, 12, 12);
                g.setColor(new Color(210, 235, 255)); for (int i = 0; i < 9; i++) g.drawArc(270 + i * 48 + (tick % 48), 304, 20, 8, 0, 180);
                g.setColor(Color.WHITE); g.drawLine(cx, 190, cx + (int) (Math.sin(tick * 0.2) * 6), 320);
                if (recent < 25) { g.setColor(new Color(240, 150, 60)); g.fillOval(cx - 22, 290 - (25 - recent) * 2, 44, 20); g.fillPolygon(new int[]{cx + 18, cx + 34, cx + 34}, new int[]{300 - (25 - recent) * 2, 290 - (25 - recent) * 2, 310 - (25 - recent) * 2}, 3); }
                break;
            default: {   // spear / rabbit
                int rx0 = cx + (int) (Math.sin(tick * 0.08) * 175), ry0 = 340 - (int) Math.abs(Math.sin(tick * 0.24) * 32);
                g.setColor(new Color(0, 0, 0, 70)); g.fillOval(rx0 - 22, 344, 44, 10);
                g.setColor(Color.WHITE); g.fillOval(rx0 - 20, ry0 - 18, 40, 26); g.fillOval(rx0 - 28, ry0 - 30, 20, 18); g.fillRoundRect(rx0 - 26, ry0 - 52, 7, 24, 5, 5); g.fillRoundRect(rx0 - 16, ry0 - 52, 7, 24, 5, 5);
                if (recent < 15) { g.setColor(new Color(175, 120, 60)); g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.drawLine(rx0 - 60 + recent * 3, ry0 - 40, rx0, ry0 - 8); }
            }
        }
        int bx = 180, by = 400, bw = 600;
        g.setColor(new Color(35, 38, 45)); g.fillRoundRect(bx, by, bw, 36, 12, 12);
        g.setPaint(new GradientPaint(bx, by, new Color(65, 195, 85, 230), bx, by + 36, new Color(35, 135, 55, 230)));
        g.fillRoundRect(bx + (int) ((mgZone - mgZoneW / 2) * bw), by, (int) (mgZoneW * bw), 36, 8, 8);
        g.setColor(Color.WHITE); g.setStroke(new BasicStroke(2)); g.drawRoundRect(bx, by, bw, 36, 12, 12);
        g.setColor(YEL); g.fillRoundRect(bx + (int) (mgPos * bw) - 4, by - 8, 8, 52, 6, 6);
        for (int i = 0; i < mgGoal; i++) { g.setColor(i < mgScore ? YEL : new Color(75, 80, 90)); g.fillOval(cx - mgGoal * 20 + i * 40 + 8, 455, 24, 24); }
    }

    void drawMash(Graphics2D g) {
        g.setPaint(new GradientPaint(300, 330, new Color(135, 88, 45), 300, 400, new Color(80, 48, 22)));
        g.fillRoundRect(300, 330, 360, 70, 30, 30);
        g.setColor(new Color(185, 135, 82)); g.fillOval(630, 330, 50, 70); g.setColor(new Color(120, 80, 40)); g.drawOval(642, 345, 26, 40);
        int depth = (int) (mgMeter / 100 * 66);
        g.setColor(new Color(35, 20, 10)); g.fillPolygon(new int[]{470, 490, 480}, new int[]{330, 330, 330 + depth}, 3);
        g.fillPolygon(new int[]{462, 498, 480}, new int[]{330, 330, 330 + depth / 2}, 3);
        boolean down = mgTick - mgHitTick < 5;
        AffineTransform o = g.getTransform(); g.translate(560, 220); g.rotate(down ? -0.35 : -1.3);
        g.setColor(new Color(145, 100, 55)); g.fillRoundRect(-120, -6, 125, 12, 6, 6);
        g.setColor(new Color(195, 202, 215)); g.fillPolygon(new int[]{-120, -100, -100, -125}, new int[]{-28, -14, 14, 28}, 4);
        g.setTransform(o);
        if (down) { g.setColor(new Color(220, 190, 140)); for (int i = 0; i < 6; i++) g.fillRect(470 + rnd.nextInt(40) - 20, 310 - rnd.nextInt(40), 6, 4); }
        g.setColor(new Color(35, 38, 45)); g.fillRoundRect(280, 430, 400, 24, 10, 10);
        g.setColor(mix(ORG, GRN, (float) (mgMeter / 100))); g.fillRoundRect(280, 430, (int) (400 * mgMeter / 100), 24, 10, 10);
        g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString("CHOP " + (int) mgMeter + "%", 440, 448);
        drawArrow(g, 230, 442, 3, 18, mgLastKey == KeyEvent.VK_RIGHT ? YEL : Color.GRAY);
        drawArrow(g, 730, 442, 1, 18, mgLastKey == KeyEvent.VK_LEFT || mgLastKey < 0 ? YEL : Color.GRAY);
    }

    void drawRunner(Graphics2D g) {
        int gy = 440;
        g.setPaint(new GradientPaint(0, gy, new Color(75, 56, 36), 0, gy + 50, new Color(40, 28, 18)));
        g.fillRect(0, gy, W, 50);
        g.setColor(new Color(110, 86, 56)); int off = (int) ((tick * runSpeed) % 80);
        for (int i = 0; i < 14; i++) g.fillRoundRect(i * 80 - off, gy + 18, 36, 5, 4, 4);
        for (double[] ob : runObs) {
            int x = (int) ob[0];
            if (ob[1] == 0) { g.setColor(new Color(120, 78, 38)); g.fillRoundRect(x, gy - 30, 44, 30, 14, 14); g.setColor(new Color(180, 130, 78)); g.fillOval(x + 32, gy - 30, 14, 30); }
            else if (ob[1] == 1) { g.setColor(new Color(135, 138, 145)); g.fillPolygon(new int[]{x, x + 10, x + 30, x + 44, x + 40}, new int[]{gy, gy - 26, gy - 34, gy - 18, gy}, 5); }
            else { g.setColor(new Color(32, 92, 40)); g.fillOval(x, gy - 32, 44, 34); g.setColor(new Color(180, 45, 70)); for (int i = 0; i < 5; i++) g.fillOval(x + 6 + i * 7, gy - 26 + (i % 2) * 10, 6, 6); }
        }
        if (mgTheme.equals("bear")) spr(g, sp("bear_atk")[(tick / 4) % 9], 70, gy + 4, 3.4, false);
        else for (int i = 0; i < 22; i++) { double a = tick * 0.3 + i; int bx = (int) (80 + Math.cos(a) * 45), by = (int) (360 + Math.sin(a * 1.3) * 45); g.setColor(YEL); g.fillOval(bx, by, 9, 7); g.setColor(Color.BLACK); g.fillRect(bx + 3, by, 2, 7); }
        boolean blink = mgTick - mgHitTick < 30 && (tick / 3) % 2 == 0;
        if (!blink) { BufferedImage[] w = sp((girl ? "girl" : "boy") + "_walk"); spr(g, w[(tick / 3) % w.length], 228, gy - runY + 2, 2.0, false); }
    }

    void drawSeq(Graphics2D g) {
        int n = seq.length, bw = 56, gap = 10, x0 = (W - (n * bw + (n - 1) * gap)) / 2;
        for (int i = 0; i < n; i++) {
            int x = x0 + i * (bw + gap);
            g.setColor(i < seqIdx ? new Color(55, 165, 80) : new Color(35, 38, 46)); g.fillRoundRect(x, 180, bw, bw, 12, 12);
            g.setColor(i == seqIdx ? YEL : new Color(130, 135, 145)); g.setStroke(new BasicStroke(i == seqIdx ? 4 : 2)); g.drawRoundRect(x, 180, bw, bw, 12, 12);
            drawArrow(g, x + bw / 2, 208, seq[i], 16, i < seqIdx ? new Color(215, 255, 220) : Color.WHITE);
        }
        double prog = (mgScore * 1.0 + seqIdx / (double) n) / mgGoal;
        BufferedImage me = sp((girl ? "girl" : "boy") + "_rot")[mgTheme.equals("tree") ? 4 : mgTheme.equals("cliff") ? 0 : 2];
        switch (mgTheme) {
            case "tree":
                g.setColor(new Color(85, 52, 28)); g.fillRoundRect(455, 260, 50, 230, 8, 8);
                g.setColor(new Color(28, 82, 42)); g.fillOval(360, 240, 240, 90);
                spr(g, me, 480, 490 - prog * 200, 2.0, false);
                for (int i = 0; i < 3; i++) wolf(g, 260 + i * 70 + (int) (Math.sin(tick * 0.1 + i) * 8), 490, 0.8);
                break;
            case "cliff":
                g.setPaint(new GradientPaint(300, 260, new Color(115, 108, 100), 580, 490, new Color(72, 68, 64)));
                g.fillPolygon(new int[]{300, 520, 560, 540, 580, 300}, new int[]{260, 260, 330, 400, 490, 490}, 6);
                g.setColor(new Color(165, 170, 180)); g.fillRoundRect(560, 450, 90, 30, 14, 14);
                spr(g, me, 520 + prog * 60, 300 + prog * 160, 1.8, false);
                break;
            default:   // stones
                g.setPaint(new GradientPaint(150, 380, new Color(65, 140, 225), 150, 460, new Color(30, 75, 150)));
                g.fillRoundRect(150, 380, 660, 80, 14, 14);
                g.setColor(new Color(210, 235, 255)); for (int i = 0; i < 12; i++) g.drawArc(160 + i * 55 + (tick % 55), 395, 20, 8, 0, 180);
                g.setColor(new Color(135, 138, 145)); for (int i = 0; i < 6; i++) g.fillOval(200 + i * 110, 410, 70, 26);
                spr(g, me, 235 + prog * 550, 426, 1.8, false);
        }
    }

    void drawArrow(Graphics2D g, int cx, int cy, int dir, int s, Color c) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.rotate(dir * Math.PI / 2);
        g.setColor(c); g.fillPolygon(new int[]{0, s, s / 3, s / 3, -s / 3, -s / 3, -s}, new int[]{-s, 0, 0, s, s, 0, 0}, 7);
        g.setTransform(o);
    }

    void wolf(Graphics2D g, int x, int y, double s) {   // y = feet
        g.setColor(new Color(115, 118, 128));
        g.fill(new Ellipse2D.Double(x - 35 * s, y - 48 * s, 70 * s, 32 * s));
        for (int i = 0; i < 4; i++) g.fillRect((int) (x - 28 * s + i * 17 * s), (int) (y - 22 * s), (int) (7 * s), (int) (22 * s));
        g.fill(new Ellipse2D.Double(x - 58 * s, y - 64 * s, 30 * s, 26 * s));
        g.fillPolygon(new int[]{(int) (x - 55 * s), (int) (x - 50 * s), (int) (x - 44 * s)}, new int[]{(int) (y - 58 * s), (int) (y - 74 * s), (int) (y - 60 * s)}, 3);
        g.fillPolygon(new int[]{(int) (x - 42 * s), (int) (x - 37 * s), (int) (x - 31 * s)}, new int[]{(int) (y - 60 * s), (int) (y - 76 * s), (int) (y - 60 * s)}, 3);
        g.fillPolygon(new int[]{(int) (x + 32 * s), (int) (x + 56 * s), (int) (x + 30 * s)}, new int[]{(int) (y - 40 * s), (int) (y - 56 * s), (int) (y - 30 * s)}, 3);
        g.setColor(new Color(255, 230, 60)); g.fillOval((int) (x - 52 * s), (int) (y - 56 * s), (int) (5 * s) + 2, (int) (5 * s) + 2); g.fillOval((int) (x - 41 * s), (int) (y - 56 * s), (int) (5 * s) + 2, (int) (5 * s) + 2);
    }

    // ------------------------------------------------------------ maze mini-game
    void followBeacon() {
        if (busy) return;
        if (energy < 30 && !warn("You have under 30 energy. The maze drains energy with every step, and you may collapse inside.")) return;
        buildMaze(); setState(S.MAZE);
    }

    void buildMaze() {
        int cw = Math.min(9 + day / 2, 12);
        int ch = Math.min(7 + day / 2, 10);

        mc = cw * 2 + 1;
        mr = ch * 2 + 1;

        mz = new int[mr][mc];
        for (int[] r : mz) Arrays.fill(r, 1);

        seen = new boolean[mr][mc];

        Deque<int[]> st = new ArrayDeque<>();
        mz[1][1] = 0;
        st.push(new int[]{1, 1});

        int[][] d = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};

        while (!st.isEmpty()) {
            int[] c = st.peek();
            List<int[]> n = new ArrayList<>();

            for (int[] v : d) {
                int nx = c[0] + v[0];
                int ny = c[1] + v[1];

                if (nx > 0 && ny > 0 &&
                    nx < mc - 1 && ny < mr - 1 &&
                    mz[ny][nx] == 1) {
                    n.add(v);
                }
            }

            if (n.isEmpty()) {
                st.pop();
                continue;
            }

            int[] v = n.get(rnd.nextInt(n.size()));

            mz[c[1] + v[1] / 2][c[0] + v[0] / 2] = 0;
            mz[c[1] + v[1]][c[0] + v[0]] = 0;

            st.push(new int[]{
                c[0] + v[0],
                c[1] + v[1]
            });
        }

        for (int i = 0; i < (cw * ch) / 5; i++) {
            int x = 1 + rnd.nextInt(mc - 2);
            int y = 1 + rnd.nextInt(mr - 2);

            if (mz[y][x] == 1) {
                int open = 0;

                if (mz[y - 1][x] == 0) open++;
                if (mz[y + 1][x] == 0) open++;
                if (mz[y][x - 1] == 0) open++;
                if (mz[y][x + 1] == 0) open++;

                if (open >= 2) mz[y][x] = 0;
            }
        }

        px = py = 1;
        obs.clear();

        int enemyCount = Math.min(1 + day / 2, 3);

        for (int i = 0; i < enemyCount; i++) {
            int x, y;
            int attempts = 0;

            do {
                x = 1 + rnd.nextInt(mc - 2);
                y = 1 + rnd.nextInt(mr - 2);
                attempts++;
            } while (
                (mz[y][x] == 1 ||
                 Math.abs(x - 1) + Math.abs(y - 1) < 10 ||
                 Math.abs(x - (mc - 2)) + Math.abs(y - (mr - 2)) < 5)
                && attempts < 500
            );

            if (mz[y][x] == 0 &&
                Math.abs(x - 1) + Math.abs(y - 1) >= 10) {
                obs.add(new int[]{x, y, rnd.nextInt(4), 0, 0});
            }
        }

        tile = Math.min(W / mc, (H - HUD) / mr);
        ox = (W - tile * mc) / 2;
        oy = HUD + ((H - HUD) - tile * mr) / 2;

        mmsg = "Find the beacon! Arrow keys move. ESC retreats. Watch out for wildlife!";
    }

    void movePlayer(int dx, int dy) {
        int nx = px + dx;
        int ny = py + dy;

        if (nx < 0 || ny < 0 ||
            nx >= mc || ny >= mr ||
            mz[ny][nx] == 1) return;

        px = nx;
        py = ny;
        sfx.step();

        energy = Math.max(0, energy - 0.15);

        pdir = dx > 0 ? 2 : dx < 0 ? 6 : dy > 0 ? 0 : 4;

        if (px == mc - 2 && py == mr - 2) {
            sfx.good();
            end(true, "You found the radio beacon and activated it! A rescue helicopter is on its way!");
            return;
        }

        collide();

        if (state == S.MAZE && energy <= 0) {
            energy = 10;
            mmsg = "You're exhausted! Find the beacon quickly!";
        }
    }

    void collide() {
        for (int[] o : obs) {
            if (o[0] == px && o[1] == py) {

                health = Math.max(0, health - 10);
                flash = 10;
                shake = 5;
                sfx.bad();

                int bx = px;
                int by = py;

                if (by > 1 && mz[by - 1][bx] == 0) {
                    py = by - 1;
                } else if (by < mr - 2 && mz[by + 1][bx] == 0) {
                    py = by + 1;
                } else if (bx > 1 && mz[by][bx - 1] == 0) {
                    px = bx - 1;
                } else if (bx < mc - 2 && mz[by][bx + 1] == 0) {
                    px = bx + 1;
                }

                mmsg = "A " + OBS_NAME[o[2]] +
                       " attacked you! (-10 health) Keep moving!";

                if (health <= 0) {
                    end(false, "You were mauled in the thorn maze...");
                }

                return;
            }
        }
    }

    void updateMaze() {
        for (int[] o : obs) {

            if (tick % (OBS_SPEED[o[2]] * 2) != 0) continue;

            int[][] d = {
                {1, 0}, {-1, 0},
                {0, 1}, {0, -1}
            };

            List<int[]> opts = new ArrayList<>();

            for (int[] v : d) {
                int nx = o[0] + v[0];
                int ny = o[1] + v[1];

                if (nx > 0 && ny > 0 &&
                    nx < mc - 1 && ny < mr - 1 &&
                    mz[ny][nx] == 0 &&
                    !(v[0] == -o[3] && v[1] == -o[4])) {

                    opts.add(v);
                }
            }

            if (opts.isEmpty()) {
                o[3] = -o[3];
                o[4] = -o[4];
                continue;
            }

            int[] v = opts.get(rnd.nextInt(opts.size()));

            o[0] += v[0];
            o[1] += v[1];

            o[3] = v[0];
            o[4] = v[1];
        }

        collide();

        if (state != S.MAZE) return;

        for (int y = Math.max(0, py - 7);
             y <= Math.min(mr - 1, py + 7); y++) {

            for (int x = Math.max(0, px - 7);
                 x <= Math.min(mc - 1, px + 7); x++) {

                if ((x - px) * (x - px) +
                    (y - py) * (y - py) <= 49) {

                    seen[y][x] = true;
                }
            }
        }
    }

    void leaveMaze(String m) {
        setState(S.GAME);
        say(m, "NONE");

        if (checkEnd()) return;

        refreshButtons();
    }

    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (state == S.MINI) { keyMini(k); return; }
        if (state == S.GAME && choosing && k >= KeyEvent.VK_1 && k <= KeyEvent.VK_9) { pick(k - KeyEvent.VK_1); return; }
        if (state == S.MAZE) {
            if (k == KeyEvent.VK_LEFT) movePlayer(-1, 0); else if (k == KeyEvent.VK_RIGHT) movePlayer(1, 0);
            else if (k == KeyEvent.VK_UP) movePlayer(0, -1); else if (k == KeyEvent.VK_DOWN) movePlayer(0, 1);
            else if (k == KeyEvent.VK_ESCAPE) leaveMaze("You retreated to camp and caught your breath.");
        } else if ((state == S.WELCOME || state == S.CRASH) && (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ENTER)) setState(S.TITLE);
    }
    public void keyTyped(KeyEvent e) {}
    public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_LEFT) leftHeld = false;
        if (k == KeyEvent.VK_RIGHT) rightHeld = false;
    }

    // ------------------------------------------------------------ main loop
    public void actionPerformed(ActionEvent e) {
        tick++; stateTick++; evTick++;
        light += (targetLight - light) * 0.04f;
        if (shake > 0 && tick % 2 == 0) shake--;
        if (flash > 0) flash--;
        if (rainFrames > 0 && --rainFrames == 0) rain = false;
        if (fire && tick % 5 == 0) sparks.add(new Spark(490 + rnd.nextFloat() * 14 - 7, 435, (rnd.nextFloat() - 0.5f) * 1.1f, -1.4f - rnd.nextFloat() * 1.2f, 2f + rnd.nextFloat() * 2.5f, 34, rnd.nextBoolean() ? YEL : ORG));
        for (int i = 0; i < rx.length; i++) { ry[i] += 18; rx[i] -= 3; if (ry[i] > H) { ry[i] = -10; rx[i] = rnd.nextInt(W + 120); } }
        for (Iterator<Pop> it = pops.iterator(); it.hasNext(); ) { Pop p = it.next(); p.y -= 0.8f; if (--p.life <= 0) it.remove(); }
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) { Spark spk = it.next(); spk.x += spk.vx; spk.y += spk.vy; spk.vy += 0.04f; if (--spk.life <= 0) it.remove(); }
        if (nightTimer > 0) { nightTimer--; if (nightTimer == 110 && !ev.equals("SLEEP")) say("Night falls. You huddle in the dark and listen to the forest...", "NONE"); if (nightTimer == 0) newDay(); }
        if (state == S.WELCOME && stateTick > 100) setState(S.CRASH);
        else if (state == S.CRASH) { if (stateTick == 150) shake = 14; if (stateTick > 260) setState(S.TITLE); }
        else if (state == S.MAZE) updateMaze();
        else if (state == S.MINI) updateMini();
        repaint();
    }

    // ------------------------------------------------------------ drawing helpers
    static Color mix(Color a, Color b, float t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    void center(Graphics2D g, String s, int y, Font f, Color c) {
        g.setFont(f); int w = g.getFontMetrics().stringWidth(s);
        g.setColor(new Color(0, 0, 0, 185)); g.drawString(s, (W - w) / 2 + 3, y + 3);
        g.setColor(new Color(0, 0, 0, 90)); g.drawString(s, (W - w) / 2 + 1, y + 1);
        g.setColor(c); g.drawString(s, (W - w) / 2, y);
    }
    List<String> wrap(Graphics2D g, String t, int mw) {
        List<String> r = new ArrayList<>(); FontMetrics fm = g.getFontMetrics(); String cur = "";
        for (String w : t.split(" ")) {
            String n = cur.isEmpty() ? w : cur + " " + w;
            if (fm.stringWidth(n) > mw && !cur.isEmpty()) { r.add(cur); cur = w; } else cur = n;
        }
        r.add(cur); return r;
    }

    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK); g.fillRect(0, 0, getWidth(), getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.scale(SC, SC);
        AffineTransform base = g.getTransform();
        if (shake > 0) g.translate(rnd.nextInt(shake * 2 + 1) - shake, rnd.nextInt(shake * 2 + 1) - shake);
        switch (state) {
            case WELCOME: {
                g.setPaint(new GradientPaint(0, 0, new Color(8, 12, 20), 0, H, new Color(22, 32, 28)));
                g.fillRect(0, 0, W, H);
                int a = stateTick < 70 ? Math.min(255, stateTick * 6) : Math.max(0, 255 - (stateTick - 70) * 8);
                center(g, "Welcome To Survival Adventure", H / 2, new Font("Serif", Font.BOLD, 54), new Color(255, 255, 255, a));
                break; }
            case CRASH: paintCrash(g); break;
            case TITLE: scene(g, false); drawWreck(g); g.setColor(new Color(0, 0, 0, 95)); g.fillRect(0, 0, W, H);
                { int b = (int) (Math.sin(tick * 0.06) * 6);
                  center(g, "SURVIVAL", 190 + b, new Font("Serif", Font.BOLD, 96), new Color(255, 232, 150));
                  center(g, "ADVENTURE", 280 + b, new Font("Serif", Font.BOLD, 96), new Color(130, 235, 130));
                  center(g, "Find the radio beacon. Survive 5 days.", 340, new Font("SansSerif", Font.ITALIC, 22), Color.WHITE); }
                break;
            case SELECT: scene(g, false); g.setColor(new Color(0, 0, 0, 110)); g.fillRect(0, 0, W, H);
                center(g, "Choose your survivor", 100, new Font("Serif", Font.BOLD, 52), Color.WHITE);
                g.setColor(new Color(255, 255, 255, 28)); g.fillRoundRect(225, 235, 150, 205, 28, 28); g.fillRoundRect(585, 235, 150, 205, 28, 28);
                drawChar(g, 300, 420, false, 2.2); drawChar(g, 660, 420, true, 2.2);
                center(g, "BOY                                                    GIRL", 480, new Font("SansSerif", Font.BOLD, 28), YEL); break;
            case INTRO: scene(g, false); g.setColor(new Color(5, 10, 15, 205)); g.fillRect(0, 0, W, H);
                g.setColor(new Color(255, 255, 255, 22)); g.drawRoundRect(75, 55, 810, 445, 24, 24);
                g.setFont(new Font("SansSerif", Font.PLAIN, 21)); g.setColor(Color.WHITE); int y = 95;
                for (String l : wrap(g, "To escape the forest you must find the missing radio beacon from the plane crash. You have 5 days. If any of your meters hit zero you die, and if you do not find the radio beacon within 5 days, you die. Good luck! :)", 750)) { g.drawString(l, 105, y); y += 32; }
                y += 20;
                for (String l : wrap(g, "Each day, choose actions with the buttons below. Things will happen to you out there, and YOU decide how to react: run, fight, hide or gamble (keys 1-3 work too). Some choices start mini-games played with SPACE and the arrow keys. Sleeping ends the day and fully restores your energy. A campfire keeps predators away at night. (E = energy, H = hunger)", 750)) { g.drawString(l, 105, y); y += 32; }
                g.setColor(YEL); g.setFont(new Font("SansSerif", Font.BOLD, 26)); g.drawString("Starting inventory:   3x food,   0 wood", 105, y + 40); break;
            case GAME: scene(g, true); hud(g); bubble(g); drawPops(g); break;
            case MAZE: drawMaze(g); hud(g); drawPops(g); break;
            case MINI: drawMini(g); hud(g); drawPops(g); break;
            case END: paintEnd(g); break;
        }
        g.setTransform(base);
        if (flash > 0) { g.setColor(new Color(255, 0, 0, Math.min(255, flash * 14))); g.fillRect(0, 0, W, H); }
    }

    // ---- pseudo-3D scene & terrain
    void scene(Graphics2D g, boolean withChar) {
        float l = light;
        Color top, bot;
        if (l > 0.6f) { float t = (l - 0.6f) / 0.4f; top = mix(new Color(115, 62, 125), new Color(85, 175, 245), t); bot = mix(new Color(255, 145, 75), new Color(210, 238, 255), t); }
        else { float t = l / 0.6f; top = mix(new Color(6, 10, 28), new Color(115, 62, 125), t); bot = mix(new Color(22, 28, 66), new Color(255, 145, 75), t); }
        g.setPaint(new GradientPaint(0, 0, top, 0, 380, bot)); g.fillRect(0, 0, W, 390);
        if (l < 0.55f) {
            for (int i = 0; i < sx.length; i++) { g.setColor(new Color(255, 255, 255, Math.max(0, Math.min(255, (int) ((0.55f - l) * 1.8f * (120 + 100 * Math.sin(tick * 0.1 + i))))))); g.fillOval(sx[i], sy[i], i % 4 == 0 ? 4 : 3, i % 4 == 0 ? 4 : 3); }
            g.setPaint(new RadialGradientPaint(new Point2D.Float(815, 85), 95, new float[]{0, 1}, new Color[]{new Color(255, 250, 220, 65), new Color(255, 250, 220, 0)}));
            g.fillOval(720, -10, 190, 190);
            g.setColor(new Color(245, 245, 222)); g.fillOval(790, 60, 60, 60); g.setColor(top); g.fillOval(805, 54, 56, 56);
        }
        if (l > 0.35f) {
            int sunX = (int) (140 + (1 - l) * 650), sunY = (int) (72 + (1 - l) * 180);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(sunX + 28, sunY + 28), 120, new float[]{0, 1}, new Color[]{new Color(255, 245, 175, (int) (125 * l)), new Color(255, 245, 175, 0)}));
            g.fillOval(sunX - 92, sunY - 92, 240, 240);
            g.setColor(new Color(255, 245, 165, 240)); g.fillOval(sunX, sunY, 56, 56);
            // subtle sunbeams through canopy
            g.setPaint(new GradientPaint(sunX + 28, sunY + 28, new Color(255, 250, 200, (int) (36 * l)), 450, 380, new Color(255, 250, 200, 0)));
            g.fillPolygon(new int[]{sunX + 10, sunX + 46, 620, 280}, new int[]{sunY + 40, sunY + 40, 380, 380}, 4);
        }
        // drifting mist band
        g.setColor(mix(new Color(30, 45, 65, 45), new Color(220, 240, 255, 55), l));
        for (int i = 0; i < 4; i++) { int mx = (int) (((i * 290 + tick * 0.35f) % (W + 240)) - 120); g.fillOval(mx, 295 + (i % 2) * 18, 220, 38); }

        // distant 3D ridge with shaded left/right facets
        g.setPaint(new GradientPaint(0, 180, mix(new Color(22, 34, 56), new Color(95, 138, 152), l), 0, 360, mix(new Color(14, 22, 38), new Color(65, 105, 118), l)));
        g.fillPolygon(new int[]{0, 140, 300, 470, 620, 780, 960, 960, 0}, new int[]{340, 220, 290, 180, 280, 210, 300, 360, 360}, 9);
        g.setColor(new Color(255, 255, 255, (int)(22 * l)));
        g.drawPolyline(new int[]{0, 140, 300, 470, 620, 780, 960}, new int[]{340, 220, 290, 180, 280, 210, 300}, 7);

        // mid-ground foothills
        g.setPaint(new GradientPaint(0, 270, mix(new Color(14, 28, 36), new Color(62, 118, 102), l), 0, 370, mix(new Color(8, 18, 24), new Color(40, 82, 72), l)));
        g.fillPolygon(new int[]{0, 90, 230, 400, 560, 720, 860, 960, 960, 0}, new int[]{360, 290, 330, 270, 330, 290, 340, 320, 370, 370}, 10);

        // perspective ground plane with depth-converging trail lines
        g.setPaint(new GradientPaint(0, 330, mix(new Color(14, 34, 22), new Color(56, 140, 64), l), 0, H, mix(new Color(6, 16, 10), new Color(24, 72, 32), l)));
        g.fillRect(0, 335, W, H);
        g.setColor(mix(new Color(45, 36, 26, 110), new Color(138, 112, 72, 125), l));
        g.fillPolygon(new int[]{340, 560, 820, 140}, new int[]{345, 345, H, H}, 4);

        // ground grass & stones
        Color grassC = mix(new Color(22, 54, 34), new Color(75, 165, 78), l);
        g.setColor(grassC); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < grassX.length; i++) {
            int gx = grassX[i], gy = grassY[i], sw = (int) (Math.sin(tick * 0.05 + i) * 3);
            g.drawLine(gx, gy, gx - 3 + sw, gy - 7);
            g.drawLine(gx + 3, gy, gx + 4 + sw, gy - 8);
        }

        Color farC = mix(new Color(10, 30, 20), new Color(30, 100, 60), l), nearC = mix(new Color(8, 26, 16), new Color(25, 120, 45), l);
        for (int i = 0; i < farX.length; i++) tree(g, farX[i], 350, 0.55, farC, (int) (Math.sin(tick * 0.03 + i) * 2), l);
        for (int i = 0; i < nearX.length; i++) tree(g, nearX[i], 395 + (i % 3) * 8, nearS[i], nearC, (int) (Math.sin(tick * 0.04 + i) * 4), l);
        if (withChar) { drawPlayer(g); drawEvent(g); }
        drawSparks(g);
        if (rain) {
            g.setColor(new Color(175, 208, 255, 165)); g.setStroke(new BasicStroke(1.5f));
            for (int i = 0; i < rx.length; i++) {
                g.drawLine(rx[i], ry[i], rx[i] + 4, ry[i] + 15);
                if (ry[i] > 350 && i % 4 == 0) g.drawOval(rx[i] - 4, ry[i] + 12, 12, 4);
            }
            g.setColor(new Color(35, 48, 72, 75)); g.fillRect(0, 0, W, H);
        }
        g.setColor(new Color(5, 10, 30, (int) ((1 - l) * 140))); g.fillRect(0, 0, W, H);
        if (withChar && fire && !(ev.equals("FIRE") && evTick - (arrive ? 50 : 0) < 48)) campfire(g, 490, 450);
    }

    void tree(Graphics2D g, int x, int by, double s, Color leaf, int sway, float l) {
        // ground shadow
        g.setColor(new Color(0, 0, 0, 55));
        g.fill(new Ellipse2D.Double(x - 24 * s, by - 4 * s, 48 * s, 10 * s));
        // trunk + highlight
        g.setColor(new Color(72, 46, 24)); g.fillRoundRect((int) (x - 7 * s), (int) (by - 45 * s), (int) (14 * s), (int) (45 * s), 4, 4);
        g.setColor(new Color(98, 66, 36)); g.fillRect((int) (x - 4 * s), (int) (by - 45 * s), (int) (4 * s), (int) (45 * s));
        // layered boughs with 3D lit/shaded sides
        Color hi = mix(leaf, new Color(145, 210, 120), 0.25f * l);
        Color sh = mix(leaf, new Color(8, 18, 12), 0.35f);
        for (int k = 0; k < 3; k++) {
            int baseY = (int) (by - (30 + k * 36) * s), apex = (int) (baseY - 70 * s), hw = (int) ((50 - k * 9) * s);
            int tipX = x + sway * (k + 1) / 2;
            g.setColor(sh);
            g.fillPolygon(new int[]{x - hw, x + hw, tipX}, new int[]{baseY, baseY, apex}, 3);
            g.setColor(hi);
            g.fillPolygon(new int[]{x - hw, x, tipX}, new int[]{baseY, baseY, apex}, 3);
        }
    }

    // ---- sprites
    void spr(Graphics2D g, BufferedImage im, double cx, double bottom, double s, boolean flip) {
        int w = (int) Math.round(im.getWidth() * s), h = (int) Math.round(im.getHeight() * s);
        int x = (int) Math.round(cx - w / 2.0), y = (int) Math.round(bottom - h);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new Ellipse2D.Double(cx - w * 0.36, bottom - 5, w * 0.72, 10));
        if (flip) g.drawImage(im, x + w, y, -w, h, null); else g.drawImage(im, x, y, w, h, null);
    }

    void drawChar(Graphics2D g, int x, int y, boolean gl, double s) {   // idle portrait (character select)
        spr(g, sp((gl ? "girl" : "boy") + "_rot")[0], x, y + (int) (Math.sin(tick * 0.12) * 2), s * 2.8, false);
    }

    void drawPlayer(Graphics2D g) {
        String p = girl ? "girl_" : "boy_";
        int t = evTick - (arrive ? 50 : 0), bob = 0;
        double cx = 400; BufferedImage im;
        boolean hit = !choosing && (ev.equals("BEAR") || ev.equals("BEES") || ev.equals("SQUIRREL") || ev.equals("BLEED") || ev.equals("BATS") || ev.equals("BURN") || ev.equals("SNAKE") || ev.equals("SPLASH"));
        if (arrive && t < 0) { BufferedImage[] w = sp(p + "walk"); cx = 140 + 260 * Math.min(1.0, evTick / 50.0); im = w[(tick / 4) % w.length]; }
        else if (hit && t < 130) { BufferedImage[] h = sp(p + "hit"); im = h[(t / 5) % h.length]; }
        else if (ev.equals("FIRE")) { BufferedImage[] f = sp(p + "fire"); im = f[Math.min(f.length - 1, Math.max(0, t) / 6)]; }
        else if (ev.equals("SLEEP")) { BufferedImage[] sl = sp(p + "sleep"); im = sl[Math.min(sl.length - 1, Math.max(0, t) / 7)]; }
        else if (ev.equals("EAT") && girl && t < 90) { BufferedImage[] e = sp("girl_eat"); im = e != null ? e[Math.min(e.length - 1, t / 8)] : sp(p + "rot")[0]; }
        else { im = sp(p + "rot")[0]; bob = (int) (Math.sin(tick * 0.12) * 2); }
        spr(g, im, cx, 442 + bob, 3.6, false);
    }

    void flame(Graphics2D g, int x, int y, double s) {
        double f = Math.sin(tick * 0.5) * 3;
        g.setColor(new Color(255, 85, 15, 190)); g.fill(new Ellipse2D.Double(x - 17 * s, y - 50 * s + f * 0.7, 34 * s, 54 * s));
        g.setColor(new Color(255, 145, 25, 230)); g.fill(new Ellipse2D.Double(x - 14 * s, y - 46 * s + f, 28 * s, 50 * s));
        g.setColor(new Color(255, 235, 95)); g.fill(new Ellipse2D.Double(x - 8 * s, y - 32 * s - f, 16 * s, 34 * s));
    }
    void campfire(Graphics2D g, int x, int y) {
        g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y - 20), 175, new float[]{0, 0.55f, 1}, new Color[]{new Color(255, 175, 55, (int) (155 * (1 - light) + 50)), new Color(255, 120, 30, (int) (65 * (1 - light) + 15)), new Color(255, 120, 30, 0)}));
        g.fillOval(x - 175, y - 195, 350, 350);
        g.setColor(new Color(0, 0, 0, 75)); g.fillOval(x - 42, y - 4, 84, 14);
        g.setColor(new Color(95, 58, 30)); g.fillRoundRect(x - 30, y - 6, 60, 10, 6, 6); g.fillRoundRect(x - 24, y - 14, 48, 10, 6, 6);
        flame(g, x, y - 8, 1.15);
    }

    void drawWreck(Graphics2D g) {
        int x = 620, y = 420;
        g.setColor(new Color(0, 0, 0, 75)); g.fillOval(x - 95, y - 2, 190, 22);
        g.setPaint(new GradientPaint(x, y - 42, new Color(165, 170, 180), x, y - 6, new Color(95, 100, 112)));
        g.fill(new RoundRectangle2D.Double(x - 70, y - 40, 140, 34, 30, 30));
        g.setColor(new Color(205, 55, 55)); g.fillRect(x - 58, y - 25, 116, 4);
        g.setColor(new Color(90, 95, 105)); g.fillPolygon(new int[]{x + 40, x + 80, x + 90}, new int[]{y - 38, y - 80, y - 36}, 3);
        g.setColor(new Color(60, 65, 75)); g.fillPolygon(new int[]{x - 30, x - 90, x - 60}, new int[]{y - 6, y + 14, y - 6}, 3);
        flame(g, x - 20, y - 30, 1.2); flame(g, x + 30, y - 30, 0.9);
        for (int i = 0; i < 10; i++) { int a = Math.max(0, 145 - ((tick * 2 + i * 15) % 145)); g.setColor(new Color(85, 85, 92, a)); int r = 11 + ((tick + i * 15) % 75) / 3; g.fillOval(x - 20 + i * 4 - r / 2 + (int) (Math.sin(tick * 0.05 + i) * 14), y - 60 - (int) (((tick * 2 + i * 15) % 145) * 1.4), r, r); }
    }

    double[] planePos(double p) { return new double[]{-100 + p * 720, 40 + p * p * 380}; }
    void paintCrash(Graphics2D g) {
        int t = stateTick; light = 0.65f; scene(g, false);
        if (t < 150) {
            double p = t / 150.0; double[] pos = planePos(p);
            for (int i = 1; i < 18; i++) { double q = p - i * 0.02; if (q < 0) break; double[] sp = planePos(q); g.setColor(new Color(80, 75, 72, Math.max(0, 195 - i * 10))); g.fillOval((int) sp[0] - 32 - i, (int) sp[1] - 10 - i, 24 + i * 2, 24 + i * 2); }
            AffineTransform o = g.getTransform(); g.translate(pos[0], pos[1]); g.rotate(Math.atan2(760 * p, 720) + Math.sin(t * 0.4) * 0.06);
            g.setColor(new Color(240, 242, 248)); g.fillOval(-55, -11, 110, 24);
            g.setColor(new Color(210, 50, 50)); g.fillRect(-45, 2, 90, 4);
            g.setColor(new Color(170, 175, 185)); g.fillPolygon(new int[]{-12, -34, -18, 16}, new int[]{0, -48, -48, 0}, 4); g.fillPolygon(new int[]{-48, -62, -44, -34}, new int[]{-4, -30, -30, -4}, 4);
            g.setColor(new Color(60, 95, 150)); for (int i = 0; i < 6; i++) g.fillOval(-30 + i * 11, -6, 6, 6);
            flame(g, -52, 6, 0.85); g.setTransform(o);
            if ((t / 8) % 2 == 0) center(g, "MAYDAY! MAYDAY! WE'RE GOING DOWN!", 70, new Font("SansSerif", Font.BOLD, 32), RED);
        } else {
            drawWreck(g);
            if (t < 175) { g.setColor(new Color(255, 255, 255, Math.max(0, 255 - (t - 150) * 10))); g.fillRect(0, 0, W, H); }
            if (t > 190) center(g, "...silence.", 100, new Font("Serif", Font.ITALIC, 36), new Color(255, 255, 255, Math.min(255, (t - 190) * 6)));
        }
    }

    void paintEnd(Graphics2D g) {
        scene(g, true);
        if (win) {
            int hx = -200 + Math.min(stateTick * 5, 560), hy = 120 + (int) (Math.sin(tick * 0.1) * 6);
            g.setColor(new Color(0, 0, 0, 55)); g.fillOval(hx + 8, hy + 160, 100, 18);
            g.setPaint(new GradientPaint(hx, hy, new Color(225, 55, 55), hx, hy + 50, new Color(145, 25, 25)));
            g.fillOval(hx, hy, 110, 50); g.fillRect(hx + 100, hy + 14, 90, 8);
            g.fillRect(hx + 182, hy + 2, 7, 24);
            g.setColor(new Color(195, 235, 255, 225)); g.fillOval(hx + 12, hy + 8, 40, 30);
            g.setColor(new Color(220, 225, 235)); g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); int rl = (int) (Math.cos(tick * 0.9) * 95); g.drawLine(hx + 55 - rl, hy - 4, hx + 55 + rl, hy - 4); g.drawLine(hx + 55, hy - 4, hx + 55, hy);
            center(g, "RESCUED!", 220, new Font("Serif", Font.BOLD, 92), YEL);
        } else {
            g.setColor(new Color(60, 0, 0, 155)); g.fillRect(0, 0, W, H);
            center(g, "GAME OVER", 220, new Font("Serif", Font.BOLD, 92), RED);
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 22)); int y = 300;
        for (String l : wrap(g, endReason, 760)) { center(g, l, y, new Font("SansSerif", Font.BOLD, 22), Color.WHITE); y += 30; }
        center(g, "Survived " + Math.min(day, 5) + " day(s)", y + 20, new Font("SansSerif", Font.PLAIN, 20), YEL);
    }

    void drawSparks(Graphics2D g) {
        for (Spark spk : sparks) {
            int a = Math.max(0, Math.min(255, (int) (255 * (spk.life / (float) spk.maxLife))));
            g.setColor(new Color(spk.c.getRed(), spk.c.getGreen(), spk.c.getBlue(), a));
            g.fill(new Ellipse2D.Float(spk.x - spk.r / 2f, spk.y - spk.r / 2f, spk.r, spk.r));
        }
    }

    // ---- event animations (graphics showing what happened)
    void drawEvent(Graphics2D g) {
        int t = evTick - (arrive ? 50 : 0), ex = 640, ey = 420;
        if (t < 0) return;
        g.setStroke(new BasicStroke(3));
        switch (ev) {
            case "BEAR": {
                BufferedImage[] bs = sp("bear_atk");
                int bx = (int) (950 - Math.min(1, t / 25.0) * 330);
                spr(g, bs[t < 25 ? 0 : (t / 4) % bs.length], bx, 448, 5.4, false);
                if (t > 25 && t < 70) { g.setColor(RED); for (int i = 0; i < 3; i++) g.drawLine(430 + i * 14, 340, 475 + i * 14, 410); }
                break; }
            case "BERRIES": {
                g.setColor(new Color(32, 118, 44)); g.fillOval(ex - 50, ey - 50, 100, 55); g.fillOval(ex - 30, ey - 70, 70, 50);
                g.setColor(new Color(215, 35, 85)); for (int i = 0; i < 9; i++) g.fillOval(ex - 40 + i * 9, ey - 45 + (i * 7) % 30, 8, 8);
                break; }
            case "WOOD": {
                g.setColor(new Color(115, 74, 36)); for (int i = 0; i < 4; i++) g.fillRoundRect(ex - 50 + (i % 2) * 6, ey - 12 - i * 14, 100, 14, 8, 8);
                g.setColor(new Color(180, 128, 76)); for (int i = 0; i < 4; i++) g.fillOval(ex + 40 + (i % 2) * 6, ey - 12 - i * 14, 14, 14);
                break; }
            case "BLEED": {
                g.setColor(new Color(90, 60, 30)); g.drawArc(ex - 70, ey - 20, 140, 40, 0, 180);
                g.setColor(RED); for (int i = 0; i < 4; i++) g.fillOval(405 + i * 6, 380 + (t * 3 + i * 14) % 45, 6, 9);
                break; }
            case "RABBIT": {
                int rx0 = ex + (int) (Math.sin(t * 0.05) * 60), ry0 = ey - 20 - (int) Math.abs(Math.sin(t * 0.2) * 35);
                g.setColor(Color.WHITE); g.fillOval(rx0 - 20, ry0 - 18, 40, 26); g.fillOval(rx0 - 28, ry0 - 30, 20, 18); g.fillRoundRect(rx0 - 26, ry0 - 52, 7, 24, 5, 5); g.fillRoundRect(rx0 - 16, ry0 - 52, 7, 24, 5, 5);
                g.setColor(Color.PINK); g.fillOval(rx0 + 16, ry0 - 12, 8, 8);
                break; }
            case "BEACON": {
                g.setPaint(new RadialGradientPaint(new Point2D.Float(ex, ey - 110), 95, new float[]{0, 1}, new Color[]{new Color(255, 65, 65, 110), new Color(255, 65, 65, 0)}));
                g.fillOval(ex - 95, ey - 205, 190, 190);
                for (int i = 0; i < 3; i++) { int r = (t * 2 + i * 25) % 90; g.setColor(new Color(255, 55, 55, Math.max(0, 210 - r * 2))); g.drawOval(ex - r, ey - 110 - r, r * 2, r * 2); }
                g.setColor(RED); g.fillOval(ex - 8, ey - 118, 16, 16);
                if ((t / 8) % 2 == 0) { g.setFont(new Font("SansSerif", Font.BOLD, 26)); g.setColor(Color.WHITE); g.drawString("BEEP BEEP", ex - 65, ey - 200); }
                break; }
            case "BATS": {
                g.setColor(new Color(20, 15, 25)); g.fillOval(ex - 70, ey - 130, 150, 130);
                for (int i = 0; i < 7; i++) {
                    int bx = (int) (ex + Math.cos(t * 0.12 + i * 1.1) * 150), by = (int) (ey - 170 + Math.sin(t * 0.2 + i) * 50), w = (int) (Math.sin(t * 0.8 + i) * 8);
                    g.setColor(new Color(35, 25, 40)); g.fillOval(bx - 5, by - 5, 10, 12); g.fillPolygon(new int[]{bx - 5, bx - 26, bx - 12}, new int[]{by, by - 6 - w, by + 6}, 3); g.fillPolygon(new int[]{bx + 5, bx + 26, bx + 12}, new int[]{by, by - 6 - w, by + 6}, 3);
                }
                break; }
            case "FIRE": break;
            case "BURN": flame(g, 440, ey, 1.5); g.setColor(new Color(255, 0, 0, 90)); g.fillOval(360, 300, 90, 120); break;
            case "SICK": {
                for (int i = 0; i < 5; i++) { g.setColor(new Color(110, 200, 70, 200)); g.fillOval(385 + (int) (Math.sin(t * 0.2 + i) * 20), 300 - ((t * 2 + i * 15) % 70), 12, 12); }
                g.setFont(new Font("SansSerif", Font.BOLD, 22)); g.setColor(new Color(130, 220, 80)); g.drawString("blegh...", 430, 290); break; }
            case "RIVER": {
                g.setPaint(new GradientPaint(ex - 150, ey - 12, new Color(75, 155, 240, 220), ex - 150, ey + 16, new Color(35, 95, 180, 220)));
                g.fillRoundRect(ex - 150, ey - 12, 330, 28, 20, 20);
                g.setColor(new Color(225, 245, 255)); for (int i = 0; i < 8; i++) g.drawArc(ex - 140 + i * 40 + (t % 40), ey - 4, 20, 8, 0, 180);
                break; }
            case "BEES": {
                g.setColor(new Color(165, 114, 52)); g.fillOval(ex - 25, ey - 150, 50, 70);
                for (int i = 0; i < 14; i++) { double a = t * 0.3 + i; double k = Math.min(1, t / 40.0); int bx = (int) (ex - k * 220 + Math.cos(a) * 30), by = (int) (ey - 110 + k * 30 + Math.sin(a * 1.3) * 30); g.setColor(YEL); g.fillOval(bx, by, 8, 6); g.setColor(Color.BLACK); g.fillRect(bx + 3, by, 2, 6); }
                break; }
            case "HEAL": {
                g.setColor(new Color(45, 180, 75)); for (int i = 0; i < 5; i++) g.fillOval(ex - 40 + i * 18, ey - 40 - (i % 2) * 14, 18, 40);
                g.setFont(new Font("SansSerif", Font.BOLD, 26)); for (int i = 0; i < 4; i++) { g.setColor(new Color(135, 255, 150, 225)); g.drawString("+", ex - 40 + i * 28, ey - 60 - (t * 2 + i * 20) % 80); }
                break; }
            case "SQUIRREL": {
                g.setColor(new Color(195, 105, 42)); g.fillOval(ex, ey - 50, 40, 36); g.fillOval(ex + 28, ey - 78, 56, 56); g.fillOval(ex - 4, ey - 56, 22, 22);
                g.setColor(new Color(120, 70, 30)); for (int i = 0; i < 4; i++) { double p = ((t * 2 + i * 22) % 90) / 90.0; g.fillOval((int) (ex - p * 200), (int) (ey - 60 - Math.sin(p * Math.PI) * 60 + p * 40), 12, 14); }
                break; }
            case "EAT": {
                if (girl) break;
                int up = Math.abs((t % 30) - 15);
                g.setColor(new Color(225, 85, 42)); g.fillOval(462, 345 - up, 28, 24); g.setColor(new Color(65, 150, 52)); g.fillRect(474, 338 - up, 4, 8);
                break; }
            case "SLEEP": {
                g.setFont(new Font("SansSerif", Font.BOLD, 30)); for (int i = 0; i < 3; i++) { g.setColor(new Color(255, 255, 255, 220 - i * 50)); g.drawString("Z", 440 + i * 24, 370 - ((t + i * 25) % 90) / 2 - i * 20); }
                break; }
            case "RAIN": {
                g.setColor(new Color(72, 78, 95)); g.fillOval(ex - 140, 90, 140, 60); g.fillOval(ex - 90, 70, 150, 70); g.fillOval(ex - 30, 95, 130, 55);
                break; }
            case "BEARSEE": spr(g, sp("bear_atk")[0], 680, 450 + (int) (Math.sin(tick * 0.15) * 3), 5.4, false); break;
            case "WOLVES": for (int i = 0; i < 3; i++) wolf(g, 600 + i * 110, 440 - (i % 2) * 14, 1.2 + (i % 2) * 0.2); break;
            case "HIVE": {
                g.setColor(new Color(80, 50, 28)); g.fillRect(ex - 90, ey - 170, 180, 10);
                g.setColor(new Color(205, 155, 62)); g.fillOval(ex - 28, ey - 162, 56, 76); g.setColor(new Color(150, 100, 40)); for (int i = 0; i < 4; i++) g.drawArc(ex - 28, ey - 150 + i * 14, 56, 14, 180, 180);
                for (int i = 0; i < 6; i++) { double a = t * 0.15 + i; int bx = (int) (ex + Math.cos(a) * 45), by = (int) (ey - 125 + Math.sin(a * 1.4) * 35); g.setColor(YEL); g.fillOval(bx, by, 8, 6); }
                break; }
            case "CAMP": {
                g.setColor(new Color(175, 145, 92)); g.fillPolygon(new int[]{ex - 80, ex + 80, ex}, new int[]{ey + 20, ey + 20, ey - 90}, 3);
                g.setColor(new Color(40, 30, 20)); g.fillPolygon(new int[]{ex - 20, ex + 20, ex}, new int[]{ey + 20, ey + 20, ey - 40}, 3);
                g.setColor(new Color(175, 145, 92)); g.fillPolygon(new int[]{ex + 4, ex + 30 + (int) (Math.sin(t * 0.3) * 8), ex + 4}, new int[]{ey - 40, ey + 10, ey + 20}, 3);
                g.setColor(Color.GRAY); for (int i = 0; i < 5; i++) g.fillOval(ex + 100 + i * 12, ey + 6 - (i % 2) * 4, 12, 10);
                break; }
            case "LEDGE": {
                g.setColor(new Color(100, 95, 90)); g.fillPolygon(new int[]{ex - 60, ex + 300, ex + 300, ex + 40}, new int[]{ey + 20, ey + 20, ey - 10, ey - 10}, 4);
                g.setColor(new Color(195, 200, 210)); g.fill(new RoundRectangle2D.Double(ex + 80, ey - 50, 110, 40, 20, 20)); g.setColor(new Color(205, 50, 50)); g.fillRect(ex + 90, ey - 34, 90, 4);
                g.setColor(new Color(60, 90, 140)); for (int i = 0; i < 4; i++) g.fillOval(ex + 96 + i * 20, ey - 44, 8, 8);
                break; }
            case "SNAKE": {
                g.setColor(new Color(65, 160, 52)); for (int i = 0; i < 14; i++) g.fillOval(ex - 120 + i * 9, ey - 10 + (int) (Math.sin(t * 0.3 + i * 0.6) * 10), 14, 14);
                g.setColor(RED); g.drawLine(ex - 126, ey - 4, ex - 136, ey - 8); break; }
            case "SPLASH": {
                g.setColor(new Color(65, 140, 230, 215)); g.fillRoundRect(250, ey - 12, 500, 34, 20, 20);
                g.setColor(new Color(215, 240, 255)); for (int i = 0; i < 10; i++) g.fillOval(380 + (int) (Math.cos(i) * (20 + t % 40)), 380 - (int) (Math.abs(Math.sin(i * 2.1)) * (t % 40)), 7, 9);
                break; }
            default: break;
        }
    }

    // ---- HUD / speech bubble / popups
    void meter(Graphics2D g, int y, String l, double v, Color c) {
        g.setFont(new Font("SansSerif", Font.BOLD, 12)); g.setColor(Color.WHITE); g.drawString(l, 12, y + 11);
        g.setColor(new Color(45, 48, 56)); g.fillRoundRect(76, y, 160, 14, 8, 8);
        boolean low = v < 25 && tick / 8 % 2 == 0;
        int fw = (int) (160 * Math.max(0, v) / 100);
        if (fw > 0) {
            g.setPaint(low ? new Color(255, 255, 255) : new GradientPaint(76, y, mix(c, Color.WHITE, 0.25f), 76, y + 14, mix(c, Color.BLACK, 0.2f)));
            g.fillRoundRect(76, y, fw, 14, 8, 8);
        }
        g.setColor(new Color(255, 255, 255, 45)); g.drawRoundRect(76, y, 160, 14, 8, 8);
        g.setColor(Color.WHITE); g.drawString((int) Math.max(0, v) + "", 244, y + 11);
    }
    void hud(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(15, 18, 24, 200), 0, HUD, new Color(10, 12, 16, 165)));
        g.fillRect(0, 0, W, HUD);
        g.setColor(new Color(255, 255, 255, 35)); g.drawLine(0, HUD - 1, W, HUD - 1);
        meter(g, 6, "HEALTH", health, RED); meter(g, 24, "ENERGY", energy, YEL); meter(g, 42, "HUNGER", hunger, ORG);
        g.setFont(new Font("Serif", Font.BOLD, 28)); g.setColor(Color.WHITE); g.drawString("DAY " + Math.min(day, 5) + " / 5", 380, 30);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14)); g.setColor(new Color(215, 222, 230));
        g.drawString(choosing ? "Make your choice! (keys 1-" + chOpts.size() + ")" : "Sleep to end the day", 380, 52);
        g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.setColor(new Color(215, 152, 88)); g.drawString("Wood x" + wood, W - 150, 24);
        g.setColor(GRN); g.drawString("Food x" + food, W - 150, 48);
        if (heard && (tick / 10) % 2 == 0) { g.setColor(RED); g.drawString("BEACON SIGNAL DETECTED", W - 340, 36); }
        if (state == S.MAZE) { int dist = Math.abs(px - (mc - 2)) + Math.abs(py - (mr - 2)); g.setColor(YEL); g.setFont(new Font("SansSerif", Font.BOLD, 14)); g.drawString("Signal: " + (dist < 14 ? "HOT" : dist < 32 ? "WARM" : "COLD"), 600, 36); }
    }
    void bubble(Graphics2D g) {
        if (msg.isEmpty()) return;
        int bx = 50, by = H - 112, bw = W - 100, bh = 96;
        g.setColor(new Color(0, 0, 0, 95)); g.fillRoundRect(bx + 4, by + 5, bw, bh, 30, 30);
        g.setPaint(new GradientPaint(bx, by, new Color(255, 255, 248), bx, by + bh, new Color(244, 236, 218)));
        g.fillRoundRect(bx, by, bw, bh, 30, 30);
        g.fillPolygon(new int[]{385, 410, 440}, new int[]{by + 2, by - 28, by + 2}, 3);
        g.setColor(new Color(65, 44, 22)); g.setStroke(new BasicStroke(3)); g.drawRoundRect(bx, by, bw, bh, 30, 30);
        g.drawLine(385, by, 410, by - 28); g.drawLine(410, by - 28, 440, by);
        g.setColor(new Color(252, 248, 238)); g.fillRect(388, by - 1, 50, 5);
        g.setFont(new Font("SansSerif", Font.BOLD, 18)); g.setColor(new Color(38, 28, 18));
        int rem = evTick * 2, y = by + 32;
        for (String l : wrap(g, msg, bw - 50)) { if (rem > 0) g.drawString(l.substring(0, Math.min(l.length(), rem)), bx + 24, y); rem -= l.length() + 1; y += 26; }
    }
    void drawPops(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        for (Pop p : pops) { int a = Math.min(255, p.life * 6); g.setColor(new Color(0, 0, 0, a / 2)); g.drawString(p.t, p.x + 2, p.y + 2); g.setColor(new Color(p.c.getRed(), p.c.getGreen(), p.c.getBlue(), a)); g.drawString(p.t, p.x, p.y); }
    }

    // ---- pseudo-3D extruded maze drawing
    void drawMaze(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(6, 12, 9), 0, H, new Color(14, 24, 16)));
        g.fillRect(0, 0, W, H);
        int extrude = Math.max(5, tile / 3);

        // pass 1: 3D floor & front wall faces (sorted top-to-bottom for depth overlap)
        for (int y = 0; y < mr; y++) for (int x = 0; x < mc; x++) {
            boolean vis = (x - px) * (x - px) + (y - py) * (y - py) <= 36;
            if (!vis && !seen[y][x]) continue;
            int sx0 = ox + x * tile, sy0 = oy + y * tile;
            if (mz[y][x] == 0) {
                g.setColor(vis ? new Color(102, 80, 52) : new Color(42, 34, 24));
                g.fillRect(sx0, sy0, tile, tile);
                if (vis) {
                    g.setColor(new Color(124, 98, 64, 110));
                    g.drawRect(sx0, sy0, tile, tile);
                }
            }
        }

        // pass 2: extruded 3D hedge/thorn pillars (front face + 3D top cap)
        for (int y = 0; y < mr; y++) for (int x = 0; x < mc; x++) {
            if (mz[y][x] != 1) continue;
            boolean vis = (x - px) * (x - px) + (y - py) * (y - py) <= 36;
            if (!vis && !seen[y][x]) continue;
            int sx0 = ox + x * tile, sy0 = oy + y * tile;
            Color sideC = vis ? new Color(18 + ((x * 7 + y * 3) % 4) * 5, 72 + ((x + y) % 3) * 14, 30) : new Color(10, 32, 18);
            Color topC = vis ? new Color(42 + ((x * 7 + y * 3) % 4) * 7, 132 + ((x + y) % 3) * 18, 52) : new Color(18, 54, 30);

            // front vertical face
            g.setColor(sideC);
            g.fillRoundRect(sx0, sy0 - extrude / 2, tile, tile + extrude / 2, 6, 6);
            // raised 3D top cap
            g.setColor(topC);
            g.fillRoundRect(sx0 + 1, sy0 - extrude, tile - 2, tile - 2, 6, 6);
            if (vis) {
                g.setColor(new Color(155, 235, 130, 65));
                g.drawRoundRect(sx0 + 1, sy0 - extrude, tile - 2, tile - 2, 6, 6);
            }
        }

        int bx = mc - 2, by = mr - 2;
        if (seen[by][bx]) {
            int bcx = ox + bx * tile + tile / 2, bcy = oy + by * tile + tile / 2 - extrude / 2;
            g.setPaint(new RadialGradientPaint(new Point2D.Float(bcx, bcy), tile * 1.4f, new float[]{0, 1}, new Color[]{new Color(255, 75, 75, 145), new Color(255, 75, 75, 0)}));
            g.fillOval(bcx - tile, bcy - tile, tile * 2, tile * 2);
            g.setColor((tick / 6) % 2 == 0 ? RED : new Color(255, 165, 165)); g.fillOval(ox + bx * tile + 3, oy + by * tile + 3 - extrude / 2, tile - 6, tile - 6);
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 12)); g.drawString("BEACON", ox + bx * tile - 14, oy + by * tile - 4 - extrude / 2);
        }
        for (int[] o : obs) {
            if ((o[0] - px) * (o[0] - px) + (o[1] - py) * (o[1] - py) > 36) continue;
            int cx = ox + o[0] * tile + tile / 2, cy = oy + o[1] * tile + tile / 2 - extrude / 2, r = tile / 2;
            switch (o[2]) {
                case 0: spr(g, sp("bear_rot")[o[3] > 0 ? 2 : o[3] < 0 ? 6 : o[4] < 0 ? 4 : 0], cx, cy + tile * 0.7, tile * 1.9 / 48.0, false); break;
                case 1: g.setColor(new Color(115, 120, 140)); g.fillOval(cx - r, cy - r, r * 2, r); g.setColor((tick / 4) % 2 == 0 ? YEL : Color.WHITE); g.fillPolygon(new int[]{cx, cx - r / 2, cx, cx - r / 3}, new int[]{cy, cy + r / 2, cy + r / 2, cy + r}, 4); break;
                case 2: g.setColor(new Color(45, 28, 56)); g.fillPolygon(new int[]{cx - r, cx, cx + r, cx}, new int[]{cy - (tick / 3 % 2) * 4, cy + r / 2, cy - (tick / 3 % 2) * 4, cy - r / 3}, 4); break;
                default: g.setColor(new Color(155, 160, 168)); g.fillOval(cx - r, cy - r + 2, r * 2, r * 2 - 2); g.fillPolygon(new int[]{cx - r, cx - r / 2, cx - r / 4}, new int[]{cy - r, cy - 2, cy - r / 2}, 3); g.fillPolygon(new int[]{cx + r, cx + r / 2, cx + r / 4}, new int[]{cy - r, cy - 2, cy - r / 2}, 3);
            }
        }
        int cx = ox + px * tile + tile / 2, cy = oy + py * tile + tile / 2 - extrude / 2;
        spr(g, sp((girl ? "girl" : "boy") + "_rot")[pdir], cx, cy + tile * 0.7, tile * 1.7 / 48.0, false);
        g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(new Color(0, 0, 0, 185)); g.drawString(mmsg, 12, H - 8); g.setColor(Color.WHITE); g.drawString(mmsg, 10, H - 10);
    }
}
