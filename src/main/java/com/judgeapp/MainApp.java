package com.judgeapp;

import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.*;

import com.judgeapp.ai.GeminiAPI;
import com.judgeapp.db.*;
import com.judgeapp.judge.Judge;
import com.judgeapp.ocr.OCRManager;
import com.google.gson.*;

// PDF support
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

public class MainApp extends JFrame {

    // Theme
    static final Color BG = new Color(246, 247, 251);
    static final Color PANEL = Color.WHITE;
    static final Color CARD = new Color(250, 251, 253);
    static final Color BORDER = new Color(218, 225, 234);
    static final Color ACCENT = new Color(37, 99, 235);
    static final Color GREEN = new Color(13, 148, 136);
    static final Color RED = new Color(190, 18, 60);
    static final Color YELLOW = new Color(180, 83, 9);
    static final Color TEXT = new Color(17, 24, 39);
    static final Color MUTED = new Color(100, 116, 139);
    static final Font MONO = new Font("Consolas", Font.PLAIN, 14);
    static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 15);
    static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font PAGE_FONT = new Font("Segoe UI", Font.BOLD, 22);

    private JTable problemTable;
    private DefaultTableModel problemModel;
    private TableRowSorter<DefaultTableModel> problemSorter;
    private JTextField problemSearchField;
    private JComboBox<String> difficultyFilter;
    private JComboBox<String> statusFilter;
    private JLabel statTotalProblems;
    private JLabel statTotalTestcases;
    private JLabel statHardProblems;
    private JLabel statSystemStatus;
    private JLabel headerTitleLabel;
    private JLabel headerSubtitleLabel;
    private CardLayout contentLayout;
    private JPanel contentCards;
    private final List<JButton> navButtons = new ArrayList<>();
    private final List<JButton> sectionTabButtons = new ArrayList<>();
    private JComboBox<String> problemPageSizeCombo;
    private JPanel problemPagesPanel;
    private RowFilter<DefaultTableModel, Integer> problemBaseFilter;
    private int problemCurrentPage = 1;
    private int problemPageSize = 10;

    public MainApp() {
        setTitle("Judge App - Online Judge System");
        setSize(1536, 820);
        setMinimumSize(new Dimension(1280, 720));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);

        contentLayout = new CardLayout();
        contentCards = new JPanel(contentLayout);
        contentCards.setBackground(BG);
        contentCards.add(buildProblemListPanel(), "problems");
        contentCards.add(buildAddProblemPanel(), "add");
        contentCards.add(buildStressPanel(), "stress");

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(BG);
        workspace.add(buildTopBar(), BorderLayout.NORTH);
        workspace.add(contentCards, BorderLayout.CENTER);

        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(workspace, BorderLayout.CENTER);

        setContentPane(root);
        setLocationRelativeTo(null);
        setVisible(true);
        showPage("add", "Thêm đề bài mới", "Nhập nội dung, ảnh đề, và testcase tùy chọn");
        refreshProblemTable();
    }

    // ============================================================
    // HELPERS UI
    // ============================================================
    private static class SurfacePanel extends JPanel {
        private final Color fill;
        private final Color stroke;
        private final int radius;

        SurfacePanel(LayoutManager layout, Color fill, Color stroke, int radius) {
            super(layout);
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(stroke);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private enum IconType {
        MENU, LIST, PLUS_CIRCLE, BARS, DOC, CODE, STAR, SHIELD, EYE, EDIT, TRASH, FOLDER,
        REFRESH, INFO, FLASK, IMAGE, SPARKLE, SAVE
    }

    private static class LineIcon implements Icon {
        private final IconType type;
        private final int size;
        private final Color color;

        LineIcon(IconType type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, size / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (type) {
                case MENU -> {
                    line(g2, 6, 8, 18, 8);
                    line(g2, 6, 12, 18, 12);
                    line(g2, 6, 16, 18, 16);
                }
                case LIST -> {
                    g2.drawRoundRect(s(5), s(4), s(14), s(16), s(2), s(2));
                    line(g2, 9, 8, 16, 8);
                    line(g2, 9, 12, 16, 12);
                    line(g2, 9, 16, 14, 16);
                    line(g2, 7, 8, 7, 8);
                    line(g2, 7, 12, 7, 12);
                    line(g2, 7, 16, 7, 16);
                }
                case PLUS_CIRCLE -> {
                    g2.drawOval(s(4), s(4), s(16), s(16));
                    line(g2, 12, 8, 12, 16);
                    line(g2, 8, 12, 16, 12);
                }
                case BARS -> {
                    line(g2, 6, 18, 6, 12);
                    line(g2, 12, 18, 12, 7);
                    line(g2, 18, 18, 18, 10);
                    line(g2, 4, 19, 20, 19);
                }
                case DOC -> {
                    g2.drawRoundRect(s(6), s(4), s(12), s(16), s(2), s(2));
                    line(g2, 9, 9, 15, 9);
                    line(g2, 9, 13, 15, 13);
                    line(g2, 9, 17, 13, 17);
                }
                case CODE -> {
                    line(g2, 9, 7, 4, 12);
                    line(g2, 4, 12, 9, 17);
                    line(g2, 15, 7, 20, 12);
                    line(g2, 20, 12, 15, 17);
                    line(g2, 13, 18, 16, 6);
                }
                case STAR -> drawStar(g2);
                case SHIELD -> {
                    Polygon p = new Polygon();
                    p.addPoint(s(12), s(4));
                    p.addPoint(s(19), s(7));
                    p.addPoint(s(18), s(15));
                    p.addPoint(s(12), s(20));
                    p.addPoint(s(6), s(15));
                    p.addPoint(s(5), s(7));
                    g2.drawPolygon(p);
                    line(g2, 9, 12, 11, 14);
                    line(g2, 11, 14, 15, 10);
                }
                case EYE -> {
                    g2.drawOval(s(5), s(8), s(14), s(8));
                    g2.fillOval(s(10), s(10), s(4), s(4));
                }
                case EDIT -> {
                    line(g2, 7, 17, 17, 7);
                    line(g2, 15, 5, 19, 9);
                    line(g2, 5, 19, 9, 18);
                }
                case TRASH -> {
                    line(g2, 8, 7, 16, 7);
                    line(g2, 10, 5, 14, 5);
                    g2.drawRoundRect(s(8), s(9), s(8), s(10), s(2), s(2));
                    line(g2, 11, 11, 11, 17);
                    line(g2, 14, 11, 14, 17);
                }
                case FOLDER -> {
                    Polygon p = new Polygon();
                    p.addPoint(s(4), s(8));
                    p.addPoint(s(10), s(8));
                    p.addPoint(s(12), s(10));
                    p.addPoint(s(20), s(10));
                    p.addPoint(s(20), s(18));
                    p.addPoint(s(4), s(18));
                    g2.drawPolygon(p);
                }
                case REFRESH -> {
                    g2.drawArc(s(5), s(5), s(14), s(14), 35, 280);
                    line(g2, 18, 6, 18, 11);
                    line(g2, 18, 6, 14, 6);
                }
                case INFO -> {
                    g2.drawOval(s(5), s(5), s(14), s(14));
                    line(g2, 12, 11, 12, 16);
                    g2.fillOval(s(11), s(8), s(2), s(2));
                }
                case FLASK -> {
                    line(g2, 10, 5, 14, 5);
                    line(g2, 12, 5, 12, 10);
                    line(g2, 8, 19, 16, 19);
                    line(g2, 12, 10, 7, 19);
                    line(g2, 12, 10, 17, 19);
                    line(g2, 9, 15, 15, 15);
                }
                case IMAGE -> {
                    g2.drawRoundRect(s(5), s(6), s(14), s(12), s(2), s(2));
                    g2.fillOval(s(8), s(9), s(2), s(2));
                    line(g2, 7, 17, 11, 13);
                    line(g2, 11, 13, 14, 16);
                    line(g2, 14, 16, 17, 12);
                }
                case SPARKLE -> {
                    line(g2, 12, 5, 12, 11);
                    line(g2, 12, 13, 12, 19);
                    line(g2, 5, 12, 11, 12);
                    line(g2, 13, 12, 19, 12);
                    line(g2, 17, 5, 17, 8);
                    line(g2, 15.5, 6.5, 18.5, 6.5);
                }
                case SAVE -> {
                    g2.drawRoundRect(s(6), s(5), s(12), s(14), s(2), s(2));
                    line(g2, 9, 5, 15, 5);
                    line(g2, 9, 15, 15, 15);
                    g2.drawRoundRect(s(9), s(12), s(6), s(5), s(1), s(1));
                }
            }
            g2.dispose();
        }

        private int s(double value) {
            return (int) Math.round(value * size / 24.0);
        }

        private void line(Graphics2D g2, double x1, double y1, double x2, double y2) {
            g2.drawLine(s(x1), s(y1), s(x2), s(y2));
        }

        private void drawStar(Graphics2D g2) {
            Polygon p = new Polygon();
            double cx = size / 2.0;
            double cy = size / 2.0;
            double outer = size * 0.36;
            double inner = size * 0.16;
            for (int i = 0; i < 10; i++) {
                double angle = -Math.PI / 2 + i * Math.PI / 5;
                double radius = i % 2 == 0 ? outer : inner;
                p.addPoint((int) Math.round(cx + Math.cos(angle) * radius),
                    (int) Math.round(cy + Math.sin(angle) * radius));
            }
            g2.drawPolygon(p);
        }
    }

    private static class SidebarPanel extends JPanel {
        SidebarPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint paint = new GradientPaint(0, 0, new Color(36, 53, 202),
                getWidth(), getHeight(), new Color(20, 24, 128));
            g2.setPaint(paint);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fillOval(-70, -70, 180, 180);
            g2.fillOval(getWidth() - 78, getHeight() - 170, 180, 180);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class ProblemTitle {
        final String title;
        final String subtitle;

        ProblemTitle(String title, String subtitle) {
            this.title = title == null ? "" : title;
            this.subtitle = subtitle == null ? "" : subtitle;
        }

        @Override
        public String toString() {
            return title + " " + subtitle;
        }
    }

    private static class TitleRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
            ProblemTitle cell = value instanceof ProblemTitle pt ? pt : new ProblemTitle(String.valueOf(value), "");
            label.setText("<html><b>" + html(cell.title) + "</b><br><span style='color:#64748b;font-size:10px;'>"
                + html(cell.subtitle) + "</span></html>");
            label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return label;
        }
    }

    private static class PillRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString();
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setOpaque(true);
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());

            JPanel pill = new SurfacePanel(new BorderLayout(), pillBackground(text), pillBackground(text), 16);
            pill.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            JLabel label = new JLabel(text, SwingConstants.CENTER);
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            label.setForeground(pillForeground(text));
            pill.add(label, BorderLayout.CENTER);
            panel.add(pill);
            return panel;
        }

        private static Color pillForeground(String text) {
            if (text.contains("Khó")) return new Color(225, 29, 72);
            if (text.contains("Trung")) return new Color(217, 119, 6);
            if (text.contains("Hoạt")) return new Color(22, 163, 74);
            return new Color(22, 163, 74);
        }

        private static Color pillBackground(String text) {
            if (text.contains("Khó")) return new Color(255, 228, 230);
            if (text.contains("Trung")) return new Color(255, 247, 237);
            if (text.contains("Hoạt")) return new Color(220, 252, 231);
            return new Color(220, 252, 231);
        }
    }

    private static class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            panel.setOpaque(true);
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            panel.add(actionChip(IconType.EYE, new Color(37, 99, 235), new Color(239, 246, 255)));
            panel.add(actionChip(IconType.EDIT, new Color(234, 88, 12), new Color(255, 247, 237)));
            panel.add(actionChip(IconType.TRASH, new Color(225, 29, 72), new Color(255, 241, 242)));
            return panel;
        }

        private Component actionChip(IconType iconType, Color fg, Color bg) {
            JPanel chip = new SurfacePanel(new BorderLayout(), bg, new Color(226, 232, 240), 8);
            chip.setPreferredSize(new Dimension(36, 36));
            JLabel label = new JLabel(new LineIcon(iconType, 17, fg));
            chip.add(label, BorderLayout.CENTER);
            return chip;
        }
    }

    private static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1, 1);
        }
    }

    private Color mix(Color a, Color b, double ratio) {
        double keep = 1.0 - ratio;
        return new Color(
            (int) Math.round(a.getRed() * keep + b.getRed() * ratio),
            (int) Math.round(a.getGreen() * keep + b.getGreen() * ratio),
            (int) Math.round(a.getBlue() * keep + b.getBlue() * ratio)
        );
    }

    private static String html(String text) {
        if (text == null) return "";
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    private JPanel buildAppShellHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setPreferredSize(new Dimension(0, 92));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(18, 24, 18, 24)
        ));

        JPanel brand = new JPanel(new BorderLayout(16, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel("</>", SwingConstants.CENTER);
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Consolas", Font.BOLD, 24));
        logo.setPreferredSize(new Dimension(48, 48));
        logo.setOpaque(true);
        logo.setBackground(new Color(99, 70, 230));
        logo.setBorder(new RoundedBorder(new Color(99, 70, 230), 12));

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        JLabel name = new JLabel("Judge App");
        name.setForeground(TEXT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel subtitle = new JLabel("Online Judge System");
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        text.add(name);
        text.add(subtitle);
        brand.add(logo, BorderLayout.WEST);
        brand.add(text, BorderLayout.CENTER);

        header.add(brand, BorderLayout.WEST);
        return header;
    }

    private JPanel buildContentShell() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(BG);
        shell.add(buildSectionTabs(), BorderLayout.NORTH);
        shell.add(contentCards, BorderLayout.CENTER);
        return shell;
    }

    private JPanel buildSectionTabs() {
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabs.setBackground(PANEL);
        tabs.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(0, 52, 0, 0)
        ));
        tabs.setPreferredSize(new Dimension(0, 64));
        tabs.add(makeSectionTab("Danh sách đề", "problems", "Danh sách đề thi",
            "Quản lý và theo dõi các đề bài trong hệ thống"));
        tabs.add(sectionDivider());
        tabs.add(makeSectionTab("Thêm đề", "add", "Thêm đề bài mới",
            "Nhập nội dung, ảnh đề, và testcase tùy chọn"));
        tabs.add(sectionDivider());
        tabs.add(makeSectionTab("Độ mạnh test case", "stress", "Kiểm tra test case",
            "Kiểm tra độ mạnh của testcase"));
        return tabs;
    }

    private JButton makeSectionTab(String text, String page, String title, String subtitle) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setPreferredSize(new Dimension(text.length() > 12 ? 156 : 126, 64));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBackground(PANEL);
        btn.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, PANEL));
        btn.putClientProperty("page", page);
        btn.addActionListener(e -> showPage(page, title, subtitle, false));
        sectionTabButtons.add(btn);
        return btn;
    }

    private Component sectionDivider() {
        JSeparator separator = new JSeparator(SwingConstants.VERTICAL);
        separator.setForeground(BORDER);
        separator.setPreferredSize(new Dimension(1, 22));
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.setPreferredSize(new Dimension(18, 64));
        wrap.add(separator);
        return wrap;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new SidebarPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(34, 20, 22, 20));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JPanel brand = new JPanel(new BorderLayout(0, 16));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logo = new JLabel("</>", SwingConstants.CENTER);
        logo.setForeground(new Color(42, 82, 255));
        logo.setFont(new Font("Consolas", Font.BOLD, 24));
        logo.setPreferredSize(new Dimension(54, 54));
        logo.setOpaque(true);
        logo.setBackground(Color.WHITE);
        logo.setBorder(new RoundedBorder(new Color(111, 141, 255), 12));

        JLabel title = new JLabel("Judge App");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Online Judge System");
        subtitle.setForeground(new Color(224, 231, 255));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(title);
        text.add(subtitle);

        JPanel logoWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        logoWrap.setOpaque(false);
        logoWrap.add(logo);
        brand.add(logoWrap, BorderLayout.NORTH);
        brand.add(text, BorderLayout.CENTER);
        top.add(brand);
        top.add(Box.createVerticalStrut(18));
        JSeparator brandLine = new JSeparator();
        brandLine.setForeground(new Color(255, 255, 255, 28));
        brandLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        top.add(brandLine);
        top.add(Box.createVerticalStrut(14));

        JPanel nav = new JPanel();
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setOpaque(false);
        nav.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.add(makeNavButton(IconType.LIST, "Danh sách đề", "problems", "Danh sách đề thi",
            "Quản lý và theo dõi các đề bài trong hệ thống"));
        nav.add(Box.createVerticalStrut(8));
        nav.add(makeNavButton(IconType.PLUS_CIRCLE, "Thêm đề mới", "add", "Thêm đề bài mới",
            "Nhập nội dung, ảnh đề, và testcase tùy chọn"));
        nav.add(Box.createVerticalStrut(8));
        nav.add(makeNavButton(IconType.BARS, "Độ mạnh test case", "stress", "Kiểm tra test case",
            "Kiểm tra độ mạnh của testcase bằng code AC, WA và TLE"));
        top.add(nav);

        sidebar.add(top, BorderLayout.NORTH);
        JPanel versionCard = new SurfacePanel(new BorderLayout(10, 0),
            new Color(255, 255, 255, 28), new Color(255, 255, 255, 35), 8);
        versionCard.setBorder(BorderFactory.createEmptyBorder(13, 16, 13, 16));
        JLabel version = new JLabel("Phiên bản: 1.0.0");
        version.setIcon(new LineIcon(IconType.DOC, 18, Color.WHITE));
        version.setIconTextGap(10);
        version.setForeground(Color.WHITE);
        version.setFont(new Font("Segoe UI", Font.BOLD, 13));
        versionCard.add(version, BorderLayout.CENTER);
        sidebar.add(versionCard, BorderLayout.SOUTH);
        return sidebar;
    }

    private Component separator() {
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(255, 255, 255, 38));
        sep.setPreferredSize(new Dimension(1, 1));
        return sep;
    }

    private JButton makeNavButton(IconType icon, String text, String page, String title, String subtitle) {
        JButton btn = new JButton(text, new LineIcon(icon, 20, Color.WHITE));
        btn.setUI(new BasicButtonUI());
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setIconTextGap(13);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        btn.setForeground(Color.WHITE);
        btn.setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
        btn.setPreferredSize(new Dimension(200, 48));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty("page", page);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.addActionListener(e -> showPage(page, title, subtitle));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!Boolean.TRUE.equals(btn.getClientProperty("active"))) {
                    btn.setOpaque(true);
                    btn.setContentAreaFilled(true);
                    btn.setBackground(new Color(255, 255, 255, 24));
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!Boolean.TRUE.equals(btn.getClientProperty("active"))) {
                    btn.setOpaque(false);
                    btn.setContentAreaFilled(false);
                }
            }
        });
        navButtons.add(btn);
        return btn;
    }

    private void showPage(String page, String title, String subtitle) {
        showPage(page, title, subtitle, true);
    }

    private void showPage(String page, String title, String subtitle, boolean updateSidebar) {
        if (contentLayout != null && contentCards != null) {
            contentLayout.show(contentCards, page);
        }
        if (headerTitleLabel != null) headerTitleLabel.setText(title);
        if (headerSubtitleLabel != null) headerSubtitleLabel.setText(subtitle);

        if (updateSidebar) {
            for (JButton btn : navButtons) {
                boolean active = page.equals(btn.getClientProperty("page"));
                btn.putClientProperty("active", active);
                btn.setOpaque(active);
                btn.setContentAreaFilled(active);
                btn.setBackground(active ? new Color(74, 108, 255) : new Color(255, 255, 255, 0));
                btn.setForeground(active ? Color.WHITE : new Color(238, 242, 255));
                btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 15));
            }
        }
        for (JButton btn : sectionTabButtons) {
            boolean active = page.equals(btn.getClientProperty("page"));
            btn.setForeground(active ? new Color(93, 63, 230) : TEXT);
            btn.setBackground(PANEL);
            btn.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0,
                active ? new Color(93, 63, 230) : PANEL));
        }
        if ("problems".equals(page) && problemModel != null) {
            refreshProblemTable();
        }
    }

    private JPanel buildTopBar() {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(PANEL);
        header.setPreferredSize(new Dimension(0, 108));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(22, 24, 22, 28)
        ));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 3));
        titles.setOpaque(false);
        headerTitleLabel = new JLabel("Danh sách đề thi");
        headerTitleLabel.setForeground(TEXT);
        headerTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        headerSubtitleLabel = new JLabel("Quản lý và theo dõi các đề bài trong hệ thống");
        headerSubtitleLabel.setForeground(new Color(100, 116, 139));
        headerSubtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        titles.add(headerTitleLabel);
        titles.add(headerSubtitleLabel);

        JPanel left = new JPanel(new BorderLayout(18, 0));
        left.setOpaque(false);
        left.add(makeTopIconButton(IconType.MENU), BorderLayout.WEST);
        left.add(titles, BorderLayout.CENTER);

        header.add(left, BorderLayout.CENTER);
        return header;
    }

    private JButton makeTopIconButton(IconType type) {
        JButton btn = new JButton(new LineIcon(type, 24, new Color(30, 41, 59)));
        btn.setUI(new BasicButtonUI());
        btn.setPreferredSize(new Dimension(46, 46));
        btn.setBackground(Color.WHITE);
        btn.setBorder(new RoundedBorder(new Color(226, 232, 240), 8));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton makeTopIconButton(String text) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setPreferredSize(new Dimension(38, 38));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 17));
        btn.setForeground(new Color(30, 41, 59));
        btn.setBackground(Color.WHITE);
        btn.setBorder(new RoundedBorder(new Color(226, 232, 240), 18));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JPanel statusBox(String icon, String title, String subtitle, Color accent) {
        JPanel box = new SurfacePanel(new BorderLayout(9, 0), Color.WHITE, new Color(226, 232, 240), 14);
        box.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        JLabel iconLabel = new JLabel(icon, SwingConstants.CENTER);
        iconLabel.setForeground(accent);
        iconLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 0));
        text.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setForeground(TEXT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JLabel sub = new JLabel(subtitle);
        sub.setForeground(MUTED);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        text.add(name);
        text.add(sub);
        box.add(iconLabel, BorderLayout.WEST);
        box.add(text, BorderLayout.CENTER);
        return box;
    }

    private JPanel avatarBox() {
        JPanel box = new JPanel(new BorderLayout(9, 0));
        box.setOpaque(false);
        JLabel avatar = new JLabel("A", SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(34, 34));
        avatar.setOpaque(true);
        avatar.setBackground(new Color(219, 234, 254));
        avatar.setForeground(new Color(30, 64, 175));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        avatar.setBorder(new RoundedBorder(new Color(191, 219, 254), 17));
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 0));
        text.setOpaque(false);
        JLabel name = new JLabel("Admin");
        name.setForeground(TEXT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel online = new JLabel("Online");
        online.setForeground(MUTED);
        online.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        text.add(name);
        text.add(online);
        box.add(avatar, BorderLayout.WEST);
        box.add(text, BorderLayout.CENTER);
        return box;
    }

    private JPanel buildPlaceholderPanel(String title, String subtitle) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JPanel empty = new SurfacePanel(new BorderLayout(0, 8), PANEL, BORDER, 14);
        empty.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setForeground(TEXT);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel subtitleLabel = new JLabel(subtitle, SwingConstants.CENTER);
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setFont(BODY_FONT);
        empty.add(titleLabel, BorderLayout.NORTH);
        empty.add(subtitleLabel, BorderLayout.CENTER);
        panel.add(empty);
        return panel;
    }

    private JPanel buildAppHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(10, 22, 10, 22)
        ));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel name = new JLabel("Judge App");
        name.setForeground(TEXT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel subtitle = new JLabel("Online Judge System");
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        titles.add(name);
        titles.add(subtitle);

        header.add(titles, BorderLayout.WEST);
        return header;
    }

    private JPanel pageHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout(0, 3));
        header.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(TEXT);
        titleLabel.setFont(PAGE_FONT);
        header.add(titleLabel, BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setForeground(MUTED);
            subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            header.add(subtitleLabel, BorderLayout.SOUTH);
        }
        return header;
    }

    private JPanel fieldBlock(String label, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(makeLabel(label), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JButton makeBtn(String text, Color bg) {
        return makeBtn(text, bg, null);
    }

    private JButton makeBtn(String text, Color bg, IconType iconType) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setBackground(bg);
        double luma = (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) / 255.0;
        Color fg = luma > 0.62 ? new Color(15, 23, 42) : Color.WHITE;
        btn.setForeground(fg);
        if (iconType != null) {
            btn.setIcon(new LineIcon(iconType, 16, fg));
            btn.setIconTextGap(8);
        }
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(mix(bg, Color.BLACK, 0.18), 8),
            BorderFactory.createEmptyBorder(9, 16, 9, 16)
        ));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(mix(bg, Color.BLACK, 0.07));
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
            public void mousePressed(MouseEvent e) {
                btn.setBackground(mix(bg, Color.BLACK, 0.14));
            }
            public void mouseReleased(MouseEvent e) {
                btn.setBackground(btn.contains(e.getPoint()) ? mix(bg, Color.BLACK, 0.07) : bg);
            }
        });
        return btn;
    }

    private JTextArea makeCodeArea() {
        JTextArea ta = new JTextArea();
        ta.setFont(MONO);
        ta.setBackground(new Color(15, 23, 42));
        ta.setForeground(new Color(226, 232, 240));
        ta.setCaretColor(Color.WHITE);
        ta.setSelectionColor(new Color(37, 99, 235));
        ta.setSelectedTextColor(Color.WHITE);
        ta.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));
        return ta;
    }

    private JTextArea makeTextArea() {
        JTextArea ta = new JTextArea();
        ta.setFont(BODY_FONT);
        ta.setBackground(Color.WHITE);
        ta.setForeground(TEXT);
        ta.setCaretColor(TEXT);
        ta.setSelectionColor(new Color(219, 234, 254));
        ta.setSelectedTextColor(TEXT);
        ta.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        return ta;
    }

    private JTextField makeField(String placeholder) {
        JTextField tf = new JTextField();
        tf.setFont(BODY_FONT);
        tf.setBackground(Color.WHITE);
        tf.setForeground(MUTED);
        tf.setCaretColor(TEXT);
        tf.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(BORDER, 8),
            BorderFactory.createEmptyBorder(7, 11, 7, 11)
        ));
        // Placeholder behavior
        tf.setText(placeholder);
        tf.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) {
                if (tf.getText().equals(placeholder)) {
                    tf.setText("");
                    tf.setForeground(TEXT);
                }
            }
            public void focusLost(java.awt.event.FocusEvent e) {
                if (tf.getText().isEmpty()) {
                    tf.setText(placeholder);
                    tf.setForeground(MUTED);
                }
            }
        });
        return tf;
    }

    private JLabel makeLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(TEXT);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return lbl;
    }

    private JScrollPane darkScroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.getViewport().setBackground(c.getBackground());
        sp.setBorder(new RoundedBorder(BORDER, 8));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel card(String title, Component content) {
        JPanel p = new SurfacePanel(new BorderLayout(0, 10), PANEL, BORDER, 8);
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        if (title != null) {
            JLabel lbl = new JLabel(title);
            lbl.setForeground(TEXT);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            p.add(lbl, BorderLayout.NORTH);
        }
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    private JLabel titleWithIcon(IconType icon, String text, Color color) {
        JLabel label = makeLabel(text);
        label.setIcon(new LineIcon(icon, 18, color));
        label.setIconTextGap(8);
        label.setForeground(color);
        return label;
    }

    private JPanel emptyStatePanel(IconType icon, String title, String subtitle) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(PANEL);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.insets = new Insets(0, 0, 12, 0);
        JPanel iconBubble = new SurfacePanel(new BorderLayout(),
            new Color(237, 233, 254), new Color(221, 214, 254), 28);
        iconBubble.setPreferredSize(new Dimension(58, 58));
        iconBubble.add(new JLabel(new LineIcon(icon, 30, new Color(109, 40, 217)), SwingConstants.CENTER),
            BorderLayout.CENTER);
        panel.add(iconBubble, g);

        g.gridy = 1;
        g.insets = new Insets(0, 0, 6, 0);
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setForeground(TEXT);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        panel.add(titleLabel, g);

        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        JLabel subtitleLabel = new JLabel(subtitle, SwingConstants.CENTER);
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setFont(BODY_FONT);
        panel.add(subtitleLabel, g);
        return panel;
    }

    private void styleTabs(JTabbedPane tabs) {
        tabs.setBackground(BG);
        tabs.setForeground(TEXT);
        tabs.setFont(TITLE_FONT);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 14, 10, 14));
        tabs.setOpaque(true);
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(7, 14, 7, 14);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                contentBorderInsets = new Insets(12, 0, 0, 0);
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isSelected ? new Color(219, 234, 254) : PANEL);
                g2.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 8, 8);
                if (!isSelected) {
                    g2.setColor(BORDER);
                    g2.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 8, 8);
                }
                g2.dispose();
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
            }

            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                    int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            }
        });
    }

    private void styleCombo(JComboBox<String> cb) {
        cb.setBackground(Color.WHITE);
        cb.setForeground(TEXT);
        cb.setFont(BODY_FONT);
        cb.setBorder(new RoundedBorder(BORDER, 8));
    }

    private void styleTable(JTable table) {
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setFont(BODY_FONT);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(232, 237, 245));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(37, 99, 235));
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setBackground(new Color(241, 245, 249));
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? PANEL : CARD);
                    c.setForeground(TEXT);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return c;
            }
        });
    }

    // ============================================================
    // TAB 1: DANH SÁCH ĐỀ
    // ============================================================
    private JPanel buildProblemListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 24, 14, 24));

        panel.add(buildStatsRow(), BorderLayout.NORTH);

        JPanel listArea = new JPanel(new BorderLayout(0, 12));
        listArea.setOpaque(false);
        listArea.add(buildProblemTableCard(), BorderLayout.CENTER);
        listArea.add(buildProblemFooterCard(), BorderLayout.SOUTH);
        panel.add(listArea, BorderLayout.CENTER);

        JLabel footer = new JLabel("© 2024 Judge App - Online Judge System. All rights reserved.", SwingConstants.CENTER);
        footer.setForeground(new Color(148, 163, 184));
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStatsRow() {
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        statTotalProblems = new JLabel("0");
        statTotalTestcases = new JLabel("0");
        statHardProblems = new JLabel("0");
        statSystemStatus = new JLabel("Hoạt động");
        stats.add(statCard(IconType.DOC, "Tổng số đề", statTotalProblems, "Đề bài trong hệ thống", ACCENT));
        stats.add(statCard(IconType.CODE, "Tổng số testcase", statTotalTestcases, "Testcase đã tạo", GREEN));
        stats.add(statCard(IconType.STAR, "Đề khó", statHardProblems, "Độ khó cao", new Color(245, 158, 11)));
        stats.add(statCard(IconType.SHIELD, "Trạng thái hệ thống", statSystemStatus, "Hệ thống ổn định", new Color(124, 58, 237)));
        return stats;
    }

    private JPanel statCard(IconType icon, String title, JLabel valueLabel, String subtitle, Color accent) {
        JPanel card = new SurfacePanel(new BorderLayout(16, 0), PANEL, new Color(226, 232, 240), 14);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        card.setPreferredSize(new Dimension(250, 108));

        JPanel iconBubble = new SurfacePanel(new BorderLayout(),
            mix(accent, Color.WHITE, 0.82), mix(accent, Color.WHITE, 0.68), 18);
        iconBubble.setPreferredSize(new Dimension(58, 58));

        JLabel iconLabel = new JLabel(new LineIcon(icon, 30, accent), SwingConstants.CENTER);
        iconBubble.add(iconLabel, BorderLayout.CENTER);

        JPanel text = new JPanel(new GridLayout(3, 1, 0, 2));
        text.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(new Color(100, 116, 139));
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        valueLabel.setForeground("Hoạt động".equals(valueLabel.getText()) ? new Color(22, 163, 74) : TEXT);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        text.add(titleLabel);
        text.add(valueLabel);
        text.add(subtitleLabel);

        card.add(iconBubble, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildProblemTableCard() {
        JPanel card = new SurfacePanel(new BorderLayout(0, 16), PANEL, new Color(226, 232, 240), 12);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel filters = new JPanel(new BorderLayout(14, 0));
        filters.setOpaque(false);
        problemSearchField = makeField("Tìm kiếm đề bài...");
        problemSearchField.setPreferredSize(new Dimension(330, 40));
        problemSearchField.getDocument().addDocumentListener(filterListener());
        filters.add(problemSearchField, BorderLayout.WEST);

        JPanel filterCenter = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        filterCenter.setOpaque(false);
        difficultyFilter = new JComboBox<>(new String[]{"Tất cả", "Dễ", "Trung bình", "Khó"});
        statusFilter = new JComboBox<>(new String[]{"Tất cả", "Hoạt động"});
        styleCombo(difficultyFilter);
        styleCombo(statusFilter);
        difficultyFilter.setPreferredSize(new Dimension(190, 40));
        statusFilter.setPreferredSize(new Dimension(190, 40));
        difficultyFilter.addActionListener(e -> applyProblemFilters());
        statusFilter.addActionListener(e -> applyProblemFilters());
        filterCenter.add(labeledCombo("Độ khó:", difficultyFilter));
        filterCenter.add(labeledCombo("Trạng thái:", statusFilter));
        filters.add(filterCenter, BorderLayout.CENTER);

        JButton btnRefresh = makeBtn("Làm mới", new Color(37, 99, 235), IconType.REFRESH);
        btnRefresh.setPreferredSize(new Dimension(118, 40));
        btnRefresh.addActionListener(e -> refreshProblemTable());
        filters.add(btnRefresh, BorderLayout.EAST);

        String[] cols = {"ID", "Tên đề bài", "Độ khó", "Time Limit", "Memory Limit", "Số testcase", "Trạng thái", "Thao tác"};
        problemModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        problemTable = new JTable(problemModel);
        styleTable(problemTable);
        problemTable.setRowHeight(58);
        problemTable.setFillsViewportHeight(false);
        problemTable.setAutoCreateRowSorter(false);
        problemSorter = new TableRowSorter<>(problemModel);
        problemTable.setRowSorter(problemSorter);
        TableColumnModel columns = problemTable.getColumnModel();
        columns.getColumn(0).setMaxWidth(56);
        columns.getColumn(1).setPreferredWidth(380);
        columns.getColumn(2).setPreferredWidth(122);
        columns.getColumn(2).setMaxWidth(140);
        columns.getColumn(3).setPreferredWidth(110);
        columns.getColumn(3).setMaxWidth(125);
        columns.getColumn(4).setPreferredWidth(135);
        columns.getColumn(4).setMaxWidth(150);
        columns.getColumn(5).setPreferredWidth(120);
        columns.getColumn(5).setMaxWidth(130);
        TableColumn statusColumn = columns.getColumn(6);
        problemTable.removeColumn(statusColumn);
        columns = problemTable.getColumnModel();
        columns.getColumn(6).setPreferredWidth(150);
        columns.getColumn(6).setMaxWidth(170);
        columns.getColumn(1).setCellRenderer(new TitleRenderer());
        columns.getColumn(2).setCellRenderer(new PillRenderer());
        columns.getColumn(6).setCellRenderer(new ActionRenderer());
        problemTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = problemTable.rowAtPoint(e.getPoint());
                int col = problemTable.columnAtPoint(e.getPoint());
                if (row < 0) return;
                problemTable.setRowSelectionInterval(row, row);
                int modelCol = problemTable.convertColumnIndexToModel(col);
                if (e.getClickCount() == 2 && modelCol != 7) {
                    viewSelectedProblem();
                } else if (modelCol == 7) {
                    showProblemActionMenu(e, row);
                }
            }
        });

        JScrollPane tableScroll = darkScroll(problemTable);
        tableScroll.setBorder(new RoundedBorder(new Color(226, 232, 240), 10));

        card.add(filters, BorderLayout.NORTH);
        card.add(tableScroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildProblemFooterCard() {
        JPanel card = new SurfacePanel(new BorderLayout(), PANEL, new Color(226, 232, 240), 12);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        card.add(buildProblemFooter(), BorderLayout.CENTER);
        return card;
    }

    private JPanel labeledCombo(String label, JComboBox<String> combo) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setForeground(TEXT);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panel.add(lbl, BorderLayout.WEST);
        panel.add(combo, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildProblemFooter() {
        JPanel footer = new JPanel(new BorderLayout(14, 0));
        footer.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel show = new JLabel("Hiển thị");
        show.setForeground(TEXT);
        problemPageSizeCombo = new JComboBox<>(new String[]{"10", "20", "50"});
        styleCombo(problemPageSizeCombo);
        problemPageSizeCombo.setPreferredSize(new Dimension(58, 36));
        problemPageSizeCombo.addActionListener(e -> {
            problemPageSize = selectedProblemPageSize();
            problemCurrentPage = 1;
            updateProblemPagination();
        });
        JLabel rows = new JLabel("dòng mỗi trang");
        rows.setForeground(TEXT);
        left.add(show);
        left.add(problemPageSizeCombo);
        left.add(rows);

        problemPagesPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        problemPagesPanel.setOpaque(false);

        JButton btnViewDetails = makeBtn("Xem chi tiết", new Color(109, 40, 217), IconType.EYE);
        JButton btnManageTc = makeBtn("Quản lý testcase", new Color(37, 99, 235), IconType.FOLDER);
        JButton btnDelete = makeBtn("Xóa đề", new Color(225, 29, 72), IconType.TRASH);
        JButton btnAdd = makeBtn("Làm mới", new Color(22, 163, 74), IconType.PLUS_CIRCLE);
        btnViewDetails.addActionListener(e -> viewSelectedProblem());
        btnManageTc.addActionListener(e -> manageSelectedProblemTestcases());
        btnDelete.addActionListener(e -> deleteSelectedProblem());
        btnAdd.addActionListener(e -> refreshProblemTable());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnViewDetails);
        actions.add(btnManageTc);
        actions.add(btnDelete);
        actions.add(btnAdd);

        footer.add(left, BorderLayout.WEST);
        footer.add(problemPagesPanel, BorderLayout.CENTER);
        updateProblemPagination();
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JButton makePageButton(String text, boolean selected) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setPreferredSize(new Dimension(34, 34));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setForeground(selected ? Color.WHITE : TEXT);
        btn.setBackground(selected ? ACCENT : Color.WHITE);
        btn.setBorder(new RoundedBorder(selected ? ACCENT : new Color(226, 232, 240), 15));
        return btn;
    }

    private DocumentListener filterListener() {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyProblemFilters(); }
            public void removeUpdate(DocumentEvent e) { applyProblemFilters(); }
            public void changedUpdate(DocumentEvent e) { applyProblemFilters(); }
        };
    }

    private void applyProblemFilters() {
        if (problemSorter == null) return;
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String query = problemSearchField == null ? "" : problemSearchField.getText().trim();
        if (!query.isEmpty() && !"Tìm kiếm đề bài...".equals(query)) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 0, 1));
        }
        String difficulty = difficultyFilter == null ? "Tất cả" : String.valueOf(difficultyFilter.getSelectedItem());
        if (!"Tất cả".equals(difficulty)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(difficulty) + "$", 2));
        }
        String status = statusFilter == null ? "Tất cả" : String.valueOf(statusFilter.getSelectedItem());
        if (!"Tất cả".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 6));
        }
        problemBaseFilter = filters.isEmpty() ? null : RowFilter.andFilter(filters);
        problemCurrentPage = 1;
        updateProblemPagination();
    }

    private int selectedProblemPageSize() {
        if (problemPageSizeCombo == null) return problemPageSize;
        try {
            return Integer.parseInt(String.valueOf(problemPageSizeCombo.getSelectedItem()));
        } catch (Exception ignored) {
            return 10;
        }
    }

    private void updateProblemPagination() {
        if (problemSorter == null || problemModel == null) return;

        problemPageSize = Math.max(1, selectedProblemPageSize());
        int totalRows = countFilteredProblemRows();
        int totalPages = Math.max(1, (int) Math.ceil(totalRows / (double) problemPageSize));
        problemCurrentPage = Math.max(1, Math.min(problemCurrentPage, totalPages));

        int start = (problemCurrentPage - 1) * problemPageSize;
        int end = start + problemPageSize;
        RowFilter<DefaultTableModel, Integer> pageFilter = new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                Integer modelRow = entry.getIdentifier();
                if (modelRow == null) return false;
                int filteredIndex = filteredProblemIndex(modelRow);
                return filteredIndex >= start && filteredIndex < end;
            }
        };
        problemSorter.setRowFilter(pageFilter);
        renderProblemPageButtons(totalPages);
    }

    private int countFilteredProblemRows() {
        int count = 0;
        for (int row = 0; row < problemModel.getRowCount(); row++) {
            if (matchesProblemBaseFilter(row)) count++;
        }
        return count;
    }

    private int filteredProblemIndex(int modelRow) {
        int index = 0;
        for (int row = 0; row < problemModel.getRowCount(); row++) {
            if (!matchesProblemBaseFilter(row)) continue;
            if (row == modelRow) return index;
            index++;
        }
        return -1;
    }

    private boolean matchesProblemBaseFilter(int modelRow) {
        if (problemBaseFilter == null) return true;
        return problemBaseFilter.include(new RowFilter.Entry<>() {
            @Override
            public DefaultTableModel getModel() {
                return problemModel;
            }

            @Override
            public int getValueCount() {
                return problemModel.getColumnCount();
            }

            @Override
            public Object getValue(int index) {
                return problemModel.getValueAt(modelRow, index);
            }

            @Override
            public String getStringValue(int index) {
                Object value = getValue(index);
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer getIdentifier() {
                return modelRow;
            }
        });
    }

    private void renderProblemPageButtons(int totalPages) {
        if (problemPagesPanel == null) return;

        problemPagesPanel.removeAll();
        if (totalPages > 1) {
            JButton prev = makePageButton("<", false);
            prev.setEnabled(problemCurrentPage > 1);
            prev.addActionListener(e -> {
                problemCurrentPage--;
                updateProblemPagination();
            });
            problemPagesPanel.add(prev);
        }

        for (Integer page : problemPageSequence(totalPages)) {
            if (page == null) {
                JLabel ellipsis = new JLabel("...");
                ellipsis.setForeground(MUTED);
                problemPagesPanel.add(ellipsis);
                continue;
            }

            boolean selected = page == problemCurrentPage;
            JButton btn = makePageButton(String.valueOf(page), selected);
            if (!selected) {
                btn.addActionListener(e -> {
                    problemCurrentPage = page;
                    updateProblemPagination();
                });
            }
            problemPagesPanel.add(btn);
        }

        if (totalPages > 1) {
            JButton next = makePageButton(">", false);
            next.setEnabled(problemCurrentPage < totalPages);
            next.addActionListener(e -> {
                problemCurrentPage++;
                updateProblemPagination();
            });
            problemPagesPanel.add(next);
        }

        problemPagesPanel.revalidate();
        problemPagesPanel.repaint();
    }

    private List<Integer> problemPageSequence(int totalPages) {
        List<Integer> pages = new ArrayList<>();
        if (totalPages <= 5) {
            for (int page = 1; page <= totalPages; page++) pages.add(page);
            return pages;
        }

        pages.add(1);
        int start = Math.max(2, problemCurrentPage - 1);
        int end = Math.min(totalPages - 1, problemCurrentPage + 1);
        if (start > 2) pages.add(null);
        for (int page = start; page <= end; page++) pages.add(page);
        if (end < totalPages - 1) pages.add(null);
        pages.add(totalPages);
        return pages;
    }

    private void refreshProblemTable() {
        if (problemModel == null) return;
        try {
            problemModel.setRowCount(0);
            int totalTestcases = 0;
            int hardProblems = 0;
            for (String[] row : ProblemDAO.getAllProblems()) {
                int problemId = Integer.parseInt(row[0]);
                String[] problem = ProblemDAO.getProblem(problemId);
                List<String[]> testcases = TestcaseDAO.getTestcases(problemId);
                int testcaseCount = testcases.size();
                String difficulty = deriveDifficulty(row[2], testcaseCount);
                if ("Khó".equals(difficulty)) hardProblems++;
                totalTestcases += testcaseCount;
                String description = problem == null ? "" : shortDescription(problem[2]);
                problemModel.addRow(new Object[]{
                    problemId,
                    new ProblemTitle(row[1], description),
                    difficulty,
                    row[2],
                    row[3],
                    testcaseCount,
                    "Hoạt động",
                    ""
                });
            }
            if (statTotalProblems != null) statTotalProblems.setText(String.valueOf(problemModel.getRowCount()));
            if (statTotalTestcases != null) statTotalTestcases.setText(String.format("%,d", totalTestcases));
            if (statHardProblems != null) statHardProblems.setText(String.valueOf(hardProblems));
            if (statSystemStatus != null) statSystemStatus.setText("Hoạt động");
            applyProblemFilters();
        } catch (Exception e) {
            showError("Lỗi load đề: " + e.getMessage());
        }
    }

    private String deriveDifficulty(String timeLimit, int testcaseCount) {
        double time = 1.0;
        try {
            time = Double.parseDouble(timeLimit.replace("s", "").trim());
        } catch (Exception ignored) {}
        if (testcaseCount >= 30 || time > 2.0) return "Khó";
        if (testcaseCount >= 20 || time > 1.0) return "Trung bình";
        return "Dễ";
    }

    private String shortDescription(String content) {
        if (content == null || content.isBlank()) return "Chưa có mô tả";
        String oneLine = content.replaceAll("\\s+", " ").trim();
        return oneLine.length() > 74 ? oneLine.substring(0, 71) + "..." : oneLine;
    }

    private int selectedProblemModelRow() {
        int viewRow = problemTable == null ? -1 : problemTable.getSelectedRow();
        if (viewRow < 0) {
            showError("Chọn một đề trong danh sách trước!");
            return -1;
        }
        return problemTable.convertRowIndexToModel(viewRow);
    }

    private int selectedProblemId(int modelRow) {
        return Integer.parseInt(problemModel.getValueAt(modelRow, 0).toString());
    }

    private String selectedProblemTitle(int modelRow) {
        Object value = problemModel.getValueAt(modelRow, 1);
        return value instanceof ProblemTitle pt ? pt.title : String.valueOf(value);
    }

    private void viewSelectedProblem() {
        int row = selectedProblemModelRow();
        if (row >= 0) showProblemDetailsDialog(selectedProblemId(row));
    }

    private void manageSelectedProblemTestcases() {
        int row = selectedProblemModelRow();
        if (row >= 0) showTestcaseManagerDialog(selectedProblemId(row), selectedProblemTitle(row));
    }

    private void deleteSelectedProblem() {
        int row = selectedProblemModelRow();
        if (row < 0) return;
        int problemId = selectedProblemId(row);
        String title = selectedProblemTitle(row);
        int confirm = JOptionPane.showConfirmDialog(this,
            "Bạn chắc chắn muốn xóa đề: " + title + " và tất cả test case của nó?",
            "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                TestcaseDAO.deleteTestcasesByProblem(problemId);
                ProblemDAO.deleteProblem(problemId);
                showSuccess("Xóa đề thành công!");
                refreshProblemTable();
            } catch (Exception ex) {
                showError("Lỗi xóa đề: " + ex.getMessage());
            }
        }
    }

    private void showProblemActionMenu(MouseEvent e, int viewRow) {
        problemTable.setRowSelectionInterval(viewRow, viewRow);
        JPopupMenu menu = new JPopupMenu();
        JMenuItem view = new JMenuItem("Xem chi tiết");
        JMenuItem testcases = new JMenuItem("Quản lý testcase");
        JMenuItem delete = new JMenuItem("Xóa đề");
        view.addActionListener(ev -> viewSelectedProblem());
        testcases.addActionListener(ev -> manageSelectedProblemTestcases());
        delete.addActionListener(ev -> deleteSelectedProblem());
        menu.add(view);
        menu.add(testcases);
        menu.addSeparator();
        menu.add(delete);
        menu.show(problemTable, e.getX(), e.getY());
    }

    private JButton makeStressModeButton(String text) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setPreferredSize(new Dimension(112, 42));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new RoundedBorder(BORDER, 8));
        return btn;
    }

    private void setStressModeActive(JButton[] buttons, JButton activeButton) {
        for (JButton btn : buttons) {
            boolean active = btn == activeButton;
            btn.setOpaque(true);
            btn.setContentAreaFilled(true);
            btn.setBackground(active ? new Color(109, 80, 238) : Color.WHITE);
            btn.setForeground(active ? Color.WHITE : TEXT);
            btn.setBorder(new RoundedBorder(active ? new Color(109, 80, 238) : BORDER, 8));
        }
    }

    // ============================================================
    // TAB 2: THÊM ĐỀ MỚI
    // ============================================================
    private JPanel buildAddProblemPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 24, 22, 24));

        JTextField tfTitle = makeField("Nhập tên đề...");
        JTextArea taContent = makeTextArea();
        taContent.setRows(8);
        JTextField tfTime = makeField("1.0");
        JTextField tfMem = makeField("256");
        JLabel lblStatus = new JLabel("  ");
        lblStatus.setFont(BODY_FONT);
        lblStatus.setForeground(MUTED);
        List<String[]> pendingTestcases = new ArrayList<>();
        final String[] generatorCode = {null};
        final String[] checkerCode = {null};
        final String[] sampleACCode = {null};
        final String[] sampleACLanguage = {"Java"};

        JLabel lblImagePath = new JLabel("Chưa chọn ảnh/file");
        lblImagePath.setForeground(MUTED);
        lblImagePath.setFont(BODY_FONT);
        lblImagePath.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(BORDER, 8),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        lblImagePath.setOpaque(true);
        lblImagePath.setBackground(Color.WHITE);
        lblImagePath.setIcon(new LineIcon(IconType.IMAGE, 18, MUTED));
        lblImagePath.setIconTextGap(8);
        JButton btnPickImg = makeBtn("Chọn ảnh/file", new Color(37, 99, 235), IconType.FOLDER);
        JButton btnOCR = makeBtn("AI đọc ảnh/file", new Color(139, 92, 246), IconType.SPARKLE);

        JPanel limits = new JPanel(new GridLayout(1, 2, 12, 0));
        limits.setOpaque(false);
        tfTime.setPreferredSize(new Dimension(90, 36));
        tfMem.setPreferredSize(new Dimension(90, 36));
        JPanel timeBlock = new JPanel(new BorderLayout(0, 6));
        timeBlock.setOpaque(false);
        timeBlock.add(makeLabel("Time limit (s)"), BorderLayout.NORTH);
        timeBlock.add(tfTime, BorderLayout.CENTER);
        JPanel memBlock = new JPanel(new BorderLayout(0, 6));
        memBlock.setOpaque(false);
        memBlock.add(makeLabel("Memory (MB)"), BorderLayout.NORTH);
        memBlock.add(tfMem, BorderLayout.CENTER);
        limits.add(timeBlock);
        limits.add(memBlock);

        DefaultTableModel tcModel = new DefaultTableModel(new String[]{"Input", "Expected Output", "Type"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tcTable = new JTable(tcModel);
        styleTable(tcTable);
        tcTable.setRowHeight(42);
        tcTable.getColumnModel().getColumn(2).setMaxWidth(80);

        JTextArea taTcInput = makeCodeArea();
        taTcInput.setRows(4);
        taTcInput.setText("Nhập input testcase...");
        JTextArea taTcOutput = makeCodeArea();
        taTcOutput.setRows(4);
        taTcOutput.setText("Nhập expected output...");
        JCheckBox cbSample = new JCheckBox("Sample");
        cbSample.setBackground(new Color(248, 250, 252));
        cbSample.setForeground(TEXT);
        cbSample.setFont(BODY_FONT);
        cbSample.setFocusPainted(false);
        JButton btnAddTc = makeBtn("Thêm testcase", new Color(16, 185, 129), IconType.PLUS_CIRCLE);
        JButton btnRemoveTc = makeBtn("Xóa testcase đã chọn", new Color(220, 38, 38), IconType.TRASH);
        JButton btnClearTc = makeBtn("Xóa danh sách testcase", new Color(71, 85, 105), IconType.TRASH);
        JButton btnAIGenTc = makeBtn("AI sinh testcase", new Color(139, 92, 246), IconType.SPARKLE);
        btnAddTc.setPreferredSize(new Dimension(154, 42));
        btnRemoveTc.setPreferredSize(new Dimension(194, 42));
        btnClearTc.setPreferredSize(new Dimension(204, 42));
        btnAIGenTc.setPreferredSize(new Dimension(178, 42));

        JPanel problemForm = new JPanel(new GridBagLayout());
        problemForm.setOpaque(false);
        problemForm.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 8, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        g.gridy = 0;
        JLabel formTitle = titleWithIcon(IconType.INFO, "Thông tin đề bài", ACCENT);
        problemForm.add(formTitle, g);
        g.gridy = 1;
        g.insets = new Insets(10, 0, 6, 0);
        problemForm.add(makeLabel("Tên đề *"), g);
        g.gridy = 2;
        g.insets = new Insets(0, 0, 12, 0);
        problemForm.add(tfTitle, g);

        g.gridy = 3;
        g.insets = new Insets(0, 0, 6, 0);
        problemForm.add(makeLabel("Nội dung đề *"), g);
        JScrollPane contentScroll = darkScroll(taContent);
        contentScroll.setPreferredSize(new Dimension(360, 252));
        contentScroll.setMinimumSize(new Dimension(320, 220));
        JPanel editorBox = new SurfacePanel(new BorderLayout(), PANEL, BORDER, 8);
        editorBox.setPreferredSize(new Dimension(420, 294));
        editorBox.setMinimumSize(new Dimension(320, 250));
        editorBox.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        editorBox.add(contentScroll, BorderLayout.CENTER);
        JPanel richBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 8));
        richBar.setBackground(new Color(248, 250, 252));
        richBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        richBar.add(new JLabel("B"));
        richBar.add(new JLabel("I"));
        richBar.add(new JLabel("U"));
        richBar.add(new JLabel("List"));
        richBar.add(new JLabel("Bul"));
        richBar.add(new JLabel("Link"));
        richBar.add(new JLabel(new LineIcon(IconType.IMAGE, 16, MUTED)));
        editorBox.add(richBar, BorderLayout.SOUTH);
        g.gridy = 4;
        g.insets = new Insets(0, 0, 14, 0);
        problemForm.add(editorBox, g);

        g.gridy = 5;
        g.insets = new Insets(0, 0, 8, 0);
        problemForm.add(makeLabel("Ảnh đề (tùy chọn)"), g);
        JPanel imgRow = new JPanel(new BorderLayout(10, 0));
        imgRow.setOpaque(false);
        lblImagePath.setHorizontalAlignment(SwingConstants.CENTER);
        lblImagePath.setPreferredSize(new Dimension(150, 56));
        imgRow.add(lblImagePath, BorderLayout.WEST);
        JPanel imgBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        imgBtns.setOpaque(false);
        imgBtns.add(btnPickImg);
        imgBtns.add(btnOCR);
        imgRow.add(imgBtns, BorderLayout.CENTER);
        g.gridy = 6;
        g.insets = new Insets(0, 0, 14, 0);
        problemForm.add(imgRow, g);

        g.gridy = 7;
        g.insets = new Insets(0, 0, 0, 0);
        problemForm.add(limits, g);

        g.gridy = 8;
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        problemForm.add(Box.createVerticalGlue(), g);

        JPanel tcInputPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        tcInputPanel.setOpaque(false);
        tcInputPanel.setPreferredSize(new Dimension(580, 188));
        tcInputPanel.add(card("Input", darkScroll(taTcInput)));
        tcInputPanel.add(card("Expected Output", darkScroll(taTcOutput)));

        JPanel tcBtnPanel = new JPanel(new GridBagLayout());
        tcBtnPanel.setBackground(new Color(248, 250, 252));
        tcBtnPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        cbSample.setPreferredSize(new Dimension(96, 42));
        GridBagConstraints tcBtnG = new GridBagConstraints();
        tcBtnG.gridy = 0;
        tcBtnG.fill = GridBagConstraints.NONE;
        tcBtnG.anchor = GridBagConstraints.WEST;
        tcBtnG.insets = new Insets(0, 0, 0, 10);
        tcBtnG.gridx = 0;
        tcBtnPanel.add(cbSample, tcBtnG);
        tcBtnG.gridx = 1;
        tcBtnPanel.add(btnAddTc, tcBtnG);
        tcBtnG.gridx = 2;
        tcBtnPanel.add(btnRemoveTc, tcBtnG);
        tcBtnG.gridx = 3;
        tcBtnPanel.add(btnClearTc, tcBtnG);
        tcBtnG.gridx = 4;
        tcBtnG.insets = new Insets(0, 0, 0, 0);
        tcBtnPanel.add(btnAIGenTc, tcBtnG);
        tcBtnG.gridx = 5;
        tcBtnG.weightx = 1;
        tcBtnG.fill = GridBagConstraints.HORIZONTAL;
        tcBtnPanel.add(Box.createHorizontalGlue(), tcBtnG);

        JPanel tcPanel = new JPanel(new BorderLayout(8, 8));
        tcPanel.setOpaque(false);
        tcPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel tcTitle = titleWithIcon(IconType.FLASK, "Bộ testcase", new Color(93, 63, 230));
        JPanel tcTop = new JPanel(new BorderLayout(8, 8));
        tcTop.setOpaque(false);
        tcTop.add(tcInputPanel, BorderLayout.CENTER);
        tcTop.add(tcBtnPanel, BorderLayout.SOUTH);
        JPanel tcHeader = new JPanel(new BorderLayout(0, 14));
        tcHeader.setOpaque(false);
        tcHeader.add(tcTitle, BorderLayout.NORTH);
        tcHeader.add(tcTop, BorderLayout.CENTER);
        tcPanel.add(tcHeader, BorderLayout.NORTH);

        JPanel testcaseListCard = new SurfacePanel(new BorderLayout(0, 10), PANEL, BORDER, 8);
        testcaseListCard.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        testcaseListCard.add(makeLabel("Danh sách testcase (tùy chọn - có thể thêm sau)"), BorderLayout.NORTH);
        CardLayout tcListLayout = new CardLayout();
        JPanel tcListBody = new JPanel(tcListLayout);
        tcListBody.setBackground(PANEL);
        JScrollPane tcScroll = darkScroll(tcTable);
        tcScroll.setBorder(new RoundedBorder(new Color(226, 232, 240), 6));
        tcListBody.add(emptyStatePanel(IconType.FOLDER, "Chưa có testcase nào",
            "Thêm testcase ở trên để hiển thị danh sách"), "empty");
        tcListBody.add(tcScroll, "table");
        tcListBody.setPreferredSize(new Dimension(580, 228));
        tcModel.addTableModelListener(e -> tcListLayout.show(tcListBody,
            tcModel.getRowCount() == 0 ? "empty" : "table"));
        tcListLayout.show(tcListBody, "empty");
        testcaseListCard.add(tcListBody, BorderLayout.CENTER);
        tcPanel.add(testcaseListCard, BorderLayout.CENTER);

        JPanel editor = new JPanel(new GridBagLayout());
        editor.setOpaque(false);
        GridBagConstraints leftG = new GridBagConstraints();
        leftG.gridx = 0;
        leftG.gridy = 0;
        leftG.weightx = 0.36;
        leftG.weighty = 1;
        leftG.fill = GridBagConstraints.BOTH;
        leftG.insets = new Insets(0, 0, 0, 10);
        editor.add(new SurfacePanel(new BorderLayout(), PANEL, BORDER, 10) {{
            add(problemForm, BorderLayout.CENTER);
        }}, leftG);

        GridBagConstraints rightG = new GridBagConstraints();
        rightG.gridx = 1;
        rightG.gridy = 0;
        rightG.weightx = 0.64;
        rightG.weighty = 1;
        rightG.fill = GridBagConstraints.BOTH;
        rightG.insets = new Insets(0, 0, 0, 0);
        editor.add(new SurfacePanel(new BorderLayout(), PANEL, BORDER, 10) {{
            add(tcPanel, BorderLayout.CENTER);
        }}, rightG);
        panel.add(editor, BorderLayout.CENTER);

        // Buttons bottom
        JButton btnAIGen = makeBtn("AI sinh Generator", new Color(139, 92, 246), IconType.SPARKLE);
        JButton btnAIChecker = makeBtn("AI sinh Checker", new Color(234, 88, 12), IconType.SHIELD);
        JButton btnAICode = makeBtn("AI sinh code mẫu AC", new Color(16, 185, 129), IconType.CODE);
        JButton btnSave = makeBtn("Lưu đề", ACCENT, IconType.SAVE);
        btnAIGen.setPreferredSize(new Dimension(188, 42));
        btnAIChecker.setPreferredSize(new Dimension(184, 42));
        btnAICode.setPreferredSize(new Dimension(204, 42));
        btnSave.setPreferredSize(new Dimension(118, 42));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        btnRow.setOpaque(false);
        btnRow.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        btnRow.add(btnAIGen); btnRow.add(btnAIChecker);
        btnRow.add(btnAICode); btnRow.add(btnSave);

        JPanel actionCard = new SurfacePanel(new BorderLayout(), PANEL, BORDER, 10);
        actionCard.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        actionCard.add(btnRow, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        south.add(actionCard, BorderLayout.CENTER);
        south.add(lblStatus, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        // === Image/File pick ===
        final String[] imagePath = {null};
        btnPickImg.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Tất cả file hỗ trợ (ảnh, text, PDF)", "jpg", "jpeg", "png", "bmp", "gif", "txt", "md", "pdf"));
            fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "File ảnh (JPG, PNG, BMP, GIF)", "jpg", "jpeg", "png", "bmp", "gif"));
            fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "File text (TXT, MD)", "txt", "md"));
            fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "File PDF", "pdf"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                imagePath[0] = fc.getSelectedFile().getAbsolutePath();
                lblImagePath.setText(fc.getSelectedFile().getName());
                lblImagePath.setForeground(TEXT);
            }
        });

        // === Đọc nội dung file (OCR cho ảnh, đọc text cho txt/md, extract cho PDF) ===
        btnOCR.addActionListener(e -> {
            if (imagePath[0] == null) { showError("Chọn file trước!"); return; }
            
            String filePath = imagePath[0].toLowerCase();
            boolean isImage = filePath.endsWith(".jpg") || filePath.endsWith(".jpeg") 
                           || filePath.endsWith(".png") || filePath.endsWith(".bmp")
                           || filePath.endsWith(".gif");
            boolean isTextFile = filePath.endsWith(".txt") || filePath.endsWith(".md");
            boolean isPDF = filePath.endsWith(".pdf");
            
            if (!isImage && !isTextFile && !isPDF) {
                showError("Định dạng file không hỗ trợ! Chỉ hỗ trợ: ảnh (jpg, png, bmp, gif), text (txt, md), PDF");
                return;
            }
            
            String statusMsg = isImage ? "Đang OCR ảnh..."
                             : isPDF ? "Đang đọc file PDF..."
                             : "Đang đọc file text...";
            lblStatus.setForeground(YELLOW);
            lblStatus.setText(statusMsg);
            
            new Thread(() -> {
                try {
                    String text;
                    String fileType;
                    
                    if (isImage) {
                        text = OCRManager.readImageText(imagePath[0]);
                        fileType = "OCR";
                    } else if (isPDF) {
                        // Đọc PDF bằng PDFBox
                        File pdfFile = new File(imagePath[0]);
                        try (PDDocument document = Loader.loadPDF(pdfFile)) {
                            PDFTextStripper stripper = new PDFTextStripper();
                            text = stripper.getText(document);
                        }
                        fileType = "PDF";
                    } else {
                        text = new String(Files.readAllBytes(new File(imagePath[0]).toPath()), "UTF-8");
                        fileType = "Text";
                    }
                    
                    SwingUtilities.invokeLater(() -> {
                        // Parse thông tin từ text
                        String[] info = parseProblemInfoFromText(text);
                        String title = info[0];
                        String content = info[1];
                        String timeLimit = info[2];
                        String memLimit = info[3];
                        
                        // Tự điền vào form
                        if (!title.isEmpty()) {
                            tfTitle.setText(title);
                            tfTitle.setForeground(TEXT);
                        }
                        if (!content.isEmpty()) taContent.setText(content);
                        if (!timeLimit.isEmpty()) {
                            tfTime.setText(timeLimit);
                            tfTime.setForeground(TEXT);
                        }
                        if (!memLimit.isEmpty()) {
                            tfMem.setText(memLimit);
                            tfMem.setForeground(TEXT);
                        }
                        
                        lblStatus.setForeground(GREEN);
                        lblStatus.setText(fileType + " đọc xong! Tên đề: " + (title.isEmpty() ? "(chưa xác định)" : title));
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        lblStatus.setForeground(RED);
                        lblStatus.setText("Lỗi đọc file: " + ex.getMessage());
                    });
                }
            }).start();
        });

        // === AI sinh Generator ===
        btnAIGen.addActionListener(e -> {
            String content = taContent.getText().trim();
            if (content.isEmpty()) { showError("Nhập nội dung đề trước!"); return; }
            lblStatus.setForeground(YELLOW);
            lblStatus.setText("AI đang viết code Generator...");
            new Thread(() -> {
                try {
                    String code = GeminiAPI.generateGeneratorCode(content);
                    generatorCode[0] = code;
                    SwingUtilities.invokeLater(() -> {
                        showCodeDialog("Code Generator (Java)", code, edited -> generatorCode[0] = edited);
                        lblStatus.setForeground(GREEN);
                        lblStatus.setText("AI sinh Generator xong!");
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        lblStatus.setForeground(RED);
                        lblStatus.setText(ex.getMessage());
                    });
                }
            }).start();
        });

        // === AI sinh Checker ===
        btnAIChecker.addActionListener(e -> {
            String content = taContent.getText().trim();
            if (content.isEmpty()) { showError("Nhập nội dung đề trước!"); return; }
            lblStatus.setForeground(YELLOW);
            lblStatus.setText("AI đang viết Checker...");
            new Thread(() -> {
                try {
                    String code = GeminiAPI.generateCheckerCode(content);
                    checkerCode[0] = code;
                    SwingUtilities.invokeLater(() -> {
                        showCodeDialog("Code Checker (Java)", code, edited -> checkerCode[0] = edited);
                        lblStatus.setForeground(GREEN);
                        lblStatus.setText("AI sinh Checker xong!");
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        lblStatus.setForeground(RED);
                        lblStatus.setText(ex.getMessage());
                    });
                }
            }).start();
        });

        // === AI sinh code mẫu ===
        btnAICode.addActionListener(e -> {
            String content = taContent.getText().trim();
            if (content.isEmpty()) { showError("Nhập nội dung đề trước!"); return; }
            String lang = (String) JOptionPane.showInputDialog(this,
                "Chọn ngôn ngữ:", "AI sinh code mẫu",
                JOptionPane.QUESTION_MESSAGE, null,
                new String[]{"Java", "C++", "Python"}, "Java");
            if (lang == null) return;
            lblStatus.setForeground(YELLOW);
            lblStatus.setText("AI đang viết code mẫu " + lang + "...");
            new Thread(() -> {
                try {
                    String code = GeminiAPI.generateSampleCode(content, lang);
                    sampleACCode[0] = code;
                    sampleACLanguage[0] = lang;
                    SwingUtilities.invokeLater(() -> {
                        showCodeDialog("Code mẫu AC (" + lang + ")", code, edited -> sampleACCode[0] = edited);
                        lblStatus.setForeground(GREEN);
                        lblStatus.setText("AI sinh code mẫu xong!");
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        lblStatus.setForeground(RED);
                        lblStatus.setText(ex.getMessage());
                    });
                }
            }).start();
        });

        // === Lưu đề ===
        btnSave.addActionListener(e -> {
            try {
                String title = tfTitle.getText().trim();
                String content = taContent.getText().trim();
                if (title.equals("Nhập tên đề...")) title = "";
                String timeText = tfTime.getText().trim();
                String memText = tfMem.getText().trim();
                if (timeText.equals("1.0")) timeText = "1.0";
                if (memText.equals("256")) memText = "256";
                double tl = Double.parseDouble(timeText);
                int ml = Integer.parseInt(memText);
                if (title.isEmpty()) { showError("Nhập tên đề!"); return; }
                if (content.isEmpty()) { showError("Nhập nội dung đề!"); return; }
                
                // Lưu đề (không bắt buộc testcase)
                int id = ProblemDAO.addProblem(title, content, tl, ml,
                    generatorCode[0], checkerCode[0], sampleACCode[0], sampleACLanguage[0]);
                
                // Lưu testcase nếu có
                if (!pendingTestcases.isEmpty()) {
                    for (String[] tc : pendingTestcases) {
                        TestcaseDAO.addTestcase(id, tc[0], tc[1], "Sample".equals(tc[2]));
                    }
                    lblStatus.setForeground(GREEN);
                    lblStatus.setText("Lưu thành công! Problem ID = " + id + " | " + pendingTestcases.size() + " testcase");
                } else {
                    lblStatus.setForeground(GREEN);
                    lblStatus.setText("Lưu đề thành công! Problem ID = " + id + " (Chưa có testcase - có thể thêm sau)");
                }
                
                // Reset form
                tfTitle.setText(""); taContent.setText(""); taTcInput.setText("Nhập input testcase..."); taTcOutput.setText("Nhập expected output...");
                imagePath[0] = null;
                lblImagePath.setText("Chưa chọn ảnh/file");
                lblImagePath.setForeground(MUTED);
                pendingTestcases.clear();
                generatorCode[0] = null;
                checkerCode[0] = null;
                sampleACCode[0] = null;
                sampleACLanguage[0] = "Java";
                tcModel.setRowCount(0);
                refreshProblemTable();
            } catch (Exception ex) {
                lblStatus.setForeground(RED);
                lblStatus.setText("Lỗi: " + ex.getMessage());
            }
        });

        btnAddTc.addActionListener(e -> {
            String in = taTcInput.getText().trim();
            String out = taTcOutput.getText().trim();
            if (in.equals("Nhập input testcase...")) in = "";
            if (out.equals("Nhập expected output...")) out = "";
            if (in.isEmpty() || out.isEmpty()) {
                showError("Input/Expected output testcase không được để trống!");
                return;
            }
            String type = cbSample.isSelected() ? "Sample" : "Hidden";
            pendingTestcases.add(new String[]{in, out, type});
            tcModel.addRow(new String[]{in, out, type});
            taTcInput.setText("Nhập input testcase...");
            taTcOutput.setText("Nhập expected output...");
            cbSample.setSelected(false);
            lblStatus.setForeground(GREEN);
            lblStatus.setText("Đã thêm testcase. Tổng hiện tại: " + pendingTestcases.size());
        });

        btnRemoveTc.addActionListener(e -> {
            int row = tcTable.getSelectedRow();
            if (row < 0) {
                showError("Chọn một testcase trong bảng để xóa!");
                return;
            }
            pendingTestcases.remove(row);
            tcModel.removeRow(row);
            lblStatus.setForeground(YELLOW);
            lblStatus.setText("Đã xóa testcase. Còn lại: " + pendingTestcases.size());
        });

        btnClearTc.addActionListener(e -> {
            pendingTestcases.clear();
            tcModel.setRowCount(0);
            lblStatus.setForeground(YELLOW);
            lblStatus.setText("Đã xóa toàn bộ testcase tạm.");
        });

        btnAIGenTc.addActionListener(e -> {
            String content = taContent.getText().trim();
            if (content.isEmpty()) { showError("Nhập nội dung đề trước!"); return; }
            String countText = JOptionPane.showInputDialog(this, "Số testcase muốn AI sinh (1-20):", "8");
            if (countText == null) return;
            int count;
            try {
                count = Integer.parseInt(countText.trim());
            } catch (Exception ex) {
                showError("Số lượng không hợp lệ!");
                return;
            }
            if (count < 1 || count > 20) { showError("Số lượng phải từ 1 đến 20"); return; }

            lblStatus.setForeground(YELLOW);
            lblStatus.setText("AI đang sinh testcase...");
            int finalCount = count;
            new Thread(() -> {
                try {
                    if (generatorCode[0] != null && sampleACCode[0] != null) {
                        List<String[]> generated = generateTestcasesFromGenerator(
                            generatorCode[0], sampleACCode[0], sampleACLanguage[0], finalCount, 5.0);
                        SwingUtilities.invokeLater(() -> {
                            for (String[] tc : generated) {
                                pendingTestcases.add(tc);
                                tcModel.addRow(new String[]{tc[0], tc[1], tc[2]});
                            }
                            lblStatus.setForeground(GREEN);
                            lblStatus.setText("Da sinh " + generated.size() + " testcase bang Generator + Code AC.");
                        });
                        return;
                    }

                    String prompt = """
                        Dựa trên đề bài sau:
                        %s
                        
                        Hãy sinh %d testcase chất lượng cao cho bài lập trình này.
                        Yêu cầu:
                        - Chỉ trả về JSON array thuần (bắt đầu bằng [ kết thúc bằng ]), không markdown, không backticks, không giải thích.
                        - Mỗi phần tử có dạng: {"input":"...", "expectedOutput":"...", "isSample":false}
                        - input/expectedOutput phải đúng format đề bài.
                        - Bao phủ cả edge cases, base case.
                        - Dấu ngoặc kép trong input/output phải escape: \\" thay vì "
                        VD: [{"input":"1\\n2","expectedOutput":"3","isSample":false}]
                        """.formatted(content, finalCount);
                    String raw = GeminiAPI.ask(prompt).trim();
                    
                    // Xóa markdown backticks nếu có
                    raw = raw.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
                    
                    // Tìm JSON array trong response
                    int startIdx = raw.indexOf('[');
                    int endIdx = raw.lastIndexOf(']');
                    if (startIdx < 0 || endIdx < 0) {
                        throw new Exception("Không tìm thấy JSON array trong response: " + raw.substring(0, Math.min(200, raw.length())));
                    }
                    raw = raw.substring(startIdx, endIdx + 1);
                    
                    JsonArray arr = JsonParser.parseString(raw).getAsJsonArray();
                    SwingUtilities.invokeLater(() -> {
                        int added = 0;
                        for (JsonElement el : arr) {
                            try {
                                JsonObject obj = el.getAsJsonObject();
                                String in = obj.get("input").getAsString();
                                String out = obj.get("expectedOutput").getAsString();
                                boolean isSample = obj.has("isSample") && obj.get("isSample").getAsBoolean();
                                String type = isSample ? "Sample" : "Hidden";
                                
                                // Thêm vào pendingTestcases (sẽ lưu vào DB khi save problem)
                                pendingTestcases.add(new String[]{in, out, type});
                                tcModel.addRow(new String[]{in, out, type});
                                added++;
                            } catch (Exception innerEx) {
                                System.err.println("Lỗi parse testcase: " + el + " | " + innerEx.getMessage());
                            }
                        }
                        lblStatus.setForeground(GREEN);
                        lblStatus.setText("AI sinh " + added + " testcase thành công! (Tổng: " + pendingTestcases.size() + ")");
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        ex.printStackTrace();
                        String msg = ex.getMessage();
                        if (msg == null) msg = ex.getClass().getSimpleName();
                        lblStatus.setForeground(RED);
                        lblStatus.setText("AI sinh testcase lỗi: " + msg);
                    });
                    System.err.println("DEBUG: " + ex);
                    ex.printStackTrace();
                }
            }).start();
        });

        return panel;
    }

    // ============================================================
    // TAB 3: KIỂM TRA ĐỘ MẠNH TESTCASE
    // ============================================================
    private JPanel buildStressPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        // 3 code editors
        JTextArea taAC = makeCodeArea();
        taAC.setText("// Paste code AC (đúng) vào đây");
        taAC.setRows(14);
        JTextArea taWA = makeCodeArea();
        taWA.setText("// Paste code WA (sai) vào đây");
        taWA.setRows(14);
        JTextArea taTLE = makeCodeArea();
        taTLE.setText("// Paste code TLE (chậm) vào đây");
        taTLE.setRows(14);

        // Config
        JPanel configRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 4));
        configRow.setOpaque(false);
        JTextField tfProbId = makeField("Problem ID");
        tfProbId.setPreferredSize(new Dimension(150, 40));
        JTextField tfRuns = makeField("20");
        tfRuns.setPreferredSize(new Dimension(105, 40));
        JComboBox<String> cbLang = new JComboBox<>(new String[]{"Java", "C++", "Python"});
        styleCombo(cbLang);
        cbLang.setPreferredSize(new Dimension(130, 40));
        JButton btnRun = makeBtn("Chạy kiểm tra độ mạnh", new Color(5, 150, 105));
        btnRun.setPreferredSize(new Dimension(230, 40));
        configRow.add(makeLabel("Problem ID:"));
        configRow.add(tfProbId);
        configRow.add(makeLabel("Số lần chạy:"));
        configRow.add(tfRuns);
        configRow.add(cbLang);
        configRow.add(btnRun);

        // Result
        JTextArea taResult = makeCodeArea();
        taResult.setEditable(false);
        taResult.setRows(7);
        final int[] resultVersion = {0};

        CardLayout codeLayout = new CardLayout();
        JPanel codeCards = new JPanel(codeLayout);
        codeCards.setOpaque(false);
        codeCards.add(darkScroll(taAC), "AC");
        codeCards.add(darkScroll(taWA), "WA");
        codeCards.add(darkScroll(taTLE), "TLE");

        JButton btnAC = makeStressModeButton("Code AC");
        JButton btnWA = makeStressModeButton("Code WA");
        JButton btnTLE = makeStressModeButton("Code TLE");
        JButton[] modeButtons = {btnAC, btnWA, btnTLE};
        setStressModeActive(modeButtons, btnAC);
        btnAC.addActionListener(e -> {
            codeLayout.show(codeCards, "AC");
            resultVersion[0]++;
            taResult.setText("");
            setStressModeActive(modeButtons, btnAC);
        });
        btnWA.addActionListener(e -> {
            codeLayout.show(codeCards, "WA");
            resultVersion[0]++;
            taResult.setText("");
            setStressModeActive(modeButtons, btnWA);
        });
        btnTLE.addActionListener(e -> {
            codeLayout.show(codeCards, "TLE");
            resultVersion[0]++;
            taResult.setText("");
            setStressModeActive(modeButtons, btnTLE);
        });

        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e) {
                resultVersion[0]++;
                taResult.setText("");
            }
        });

        JPanel editorCard = new SurfacePanel(new BorderLayout(0, 14), PANEL, BORDER, 8);
        editorCard.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        modeRow.setOpaque(false);
        modeRow.add(btnAC);
        modeRow.add(btnWA);
        modeRow.add(btnTLE);
        editorCard.add(modeRow, BorderLayout.NORTH);
        editorCard.add(codeCards, BorderLayout.CENTER);

        JPanel resultCard = new SurfacePanel(new BorderLayout(0, 12), PANEL, BORDER, 8);
        resultCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel resultTitle = makeLabel("Kết quả kiểm tra độ mạnh");
        resultTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        resultCard.add(resultTitle, BorderLayout.NORTH);
        resultCard.add(darkScroll(taResult), BorderLayout.CENTER);

        // Sử dụng JSplitPane để cho phép kéo co giãn
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorCard, resultCard);
        splitPane.setOpaque(false);
        splitPane.setDividerLocation(380);
        splitPane.setResizeWeight(0.6);
        splitPane.setOneTouchExpandable(true);
        splitPane.setBorder(null);
        
        // Set background cho divider
        splitPane.setDividerSize(6);
        UIManager.put("SplitPane.background", BG);

        JPanel configCard = new SurfacePanel(new BorderLayout(), PANEL, BORDER, 8);
        configCard.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        configCard.add(configRow, BorderLayout.CENTER);

        panel.add(splitPane, BorderLayout.CENTER);
        panel.add(configCard, BorderLayout.SOUTH);

        // Kiểm tra độ mạnh testcase logic
        btnRun.addActionListener(e -> {
            try {
                String probIdStr = tfProbId.getText().trim();
                if (probIdStr.isEmpty()) { 
                    taResult.setText("❌ Lỗi: Phải nhập Problem ID!"); 
                    return; 
                }
                
                int probId = Integer.parseInt(probIdStr);
                int runs = Integer.parseInt(tfRuns.getText().trim());
                String selectedLang = (String) cbLang.getSelectedItem();
                
                String[] prob = ProblemDAO.getProblem(probId);
                if (prob == null) { 
                    taResult.setText("❌ Lỗi: Không tìm thấy đề ID=" + probId + "!"); 
                    return; 
                }
                
                double tl = Double.parseDouble(prob[3]);
                List<String[]> tcs = TestcaseDAO.getTestcases(probId);
                if (tcs.isEmpty()) { 
                    taResult.setText("❌ Lỗi: Đề ID=" + probId + " chưa có testcase!"); 
                    return; 
                }
                
                String checkerForProblem = getProblemArtifact(prob, 6);
                String savedAC = getProblemArtifact(prob, 7);
                String savedACLanguage = getProblemArtifact(prob, 8);

                String codeAC = normalizedSubmittedCode(taAC.getText());
                String codeWA = normalizedSubmittedCode(taWA.getText());
                String codeTLE = normalizedSubmittedCode(taTLE.getText());
                String acLanguage = selectedLang;
                if (codeAC == null && savedAC != null) {
                    codeAC = savedAC;
                    acLanguage = savedACLanguage == null ? "Java" : savedACLanguage;
                    taAC.setText(savedAC);
                    cbLang.setSelectedItem(acLanguage);
                }
                if (codeAC == null && codeWA == null && codeTLE == null) {
                    taResult.setText("Lỗi: Hãy nhập ít nhất một code mẫu AC, WA hoặc TLE!");
                    return;
                }

                taResult.setText("⏳ Chuẩn bị kiểm tra độ mạnh " + Math.min(runs, tcs.size()) + " testcase...\n");
                final String runACLanguage = acLanguage;
                final String runLanguage = selectedLang;
                final String runCodeAC = codeAC;
                final String runCodeWA = codeWA;
                final String runCodeTLE = codeTLE;
                final String runChecker = checkerForProblem;
                taResult.append("   Problem: " + prob[1] + " (ID=" + probId + ")\n");
                taResult.append("   Time Limit: " + tl + "s\n");
                taResult.append("   Testcase có: " + tcs.size() + "\n");
                taResult.append("   Language: " + runLanguage + "\n");
                taResult.append("   Checker: " + (runChecker == null ? "default compare" : "custom checker") + "\n\n");
                int runVersion = resultVersion[0];
                
                new Thread(() -> {
                    StringBuilder sb = new StringBuilder();
                    int total = Math.min(runs, tcs.size());
                    int acPassed = 0;
                    int waDetected = 0, waPassed = 0, waOther = 0;
                    int tleDetected = 0, tlePassed = 0, tleOther = 0;

                    for (int i = 0; i < total; i++) {
                        String input = tcs.get(i)[1];
                        String expected = tcs.get(i)[2];

                        sb.append(String.format("Test #%d:", i + 1));

                        // AC code
                        if (runCodeAC != null) {
                            String[] resAC = Judge.run(runCodeAC, input, tl, runACLanguage);
                            String acVerdict = judgeVerdict(expected, resAC[0], input, runChecker, tl);
                            if (acVerdict.equals("AC")) acPassed++;

                            sb.append(" Code AC=").append(acVerdict);
                            if (!acVerdict.equals("AC")) {
                                appendFailureDetails(sb, input, expected, resAC);
                            }
                        }

                        // WA code
                        if (runCodeWA != null) {
                            String[] resWA = Judge.run(runCodeWA, input, tl, runLanguage);
                            String waVerdict = judgeVerdict(expected, resWA[0], input, runChecker, tl);
                            if (waVerdict.equals("WA")) {
                                waDetected++;
                                sb.append("  Code WA=BAT_DUOC_SAI(WA)");
                            } else if (waVerdict.equals("AC")) {
                                waPassed++;
                                sb.append("  Code WA=SAI_NHUNG_LOT_QUA(AC)");
                            } else {
                                waOther++;
                                sb.append("  Code WA=LOI_MAU(").append(waVerdict).append(")");
                            }
                        }

                        // TLE code
                        if (runCodeTLE != null) {
                            String[] resTLE = Judge.run(runCodeTLE, input, tl, runLanguage);
                            String tleVerdict = judgeVerdict(expected, resTLE[0], input, runChecker, tl);
                            if (tleVerdict.equals("TLE")) {
                                tleDetected++;
                                sb.append("  Code TLE=BAT_DUOC_CHAM(TLE)");
                            } else if (tleVerdict.equals("AC")) {
                                tlePassed++;
                                sb.append("  Code TLE=CHUA_BI_CHAM(AC)");
                            } else {
                                tleOther++;
                                sb.append("  Code TLE=LOI_KHAC(").append(tleVerdict).append(")");
                            }
                        }

                        sb.append("\n");
                    }

                    appendStressSummary(sb, total,
                        runCodeAC != null, acPassed,
                        runCodeWA != null, waDetected, waPassed, waOther,
                        runCodeTLE != null, tleDetected, tlePassed, tleOther);

                    SwingUtilities.invokeLater(() -> {
                        if (runVersion == resultVersion[0]) {
                            taResult.setText(taResult.getText() + sb.toString());
                        }
                    });
                }).start();
            } catch (NumberFormatException ex) { 
                taResult.setText("❌ Lỗi: Problem ID và Số lần chạy phải là số!\n" + ex.getMessage()); 
            } catch (Exception ex) { 
                taResult.setText("❌ Lỗi: " + ex.getMessage()); 
                ex.printStackTrace();
            }
        });

        return panel;
    }

    // ============================================================
    // HELPERS
    // ============================================================
    private boolean isSystemVerdict(String output) {
        return output.equals("CE") || output.equals("TLE") || output.equals("ERR") || output.equals("RE");
    }

    private String normalizedSubmittedCode(String rawCode) {
        if (rawCode == null) return null;
        String code = rawCode.trim();
        if (code.isEmpty() || code.contains("// Paste")) return null;
        return code;
    }

    private List<String[]> generateTestcasesFromGenerator(String generatorCode, String acCode,
            String acLanguage, int count, double timeLimit) throws Exception {
        List<String[]> generated = new ArrayList<>();
        String language = (acLanguage == null || acLanguage.isBlank()) ? "Java" : acLanguage;

        for (int i = 0; i < count; i++) {
            String[] genResult = Judge.run(generatorCode, "", timeLimit, "Java");
            if (isSystemVerdict(genResult[0])) {
                throw new Exception("Generator " + genResult[0] + ": "
                    + (genResult.length > 2 ? genResult[2] : ""));
            }

            String input = genResult[0].trim();
            String[] acResult = Judge.run(acCode, input, timeLimit, language);
            if (isSystemVerdict(acResult[0])) {
                throw new Exception("Code AC " + acResult[0] + " khi sinh expected: "
                    + (acResult.length > 2 ? acResult[2] : ""));
            }

            generated.add(new String[]{input, acResult[0].trim(), "Hidden"});
        }
        return generated;
    }

    private String judgeVerdict(String expected, String actual, String input, String checkerCode, double timeLimit) {
        return isSystemVerdict(actual) ? actual : Judge.check(expected, actual, input, checkerCode, timeLimit);
    }

    private String getProblemArtifact(String[] problem, int index) {
        if (problem == null || problem.length <= index) return null;
        String value = problem[index];
        return value == null || value.isBlank() ? null : value;
    }

    private void appendFailureDetails(StringBuilder sb, String input, String expected, String[] result) {
        sb.append("\n    input=\"").append(escapeVisible(input)).append("\"");
        sb.append(" expected=\"").append(escapeVisible(expected)).append("\"");
        sb.append(" actual=\"").append(escapeVisible(result[0])).append("\"");
        if (result.length > 2 && result[2] != null && !result[2].isBlank()) {
            sb.append("\n    details=\"").append(escapeVisible(result[2])).append("\"");
        }
    }

    private String escapeVisible(String text) {
        if (text == null) return "";
        return text
            .replace("\\", "\\\\")
            .replace("\r", "\\r")
            .replace("\n", "\\n")
            .replace("\t", "\\t");
    }

    private void appendStressSummary(StringBuilder sb, int total,
            boolean hasAC, int acPassed,
            boolean hasWA, int waDetected, int waPassed, int waOther,
            boolean hasTLE, int tleDetected, int tlePassed, int tleOther) {
        sb.append("\n---------------------------------\n");
        if (hasAC) {
            sb.append("Code AC pass: ").append(acPassed).append("/").append(total).append("\n");
        }
        if (hasWA) {
            sb.append("Code WA sai bi bat: ").append(waDetected).append("/").append(total).append("\n");
            if (waPassed > 0) sb.append("Code WA sai nhung lot qua: ").append(waPassed).append("/").append(total).append("\n");
            if (waOther > 0) sb.append("Code WA mau bi loi khac: ").append(waOther).append("/").append(total).append("\n");
        }
        if (hasTLE) {
            sb.append("Code TLE cham bi bat: ").append(tleDetected).append("/").append(total).append("\n");
            if (tlePassed > 0) sb.append("Code TLE chua bi cham: ").append(tlePassed).append("/").append(total).append("\n");
            if (tleOther > 0) sb.append("Code TLE mau loi kieu khac: ").append(tleOther).append("/").append(total).append("\n");
        }

        sb.append("\nDANH GIA DOC LAP:\n");
        if (hasAC) {
            if (acPassed == total) {
                sb.append("- AC: OK, code dung pass het testcase.\n");
            } else {
                sb.append("- AC: CHUA ON, code dung khong pass het. Kiem tra expected output, input testcase hoac code AC.\n");
            }
        }
        if (hasWA) {
            if (waDetected > 0) {
                sb.append("- WA: OK, da co testcase bat duoc code sai.\n");
            } else if (waPassed == total) {
                sb.append("- WA: TESTCASE YEU, code sai van pass het.\n");
            } else {
                sb.append("- WA: CHUA DANH GIA DUOC, code WA mau bi CE/RE/TLE hoac loi khac.\n");
            }
        }
        if (hasTLE) {
            if (tleDetected > 0) {
                sb.append("- TLE: OK, da co testcase bat duoc code cham.\n");
            } else if (tlePassed == total) {
                sb.append("- TLE: TESTCASE CHUA DU LON, code cham van chay AC.\n");
            } else {
                sb.append("- TLE: CHUA DANH GIA DUOC, code TLE mau loi kieu khac.\n");
            }
        }
    }

    private void showTestcaseManagerDialog(int problemId, String problemTitle) {
        JDialog dlg = new JDialog(this, "Quản lý testcase - " + problemTitle, true);
        dlg.setSize(920, 620);
        dlg.setLayout(new BorderLayout(10, 10));
        dlg.getContentPane().setBackground(BG);

        DefaultTableModel model = new DefaultTableModel(new String[]{"Input", "Expected Output", "Type"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styleTable(table);
        table.getColumnModel().getColumn(2).setMaxWidth(90);

        JTextArea taInput = makeCodeArea();
        taInput.setRows(5);
        JTextArea taOutput = makeCodeArea();
        taOutput.setRows(5);
        JCheckBox cbSample = new JCheckBox("Sample");
        cbSample.setBackground(BG);
        cbSample.setForeground(TEXT);
        JLabel lbl = new JLabel(" ");
        lbl.setForeground(MUTED);

        JButton btnAdd = makeBtn("Thêm", new Color(16, 185, 129));
        JButton btnDelete = makeBtn("Xóa đã chọn", new Color(220, 38, 38));
        JButton btnSave = makeBtn("Lưu thay đổi", ACCENT);

        JPanel ioPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        ioPanel.setBackground(BG);
        ioPanel.add(card("Input testcase", darkScroll(taInput)));
        ioPanel.add(card("Expected output", darkScroll(taOutput)));

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionBar.setBackground(BG);
        actionBar.add(cbSample);
        actionBar.add(btnAdd);
        actionBar.add(btnDelete);
        actionBar.add(btnSave);

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setBackground(BG);
        top.add(ioPanel, BorderLayout.CENTER);
        top.add(actionBar, BorderLayout.SOUTH);

        dlg.add(top, BorderLayout.NORTH);
        dlg.add(card("Danh sách testcase", darkScroll(table)), BorderLayout.CENTER);
        dlg.add(lbl, BorderLayout.SOUTH);

        try {
            List<String[]> rows = TestcaseDAO.getTestcases(problemId);
            for (String[] tc : rows) model.addRow(new String[]{tc[1], tc[2], tc[3]});
            lbl.setText(" Đã tải " + rows.size() + " testcase.");
        } catch (Exception e) {
            lbl.setForeground(RED);
            lbl.setText(" Lỗi tải testcase: " + e.getMessage());
        }

        btnAdd.addActionListener(ev -> {
            String in = taInput.getText().trim();
            String out = taOutput.getText().trim();
            if (in.isEmpty() || out.isEmpty()) {
                showError("Input và Expected Output không được để trống!");
                return;
            }
            model.addRow(new String[]{in, out, cbSample.isSelected() ? "Sample" : "Hidden"});
            taInput.setText("");
            taOutput.setText("");
            cbSample.setSelected(false);
            lbl.setForeground(GREEN);
            lbl.setText(" Đã thêm testcase. Tổng: " + model.getRowCount());
        });

        btnDelete.addActionListener(ev -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Chọn testcase cần xóa!");
                return;
            }
            model.removeRow(row);
            lbl.setForeground(YELLOW);
            lbl.setText(" Đã xóa testcase. Còn lại: " + model.getRowCount());
        });

        btnSave.addActionListener(ev -> {
            try {
                TestcaseDAO.deleteTestcasesByProblem(problemId);
                for (int i = 0; i < model.getRowCount(); i++) {
                    String in = model.getValueAt(i, 0).toString();
                    String out = model.getValueAt(i, 1).toString();
                    boolean isSample = model.getValueAt(i, 2).toString().equals("Sample");
                    TestcaseDAO.addTestcase(problemId, in, out, isSample);
                }
                lbl.setForeground(GREEN);
                lbl.setText(" ✅ Đã lưu testcase cho đề ID=" + problemId + ". Tổng: " + model.getRowCount());
            } catch (Exception e) {
                lbl.setForeground(RED);
                lbl.setText(" ❌ Lưu thất bại: " + e.getMessage());
            }
        });

        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void showCodeDialog(String title, String code) {
        showCodeDialog(title, code, null);
    }

    private void showCodeDialog(String title, String code, java.util.function.Consumer<String> onUse) {
        JTextArea ta = makeCodeArea();
        ta.setText(code);
        JDialog dlg = new JDialog(this, title, false);
        dlg.setSize(700, 500);
        dlg.add(darkScroll(ta));
        JButton btnCopy = makeBtn("Copy", ACCENT);
        btnCopy.addActionListener(ev -> {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new java.awt.datatransfer.StringSelection(ta.getText()), null);
            JOptionPane.showMessageDialog(dlg, "Đã copy!");
        });
        JPanel bot = new JPanel(); bot.setBackground(BG); bot.add(btnCopy);
        if (onUse != null) {
            JButton btnUse = makeBtn("Luu vao de", GREEN);
            btnUse.addActionListener(ev -> {
                onUse.accept(ta.getText());
                JOptionPane.showMessageDialog(dlg, "Da luu code nay vao de tam. Bam 'Luu de' de ghi vao CSDL.");
                dlg.dispose();
            });
            bot.add(btnUse);
        }
        dlg.add(bot, BorderLayout.SOUTH);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }

    private void showSuccess(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Thành công", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Parse thông tin đề từ text OCR
     * @return [title, content, timeLimit, memoryLimit]
     */
    private String[] parseProblemInfoFromText(String text) {
        String title = "";
        String content = text;
        String timeLimit = "1.0";
        String memLimit = "256";
        
        String[] lines = text.split("\n");
        if (lines.length > 0) {
            // Dòng đầu tiên = tên đề (loại bỏ keywords)
            title = lines[0]
                .replaceAll("(?i)(tên đề|title|đề|problem)[:：]\\s*", "")
                .trim();
            if (title.length() > 100) title = title.substring(0, 100); // Giới hạn độ dài
        }
        
        // Parse Time Limit (tìm số đi kèm với "time", "s", "giây", "second")
        java.util.regex.Pattern timePattern = java.util.regex.Pattern.compile("(?i)(time|giây|second)[:：\\s]*([0-9.]+)");
        java.util.regex.Matcher timeMatcher = timePattern.matcher(text);
        if (timeMatcher.find()) {
            timeLimit = timeMatcher.group(2);
        }
        
        // Parse Memory Limit (tìm số đi kèm với "memory", "MB", "m", "bộ nhớ")
        java.util.regex.Pattern memPattern = java.util.regex.Pattern.compile("(?i)(memory|bộ nhớ|mb)[:：\\s]*([0-9]+)");
        java.util.regex.Matcher memMatcher = memPattern.matcher(text);
        if (memMatcher.find()) {
            memLimit = memMatcher.group(2);
        }
        
        return new String[]{title, content, timeLimit, memLimit};
    }

    private void showProblemDetailsDialog(int problemId) {
        try {
            String[] problem = ProblemDAO.getProblem(problemId);
            if (problem == null) {
                showError("Không tìm thấy đề!");
                return;
            }
            
            String title = problem[1];
            String content = problem[2];
            String timeLimit = problem[3];
            String memLimit = problem[4];
            
            JDialog dlg = new JDialog(this, "Chi tiết đề - " + title, true);
            dlg.setSize(1200, 750);
            dlg.setLayout(new BorderLayout(8, 8));
            dlg.getContentPane().setBackground(BG);
            dlg.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            // Header
            JPanel header = new JPanel(new GridLayout(1, 4, 20, 0));
            header.setBackground(BG);
            header.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
            
            header.add(makeLabel("Tên đề:", title, 12));
            header.add(makeLabel("ID:", "" + problemId, 12));
            header.add(makeLabel("Time Limit:", timeLimit + " s", 12));
            header.add(makeLabel("Memory Limit:", memLimit + " MB", 12));
            
            dlg.add(header, BorderLayout.NORTH);
            
            // Content
            JTextArea taContent = makeCodeArea();
            taContent.setText(content);
            taContent.setEditable(false);
            taContent.setLineWrap(false);
            JPanel contentPanel = card("Nội dung đề", darkScroll(taContent));
            
            // Testcases
            DefaultTableModel tcModel = new DefaultTableModel(new String[]{"#", "Input", "Output", "Type"}, 0) {
                public boolean isCellEditable(int r, int c) { return false; }
            };
            JTable tcTable = new JTable(tcModel);
            styleTable(tcTable);
            tcTable.getColumnModel().getColumn(0).setMaxWidth(40);
            tcTable.getColumnModel().getColumn(3).setMaxWidth(80);
            tcTable.setRowHeight(24);
            
            List<String[]> testcases = TestcaseDAO.getTestcases(problemId);
            int tcCount = 1;
            for (String[] tc : testcases) {
                tcModel.addRow(new String[]{String.valueOf(tcCount++), tc[1], tc[2], tc[3]});
            }
            
            JPanel tcPanel;
            if (testcases.isEmpty()) {
                tcPanel = new JPanel(new BorderLayout());
                tcPanel.setBackground(BG);
                JLabel lbl = new JLabel("(Chưa có testcase)");
                lbl.setForeground(MUTED);
                lbl.setFont(BODY_FONT);
                lbl.setHorizontalAlignment(JLabel.CENTER);
                tcPanel.add(lbl, BorderLayout.CENTER);
            } else {
                tcPanel = card("Test Cases (" + testcases.size() + ")", darkScroll(tcTable));
            }
            
            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, contentPanel, tcPanel);
            split.setDividerLocation(600);
            split.setBackground(BG);
            split.setDividerSize(4);
            split.setContinuousLayout(true);
            dlg.add(split, BorderLayout.CENTER);
            
            // Footer
            JButton btnClose = makeBtn("Đóng", ACCENT);
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            footer.setBackground(BG);
            footer.add(btnClose);
            dlg.add(footer, BorderLayout.SOUTH);
            
            btnClose.addActionListener(e -> dlg.dispose());
            
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
        } catch (Exception e) {
            showError("Lỗi tải chi tiết: " + e.getMessage());
        }
    }

    private JPanel makeLabel(String key, String value, int fontSize) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setBackground(BG);
        JLabel lKey = new JLabel(key);
        lKey.setFont(new Font("Tahoma", Font.BOLD, fontSize));
        lKey.setForeground(MUTED);
        JLabel lVal = new JLabel(value);
        lVal.setFont(new Font("Tahoma", Font.PLAIN, fontSize));
        lVal.setForeground(TEXT);
        p.add(lKey);
        p.add(lVal);
        return p;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        try {
            DatabaseManager.initDatabase();
            SwingUtilities.invokeLater(MainApp::new);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Lỗi khởi động: " + e.getMessage());
        }
    }
}
