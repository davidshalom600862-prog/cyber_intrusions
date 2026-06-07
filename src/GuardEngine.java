import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Random;

public class GuardEngine implements Runnable {

    private GamePanel panel;
    private ArrayList<GuardData> guards = new ArrayList<>();
    private boolean running = false;
    private Thread engineThread;

    private final int G_HB_W  = 15;
    private final int G_HB_H  = 10;
    private final int G_HB_OX = 28;
    private final int G_HB_OY = 62;

    private ArrayList<Point> spawnPoints = new ArrayList<>();

    public GuardEngine(GamePanel panel) {
        this.panel = panel;
    }

    public void initGuards() {
        guards.clear();
        spawnPoints.clear();

        BufferedImage navMap = panel.getNavMap();

        if (navMap == null) {
            System.out.println("Warning: nav_map.png is missing! Using fallback.");
            generateFallbackGuards();
            return;
        }

        int imgW = navMap.getWidth();
        int imgH = navMap.getHeight();

        ArrayList<int[]> bluePixels = new ArrayList<>();
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                int rgb = navMap.getRGB(x, y);
                int alpha = (rgb >> 24) & 0xff;
                int red   = (rgb >> 16) & 0xff;
                int green = (rgb >> 8)  & 0xff;
                int blue  =  rgb        & 0xff;
                if (blue > 200 && red < 20 && green < 30 && alpha > 50) {
                    bluePixels.add(new int[]{x, y});
                }
            }
        }

        boolean[] blueVisited = new boolean[bluePixels.size()];
        for (int i = 0; i < bluePixels.size(); i++) {
            if (blueVisited[i]) continue;
            int[] seed = bluePixels.get(i);
            ArrayList<int[]> cluster = new ArrayList<>();
            cluster.add(seed);
            blueVisited[i] = true;
            for (int j = 0; j < bluePixels.size(); j++) {
                if (blueVisited[j]) continue;
                int[] cand = bluePixels.get(j);
                if (Math.abs(cand[0] - seed[0]) < 30 && Math.abs(cand[1] - seed[1]) < 30) {
                    cluster.add(cand);
                    blueVisited[j] = true;
                }
            }
            if (cluster.size() < 5) continue;
            int cx = cluster.stream().mapToInt(p -> p[0]).sum() / cluster.size();
            int cy = cluster.stream().mapToInt(p -> p[1]).sum() / cluster.size();
            int gameX = (int)((double)cx / imgW * 1280);
            int gameY = (int)((double)cy / imgH * 960);
            spawnPoints.add(new Point(gameX, gameY));
        }

        System.out.println("Found " + spawnPoints.size() + " blue spawn points.");

        ArrayList<Point> redPixels = new ArrayList<>();
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                int rgb = navMap.getRGB(x, y);
                int alpha = (rgb >> 24) & 0xff;
                int red   = (rgb >> 16) & 0xff;
                int green = (rgb >> 8)  & 0xff;
                int blue  =  rgb        & 0xff;
                if (red > 150 && green < 30 && blue < 30 && alpha > 50) {
                    int targetX = (int)(((double)x / imgW) * 1280);
                    int targetY = (int)(((double)y / imgH) * 960);
                    redPixels.add(new Point(targetX, targetY));
                }
            }
        }

        if (redPixels.isEmpty()) {
            generateFallbackGuards();
            return;
        }

        boolean[] visited = new boolean[redPixels.size()];
        Random rand = new Random();

        for (int i = 0; i < redPixels.size(); i++) {
            if (visited[i]) continue;

            ArrayList<Point> currentPath = new ArrayList<>();
            Point current = redPixels.get(i);
            currentPath.add(current);
            visited[i] = true;

            boolean foundNext = true;
            while (foundNext) {
                foundNext = false;
                Point bestNext = null;
                int bestIdx = -1;
                double minDist = 40;
                for (int j = 0; j < redPixels.size(); j++) {
                    if (visited[j]) continue;
                    Point candidate = redPixels.get(j);
                    double d = Math.hypot(current.x - candidate.x, current.y - candidate.y);
                    if (d < minDist) {
                        minDist = d;
                        bestNext = candidate;
                        bestIdx = j;
                    }
                }
                if (bestNext != null) {
                    currentPath.add(bestNext);
                    visited[bestIdx] = true;
                    current = bestNext;
                    foundNext = true;
                }
            }

            if (currentPath.size() > 15) {
                int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
                int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
                for (Point p : currentPath) {
                    if (p.x < minX) minX = p.x;
                    if (p.x > maxX) maxX = p.x;
                    if (p.y < minY) minY = p.y;
                    if (p.y > maxY) maxY = p.y;
                }

                Point[] exactWaypoints = new Point[]{
                        new Point(minX, minY),
                        new Point(maxX, minY),
                        new Point(maxX, maxY),
                        new Point(minX, maxY)
                };

                boolean reversed = rand.nextBoolean();
                int speed = (guards.size() >= 3) ? 2 : 3;
                guards.add(new GuardData(exactWaypoints, speed, reversed));
            }
        }

        System.out.println("Loaded " + guards.size() + " guards on red patrol routes.");
    }

    public ArrayList<Point> getSpawnPoints() {
        return spawnPoints;
    }

    public Point getRandomSpawnPoint() {
        if (spawnPoints.isEmpty()) return new Point(640, 480);
        Random r = new Random();
        Point p = spawnPoints.get(r.nextInt(spawnPoints.size()));
        int screenX = (int)((double)p.x / 1280.0 * panel.getWidth());
        int screenY = (int)((double)p.y / 960.0  * panel.getHeight());
        return new Point(screenX, screenY);
    }

    private void generateFallbackGuards() {
        Random rand = new Random();
        guards.add(new GuardData(new Point[]{
                new Point(1020, 620), new Point(1220, 620),
                new Point(1220, 820), new Point(1020, 820)}, 2, rand.nextBoolean()));
        guards.add(new GuardData(new Point[]{
                new Point(120, 620), new Point(340, 620),
                new Point(340, 840), new Point(120, 840)}, 3, rand.nextBoolean()));
        spawnPoints.add(new Point(206, 136));
        spawnPoints.add(new Point(1058, 84));
        spawnPoints.add(new Point(928, 445));
        spawnPoints.add(new Point(382, 820));
        spawnPoints.add(new Point(986, 824));
    }

    public synchronized void startEngine() {
        if (running) return;
        running = true;
        engineThread = new Thread(this);
        engineThread.setDaemon(true);
        engineThread.start();
    }

    @Override
    public void run() {
        while (running) {
            if (!panel.paused && !panel.gameOver && !panel.gameWon) {
                for (GuardData g : guards) {
                    g.move();
                    if (g.seesPlayer(panel.x + 35, panel.y + 67)) {
                        panel.gameOver = true;
                    }
                }
            }
            try { Thread.sleep(30); } catch (InterruptedException ignored) {}
        }
    }

    private boolean guardCollidesAt(int drawX, int drawY) {
        int l = drawX + G_HB_OX, r = drawX + G_HB_OX + G_HB_W - 1;
        int t = drawY + G_HB_OY, b = drawY + G_HB_OY + G_HB_H - 1;
        int mx = (l + r) / 2, my = (t + b) / 2;
        return panel.isWall(l, t) || panel.isWall(r, t) || panel.isWall(l, b) || panel.isWall(r, b) ||
                panel.isWall(mx, t) || panel.isWall(mx, b) || panel.isWall(l, my) || panel.isWall(r, my);
    }

    public void drawGuards(Graphics2D g2d) {
        for (GuardData g : guards) g.draw(g2d);
    }

    public void drawSpawnPoints(Graphics2D g2d) {
        g2d.setColor(new Color(0, 100, 255, 120));
        for (Point p : spawnPoints) {
            int sx = (int)((double)p.x / 1280.0 * panel.getWidth());
            int sy = (int)((double)p.y / 960.0  * panel.getHeight());
            g2d.fillOval(sx - 8, sy - 8, 16, 16);
        }
    }

    private class GuardData {
        double gx, gy;
        int speed;
        int guardAction = 1, guardFrame = 0, guardAnimTick = 0;
        double angle = 0;
        final int FOV_RADIUS = 180, FOV_ANGLE = 65;

        private Point[] waypoints;
        private int wpIdx = 0;
        private boolean movingOnX = true;

        GuardData(Point[] pts, int speed, boolean reversed) {
            this.speed = speed;
            this.waypoints = pts;

            if (pts != null && pts.length > 0) {
                if (reversed) {
                    ArrayList<Point> list = new ArrayList<>();
                    for (Point p : pts) list.add(p);
                    java.util.Collections.reverse(list);
                    this.waypoints = list.toArray(new Point[0]);
                }
                this.wpIdx = waypoints.length / 2;
                this.gx = waypoints[wpIdx].x - G_HB_OX - (G_HB_W / 2.0) + 35;
                this.gy = waypoints[wpIdx].y - G_HB_OY - (G_HB_H / 2.0) + 40;
                this.movingOnX = true;
            }
        }

        void move() {
            if (waypoints == null || waypoints.length == 0) return;

            double feetX = gx + G_HB_OX + (G_HB_W / 2.0);
            double feetY = gy + G_HB_OY + (G_HB_H / 2.0);
            Point target = waypoints[wpIdx];
            double dx = target.x - feetX;
            double dy = target.y - feetY;

            double stepX = 0, stepY = 0;

            if (movingOnX) {
                if (Math.abs(dx) > speed) {
                    stepX = (dx > 0) ? speed : -speed;
                    guardAction = (dx > 0) ? 2 : 3;
                } else {
                    gx += dx;
                    movingOnX = false;
                    return;
                }
            } else {
                if (Math.abs(dy) > speed) {
                    stepY = (dy > 0) ? speed : -speed;
                    guardAction = (dy > 0) ? 1 : 0;
                } else {
                    gy += dy;
                    wpIdx = (wpIdx + 1) % waypoints.length;
                    movingOnX = true;
                    return;
                }
            }

            if (stepX != 0) angle = (stepX > 0) ? 0 : Math.PI;
            if (stepY != 0) angle = (stepY > 0) ? Math.PI / 2 : -Math.PI / 2;

            double nx = gx + stepX;
            double ny = gy + stepY;
            int scrX = (int)((nx / 1280.0) * panel.getWidth());
            int scrY = (int)((ny / 960.0)  * panel.getHeight());

            if (!guardCollidesAt(scrX - 35, scrY - 40)) {
                gx = nx; gy = ny;
                guardAnimTick++;
                if (guardAnimTick > 5) {
                    guardFrame = (guardFrame + 1) % 4;
                    guardAnimTick = 0;
                }
            } else {
                wpIdx = (wpIdx + 1) % waypoints.length;
                movingOnX = true;
            }
        }

        boolean seesPlayer(int px, int py) {
            int feetX = (int)(gx + G_HB_OX + (G_HB_W / 2.0));
            int feetY = (int)(gy + G_HB_OY + (G_HB_H / 2.0));

            int pMapX = (int)((double)px / panel.getWidth()  * 1280);
            int pMapY = (int)((double)py / panel.getHeight() * 960);

            double dx = pMapX - feetX, dy = pMapY - feetY;
            double dist = Math.hypot(dx, dy);
            if (dist > FOV_RADIUS) return false;

            double a2p = Math.atan2(dy, dx);
            double diff = a2p - angle;
            while (diff < -Math.PI) diff += 2 * Math.PI;
            while (diff >  Math.PI) diff -= 2 * Math.PI;
            if (Math.abs(diff) >= Math.toRadians(FOV_ANGLE / 2.0)) return false;

            for (int i = 1; i <= 5; i++) {
                double ratio = (double)i / 5.0;
                int checkX = (int)(feetX + dx * ratio);
                int checkY = (int)(feetY + dy * ratio);
                int scrX = (int)((double)checkX / 1280.0 * panel.getWidth());
                int scrY = (int)((double)checkY / 960.0  * panel.getHeight());
                if (panel.isWall(scrX, scrY)) return false;
            }
            return true;
        }

        void draw(Graphics2D g2d) {
            int panelW = panel.getWidth();
            int panelH = panel.getHeight();
            if (panelW == 0 || panelH == 0) return;

            int drawX = (int)((gx / 1280.0) * panelW);
            int drawY = (int)((gy / 960.0)  * panelH);

            if (panel.guardAnimations[guardAction][guardFrame] != null) {
                g2d.drawImage(panel.guardAnimations[guardAction][guardFrame],
                        drawX - 35, drawY - 40, 70, 80, null);
            } else {
                g2d.setColor(Color.ORANGE);
                g2d.fillOval(drawX - 12, drawY - 12, 24, 24);
            }

            int sx = drawX;
            int sy = drawY + 35;
            int rad = (int)((double)FOV_RADIUS / 1280.0 * panelW);

            g2d.setColor(new Color(255, 50, 50, 30));
            int startAngle = (int)Math.toDegrees(-angle) - FOV_ANGLE / 2;
            g2d.fillArc(sx - rad, sy - rad, rad * 2, rad * 2, startAngle, FOV_ANGLE);
        }
    }
}