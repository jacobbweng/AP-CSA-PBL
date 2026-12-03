import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;

/**
 * Stadium Cooling Checker - pixel basketball GUI.
 * Run this file. It uses Stadium, CoolingSystem and NumberOfPeople.
 */
public class CoolingGUI {

    // ---------- the 5 arenas (same data as Tester) ----------
    private static final String[] NAMES = {
        "Madison Square Garden", "United Center", "Crypto.com Arena", "Chase Center", "TD Garden"
    };
    private static final String[] CITIES = {
        "New York", "Chicago", "Los Angeles", "San Francisco", "Boston"
    };
    private static final int[] YEARS = {1968, 1994, 1999, 2019, 1995};
    private static final int[] CAPACITIES = {19812, 20917, 19079, 18064, 19156};
    private static final int[] WATTS = {1800000, 2500000, 2000000, 2200000, 1900000};

    private static final Color PANEL_BG = new Color(20, 16, 40);
    private static final Color ORANGE = new Color(255, 140, 0);
    private static final Color ORANGE_HOVER = new Color(255, 170, 40);
    private static final Font PIXEL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 18);

    private final ArenaScene scene = new ArenaScene();
    private final JComboBox<String> arenaBox;
    private final JTextField fansField;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CoolingGUI());
    }

    public CoolingGUI() {
        try {
            // plain Java look so our colors show up on every computer
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // keep the default look
        }

        JFrame frame = new JFrame("Stadium Cooling Checker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        ScenePanel scenePanel = new ScenePanel(scene);

        // ---------- controls along the bottom ----------
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 12));
        controls.setBackground(PANEL_BG);
        controls.setBorder(BorderFactory.createMatteBorder(3, 0, 0, 0, ORANGE));

        arenaBox = new JComboBox<>();
        arenaBox.addItem("-- PICK AN ARENA --");
        for (String name : NAMES) {
            arenaBox.addItem(name.toUpperCase());
        }
        arenaBox.setFont(PIXEL_FONT);
        arenaBox.setBackground(new Color(40, 32, 80));
        arenaBox.setForeground(Color.WHITE);
        arenaBox.setFocusable(false);
        arenaBox.addActionListener(e -> pickArena());

        fansField = new JTextField(8);
        fansField.setFont(PIXEL_FONT);
        fansField.setBackground(Color.BLACK);
        fansField.setForeground(new Color(255, 214, 10));
        fansField.setCaretColor(Color.WHITE);
        fansField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ORANGE, 3),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));

        JButton checkButton = new JButton("CHECK COOLING!");
        checkButton.setFont(PIXEL_FONT);
        checkButton.setBackground(ORANGE);
        checkButton.setForeground(Color.BLACK);
        checkButton.setContentAreaFilled(false);
        checkButton.setOpaque(true);
        checkButton.setFocusPainted(false);
        checkButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        checkButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 3),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        checkButton.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                checkButton.setBackground(ORANGE_HOVER);
            }

            public void mouseExited(MouseEvent e) {
                checkButton.setBackground(ORANGE);
            }
        });
        checkButton.addActionListener(e -> checkCooling());
        fansField.addActionListener(e -> checkCooling());   // Enter key works too

        controls.add(label("ARENA:"));
        controls.add(arenaBox);
        controls.add(label("FANS:"));
        controls.add(fansField);
        controls.add(checkButton);

        frame.add(scenePanel, BorderLayout.CENTER);
        frame.add(controls, BorderLayout.SOUTH);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        scene.showIntro("Welcome! You are hosting a basketball game tonight. "
                + "Your job is to make sure the arena stays cool for the fans. "
                + "Pick an arena below, type how many fans are coming, and press Check Cooling!");

        // ---------- animation loop (about 60 frames per second) ----------
        long[] last = {System.nanoTime()};
        Timer timer = new Timer(16, e -> {
            long now = System.nanoTime();
            double dt = Math.min((now - last[0]) / 1e9, 0.05);
            last[0] = now;
            scene.update(dt);
            scenePanel.repaint();
        });
        timer.start();
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(PIXEL_FONT);
        l.setForeground(ORANGE);
        return l;
    }

    // ---------- INPUT: arena picked from the list ----------
    private void pickArena() {
        int i = arenaBox.getSelectedIndex() - 1;
        if (i < 0) {
            return;
        }
        Stadium stadium = new Stadium(NAMES[i], CITIES[i], YEARS[i], CAPACITIES[i],
                new CoolingSystem(WATTS[i]));
        scene.selectArena(NAMES[i], CAPACITIES[i], WATTS[i], "Great choice! " + stadium.toString());
    }

    // ---------- PROCESSING: Check Cooling button ----------
    private void checkCooling() {
        int i = arenaBox.getSelectedIndex() - 1;
        if (i < 0) {
            scene.showMessage("Pick an arena first! Use the ARENA list below.");
            return;
        }

        int people;
        try {
            people = Integer.parseInt(fansField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            scene.showMessage("Type a whole number of fans, like 18000.");
            return;
        }
        if (people < 0) {
            scene.showMessage("You can't have a negative number of fans! Try again.");
            return;
        }
        if (people > 1000000) {
            scene.showMessage("That's way too many fans! Try a number up to 1,000,000.");
            return;
        }

        // STORAGE: build the objects from our three classes
        CoolingSystem cooling = new CoolingSystem(WATTS[i]);
        Stadium stadium = new Stadium(NAMES[i], CITIES[i], YEARS[i], CAPACITIES[i], cooling);
        NumberOfPeople crowd = new NumberOfPeople(people);

        // PROCESSING: call the class methods
        int heat = crowd.getTotalHeat();
        boolean ok = cooling.canHandle(heat);
        String capacityMessage = crowd.checkCapacity(stadium);
        String coolingMessage = stadium.checkCooling(crowd);

        String shortLabel;
        if (people == CAPACITIES[i]) {
            shortLabel = "SOLD OUT!";
        } else if (people > CAPACITIES[i]) {
            shortLabel = "OVER CAPACITY!";
        } else {
            shortLabel = String.format("%,d", CAPACITIES[i] - people) + " SEATS LEFT";
        }

        // OUTPUT: crowd heat in watts, cooling system in tons (1 ton = about 3,517 W)
        String tons = String.format("%,d", Math.round(WATTS[i] / 3517.0));
        String message = capacityMessage + " " + coolingMessage
                + " Crowd heat: " + String.format("%,d", heat) + " W."
                + " Cooling system: " + tons + " tons (" + String.format("%,d", WATTS[i]) + " W).";

        scene.startCheck(people, heat, ok, shortLabel, message);
    }

    // ---------- draws the small pixel canvas scaled up with sharp pixels ----------
    private static class ScenePanel extends JPanel {
        private final ArenaScene scene;
        private final BufferedImage canvas =
                new BufferedImage(ArenaScene.W, ArenaScene.H, BufferedImage.TYPE_INT_RGB);

        ScenePanel(ArenaScene scene) {
            this.scene = scene;
            setPreferredSize(new Dimension(ArenaScene.W * 3, ArenaScene.H * 3));
            setBackground(Color.BLACK);
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D cg = canvas.createGraphics();
            scene.render(cg);
            cg.dispose();

            int scale = Math.max(1, Math.min(getWidth() / ArenaScene.W, getHeight() / ArenaScene.H));
            int w = ArenaScene.W * scale;
            int h = ArenaScene.H * scale;
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(canvas, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
    }
}
