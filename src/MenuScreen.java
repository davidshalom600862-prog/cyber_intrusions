import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class MenuScreen extends JPanel {
    private JFrame window;
    private float[] letterY;
    private float[] speeds;
    private String titleText = "CYBER INTRUSIONS";
    private Timer animTimer;
    private boolean mouseOver = false;
    private boolean showCommandList = false;

    public MenuScreen(JFrame window) {
        this.window = window;
        this.setLayout(null);
        this.setBackground(new Color(10, 10, 20));

        letterY = new float[titleText.length()];
        speeds = new float[titleText.length()];
        Random rand = new Random();

        for (int i = 0; i < titleText.length(); i++) {
            letterY[i] = -100 - rand.nextInt(500);
            speeds[i] = 2.0f + rand.nextFloat() * 4.0f;
        }

        animTimer = new Timer(20, e -> {
            for (int i = 0; i < letterY.length; i++) {
                if (letterY[i] < 180) {
                    letterY[i] += speeds[i];
                }
            }
            repaint();
        });
        animTimer.start();

        JButton cmdBtn = createStyledSideButton("⌨ מקשים", 100);
        cmdBtn.addActionListener(e -> {
            showCommandList = !showCommandList;
            repaint();
        });
        this.add(cmdBtn);

        JButton helpBtn = createStyledSideButton("📝 הוראות", 160);
        helpBtn.addActionListener(e -> {
            UIManager.put("OptionPane.background", new Color(20, 20, 40));
            UIManager.put("Panel.background", new Color(20, 20, 40));
            UIManager.put("OptionPane.messageForeground", Color.CYAN);
            JOptionPane.showMessageDialog(this, "חדור למערכת, אסוף את הצ'יפים וצא בלי להיתפס.", "MISSION BRIEFING", JOptionPane.PLAIN_MESSAGE);
        });
        this.add(helpBtn);

        JButton startBtn = new JButton("START SYSTEM") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color c1 = new Color(106, 92, 255);
                Color c2 = new Color(255, 79, 216);

                if (mouseOver) {
                    g2.setColor(new Color(255, 79, 216, 70));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 50, 50);
                    c1 = c1.brighter();
                    c2 = c2.brighter();
                }

                GradientPaint grad = new GradientPaint(0, 0, c1, getWidth(), 0, c2);
                g2.setPaint(grad);
                g2.fillRoundRect(5, 5, getWidth()-10, getHeight()-10, 50, 50);

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent()) / 2 - 4);
                g2.dispose();
            }
        };

        startBtn.setBounds(1920/2 - 125, 700, 250, 65);
        startBtn.setContentAreaFilled(false);
        startBtn.setBorderPainted(false);
        startBtn.setFocusPainted(false);
        startBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        startBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { mouseOver = true; repaint(); }
            public void mouseExited(MouseEvent e) { mouseOver = false; repaint(); }
        });
        startBtn.addActionListener(e -> {
            animTimer.stop();
            window.getContentPane().removeAll();

            GamePanel gp = new GamePanel();
            window.add(gp);

            window.revalidate();
            window.repaint();

            gp.setFocusable(true);
            gp.requestFocusInWindow();
        });
        this.add(startBtn);
    }

    private JButton createStyledSideButton(String text, int y) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(40, 40, 80, 200));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.setColor(new Color(0, 255, 255, 150));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 15, 15);
                super.paintComponent(g2);
            }
        };
        btn.setBounds(30, y, 140, 45);
        btn.setForeground(Color.CYAN);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 75));
        for (int i = 0; i < titleText.length(); i++) {
            g2.setColor(new Color(180, 80, 255, 100));
            g2.drawString(String.valueOf(titleText.charAt(i)), 450 + (i * 55) + 2, (int)letterY[i] + 2);

            g2.setColor(new Color(180, 80, 255));
            g2.drawString(String.valueOf(titleText.charAt(i)), 450 + (i * 55), (int)letterY[i]);
        }

        if (showCommandList) {
            g2.setColor(new Color(20, 20, 40, 240));
            g2.fillRoundRect(30, 220, 280, 180, 20, 20);
            g2.setColor(Color.CYAN);
            g2.drawRoundRect(30, 220, 280, 180, 20, 20);

            g2.setFont(new Font("Consolas", Font.BOLD, 16));
            g2.drawString("> KEYBOARD CONFIG:", 50, 250);
            g2.setFont(new Font("Consolas", Font.PLAIN, 14));
            g2.setColor(Color.WHITE);
            g2.drawString(" [W,A,S,D]/[↑,↓,←,→] - MOVEMENT", 50, 280);
            g2.drawString(" [E]       - INTERACT", 50, 310);
            g2.drawString(" [ESC]     - PAUSE", 50, 340);
            g2.drawString(" [TAB]     - STATS", 50, 370);
        }

        g2.setFont(new Font("Segoe UI Semibold", Font.ITALIC, 22));
        g2.setColor(new Color(255, 79, 216));
        g2.drawString("DEVELOPED BY DAVID", 50, getHeight() - 50);
    }
}