package com.vgctopcut.gui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.vgctopcut.parsing.StandingsJson;
import com.vgctopcut.parsing.Teams;
import com.vgctopcut.resources.Messages;
import com.vgctopcut.resources.Resources;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.io.File;
import java.io.OutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.prefs.Preferences;

/**
 * Desktop GUI for the batch top-cut generator: load PDF teams and standings (from a .tdf file or OCR)
 * into an editable table, then render the top-cut PNG. Delegates the "load" and "generate" actions to
 * {@link GuiStandings} and {@link GuiGenerateImage} respectively, sharing state via {@link GuiHelpers}.
 */
public class TopcutGui {
    private static final String[] TOUR_TYPES = {
            "WEEKLY", "GRASSROOTS", "PREMIER", "MSS", "REGIONAL", "INTERNATIONAL",
            "WORLDS", "CUP", "CHALLENGE", "OLDREGIONAL", "OLDINTERNATIONAL",
            "GREATBALL", "ULTRABALL", "PREMIERBALL", "MASTERBALL",
    };
    private static final Preferences PREFS = Preferences.userNodeForPackage(TopcutGui.class);
    private static final String PREF_DARK = "darkTheme";

    private final JFrame frame = new JFrame(Messages.get("gui.title"));
    private final JTextField pdfsDirField = new JTextField();
    private final JTextField standingsField = new JTextField();
    private final JTextField tourNameField = new JTextField(Messages.get("gui.default.tourName"));
    private final JTextField formatField = new JTextField(Messages.get("gui.default.format"));
    private final JTextField dateField = new JTextField(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    private final JTextField outputField = new JTextField();
    private final JTextField logoField = new JTextField();
    private final JCheckBox transparentBackgroundCheck = new JCheckBox(Messages.get("gui.field.transparentBackground"));
    private final JComboBox<String> scaleCombo = new JComboBox<>(new String[]{"1x", "2x", "3x", "4x"});
    private final JComboBox<String> tourTypeCombo = new JComboBox<>(TOUR_TYPES);
    private final JComboBox<String> divisionCombo = new JComboBox<>(new String[]{"auto", "junior", "senior", "master"});
    private final RowsTableModel tableModel = new RowsTableModel();
    private final JTable table = new StandingsTable(tableModel);
    private final JTextArea logArea = new JTextArea();
    private final PreviewPanel previewPanel = new PreviewPanel();
    private final JLabel statusLabel = new JLabel(Messages.get("gui.status.ready"));
    private final JLabel countLabel = new JLabel();
    private final JProgressBar progressBar = new JProgressBar();

    private final JButton loadButton = new JButton(Messages.get("gui.button.load"));
    private final JButton generateButton = new JButton(Messages.get("gui.button.generate"));
    // These live in the "More" menu; kept as JButtons because GuiHelpers/GuiStandings toggle them.
    private final JButton saveStandingsButton = new JButton();
    private final JButton openOutputButton = new JButton();
    private final JButton prefetchButton = new JButton();
    private final JMenuItem saveItem = new JMenuItem(Messages.get("gui.button.saveStandings"));
    private final JMenuItem openOutputItem = new JMenuItem(Messages.get("gui.button.openOutput"));
    private final JMenuItem prefetchItem = new JMenuItem(Messages.get("gui.button.prefetch"));

    private JSplitPane work;
    private final GuiHelpers helper;
    private final GuiStandings standings;
    private final GuiGenerateImage generateImage;

    /** Installs the FlatLaf look and feel (light or dark, as last chosen). Call before creating the window. */
    public static void installLookAndFeel() {
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("SplitPaneDivider.style", "plain");
        UIManager.put("TitlePane.unifiedBackground", true);
        if (PREFS.getBoolean(PREF_DARK, true)) FlatDarkLaf.setup();
        else FlatLightLaf.setup();
    }

    /** Builds and shows the main window, wiring up all panels, buttons, and background-task handlers. */
    public TopcutGui() {
        helper = new GuiHelpers(frame, loadButton, generateButton, prefetchButton, tableModel);
        helper.setStatusWidgets(statusLabel, progressBar);
        standings = new GuiStandings(tableModel, pdfsDirField, standingsField, divisionCombo, generateButton, saveStandingsButton, helper);
        generateImage = new GuiGenerateImage(tableModel, tourNameField, formatField,
                dateField, outputField, logoField, transparentBackgroundCheck, scaleCombo, tourTypeCombo,
                divisionCombo, openOutputButton, previewPanel, helper, standings);

        tourTypeCombo.setEditable(true);
        mirrorEnabled(saveStandingsButton, saveItem);
        mirrorEnabled(openOutputButton, openOutputItem);
        mirrorEnabled(prefetchButton, prefetchItem);
        openOutputButton.setEnabled(false);
        generateButton.setEnabled(false);
        saveStandingsButton.setEnabled(false);

        redirectSystemOutToLog();
        buildLayout();
        wireActions();
        updateCount();

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000, 640));
        frame.setSize(1320, 860);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        // The table card's long subtitle inflates its preferred width; start with an even split instead.
        SwingUtilities.invokeLater(() -> work.setDividerLocation(0.5));
    }

    /** Keeps a menu item's enabled state in step with the (hidden) button the helpers toggle. */
    private static void mirrorEnabled(JButton source, JMenuItem target) {
        target.setEnabled(source.isEnabled());
        source.addPropertyChangeListener("enabled", e -> target.setEnabled(source.isEnabled()));
    }

    // ---------------------------------------------------------------- layout

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);

        JScrollPane sidebar = new JScrollPane(buildSidebar());
        sidebar.setBorder(divider(0, 0, 0, 1));
        sidebar.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebar.setPreferredSize(new Dimension(360, 100));

        work = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildTableCard(), buildPreviewCard());
        work.setResizeWeight(0.5);
        work.setBorder(null);
        work.setContinuousLayout(true);

        JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, work, buildLogPanel());
        vertical.setResizeWeight(1.0);
        vertical.setBorder(null);
        vertical.setContinuousLayout(true);

        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(new EmptyBorder(12, 12, 0, 12));
        center.add(vertical, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        frame.setContentPane(root);
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBorder(BorderFactory.createCompoundBorder(
                divider(0, 0, 1, 0), new EmptyBorder(12, 18, 12, 14)));

        JLabel title = new JLabel(Messages.get("gui.title"));
        title.putClientProperty(FlatClientProperties.STYLE_CLASS, "h2");
        JLabel subtitle = new JLabel(Messages.get("gui.subtitle"));
        subtitle.putClientProperty(FlatClientProperties.STYLE, "foreground: $Label.disabledForeground");
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        loadButton.setText("1.  " + Messages.get("gui.button.load"));
        generateButton.setText("2.  " + Messages.get("gui.button.generate"));
        generateButton.putClientProperty(FlatClientProperties.STYLE,
                "background: $Button.default.background; foreground: $Button.default.foreground;"
                        + "borderColor: $Button.default.borderColor; font: bold");
        for (JButton b : new JButton[]{loadButton, generateButton}) {
            b.putClientProperty(FlatClientProperties.STYLE_CLASS, "large");
            b.setMargin(new Insets(6, 16, 6, 16));
        }

        JButton more = new JButton(Messages.get("gui.button.more") + "  ▾");
        JPopupMenu menu = buildMoreMenu();
        more.addActionListener(e -> menu.show(more, 0, more.getHeight()));

        JToggleButton theme = new JToggleButton(FlatLaf.isLafDark() ? "☀" : "☾");
        theme.setToolTipText(Messages.get("gui.button.theme"));
        theme.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        theme.setFont(theme.getFont().deriveFont(16f));
        theme.addActionListener(e -> toggleTheme(theme));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(loadButton);
        actions.add(generateButton);
        actions.add(more);
        actions.add(theme);
        JPanel actionsWrap = new JPanel(new GridBagLayout());
        actionsWrap.setOpaque(false);
        actionsWrap.add(actions);
        header.add(actionsWrap, BorderLayout.EAST);
        return header;
    }

    private JPopupMenu buildMoreMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem openJson = new JMenuItem(Messages.get("gui.button.loadJson"));
        openJson.addActionListener(e -> onLoadJson());
        saveItem.addActionListener(e -> onSaveStandings());
        openOutputItem.addActionListener(e -> generateImage.openOutputFolder());
        JMenuItem rename = new JMenuItem(Messages.get("gui.button.renamePdfs"));
        rename.addActionListener(e -> onRenamePdfs());
        prefetchItem.addActionListener(e -> onPrefetchAll());
        prefetchItem.setToolTipText(Messages.get("gui.tooltip.prefetch"));

        menu.add(openJson);
        menu.add(saveItem);
        menu.addSeparator();
        menu.add(openOutputItem);
        menu.addSeparator();
        menu.add(rename);
        menu.add(prefetchItem);
        return menu;
    }

    private void toggleTheme(JToggleButton button) {
        boolean dark = !FlatLaf.isLafDark();
        PREFS.putBoolean(PREF_DARK, dark);
        if (dark) FlatDarkLaf.setup();
        else FlatLightLaf.setup();
        FlatLaf.updateUI();
        button.setText(dark ? "☀" : "☾");
        frame.repaint();
    }

    /** A one-pixel divider line that reads the theme's border color at paint time (survives theme switches). */
    private static javax.swing.border.Border divider(int top, int left, int bottom, int right) {
        return new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                g.setColor(UIManager.getColor("Component.borderColor"));
                if (top > 0) g.fillRect(x, y, w, 1);
                if (bottom > 0) g.fillRect(x, y + h - 1, w, 1);
                if (left > 0) g.fillRect(x, y, 1, h);
                if (right > 0) g.fillRect(x + w - 1, y, 1, h);
            }

            @Override
            public Insets getBorderInsets(Component c) {
                return new Insets(top, left, bottom, right);
            }
        };
    }

    private JComponent buildSidebar() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(14, 18, 18, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        Row r = new Row(panel, c);

        r.section(Messages.get("gui.section.sources"), true);
        r.field(Messages.get("gui.field.pdfsDir"), fileField(pdfsDirField, true, "gui.placeholder.pdfsDir"));
        r.field(Messages.get("gui.field.standings"), fileField(standingsField, false, "gui.placeholder.standings"));

        r.section(Messages.get("gui.section.tournament"), false);
        r.field(Messages.get("gui.field.tourName"), tourNameField);
        r.field(Messages.get("gui.field.format"), formatField);
        dateField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, Messages.get("gui.placeholder.date"));
        r.field(Messages.get("gui.field.date"), dateField);
        r.pair(Messages.get("gui.field.tourType"), tourTypeCombo, Messages.get("gui.field.division"), divisionCombo);

        r.section(Messages.get("gui.section.output"), false);
        r.field(Messages.get("gui.field.output"), fileField(outputField, false, "gui.placeholder.output"));
        r.field(Messages.get("gui.field.logo"), fileField(logoField, false, "gui.placeholder.logo"));
        r.pair(Messages.get("gui.field.resolution"), scaleCombo, " ", transparentBackgroundCheck);

        c.gridy = r.y;
        c.weighty = 1;
        panel.add(Box.createGlue(), c);
        return panel;
    }

    /** Sequential GridBag helper for the sidebar: stacked label-over-field rows and section headers. */
    private static final class Row {
        final JPanel panel;
        final GridBagConstraints c;
        int y = 0;

        Row(JPanel panel, GridBagConstraints c) {
            this.panel = panel;
            this.c = c;
        }

        void section(String text, boolean first) {
            JLabel label = new JLabel(text.toUpperCase());
            label.putClientProperty(FlatClientProperties.STYLE, "font: bold -1; foreground: $Component.accentColor");
            c.gridy = y++;
            c.gridx = 0;
            c.gridwidth = 2;
            c.insets = new Insets(first ? 0 : 22, 0, 6, 0);
            panel.add(label, c);
            c.gridy = y++;
            c.insets = new Insets(0, 0, 6, 0);
            panel.add(new JSeparator(), c);
        }

        void field(String label, JComponent field) {
            c.gridx = 0;
            c.gridwidth = 2;
            c.gridy = y++;
            c.insets = new Insets(6, 0, 3, 0);
            panel.add(caption(label), c);
            c.gridy = y++;
            c.insets = new Insets(0, 0, 0, 0);
            panel.add(field, c);
        }

        void pair(String l1, JComponent f1, String l2, JComponent f2) {
            c.gridwidth = 1;
            c.gridy = y++;
            c.insets = new Insets(6, 0, 3, 6);
            c.gridx = 0;
            panel.add(caption(l1), c);
            c.gridx = 1;
            c.insets = new Insets(6, 6, 3, 0);
            panel.add(caption(l2), c);
            c.gridy = y++;
            c.gridx = 0;
            c.insets = new Insets(0, 0, 0, 6);
            panel.add(f1, c);
            c.gridx = 1;
            c.insets = new Insets(0, 6, 0, 0);
            panel.add(f2, c);
            c.gridwidth = 2;
        }

        private static JLabel caption(String text) {
            JLabel l = new JLabel(text);
            l.putClientProperty(FlatClientProperties.STYLE, "font: -1; foreground: $Label.disabledForeground");
            return l;
        }
    }

    /** Puts a "…" browse button inside the text field (trailing) and sets its placeholder. */
    private JTextField fileField(JTextField field, boolean directory, String placeholderKey) {
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, Messages.get(placeholderKey));
        JButton browse = new JButton("…");
        browse.setToolTipText(Messages.get("gui.button.browse"));
        browse.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        browse.setFocusable(false);
        browse.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        browse.addActionListener(e -> browseFor(field, directory));
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, browse);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        return field;
    }

    private void browseFor(JTextField field, boolean directory) {
        JFileChooser chooser = new JFileChooser();
        boolean save = false;
        if (directory) {
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        } else if (field == standingsField) {
            chooser.setFileFilter(new FileNameExtensionFilter(
                    Messages.get("gui.filter.standings"), "jpg", "jpeg", "png", "bmp", "gif", "tdf", "json"));
        } else if (field == outputField) {
            chooser.setFileFilter(new FileNameExtensionFilter(Messages.get("gui.filter.png"), "png"));
            save = true;
        } else if (field == logoField) {
            chooser.setFileFilter(new FileNameExtensionFilter(
                    Messages.get("gui.filter.image"), "jpg", "jpeg", "png", "bmp", "gif"));
        }
        if (!field.getText().isBlank()) {
            File current = new File(field.getText());
            if (current.isDirectory()) chooser.setCurrentDirectory(current);
            else if (current.getParentFile() != null && current.getParentFile().isDirectory())
                chooser.setCurrentDirectory(current.getParentFile());
        } else if (!pdfsDirField.getText().isBlank() && new File(pdfsDirField.getText()).isDirectory()) {
            chooser.setCurrentDirectory(new File(pdfsDirField.getText()));
        }
        int result = save ? chooser.showSaveDialog(frame) : chooser.showOpenDialog(frame);
        if (result == JFileChooser.APPROVE_OPTION) {
            String path = chooser.getSelectedFile().getAbsolutePath();
            if (save && !path.toLowerCase().endsWith(".png")) path += ".png";
            field.setText(path);
        }
    }

    private JComponent card(String title, String subtitle, JComponent body, JComponent trailing) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(0, 0, 12, 0));
        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        JLabel t = new JLabel(title);
        t.putClientProperty(FlatClientProperties.STYLE_CLASS, "h3");
        JPanel texts = new JPanel(new BorderLayout(8, 0));
        texts.setOpaque(false);
        texts.add(t, BorderLayout.WEST);
        if (subtitle != null) {
            JLabel s = new JLabel(subtitle);
            s.putClientProperty(FlatClientProperties.STYLE, "font: -1; foreground: $Label.disabledForeground");
            texts.add(s, BorderLayout.SOUTH);
        }
        head.add(texts, BorderLayout.CENTER);
        if (trailing != null) head.add(trailing, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildTableCard() {
        TableColumnModel cols = table.getColumnModel();
        cols.getColumn(0).setMinWidth(44);
        cols.getColumn(0).setMaxWidth(52);
        cols.getColumn(2).setMinWidth(90);
        cols.getColumn(2).setMaxWidth(130);
        JScrollPane scroll = new JScrollPane(table);
        scroll.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        scroll.setPreferredSize(new Dimension(420, 400));

        JToolBar tools = new JToolBar();
        tools.setFloatable(false);
        tools.setOpaque(false);
        tools.add(toolButton("↑", "gui.button.moveUp", () -> tableModel.moveSelected(table, -1)));
        tools.add(toolButton("↓", "gui.button.moveDown", () -> tableModel.moveSelected(table, 1)));
        tools.addSeparator();
        tools.add(toolButton("+", "gui.button.addRow", () -> {
            tableModel.addRow();
            int last = tableModel.getRowCount() - 1;
            table.setRowSelectionInterval(last, last);
            table.scrollRectToVisible(table.getCellRect(last, 1, true));
            table.editCellAt(last, 1);
            table.getEditorComponent().requestFocusInWindow();
        }));
        tools.add(toolButton("−", "gui.button.removeRow", () -> tableModel.removeSelected(table)));
        countLabel.putClientProperty(FlatClientProperties.STYLE, "foreground: $Label.disabledForeground");
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        trailing.setOpaque(false);
        trailing.add(countLabel);
        trailing.add(tools);

        return card(Messages.get("gui.table.title"), Messages.get("gui.table.subtitle"), scroll, trailing);
    }

    private static JButton toolButton(String glyph, String tooltipKey, Runnable action) {
        JButton b = new JButton(glyph);
        b.setToolTipText(Messages.get(tooltipKey));
        b.setFont(b.getFont().deriveFont(Font.BOLD, b.getFont().getSize2D() + 2f));
        b.setFocusable(false);
        b.addActionListener(e -> action.run());
        return b;
    }

    private JComponent buildPreviewCard() {
        JPanel holder = new JPanel(new BorderLayout());
        holder.putClientProperty(FlatClientProperties.STYLE,
                "background: darken($Panel.background,3%); border: 1,1,1,1,$Component.borderColor,1,10");
        holder.add(previewPanel, BorderLayout.CENTER);
        return card(Messages.get("gui.border.preview"), Messages.get("gui.preview.hint"), holder, null);
    }

    private JComponent buildLogPanel() {
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.putClientProperty(FlatClientProperties.STYLE, "font: $monospaced.font; background: $Panel.background");
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setMargin(new Insets(6, 8, 6, 8));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        scroll.setPreferredSize(new Dimension(100, 110));
        scroll.setMinimumSize(new Dimension(100, 60));
        JComponent card = card(Messages.get("gui.border.log"), null, scroll, null);
        card.setBorder(new EmptyBorder(8, 0, 12, 0));
        return card;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBorder(BorderFactory.createCompoundBorder(
                divider(1, 0, 0, 0), new EmptyBorder(5, 14, 5, 14)));
        statusLabel.putClientProperty(FlatClientProperties.STYLE, "font: -1");
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(180, 6));
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(progressBar);
        bar.add(statusLabel, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void updateCount() {
        int n = tableModel.getRowCount();
        countLabel.setText(n == 0 ? "" : Messages.get("gui.status.players", n));
    }

    // ---------------------------------------------------------------- table

    /** Standings table: highlights incomplete rows in red, centers the rank, and shows a hint when empty. */
    private static final class StandingsTable extends JTable {
        StandingsTable(RowsTableModel model) {
            super(model);
            setRowHeight(30);
            setFillsViewportHeight(true);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            putClientProperty("terminateEditOnFocusLost", true);
            getTableHeader().setReorderingAllowed(false);
            setDefaultRenderer(Object.class, new Renderer());
            setDefaultRenderer(Integer.class, new Renderer());
        }

        @Override
        public void tableChanged(TableModelEvent e) {
            super.tableChanged(e);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() > 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(UIManager.getColor("Label.disabledForeground"));
            String text = Messages.get("gui.table.empty");
            FontMetrics fm = g2.getFontMetrics();
            int x = Math.max(12, (getWidth() - fm.stringWidth(text)) / 2);
            g2.drawString(text, x, getHeight() / 2);
            g2.dispose();
        }

        private final class Renderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column == 0 ? CENTER : (column == 2 ? CENTER : LEFT));
                Object name = getModel().getValueAt(row, 1), record = getModel().getValueAt(row, 2);
                boolean incomplete = isBlank(name) || isBlank(record);
                if (!selected) {
                    Color bg = t.getBackground();
                    if (incomplete) {
                        Color red = new Color(0xE5484D);
                        bg = blend(bg, red, FlatLaf.isLafDark() ? 0.28 : 0.16);
                    } else if (row % 2 == 1) {
                        bg = blend(bg, t.getForeground(), 0.035);
                    }
                    setBackground(bg);
                    setForeground(column == 0 ? UIManager.getColor("Label.disabledForeground") : t.getForeground());
                }
                setFont(column == 0 ? getFont().deriveFont(Font.BOLD) : t.getFont());
                return this;
            }
        }

        private static boolean isBlank(Object o) {
            return o == null || o.toString().isBlank();
        }

        private static Color blend(Color a, Color b, double t) {
            return new Color(
                    (int) Math.round(a.getRed() * (1 - t) + b.getRed() * t),
                    (int) Math.round(a.getGreen() * (1 - t) + b.getGreen() * t),
                    (int) Math.round(a.getBlue() * (1 - t) + b.getBlue() * t));
        }
    }

    // ---------------------------------------------------------------- log

    private void redirectSystemOutToLog() {
        PrintStream original = System.out;
        OutputStream teeStream = new OutputStream() {
            private final java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();

            @Override
            public void write(int b) {
                original.write(b);
                if (b == '\n') {
                    String line = buf.toString(java.nio.charset.StandardCharsets.UTF_8);
                    buf.reset();
                    SwingUtilities.invokeLater(() -> appendLog(line));
                } else {
                    buf.write(b);
                }
            }
        };
        System.setOut(new PrintStream(teeStream, true, java.nio.charset.StandardCharsets.UTF_8));
    }

    private void appendLog(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
        if (!line.isBlank()) statusLabel.setText(line.strip());
    }

    // ---------------------------------------------------------------- actions

    private void wireActions() {
        loadButton.addActionListener(e -> standings.onLoadStandings());
        generateButton.addActionListener(e -> generateImage.onGenerate());
        tableModel.addTableModelListener(e -> updateCount());
        standings.setSessionListener(this::applyTournamentFields);
    }

    private void onRenamePdfs() {
        String pdfsDirText = pdfsDirField.getText().strip();
        if (pdfsDirText.isEmpty()) {
            helper.showError(Messages.get("gui.error.pickFolderAndFile"));
            return;
        }
        File pdfsDir = new File(pdfsDirText);
        if (!pdfsDir.isDirectory()) {
            helper.showError(Messages.get("gui.error.notFolder", pdfsDir));
            return;
        }

        helper.setBusy(true, Messages.get("gui.log.renamingPdfs"));
        helper.runInBackground(() -> {
            for (String line : Teams.renamePdfsByPlayerName(pdfsDir)) {
                System.out.println(line);
            }
            return null;
        }, "Rename PDFs");
    }

    private void onSaveStandings() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogType(JFileChooser.SAVE_DIALOG);
        chooser.setFileFilter(new FileNameExtensionFilter(Messages.get("gui.filter.json"), "json"));
        chooser.setSelectedFile(new File(tourNameField.getText().strip() + ".standings.json"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;

        File selected = chooser.getSelectedFile();
        if (!selected.getName().toLowerCase().endsWith(".json")) {
            selected = new File(selected.getPath() + ".json");
        }

        java.util.List<StandingsJson.Row> players = new ArrayList<>();
        for (RowData r : tableModel.getRows()) players.add(new StandingsJson.Row(r.getName(), r.getRecord()));

        StandingsJson.Session session = new StandingsJson.Session(
                pdfsDirField.getText().strip(), standingsField.getText().strip(),
                tourNameField.getText().strip(), formatField.getText().strip(), dateField.getText().strip(),
                (String) tourTypeCombo.getSelectedItem(), (String) divisionCombo.getSelectedItem(),
                outputField.getText().strip(), logoField.getText().strip(),
                transparentBackgroundCheck.isSelected(), GuiGenerateImage.parseScale((String) scaleCombo.getSelectedItem()),
                players
        );

        try {
            StandingsJson.writeSession(session, selected);
            System.out.println(Messages.get("gui.log.wroteStandings", selected.getAbsolutePath()));
        } catch (java.io.IOException e) {
            helper.showError(Messages.get("gui.error.saveStandings", e.getMessage()));
        }
    }

    private void onLoadJson() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(Messages.get("gui.filter.json"), "json"));
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;

        try {
            StandingsJson.Session session = StandingsJson.readSession(chooser.getSelectedFile());

            if (!session.pdfsDir().isEmpty()) pdfsDirField.setText(session.pdfsDir());
            if (!session.standingsPath().isEmpty()) standingsField.setText(session.standingsPath());
            applyTournamentFields(session);
            if (!session.division().isEmpty()) divisionCombo.setSelectedItem(session.division());
            transparentBackgroundCheck.setSelected(session.transparentBackground());
            scaleCombo.setSelectedItem(session.scale() + "x");

            java.util.List<RowData> rows = new ArrayList<>();
            for (StandingsJson.Row r : session.players()) {
                rows.add(new RowData(r.name(), r.record() == null ? "" : r.record()));
            }
            tableModel.setRows(rows);
            saveStandingsButton.setEnabled(true);

            System.out.println(Messages.get("gui.log.readJsonPlayers", rows.size(), chooser.getSelectedFile()));
            standings.reloadTeams(session.pdfsDir().isEmpty() ? null : new File(session.pdfsDir()));
        } catch (java.io.IOException e) {
            helper.showError(Messages.get("gui.error.loadJson", e.getMessage()));
        }
    }

    /** Fills name/format/date/type/output/logo from a JSON session; blank values leave the field untouched. */
    private void applyTournamentFields(StandingsJson.Session session) {
        if (!session.tourName().isEmpty()) tourNameField.setText(session.tourName());
        if (!session.format().isEmpty()) formatField.setText(session.format());
        if (!session.date().isEmpty()) dateField.setText(session.date());
        if (!session.tourType().isEmpty()) tourTypeCombo.setSelectedItem(session.tourType());
        if (!session.outputPath().isEmpty()) outputField.setText(session.outputPath());
        if (!session.logo().isEmpty()) logoField.setText(session.logo());
    }

    private void onPrefetchAll() {
        int confirm = JOptionPane.showConfirmDialog(frame,
                Messages.get("gui.dialog.prefetchConfirm"),
                Messages.get("gui.dialog.prefetchTitle"), JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        prefetchButton.setEnabled(false);
        helper.setBusy(true, Messages.get("gui.log.prefetchingAll"));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Resources.prefetchAllSprites();
                return null;
            }

            @Override
            protected void done() {
                helper.setBusy(false, null);
                prefetchButton.setEnabled(true);
                try {
                    get();
                    System.out.println(Messages.get("gui.log.prefetchComplete"));
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    System.out.println(Messages.get("gui.log.prefetchFailed", cause.getMessage()));
                }
            }
        }.execute();
    }
}
