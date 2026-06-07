import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyListener;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

public class GamePanel extends JPanel implements KeyListener, Runnable {

    private BufferedImage map;
    private BufferedImage collisionMap;
    private BufferedImage navMap;

    public int x = 730, y = 770;
    private BufferedImage[][] playerAnimations = new BufferedImage[4][4];
    public BufferedImage[][] guardAnimations  = new BufferedImage[4][4];

    private int action = 0, frame = 0, animationTick = 0;
    private boolean LoadingScreen = true;
    public boolean paused        = false;
    public boolean gameOver      = false;
    public boolean gameWon       = false;
    private boolean showStats    = false;

    private Thread gameThread;
    private boolean running = false;

    private final int HB_W  = 15, HB_H  = 10;
    private final int HB_OX = 28, HB_OY = 62;

    public ArrayList<Item> items = new ArrayList<>();
    public int collectedCount = 0;
    public int nextItemToSpawn = 0;

    private ArrayList<Point> spawnPoints = new ArrayList<>();

    public final String[] ITEM_EMOJIS = {"🖥️", "⌨️", "🖱️", "💾", "🔌"};
    public final String[] ITEM_NAMES  = {"Monitor", "Keyboard", "Mouse", "Hard Drive", "Power Cable"};

    private GuardEngine guardEngine;

    public GamePanel() {
        this.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
                int pw = getWidth(), ph = getHeight();
                if (pw > 0 && ph > 0 && collisionMap != null) {
                    int mx = (int)((double)e.getX() / pw * collisionMap.getWidth());
                    int my = (int)((double)e.getY() / ph * collisionMap.getHeight());
                    System.out.println("Map Coordinates -> X: " + mx + ", Y: " + my);
                }
            }
        });
        this.addKeyListener(this);
        this.setFocusable(true);
        this.setFocusTraversalKeysEnabled(false);

        try {
            map = ImageIO.read(new File("map.png"));
            collisionMap = ImageIO.read(new File("collision_map.png"));
            navMap = ImageIO.read(new File("nav_map.png"));

            BufferedImage playerSheet = ImageIO.read(new File("PlayerImg.png"));
            playerSheet = removeGreenBackground(playerSheet);
            cutSprites4x4(playerSheet, playerAnimations);

            BufferedImage guardSheet = ImageIO.read(new File("gourd.png"));
            guardSheet = removeGreenBackground(guardSheet);
            cutSprites4x4(guardSheet, guardAnimations);

        } catch (IOException e) { e.printStackTrace(); }

        guardEngine = new GuardEngine(this);

        initGameWorld();
        startGame();
    }

    private void cutSprites4x4(BufferedImage sheet, BufferedImage[][] target) {
        int fw = sheet.getWidth() / 4, fh = sheet.getHeight() / 4;
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                target[r][c] = sheet.getSubimage(c * fw, r * fh, fw, fh);
            }
        }
    }

    private BufferedImage removeGreenBackground(BufferedImage img) {
        BufferedImage res = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = res.createGraphics();
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        for (int i = 0; i < res.getHeight(); i++) {
            for (int j = 0; j < res.getWidth(); j++) {
                Color c = new Color(res.getRGB(j,i));
                if (c.getGreen() > 100 && c.getGreen() > c.getRed() * 1.2 && c.getGreen() > c.getBlue() * 1.2)
                    res.setRGB(j,i,0x00FFFFFF);
            }
        }
        return res;
    }

    private void loadSpawnPointsFromMap() {
        spawnPoints.clear();
        if (navMap == null) return;

        for (int y = 0; y < navMap.getHeight(); y++) {
            for (int x = 0; x < navMap.getWidth(); x++) {
                Color c = new Color(navMap.getRGB(x, y));
                if (c.getBlue() > 180 && c.getRed() < 50 && c.getGreen() < 50) {
                    boolean tooClose = false;
                    for (Point p : spawnPoints) {
                        if (Math.sqrt(Math.pow(x - p.x, 2) + Math.pow(y - p.y, 2)) < 25) {
                            tooClose = true;
                            break;
                        }
                    }
                    if (!tooClose) {
                        spawnPoints.add(new Point(x, y));
                    }
                }
            }
        }
        Collections.shuffle(spawnPoints);
    }

    public void initGameWorld() {
        x = 730; y = 770; collectedCount = 0; nextItemToSpawn = 0;
        gameOver = false; gameWon = false; paused = false;
        action = 0; frame = 0; animationTick = 0;
        items.clear();

        loadSpawnPointsFromMap();
        spawnNextItem();

        if (guardEngine != null) {
            guardEngine.initGuards();
        }
    }

    private void spawnNextItem() {
        if (nextItemToSpawn >= ITEM_NAMES.length || spawnPoints.isEmpty()) return;

        Point spawnP = spawnPoints.remove(0);
        Item newItem = new Item(ITEM_NAMES[nextItemToSpawn], ITEM_EMOJIS[nextItemToSpawn], spawnP.x, spawnP.y);

        items.add(newItem);
        nextItemToSpawn++;
    }

    public synchronized void startGame() {
        if (running) return;
        running = true;
        gameThread = new Thread(this);
        gameThread.setDaemon(true);
        gameThread.start();

        if (guardEngine != null) {
            guardEngine.startEngine();
        }
    }

    @Override
    public void run() {
        y = 1000;
        while (y > 770) {
            y -= 3;
            animationTick++;
            if (animationTick>5){ frame=(frame+1)%4; animationTick=0; }
            repaint();
            try { Thread.sleep(15); } catch (InterruptedException ignored) {}
        }
        LoadingScreen = false;

        while (running) {
            if (!paused && !gameOver && !gameWon) updateGame();
            repaint();
            try { Thread.sleep(30); } catch (InterruptedException ignored) {}
        }
    }

    private void updateGame() {
        if (collisionMap != null && getWidth() > 0 && getHeight() > 0) {
            int mapX = (int) ((double) x / getWidth() * collisionMap.getWidth());
            int mapY = (int) ((double) y / getHeight() * collisionMap.getHeight());

            if (collectedCount >= ITEM_NAMES.length && mapX > 550 && mapX < 730 && mapY < 180) {
                gameWon = true;
            }
        }
    }

    public boolean isWall(int screenX, int screenY) {
        if (collisionMap == null) return false;
        int pw = getWidth(), ph = getHeight();
        if (pw == 0 || ph == 0) return false;

        int ix = (int)((double)screenX / pw * collisionMap.getWidth());
        int iy = (int)((double)screenY / ph * collisionMap.getHeight());

        if (ix < 0 || iy < 0 || ix >= collisionMap.getWidth() || iy >= collisionMap.getHeight()) return true;

        Color c = new Color(collisionMap.getRGB(ix, iy));
        return (c.getRed() + c.getGreen() + c.getBlue()) < 300;
    }

    public boolean collidesAt(int nx, int ny) {
        int l = nx + HB_OX, r = nx + HB_OX + HB_W - 1, t = ny + HB_OY, b = ny + HB_OY + HB_H - 1;
        int mx = (l + r) / 2, my = (t + b) / 2;
        return isWall(l, t) || isWall(r, t) || isWall(l, b) || isWall(r, b) ||
                isWall(mx, t) || isWall(mx, b) || isWall(l, my) || isWall(r, my);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (map != null) g.drawImage(map, 0, 0, getWidth(), getHeight(), null);

        if (collectedCount < nextItemToSpawn && collectedCount < ITEM_NAMES.length) {
            Item active = items.get(collectedCount);

            int drawX = (int)((double)active.x / collisionMap.getWidth() * getWidth());
            int drawY = (int)((double)active.y / collisionMap.getHeight() * getHeight());

            if (drawX < 40) drawX = 40;
            if (drawX > getWidth() - 40) drawX = getWidth() - 40;
            if (drawY < 40) drawY = 40;
            if (drawY > getHeight() - 40) drawY = getHeight() - 40;

            g2d.setFont(new Font("Segoe UI Emoji", Font.BOLD, 36));
            g2d.setColor(new Color(0, 0, 0, 220));
            g2d.drawString(active.emoji, drawX - 14, drawY + 12);
            g2d.drawString(active.emoji, drawX - 18, drawY + 8);
            g2d.drawString(active.emoji, drawX - 16, drawY + 12);
            g2d.drawString(active.emoji, drawX - 16, drawY + 8);

            g2d.setColor(new Color(0, 235, 235));
            g2d.drawString(active.emoji, drawX - 16, drawY + 10);

            double dist = Math.sqrt(Math.pow(x + 35 - drawX, 2) + Math.pow(y + 40 - drawY, 2));
            if (dist < 90) {
                String hint = "Press [E] to collect " + active.name;
                g.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics fm = g.getFontMetrics();
                int tw = fm.stringWidth(hint);
                int tx = drawX - tw / 2;
                int ty = drawY - 30;

                g2d.setColor(new Color(0, 0, 0, 200));
                g2d.fillRoundRect(tx - 8, ty - 18, tw + 16, 24, 8, 8);

                g2d.setColor(Color.YELLOW);
                g.drawString(hint, tx, ty);
            }
        }

        if (guardEngine != null) {
            guardEngine.drawGuards(g2d);
        }

        if (playerAnimations[action][frame] != null) {
            g.drawImage(playerAnimations[action][frame], x, y, 70, 80, null);
        }

        drawHUD(g);
        if (showStats)    drawStatsOverlay(g);
        if (paused)       drawPauseScreen(g);

        if (gameOver)     drawEndScreen(g, "GAME OVER - WASTED", Color.RED);
        else if (gameWon) drawEndScreen(g, "MISSION ACCOMPLISHED!", Color.GREEN);

        g.setFont(new Font("Segoe UI Semibold", Font.ITALIC, 18));
        g.setColor(new Color(189, 31, 208));
        g.drawString("DEVELOPED BY DAVID", 40, getHeight() - 25);
    }

    private void drawHUD(Graphics g) {
        g.setColor(new Color(0, 0, 0, 140));
        ((Graphics2D)g).fillRoundRect(getWidth() - 220, 10, 210, 36, 10, 10);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.setColor(Color.CYAN);
        g.drawString("Items: " + collectedCount + " / " + ITEM_NAMES.length, getWidth() - 210, 33);

        if (collectedCount >= ITEM_NAMES.length) {
            g.setColor(new Color(0, 0, 0, 140));
            ((Graphics2D)g).fillRoundRect(getWidth() / 2 - 100, 10, 200, 36, 10, 10);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            g.setColor(Color.GREEN);
            g.drawString("↑  EXIT NORTH GATE!", getWidth() / 2 - 90, 33);
        }
        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(new Color(200, 200, 200, 180));
        g.drawString("[TAB] Stats   [ESC] Pause", 10, getHeight() - 8);
    }

    private void drawPauseScreen(Graphics g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setFont(new Font("Segoe UI", Font.BOLD, 52));
        g.setColor(Color.CYAN);
        FontMetrics fm = g.getFontMetrics();
        String t = "PAUSED";
        g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, getHeight() / 2);
    }

    private void drawStatsOverlay(Graphics g) {
        g.setColor(new Color(0, 0, 0, 210));
        ((Graphics2D)g).fillRoundRect(50, 50, 320, 40 + ITEM_NAMES.length * 30, 14, 14);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.drawString("PC BUILD STATUS", 70, 82);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        for (int i = 0; i < ITEM_NAMES.length; i++) {
            if (i < collectedCount) {
                g.setColor(new Color(100, 255, 100));
                g.drawString(ITEM_EMOJIS[i] + " " + ITEM_NAMES[i] + ": COLLECTED", 70, 112 + i * 30);
            } else if (i == collectedCount) {
                g.setColor(Color.YELLOW);
                g.drawString(ITEM_EMOJIS[i] + " " + ITEM_NAMES[i] + ": TARGET", 70, 112 + i * 30);
            } else {
                g.setColor(Color.GRAY);
                g.drawString(ITEM_EMOJIS[i] + " " + ITEM_NAMES[i] + ": LOCKED", 70, 112 + i * 30);
            }
        }
    }

    private void drawEndScreen(Graphics g, String message, Color color) {
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setFont(new Font("Segoe UI", Font.BOLD, 52));
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(message, (getWidth() - fm.stringWidth(message)) / 2, getHeight() / 2 - 20);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 22));
        g.setColor(Color.WHITE);
        String sub = "Press [ENTER] to Exit Game";
        if (gameOver) sub += "  |  [R] to Restart";
        g.drawString(sub, (getWidth() - g.getFontMetrics().stringWidth(sub)) / 2, getHeight() / 2 + 50);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_ENTER && (gameOver || gameWon)) {
            System.exit(0);
        }

        if (code == KeyEvent.VK_R && gameOver)  { initGameWorld(); repaint(); return; }
        if (code == KeyEvent.VK_TAB)            { showStats = true;  repaint(); return; }
        if (code == KeyEvent.VK_ESCAPE)         { paused = !paused;  repaint(); return; }
        if (paused || LoadingScreen || gameOver || gameWon) return;

        int lastAction = action, speed = 6, newX = x, newY = y;
        if      (code == KeyEvent.VK_UP    || code == KeyEvent.VK_W){ action = 0; newY = y - speed; }
        else if (code == KeyEvent.VK_DOWN  || code == KeyEvent.VK_S){ action = 1; newY = y + speed; }
        else if (code == KeyEvent.VK_LEFT  || code == KeyEvent.VK_A){ action = 3; newX = x - speed; }
        else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D){ action = 2; newX = x + speed; }

        if (newX != x && !collidesAt(newX, y)) x = newX;
        if (newY != y && !collidesAt(x, newY)) y = newY;

        if (code == KeyEvent.VK_E && collectedCount < nextItemToSpawn && collectedCount < ITEM_NAMES.length) {
            Item active = items.get(collectedCount);

            int itemScrX = (int)((double)active.x / collisionMap.getWidth() * getWidth());
            int itemScrY = (int)((double)active.y / collisionMap.getHeight() * getHeight());

            if (itemScrX < 40) itemScrX = 40;
            if (itemScrX > getWidth() - 40) itemScrX = getWidth() - 40;
            if (itemScrY < 40) itemScrY = 40;
            if (itemScrY > getHeight() - 40) itemScrY = getHeight() - 40;

            double dist = Math.sqrt(Math.pow(x + 35 - itemScrX, 2) + Math.pow(y + 40 - itemScrY, 2));
            if (dist < 90) {
                collectedCount++;
                if (collectedCount < ITEM_NAMES.length) {
                    spawnNextItem();
                }
            }
        }

        if (lastAction != action) frame = 0;
        else { animationTick++; if (animationTick > 5) { frame = (frame + 1) % 4; animationTick = 0; } }
        repaint();
    }

    @Override public void keyReleased(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_TAB) { showStats = false; repaint(); } }
    @Override public void keyTyped(KeyEvent e) {}

    public BufferedImage getNavMap() {
        return this.navMap;
    }

    public class Item {
        String name, emoji; int x, y;
        Item(String name, String emoji, int x, int y){ this.name = name; this.emoji = emoji; this.x = x; this.y = y; }
    }
}