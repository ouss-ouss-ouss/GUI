
    import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

 class CrepeRunner extends JPanel implements ActionListener, KeyListener {

    static final int T = 32;          // tile size
    static final int MAP_W = 120, MAP_H = 15;
    static final Color BROWN = new Color(120, 72, 36);
    static final Color DARK_BROWN = new Color(85, 50, 22);
    static final Color BLUE = new Color(40, 90, 220);
    static final Color SKIN = new Color(240, 195, 150);

    char[][] map = new char[MAP_H][MAP_W];
    List<Enemy> enemies = new ArrayList<>();

    // player
    double px, py, vx, vy;
    final double PW = 24, PH = 32;
    boolean onGround, facingRight = true;
    boolean left, right, jumpHeld;
    int crepes, totalCrepes;
    boolean won;
    int deaths;
    double camX;
    int frame;

    static class Enemy {
        double x, y, vx = -1;
        boolean alive = true;
        Enemy(double x, double y) { this.x = x; this.y = y; }
    }

    public CrepeRunner() {
        setPreferredSize(new Dimension(900, 480));
        setFocusable(true);
        addKeyListener(this);
        buildLevel();
        new javax.swing.Timer(16, this).start();
    }

    // ---------- level ----------
    void buildLevel() {
        enemies.clear();
        crepes = 0; totalCrepes = 0; won = false;
        for (char[] row : map) java.util.Arrays.fill(row, '.');

        // ground with gaps
        for (int x = 0; x < MAP_W; x++) {
            boolean gap = (x >= 22 && x <= 24) || (x >= 47 && x <= 50) || (x >= 78 && x <= 81);
            if (!gap) { map[13][x] = '#'; map[14][x] = '#'; }
        }
        // platforms
        platform(10, 9, 4);  platform(18, 8, 3);  platform(26, 9, 5);
        platform(33, 7, 3);  platform(38, 10, 4); platform(45, 9, 3);
        platform(52, 8, 5);  platform(60, 10, 3); platform(66, 8, 4);
        platform(74, 9, 3);  platform(84, 8, 4);  platform(92, 9, 5);
        // stair block near the end
        for (int i = 0; i < 4; i++) for (int j = 0; j <= i; j++) map[12 - j][100 + i] = '#';

        // crepes
        for (int x = 11; x <= 12; x++) map[8][x] = 'c';
        map[7][19] = 'c'; map[7][20] = 'c';
        for (int x = 22; x <= 24; x++) map[10][x] = 'c';        // over the first gap
        for (int x = 27; x <= 29; x++) map[8][x] = 'c';
        map[6][34] = 'c'; map[6][35] = 'c';
        for (int x = 47; x <= 50; x++) map[10][x] = 'c';
        for (int x = 53; x <= 56; x++) map[7][x] = 'c';
        map[9][67] = 'c'; map[9][68] = 'c'; map[7][69] = 'c';
        for (int x = 78; x <= 81; x++) map[10][x] = 'c';
        for (int x = 85; x <= 87; x++) map[7][x] = 'c';
        for (int x = 93; x <= 96; x++) map[8][x] = 'c';
        for (int y = 0; y < MAP_H; y++) for (int x = 0; x < MAP_W; x++) if (map[y][x] == 'c') totalCrepes++;

        // goal flag
        map[12][MAP_W - 4] = 'F'; map[11][MAP_W - 4] = 'F'; map[10][MAP_W - 4] = 'F'; map[9][MAP_W - 4] = 'F';

        // enemies (little burnt pancakes)
        int[] ex = {15, 30, 41, 56, 64, 70, 88, 95};
        for (int x : ex) enemies.add(new Enemy(x * T, 12 * T + 4));

        resetPlayer();
    }

    void platform(int x, int y, int len) { for (int i = 0; i < len; i++) map[y][x + i] = '#'; }

    void resetPlayer() { px = 2 * T; py = 11 * T; vx = vy = 0; onGround = false; }

    boolean solid(int tx, int ty) {
        if (tx < 0 || tx >= MAP_W) return true;
        if (ty < 0 || ty >= MAP_H) return false;
        return map[ty][tx] == '#';
    }

    boolean collides(double x, double y, double w, double h) {
        int x0 = (int) Math.floor(x / T), x1 = (int) Math.floor((x + w - 0.01) / T);
        int y0 = (int) Math.floor(y / T), y1 = (int) Math.floor((y + h - 0.01) / T);
        for (int ty = y0; ty <= y1; ty++) for (int tx = x0; tx <= x1; tx++) if (solid(tx, ty)) return true;
        return false;
    }

    // ---------- game loop ----------
    @Override public void actionPerformed(ActionEvent e) {
        frame++;
        if (!won) update();
        repaint();
    }

    void update() {
        double target = 0;
        if (left) { target = -4; facingRight = false; }
        if (right) { target = 4; facingRight = true; }
        vx += (target - vx) * 0.25;
        if (Math.abs(vx) < 0.05) vx = 0;

        if (jumpHeld && onGround) { vy = -11.5; onGround = false; }
        vy = Math.min(vy + 0.55, 14);

        // horizontal
        px += vx;
        if (collides(px, py, PW, PH)) {
            if (vx > 0) px = Math.floor((px + PW) / T) * T - PW - 0.01;
            else if (vx < 0) px = (Math.floor(px / T) + 1) * T;
            vx = 0;
        }
        // vertical
        py += vy;
        onGround = false;
        if (collides(px, py, PW, PH)) {
            if (vy > 0) { py = Math.floor((py + PH) / T) * T - PH - 0.01; onGround = true; }
            else if (vy < 0) { py = (Math.floor(py / T) + 1) * T; }
            vy = 0;
        }

        if (py > MAP_H * T + 100) die();

        // collect crepes / reach goal
        int x0 = (int) Math.floor(px / T), x1 = (int) Math.floor((px + PW) / T);
        int y0 = (int) Math.floor(py / T), y1 = (int) Math.floor((py + PH) / T);
        for (int ty = y0; ty <= y1; ty++) for (int tx = x0; tx <= x1; tx++) {
            if (tx < 0 || tx >= MAP_W || ty < 0 || ty >= MAP_H) continue;
            if (map[ty][tx] == 'c') { map[ty][tx] = '.'; crepes++; }
            if (map[ty][tx] == 'F') won = true;
        }

        // enemies
        for (Enemy en : enemies) {
            if (!en.alive) continue;
            en.x += en.vx;
            int frontX = (int) Math.floor((en.vx > 0 ? en.x + 28 : en.x) / T);
            int midY = (int) Math.floor((en.y + 14) / T);
            int belowY = (int) Math.floor((en.y + 32) / T);
            if (solid(frontX, midY) || !solid(frontX, belowY)) en.vx = -en.vx;

            if (px < en.x + 28 && px + PW > en.x && py < en.y + 28 && py + PH > en.y) {
                if (vy > 0 && py + PH < en.y + 18) { en.alive = false; vy = -8; }
                else die();
            }
        }

        camX = Math.max(0, Math.min(px - 320, MAP_W * T - getWidth()));
    }

    void die() {
        deaths++;
        resetPlayer();
    }

    // ---------- drawing ----------
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(120, 190, 255), 0, getHeight(), new Color(220, 240, 255)));
        g.fillRect(0, 0, getWidth(), getHeight());

        // parallax clouds
        g.setColor(new Color(255, 255, 255, 200));
        for (int i = 0; i < 12; i++) {
            int cx = (int) (i * 260 - camX * 0.3) % (getWidth() + 260);
            if (cx < -120) cx += getWidth() + 260;
            int cy = 40 + (i * 53) % 120;
            g.fillOval(cx, cy, 80, 30); g.fillOval(cx + 25, cy - 14, 50, 30); g.fillOval(cx + 45, cy, 70, 28);
        }

        g.translate(-camX, 0);

        int startX = Math.max(0, (int) (camX / T)), endX = Math.min(MAP_W - 1, (int) ((camX + getWidth()) / T) + 1);
        for (int y = 0; y < MAP_H; y++) for (int x = startX; x <= endX; x++) {
            char c = map[y][x];
            if (c == '#') drawBlock(g, x * T, y * T, y == 13 || !solid(x, y - 1));
            else if (c == 'c') drawCrepe(g, x * T + 16, y * T + 16 + Math.sin((frame + x * 7) / 12.0) * 3);
            else if (c == 'F') {
                g.setColor(new Color(90, 90, 90)); g.fillRect(x * T + 14, y * T, 4, T);
                if (map[y - 1][x] != 'F') {
                    g.setColor(new Color(230, 60, 60));
                    g.fillPolygon(new int[]{x * T + 18, x * T + 18 + 28, x * T + 18}, new int[]{y * T, y * T + 10, y * T + 20}, 3);
                }
            }
        }

        for (Enemy en : enemies) if (en.alive) drawEnemy(g, en);
        drawPlayer(g);

        g.translate(camX, 0);

        // HUD
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        drawCrepe(g, 30, 30);
        g.setColor(Color.DARK_GRAY);
        g.drawString("x " + crepes + " / " + totalCrepes, 52, 37);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.drawString("Deaths: " + deaths + "    [R] restart", 12, 62);

        if (won) {
            g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 42));
            drawCentered(g, "YOU WIN!", getHeight() / 2 - 20);
            g.setFont(new Font("SansSerif", Font.PLAIN, 22));
            drawCentered(g, "Crepes collected: " + crepes + " / " + totalCrepes + "   (press R to play again)", getHeight() / 2 + 25);
        }
    }

    void drawCentered(Graphics2D g, String s, int y) {
        g.drawString(s, (getWidth() - g.getFontMetrics().stringWidth(s)) / 2, y);
    }

    void drawBlock(Graphics2D g, int x, int y, boolean top) {
        g.setColor(new Color(160, 100, 50)); g.fillRect(x, y, T, T);
        g.setColor(new Color(120, 70, 30)); g.drawRect(x, y, T - 1, T - 1);
        if (top) { g.setColor(new Color(70, 170, 70)); g.fillRect(x, y, T, 8); }
    }

    void drawCrepe(Graphics2D g, double cx, double cy) {
        int x = (int) cx, y = (int) cy;
        g.setColor(new Color(235, 185, 100)); g.fillOval(x - 13, y - 13, 26, 26);          // golden crepe
        g.setColor(new Color(200, 140, 60)); g.setStroke(new BasicStroke(2));
        g.drawOval(x - 13, y - 13, 26, 26);
        g.drawLine(x, y - 13, x, y + 13);                                                     // fold
        g.setColor(new Color(90, 50, 25));                                                    // chocolate drizzle
        g.drawArc(x - 9, y - 6, 8, 8, 0, 180); g.drawArc(x + 1, y - 2, 8, 8, 180, 180);
        g.setStroke(new BasicStroke(1));
    }

    void drawEnemy(Graphics2D g, Enemy en) {
        int x = (int) en.x, y = (int) en.y;
        g.setColor(new Color(60, 40, 25)); g.fillOval(x, y, 28, 28);       // burnt pancake
        g.setColor(Color.WHITE); g.fillOval(x + 6, y + 8, 7, 8); g.fillOval(x + 16, y + 8, 7, 8);
        g.setColor(Color.BLACK); g.fillOval(x + 8, y + 11, 3, 4); g.fillOval(x + 18, y + 11, 3, 4);
        g.drawLine(x + 5, y + 6, x + 12, y + 9); g.drawLine(x + 24, y + 6, x + 17, y + 9);
    }

    void drawPlayer(Graphics2D g) {
        int x = (int) px, y = (int) py;
        boolean moving = Math.abs(vx) > 0.5 && onGround;
        int step = moving ? (frame / 6) % 2 : 0;
        // legs (BLUE)
        g.setColor(BLUE);
        if (!onGround) { g.fillRect(x + 3, y + 22, 8, 10); g.fillRect(x + 13, y + 20, 8, 10); }
        else if (step == 0) { g.fillRect(x + 3, y + 22, 8, 10); g.fillRect(x + 13, y + 22, 8, 10); }
        else { g.fillRect(x + 5, y + 22, 8, 10); g.fillRect(x + 11, y + 22, 8, 10); }
        // shoes
        g.setColor(DARK_BROWN);
        g.fillRect(x + 1, y + 30, 11, 2); g.fillRect(x + 12, y + 30, 11, 2);
        // body (BROWN)
        g.setColor(BROWN); g.fillRect(x + 2, y + 12, 20, 12);
        g.setColor(DARK_BROWN); g.fillRect(x + 10, y + 12, 4, 12);
        // arms
        g.setColor(BROWN); g.fillRect(facingRight ? x + 19 : x - 1, y + 13, 6, 6);
        // head
        g.setColor(SKIN); g.fillRect(x + 4, y + 2, 16, 11);
        // cap (BROWN)
        g.setColor(BROWN); g.fillRect(x + 3, y, 18, 5);
        g.fillRect(facingRight ? x + 12 : x - 2, y + 3, 14, 3);
        // eye + moustache
        g.setColor(Color.BLACK);
        g.fillRect(facingRight ? x + 14 : x + 8, y + 6, 2, 3);
        g.setColor(DARK_BROWN);
        g.fillRect(facingRight ? x + 10 : x + 4, y + 10, 10, 2);
    }

    // ---------- input ----------
    @Override public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: left = true; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = true; break;
            case KeyEvent.VK_SPACE: case KeyEvent.VK_UP: case KeyEvent.VK_W: jumpHeld = true; break;
            case KeyEvent.VK_R: deaths = 0; buildLevel(); break;
        }
    }
    @Override public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: left = false; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = false; break;
            case KeyEvent.VK_SPACE: case KeyEvent.VK_UP: case KeyEvent.VK_W: jumpHeld = false; break;
        }
    }
    @Override public void keyTyped(KeyEvent e) {}
public class project {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Crepe Runner");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(new CrepeRunner());
            f.pack();
            f.setLocationRelativeTo(null);
            f.setResizable(false);
            f.setVisible(true);
        }
        });
    }
}

