import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;

 class Calculator extends JFrame {

    static final Color BG = new Color(30, 30, 46);
    static final Color NUM = new Color(49, 50, 68);
    static final Color FUNC = new Color(88, 91, 112);
    static final Color OPER = new Color(250, 179, 135);
    static final Color TXT = new Color(205, 214, 244);

    private final JTextField display = new JTextField("0");
    private final JLabel exprLabel = new JLabel(" ");
    private final DefaultListModel<String> historyModel = new DefaultListModel<>();

    private double acc = 0;
    private String op = null;
    private boolean fresh = true;

    // Custom button with a "press flash" animation (custom painting)
    static class AnimButton extends JButton {
        private final Color base;
        private float flash = 0f;
        private final Timer anim;

        AnimButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(new Font("Segoe UI", Font.BOLD, 22));
            setForeground(base == OPER ? BG : TXT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            anim = new Timer(16, e -> {
                flash -= 0.08f;
                if (flash <= 0) {
                    flash = 0;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });
            addActionListener(e -> {
                flash = 1f;
                anim.restart();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int r = (int) (base.getRed() + (255 - base.getRed()) * flash * 0.6f);
            int gr = (int) (base.getGreen() + (255 - base.getGreen()) * flash * 0.6f);
            int b = (int) (base.getBlue() + (255 - base.getBlue()) * flash * 0.6f);
            g2.setColor(new Color(r, gr, b));
            int inset = (int) (flash * 4);
            g2.fillRoundRect(inset, inset, getWidth() - 2 * inset, getHeight() - 2 * inset, 20, 20);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public Calculator() {
        super("Custom Calculator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Display area
        display.setEditable(false);
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setFont(new Font("Segoe UI", Font.BOLD, 40));
        display.setBackground(BG);
        display.setForeground(TXT);
        display.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));
        exprLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        exprLabel.setForeground(new Color(147, 153, 178));
        exprLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG);
        top.add(exprLabel, BorderLayout.NORTH);
        top.add(display, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // Buttons
        String[] labels = {
                "C", "±", "%", "÷",
                "7", "8", "9", "×",
                "4", "5", "6", "−",
                "1", "2", "3", "+",
                "0", ".", "⌫", "="
        };
        JPanel grid = new JPanel(new GridLayout(5, 4, 8, 8));
        grid.setBackground(BG);
        for (String l : labels) {
            Color c = "÷×−+=".contains(l) ? OPER : ("C±%⌫".contains(l) ? FUNC : NUM);
            AnimButton btn = new AnimButton(l, c);
            btn.addActionListener(e -> handle(l));
            grid.add(btn);
        }
        add(grid, BorderLayout.CENTER);

        // History panel
        JList<String> historyList = new JList<>(historyModel);
        historyList.setBackground(NUM);
        historyList.setForeground(TXT);
        historyList.setFont(new Font("Consolas", Font.PLAIN, 14));
        JScrollPane sp = new JScrollPane(historyList);
        sp.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(FUNC), "History", 0, 0,
                new Font("Segoe UI", Font.BOLD, 14), TXT));
        sp.setBackground(BG);
        sp.getViewport().setBackground(NUM);
        sp.setPreferredSize(new Dimension(220, 0));

        JButton clearHist = new JButton("Clear history");
        clearHist.addActionListener(e -> historyModel.clear());

        JPanel east = new JPanel(new BorderLayout(0, 6));
        east.setBackground(BG);
        east.add(sp, BorderLayout.CENTER);
        east.add(clearHist, BorderLayout.SOUTH);
        add(east, BorderLayout.EAST);

        setSize(560, 520);
        setLocationRelativeTo(null);
    }

    private void handle(String s) {
        String cur = display.getText();
        if (cur.equals("Error") && !s.equals("C")) return;

        switch (s) {
            case "C":
                acc = 0; op = null; fresh = true;
                display.setText("0");
                exprLabel.setText(" ");
                break;
            case "±":
                if (!cur.equals("0")) display.setText(cur.startsWith("-") ? cur.substring(1) : "-" + cur);
                break;
            case "%":
                display.setText(fmt(Double.parseDouble(cur) / 100));
                fresh = true;
                break;
            case "⌫":
                if (!fresh) {
                    cur = cur.length() > 1 ? cur.substring(0, cur.length() - 1) : "0";
                    if (cur.equals("-")) cur = "0";
                    display.setText(cur);
                }
                break;
            case ".":
                if (fresh) { display.setText("0."); fresh = false; }
                else if (!cur.contains(".")) display.setText(cur + ".");
                break;
            case "+": case "−": case "×": case "÷":
                if (op != null && !fresh) {
                    acc = compute(acc, op, Double.parseDouble(cur));
                    display.setText(fmt(acc));
                } else {
                    acc = Double.parseDouble(cur);
                }
                op = s;
                fresh = true;
                exprLabel.setText(fmt(acc) + " " + op);
                break;
            case "=":
                if (op != null) {
                    double b = Double.parseDouble(cur);
                    double res = compute(acc, op, b);
                    String entry = fmt(acc) + " " + op + " " + fmt(b) + " = " + (Double.isNaN(res) ? "Error" : fmt(res));
                    historyModel.add(0, entry);
                    exprLabel.setText(fmt(acc) + " " + op + " " + fmt(b) + " =");
                    display.setText(Double.isNaN(res) ? "Error" : fmt(res));
                    op = null;
                    fresh = true;
                }
                break;
            default: // digits
                if (fresh || cur.equals("0")) display.setText(s);
                else display.setText(cur + s);
                fresh = false;
        }
    }

    private double compute(double a, String op, double b) {
        switch (op) {
            case "+": return a + b;
            case "−": return a - b;
            case "×": return a * b;
            case "÷": return b == 0 ? Double.NaN : a / b;
        }
        return b;
    }

    private String fmt(double d) {
        if (Double.isNaN(d)) return "Error";
        if (d == (long) d) return String.valueOf((long) d);
        String s = String.format("%.10f", d);
        s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
public class cal{
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Calculator().setVisible(true));
    }
}}
