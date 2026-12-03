import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

/**
 * Draws and animates the pixel-art arena.
 * Everything is drawn on a small 320 x 200 canvas, then CoolingGUI
 * scales it up so every "pixel" becomes a chunky square.
 */
public class ArenaScene {
    public static final int W = 320;
    public static final int H = 200;

    // ---------- layout ----------
    private static final int FLOOR_Y = 146;      // where feet touch the court
    private static final int COLS = 56;          // seats per row
    private static final int ROWS = 5;           // rows of seats
    private static final int SEATS = COLS * ROWS;
    private static final int RIM_X = 288;
    private static final int RIM_Y = 76;
    private static final int SHOOTER_X = 196;
    private static final int TEAMMATE_X = 120;

    // ---------- timing ----------
    private static final double FILL_TIME = 1.8;
    private static final double SHOT_TIME = 1.0;
    private static final double BALL_TIME = 2.6;

    // ---------- colors ----------
    private static final Color WALL = new Color(24, 20, 48);
    private static final Color WALL_DARK = new Color(16, 12, 34);
    private static final Color ORANGE = new Color(255, 140, 0);
    private static final Color YELLOW = new Color(255, 214, 10);
    private static final Color GREEN = new Color(60, 230, 90);
    private static final Color RED = new Color(255, 60, 60);
    private static final Color ICE = new Color(150, 220, 255);
    private static final Color WHITE = new Color(245, 245, 245);
    private static final Color BLACK = new Color(10, 10, 16);
    private static final Color WOOD = new Color(204, 136, 70);
    private static final Color WOOD_DARK = new Color(186, 120, 58);
    private static final Color LANE = new Color(170, 60, 50);
    private static final Color SEAT = new Color(110, 30, 44);
    private static final Color BALL = new Color(232, 110, 30);

    private static final Color[] SHIRTS = {
        ORANGE, new Color(40, 110, 255), RED, WHITE, YELLOW,
        new Color(40, 190, 90), new Color(150, 70, 220)
    };
    private static final Color[] SKINS = {
        new Color(255, 219, 172), new Color(241, 194, 125), new Color(224, 172, 105),
        new Color(198, 134, 66), new Color(141, 85, 36)
    };
    private static final Color[] HAIRS = {
        new Color(20, 16, 14), new Color(90, 56, 30), new Color(230, 190, 90), new Color(60, 40, 30)
    };

    private enum Phase { INTRO, READY, FILLING, SHOOTING, RESULT }

    private Phase phase = Phase.INTRO;
    private double time;
    private double phaseTime;

    // arena + result data (sent in from CoolingGUI)
    private String arenaName = "";
    private int capacity = 1;
    private int coolingWatts = 1;
    private int people;
    private int heat;
    private boolean coolingOk;
    private String capacityLabel = "";
    private String resultMessage = "";

    // values that animate toward their targets
    private double fansShown;
    private double targetFans;
    private double peopleShown;
    private double heatShown;

    // announcer box (typewriter text)
    private String[] dialogLines = new String[0];
    private int dialogTotal;
    private double dialogChars;

    // seats: the order they fill in, and how each fan looks
    private final int[] seatRank = new int[SEATS + COLS];
    private final Color[] shirt = new Color[SEATS + COLS];
    private final Color[] skin = new Color[SEATS + COLS];
    private final Color[] hair = new Color[SEATS + COLS];

    // the ball after the shot
    private double ballX;
    private double ballY;
    private double ballVX;
    private double ballVY;
    private double netSway;

    // "SWISH!" / "BRICK!" text
    private String popText = "";
    private double popTime = 99;
    private Color popColor = GREEN;

    // particles: cool air, heat waves, confetti
    private final ArrayList<Particle> particles = new ArrayList<>();
    private double spawnTimer;
    private final Random rnd = new Random(23);

    private static class Particle {
        double x, y, vx, vy, life, gravity, wave;
        int size;
        Color color;
    }

    public ArenaScene() {
        shuffleRanks(0, SEATS);          // seats fill in a random order
        shuffleRanks(SEATS, COLS);       // the standing row fills last
        for (int i = 0; i < SEATS + COLS; i++) {
            shirt[i] = SHIRTS[rnd.nextInt(SHIRTS.length)];
            skin[i] = SKINS[rnd.nextInt(SKINS.length)];
            hair[i] = HAIRS[rnd.nextInt(HAIRS.length)];
        }
    }

    private void shuffleRanks(int start, int count) {
        int[] order = new int[count];
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        for (int i = count - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        for (int i = 0; i < count; i++) {
            seatRank[start + order[i]] = start + i;
        }
    }

    // =====================================================
    //  Commands from the GUI
    // =====================================================

    public void showIntro(String text) {
        phase = Phase.INTRO;
        phaseTime = 0;
        setDialog(text);
    }

    public void selectArena(String name, int maxCapacity, int watts, String info) {
        arenaName = name;
        capacity = Math.max(maxCapacity, 1);
        coolingWatts = Math.max(watts, 1);
        people = 0;
        heat = 0;
        fansShown = 0;
        targetFans = 0;
        peopleShown = 0;
        heatShown = 0;
        particles.clear();
        popTime = 99;
        phase = Phase.READY;
        phaseTime = 0;
        setDialog(info);
    }

    public void startCheck(int numPeople, int totalHeat, boolean ok, String capLabel, String message) {
        people = numPeople;
        heat = totalHeat;
        coolingOk = ok;
        capacityLabel = capLabel;
        resultMessage = message;

        double ratio = (double) people / capacity;
        if (ratio <= 1) {
            targetFans = ratio * SEATS;
        } else {
            targetFans = SEATS + Math.min(COLS, (ratio - 1) * SEATS);
        }
        if (people > 0 && targetFans < 1) {
            targetFans = 1;
        }

        fansShown = 0;
        peopleShown = 0;
        heatShown = 0;
        particles.clear();
        popTime = 99;
        phase = Phase.FILLING;
        phaseTime = 0;
        setDialog("THE DOORS ARE OPEN... FANS ARE FILING INTO " + arenaName + "!");
    }

    public void showMessage(String text) {
        setDialog(text);
    }

    private void setDialog(String text) {
        text = text.toUpperCase();
        ArrayList<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            if (line.isEmpty()) {
                line = word;
            } else if ((line + " " + word).length() <= 76) {
                line = line + " " + word;
            } else {
                lines.add(line);
                line = word;
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        dialogLines = lines.toArray(new String[0]);
        dialogTotal = text.length();
        dialogChars = 0;
    }

    // =====================================================
    //  Animation update (called about 60 times a second)
    // =====================================================

    public void update(double dt) {
        time += dt;
        phaseTime += dt;
        popTime += dt;
        dialogChars = Math.min(dialogTotal, dialogChars + dt * 75);
        netSway *= Math.pow(0.03, dt);

        if (phase == Phase.FILLING) {
            double u = ease(Math.min(1, phaseTime / FILL_TIME));
            fansShown = targetFans * u;
            peopleShown = people * u;
            heatShown = heat * u;
            if (phaseTime >= FILL_TIME) {
                phase = Phase.SHOOTING;
                phaseTime = 0;
            }
        } else if (phase == Phase.SHOOTING) {
            double u = Math.min(1, phaseTime / SHOT_TIME);
            double startX = SHOOTER_X + 10;
            double startY = FLOOR_Y - 44;
            double endX = RIM_X;
            if (!coolingOk) {
                endX = RIM_X - 7;          // comes up short and hits the rim
            }
            double endY = RIM_Y - 3;
            ballX = startX + (endX - startX) * u;
            ballY = startY + (endY - startY) * u - 46 * 4 * u * (1 - u);
            if (u >= 1) {
                finishShot();
            }
        } else if (phase == Phase.RESULT && phaseTime < BALL_TIME) {
            ballVY += 330 * dt;
            ballX += ballVX * dt;
            ballY += ballVY * dt;
            if (ballY > FLOOR_Y - 3) {
                ballY = FLOOR_Y - 3;
                ballVY = -Math.abs(ballVY) * 0.55;
                ballVX *= 0.8;
                if (Math.abs(ballVY) < 25) {
                    ballVY = 0;
                }
            }
        }

        // keep making cool air or heat waves while the result is showing
        if (phase == Phase.RESULT) {
            spawnTimer += dt;
            while (spawnTimer > 0.03) {
                spawnTimer -= 0.03;
                if (coolingOk) {
                    spawnCoolAir();
                } else {
                    spawnHeatWave();
                }
            }
        } else {
            spawnTimer = 0;
        }

        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.vy += p.gravity * dt;
            p.x += p.vx * dt + Math.sin(time * 6 + p.y * 0.3) * p.wave * dt;
            p.y += p.vy * dt;
            p.life -= dt;
            if (p.life <= 0) {
                particles.remove(i);
            }
        }
    }

    private void finishShot() {
        phase = Phase.RESULT;
        phaseTime = 0;
        popTime = 0;
        if (coolingOk) {
            ballX = RIM_X;
            ballVX = 0;
            ballVY = 40;
            netSway = 1;
            popText = "SWISH!";
            popColor = GREEN;
            for (int i = 0; i < 50; i++) {
                addParticle(RIM_X, RIM_Y, rand(-70, 70), rand(-140, -40), 1.6, 220, 0, 2,
                        SHIRTS[rnd.nextInt(SHIRTS.length)]);
            }
        } else {
            ballVX = -80;
            ballVY = -100;
            popText = "BRICK!";
            popColor = RED;
        }
        setDialog(resultMessage);
    }

    private void spawnCoolAir() {
        double x;
        if (rnd.nextBoolean()) {
            x = 45 + rand(-12, 12);
        } else {
            x = 275 + rand(-12, 12);
        }
        Color c = ICE;
        if (rnd.nextInt(3) == 0) {
            c = WHITE;
        }
        addParticle(x, 29, rand(-18, 18), rand(18, 38), 2.4, 0, 10, 1, c);
    }

    private void spawnHeatWave() {
        Color c = ORANGE;
        int pick = rnd.nextInt(3);
        if (pick == 1) {
            c = RED;
        } else if (pick == 2) {
            c = YELLOW;
        }
        addParticle(rand(22, 304), rand(60, 146), 0, rand(-28, -12), 1.5, 0, 18, 1 + rnd.nextInt(2), c);
    }

    private void addParticle(double x, double y, double vx, double vy, double life,
                             double gravity, double wave, int size, Color c) {
        Particle p = new Particle();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.gravity = gravity;
        p.wave = wave;
        p.size = size;
        p.color = c;
        particles.add(p);
    }

    private double rand(double lo, double hi) {
        return lo + rnd.nextDouble() * (hi - lo);
    }

    private static double ease(double u) {
        return 1 - Math.pow(1 - u, 3);
    }

    // =====================================================
    //  Drawing
    // =====================================================

    public void render(Graphics2D g) {
        drawBackground(g);
        drawStands(g);
        drawAdBoard(g);
        drawCourt(g);
        drawStandingRow(g);
        drawHoopBack(g);
        drawPlayers(g);
        drawBall(g);
        drawNetAndRim(g);
        drawParticles(g);
        drawJumbotron(g);
        drawHeader(g);
        drawThermometer(g);
        drawPopText(g);
        drawDialog(g);
    }

    private void drawBackground(Graphics2D g) {
        rect(g, 0, 0, W, 150, WALL);
        for (int y = 14; y < 46; y += 4) {
            rect(g, 0, y, W, 2, WALL_DARK);
        }
        // ceiling lights that twinkle
        for (int i = 0; i < 16; i++) {
            Color c = new Color(120, 110, 60);
            if ((int) (time * 2 + i * 3) % 7 == 0) {
                c = YELLOW;
            }
            rect(g, 6 + i * 20, 15, 6, 2, c);
        }
        // AC vents (they glow blue when the cooling is working)
        drawVent(g, 30);
        drawVent(g, 260);
    }

    private void drawVent(Graphics2D g, int x) {
        rect(g, x, 20, 30, 9, new Color(70, 70, 90));
        Color slat = new Color(40, 40, 56);
        if (phase == Phase.RESULT && coolingOk) {
            slat = ICE;
        } else if (phase == Phase.RESULT) {
            slat = new Color(120, 40, 40);
        }
        for (int i = 0; i < 4; i++) {
            rect(g, x + 2, 22 + i * 2, 26, 1, slat);
        }
        text(g, "AC", x + 11, 30, 1, new Color(150, 150, 170));
    }

    private void drawStands(Graphics2D g) {
        for (int r = 0; r < ROWS; r++) {
            Color band = new Color(40, 36, 80);
            if (r % 2 == 1) {
                band = new Color(32, 28, 66);
            }
            rect(g, 20, 46 + r * 10, 286, 10, band);
        }
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int i = r * COLS + c;
                int sx = 24 + c * 5;
                int sy = 47 + r * 10;
                rect(g, sx, sy + 6, 4, 3, SEAT);
                if (seatRank[i] < fansShown) {
                    drawFan(g, i, sx, sy, r, c);
                }
            }
        }
    }

    private void drawStandingRow(Graphics2D g) {
        for (int c = 0; c < COLS; c++) {
            int i = SEATS + c;
            if (seatRank[i] < fansShown) {
                drawFan(g, i, 24 + c * 5, 101, ROWS, c);
            }
        }
    }

    private void drawFan(Graphics2D g, int i, int x, int y, int r, int c) {
        boolean cheering = phase == Phase.RESULT && coolingOk;
        boolean hot = phase == Phase.RESULT && !coolingOk;
        int dy = 0;
        if (cheering && (int) (time * 8 + c * 0.7 + r) % 2 == 0) {
            dy = -1;
        }
        Color face = skin[i];
        if (hot) {
            face = mix(face, RED, 0.45);
        }
        rect(g, x, y + dy, 4, 1, hair[i]);
        rect(g, x, y + 1 + dy, 4, 3, face);
        rect(g, x, y + 4 + dy, 4, 3, shirt[i]);
        if (dy == -1) {
            rect(g, x - 1, y + 1, 1, 2, face);   // arms up!
            rect(g, x + 4, y + 1, 1, 2, face);
        }
        if (hot && (int) (time * 3 + c * 1.3 + r * 2.1) % 4 == 0) {
            rect(g, x + 4, y + 1 + (int) (time * 10) % 3, 1, 1, ICE);   // sweat drop
        }
    }

    private void drawAdBoard(Graphics2D g) {
        rect(g, 0, 100, W, 9, BLACK);
        rect(g, 0, 100, W, 1, ORANGE);
        rect(g, 0, 108, W, 1, ORANGE);
        String ad = "STAY COOL!  *  DRINK WATER!  *  STADIUM COOLING CHECKER  *  GO TEAM!  *  ";
        int width = ad.length() * 4;
        int offset = (int) (time * 24) % width;
        g.setClip(0, 101, W, 7);
        text(g, ad, -offset, 102, 1, YELLOW);
        text(g, ad, -offset + width, 102, 1, YELLOW);
        g.setClip(null);
    }

    private void drawCourt(Graphics2D g) {
        rect(g, 0, 109, W, 41, WOOD);
        for (int y = 109; y < 150; y += 4) {
            int row = (y - 109) / 4;
            rect(g, 0, y, W, 1, WOOD_DARK);
            for (int x = (row % 3) * 13; x < W; x += 40) {
                rect(g, x, y, 1, 4, WOOD_DARK);
            }
        }
        rect(g, 236, 111, 70, 38, LANE);
        rect(g, 236, 111, 70, 1, WHITE);
        rect(g, 236, 111, 1, 38, WHITE);
        rect(g, 0, 149, W, 1, WHITE);
    }

    private void drawHoopBack(Graphics2D g) {
        rect(g, 306, 62, 4, 86, new Color(120, 120, 135));   // pole
        rect(g, 298, 62, 10, 3, new Color(120, 120, 135));   // arm
        rect(g, 295, 56, 4, 28, WHITE);                      // backboard
        rect(g, 295, 56, 1, 28, new Color(180, 180, 190));
        rect(g, 295, 66, 4, 8, RED);
        rect(g, 304, 146, 8, 2, new Color(60, 60, 70));       // base
    }

    private void drawNetAndRim(Graphics2D g) {
        double sway = Math.sin(time * 30) * netSway * 2;
        for (int row = 0; row < 10; row++) {
            int left = 282 + row / 3 + (int) (sway * row / 10);
            int right = 294 - row / 3 + (int) (sway * row / 10);
            for (int x = left; x <= right; x++) {
                if ((x + row) % 3 == 0 || x == left || x == right) {
                    rect(g, x, RIM_Y + 2 + row, 1, 1, WHITE);
                }
            }
        }
        rect(g, 281, RIM_Y, 15, 2, ORANGE);
        rect(g, 281, RIM_Y + 1, 15, 1, new Color(200, 80, 0));
    }

    private void drawPlayers(Graphics2D g) {
        boolean cheering = phase == Phase.RESULT && coolingOk;
        boolean hot = phase == Phase.RESULT && !coolingOk;

        // teammate
        int tJump = 0;
        if (cheering) {
            tJump = (int) (Math.abs(Math.sin(time * 8)) * 8);
        } else if ((int) (time * 2) % 2 == 0) {
            tJump = 1;
        }
        shadow(g, TEAMMATE_X + 4, 12 - tJump / 2);
        drawPlayer(g, TEAMMATE_X, FLOOR_Y - tJump, new Color(40, 110, 255), "3",
                SKINS[3], HAIRS[0], cheering, false, hot);

        // shooter
        boolean shooting = phase == Phase.SHOOTING;
        int jump = 0;
        if (shooting) {
            double u = Math.min(1, phaseTime / 0.6);
            jump = (int) (Math.sin(Math.PI * u) * 12);
        }
        boolean armsUp = shooting || cheering;
        shadow(g, SHOOTER_X + 4, 12 - jump / 2);
        drawPlayer(g, SHOOTER_X, FLOOR_Y - jump, ORANGE, "7",
                SKINS[1], HAIRS[1], armsUp, shooting, hot);
    }

    private void drawPlayer(Graphics2D g, int x, int foot, Color jersey, String number,
                            Color skinColor, Color hairColor, boolean armsUp,
                            boolean shooting, boolean sweaty) {
        // shoes and legs
        rect(g, x - 1, foot - 2, 4, 2, WHITE);
        rect(g, x + 6, foot - 2, 4, 2, WHITE);
        rect(g, x - 1, foot - 1, 4, 1, BLACK);
        rect(g, x + 6, foot - 1, 4, 1, BLACK);
        rect(g, x, foot - 8, 2, 6, skinColor);
        rect(g, x + 7, foot - 8, 2, 6, skinColor);
        // shorts and jersey
        rect(g, x - 1, foot - 13, 11, 6, jersey);
        rect(g, x - 1, foot - 13, 11, 1, mix(jersey, BLACK, 0.3));
        rect(g, x, foot - 23, 9, 11, jersey);
        rect(g, x + 2, foot - 23, 5, 1, mix(jersey, BLACK, 0.3));
        text(g, number, x + 3, foot - 20, 1, WHITE);
        // arms down (raised arms are drawn after the head)
        if (!armsUp) {
            rect(g, x - 2, foot - 22, 2, 8, skinColor);
            rect(g, x + 9, foot - 22, 2, 7, skinColor);
        }
        // big head
        int hy = foot - 35;
        rect(g, x - 2, hy, 13, 12, skinColor);
        rect(g, x - 2, hy - 2, 13, 4, hairColor);
        rect(g, x - 2, hy + 2, 13, 2, WHITE);          // headband
        rect(g, x - 2, hy + 2, 13, 1, jersey);
        rect(g, x + 6, hy + 5, 3, 3, WHITE);           // eye
        rect(g, x + 8, hy + 6, 1, 2, BLACK);
        if (shooting) {
            rect(g, x + 7, hy + 9, 3, 1, BLACK);       // focused
        } else if (sweaty) {
            rect(g, x + 7, hy + 9, 3, 1, new Color(120, 40, 40));
            rect(g, x - 3, hy + 4 + (int) (time * 8) % 4, 1, 2, ICE);   // sweat
            rect(g, x + 11, hy + 6 + (int) (time * 8 + 2) % 4, 1, 2, ICE);
        } else {
            rect(g, x + 6, hy + 9, 4, 1, BLACK);       // smile
            rect(g, x + 6, hy + 8, 1, 1, BLACK);
        }
        if (armsUp) {
            rect(g, x - 4, foot - 40, 2, 18, skinColor);
            rect(g, x + 11, foot - 42, 2, 20, skinColor);
            rect(g, x - 4, foot - 42, 2, 2, skinColor);   // hands
            rect(g, x + 11, foot - 44, 2, 2, skinColor);
        }
    }

    private void shadow(Graphics2D g, int centerX, int width) {
        rect(g, centerX - width / 2, FLOOR_Y - 1, width, 2, new Color(150, 96, 46));
    }

    private void drawBall(Graphics2D g) {
        int bx;
        int by;
        boolean inFlight = phase == Phase.SHOOTING || (phase == Phase.RESULT && phaseTime < BALL_TIME);
        if (inFlight) {
            bx = (int) ballX;
            by = (int) ballY;
        } else {
            bx = SHOOTER_X + 13;
            by = FLOOR_Y - 18 + (int) (15 * Math.abs(Math.sin(time * 5)));
        }
        int shadowWidth = Math.max(2, 7 - (FLOOR_Y - by) / 12);
        rect(g, bx - shadowWidth / 2, FLOOR_Y - 1, shadowWidth, 2, new Color(150, 96, 46));

        String[] shape = {
            ".XXXX.",
            "XXXXXX",
            "XXXXXX",
            "XXXXXX",
            "XXXXXX",
            ".XXXX."
        };
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 6; col++) {
                if (shape[row].charAt(col) == 'X') {
                    Color c = BALL;
                    if (row == 2 || col == 2 || (col == 0 && row > 0 && row < 5)) {
                        c = new Color(60, 20, 0);
                    }
                    rect(g, bx - 3 + col, by - 3 + row, 1, 1, c);
                }
            }
        }
        rect(g, bx - 2, by - 2, 1, 1, new Color(255, 180, 110));   // shine
    }

    private void drawParticles(Graphics2D g) {
        for (Particle p : particles) {
            rect(g, (int) p.x, (int) p.y, p.size, p.size, p.color);
        }
    }

    private void drawJumbotron(Graphics2D g) {
        rect(g, 130, 10, 1, 5, new Color(90, 90, 100));
        rect(g, 190, 10, 1, 5, new Color(90, 90, 100));
        rect(g, 96, 15, 128, 31, new Color(70, 70, 84));
        rect(g, 98, 17, 124, 27, new Color(6, 6, 14));

        String line1;
        String line2;
        String line3;
        Color color3 = YELLOW;
        boolean blink = (int) (time * 2) % 2 == 0;

        if (phase == Phase.INTRO) {
            line1 = "WELCOME!";
            line2 = "TONIGHT'S BIG GAME";
            line3 = blink ? "PICK AN ARENA" : "";
        } else {
            line1 = arenaName.toUpperCase();
            line2 = "FANS: " + String.format("%,d", (int) peopleShown);
            if (phase == Phase.READY) {
                line3 = blink ? "READY" : "";
            } else if (phase == Phase.FILLING) {
                line3 = "CHECKING...";
                color3 = ICE;
            } else if (phase == Phase.SHOOTING) {
                line3 = "SHOT IS UP...";
                color3 = ICE;
            } else if ((int) phaseTime % 2 == 0) {
                if (coolingOk) {
                    line3 = "COOLING OK";
                    color3 = GREEN;
                } else {
                    line3 = "NEED MORE COOLING";
                    color3 = RED;
                }
            } else {
                line3 = capacityLabel;
            }
        }
        textCentered(g, line1, 160, 20, ORANGE);
        textCentered(g, line2, 160, 28, WHITE);
        textCentered(g, line3, 160, 36, color3);

        // LED scanlines
        for (int y = 17; y < 44; y += 2) {
            rect(g, 98, y, 124, 1, new Color(0, 0, 0, 70));
        }
    }

    private void drawHeader(Graphics2D g) {
        rect(g, 0, 0, W, 13, new Color(12, 10, 30));
        rect(g, 0, 13, W, 1, ORANGE);
        String title = "STADIUM COOLING CHECKER";
        int x = (W - textWidth(title, 2)) / 2;
        text(g, title, x, 2, 2, ORANGE);
        drawMiniBall(g, x - 12, 3);
        drawMiniBall(g, x + textWidth(title, 2) + 5, 3);
    }

    private void drawMiniBall(Graphics2D g, int x, int y) {
        rect(g, x + 1, y, 5, 7, BALL);
        rect(g, x, y + 1, 7, 5, BALL);
        if ((int) (time * 4) % 2 == 0) {
            rect(g, x + 3, y, 1, 7, new Color(60, 20, 0));
        } else {
            rect(g, x, y + 3, 7, 1, new Color(60, 20, 0));
        }
    }

    private void drawThermometer(Graphics2D g) {
        rect(g, 0, 44, 20, 106, WALL_DARK);
        text(g, "HEAT", 3, 46, 1, WHITE);
        rect(g, 6, 53, 9, 76, BLACK);
        rect(g, 7, 54, 7, 74, new Color(40, 40, 56));
        rect(g, 4, 126, 13, 12, BLACK);
        rect(g, 5, 125, 11, 14, BLACK);

        double ratio = Math.min(heatShown / coolingWatts, 1.25);
        Color fill = GREEN;
        if (ratio >= 1) {
            fill = RED;
        } else if (ratio >= 0.8) {
            fill = YELLOW;
        }
        int h = (int) (ratio / 1.25 * 72);
        rect(g, 7, 128 - h, 7, h, fill);
        rect(g, 5, 127, 11, 10, fill);
        rect(g, 6, 126, 9, 12, fill);
        rect(g, 8, 128 - h, 1, h, mix(fill, WHITE, 0.5));

        // the cooling system's max
        int maxY = 128 - (int) (0.8 * 72);
        Color mark = WHITE;
        if (ratio >= 1 && (int) (time * 4) % 2 == 0) {
            mark = YELLOW;
        }
        rect(g, 3, maxY, 15, 1, mark);
        rect(g, 2, maxY - 7, 15, 6, WALL_DARK);
        text(g, "MAX", 4, maxY - 6, 1, mark);
    }

    private void drawPopText(Graphics2D g) {
        if (popTime < 1.4) {
            int y = 50 - (int) (popTime * 12);
            int x = 270 - textWidth(popText, 2) / 2;
            text(g, popText, x, y, 2, popColor);
        }
    }

    private void drawDialog(Graphics2D g) {
        rect(g, 2, 152, 316, 46, WHITE);
        rect(g, 3, 153, 314, 44, ORANGE);
        rect(g, 4, 154, 312, 42, new Color(12, 12, 26));
        rect(g, 8, 149, 44, 7, ORANGE);
        drawGlyphs(g, "ANNOUNCER", 10, 150, 1, BLACK);

        int remaining = (int) dialogChars;
        for (int i = 0; i < dialogLines.length && i < 5; i++) {
            String line = dialogLines[i];
            String shown = line.substring(0, Math.max(0, Math.min(line.length(), remaining)));
            text(g, shown, 9, 158 + i * 7, 1, WHITE);
            remaining -= line.length() + 1;
        }
        if (dialogChars >= dialogTotal && (int) (time * 3) % 2 == 0) {
            rect(g, 308, 190, 5, 1, ORANGE);
            rect(g, 309, 191, 3, 1, ORANGE);
            rect(g, 310, 192, 1, 1, ORANGE);
        }
    }

    // =====================================================
    //  Tiny helpers: rectangles, colors, and a pixel font
    // =====================================================

    private static void rect(Graphics2D g, int x, int y, int w, int h, Color c) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // 3 x 5 pixel font: each letter is 5 rows of 3 pixels
    private static final HashMap<Character, String> FONT = new HashMap<>();
    static {
        String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!.,:-'/?()+%*";
        String[] shapes = {
            "010101111101101", "110101110101110", "011100100100011", "110101101101110",
            "111100110100111", "111100110100100", "011100101101011", "101101111101101",
            "111010010010111", "001001001101010", "101101110101101", "100100100100111",
            "101111111101101", "110101101101101", "010101101101010", "110101110100100",
            "010101101110011", "110101110101101", "011100010001110", "111010010010010",
            "101101101101111", "101101101101010", "101101111111101", "101101010101101",
            "101101010010010", "111001010100111",
            "111101101101111", "010110010010111", "110001010100111", "110001010001110",
            "101101111001001", "111100110001110", "011100111101111", "111001010010010",
            "111101111101111", "111101111001110",
            "010010010000010", "000000000000010", "000000000010100", "000010000010000",
            "000000111000000", "010010000000000", "001001010100100", "110001010000010",
            "010100100100010", "010001001001010", "000010111010000", "101001010100101",
            "000101010101000"
        };
        for (int i = 0; i < letters.length(); i++) {
            FONT.put(letters.charAt(i), shapes[i]);
        }
    }

    private static int textWidth(String s, int scale) {
        return s.length() * 4 * scale - scale;
    }

    private static void textCentered(Graphics2D g, String s, int centerX, int y, Color c) {
        text(g, s, centerX - textWidth(s, 1) / 2, y, 1, c);
    }

    private static void text(Graphics2D g, String s, int x, int y, int scale, Color c) {
        s = s.toUpperCase();
        drawGlyphs(g, s, x + scale, y + scale, scale, new Color(0, 0, 0, 160));
        drawGlyphs(g, s, x, y, scale, c);
    }

    private static void drawGlyphs(Graphics2D g, String s, int x, int y, int scale, Color c) {
        g.setColor(c);
        for (int i = 0; i < s.length(); i++) {
            String shape = FONT.get(s.charAt(i));
            if (shape != null) {
                for (int p = 0; p < 15; p++) {
                    if (shape.charAt(p) == '1') {
                        g.fillRect(x + i * 4 * scale + (p % 3) * scale, y + (p / 3) * scale, scale, scale);
                    }
                }
            }
        }
    }
}
