
package mainmenu;

import member1.database.woman.WomanRegister;
import member1.database.episode.EpisodeRegister;
import member1.database.report.WomanEpisodeReport;

import member2.database.facility.FacilityRegister;
import member2.database.referral.ReferralRegister;
import member2.database.report.FacilityAppointmentReport;

import member3.database.appointment.AppointmentRegister;
import member3.database.report.AppointmentPlanReport;

import member4.database.contact.ContactRegister;
import member4.database.report.ContactActivityReport;

import javax.swing.*;
import java.awt.*;

public class mainmenu extends JFrame {

    // ---------- Color palette (sage green, cream, white, dark green) ----------
    private static final Color DARK_GREEN = new Color(0x1F3B2D); // header band, titles, button text
    private static final Color SAGE       = new Color(0x7E9F80); // logo, accents, hover outline
    private static final Color SAGE_DARK  = new Color(0x4F6F53); // "MEMBER" labels, focus outline
    private static final Color SAGE_LIGHT = new Color(0xE5EEE2); // button hover, member label pill
    private static final Color SAGE_PRESS = new Color(0xD3E2CF); // button pressed
    private static final Color SAGE_TEXT  = new Color(0xC9DBC6); // subtitle text on dark green
    private static final Color CREAM      = new Color(0xF6F2E8); // window background
    private static final Color BUTTON_BG  = new Color(0xF8FAF6); // button normal state
    private static final Color BORDER     = new Color(0xDCE5D8); // card and button borders
    private static final Color MUTED_TEXT = new Color(0x6B7A6E); // footer text

    // ---------- Fonts ----------
    private static final String FONT_NAME = pickFontName();
    private static final Font TITLE_FONT      = new Font(FONT_NAME, Font.BOLD, 22);
    private static final Font SUBTITLE_FONT   = new Font(FONT_NAME, Font.PLAIN, 14);
    private static final Font CARD_TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 17);
    private static final Font LABEL_FONT      = new Font(FONT_NAME, Font.BOLD, 11);
    private static final Font BUTTON_FONT     = new Font(FONT_NAME, Font.PLAIN, 14);
    private static final Font FOOTER_FONT     = new Font(FONT_NAME, Font.PLAIN, 12);

    public mainmenu() {
        setTitle("Group 17 - Pregnant Women Health Monitoring System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(CREAM);

        // 2 x 2 grid: one card per member
        JPanel membersPanel = new JPanel(new GridLayout(2, 2, 18, 18));
        membersPanel.setOpaque(false);
        membersPanel.setBorder(BorderFactory.createEmptyBorder(24, 28, 10, 28));

        // MEMBER 1
        membersPanel.add(createMemberPanel("MEMBER 1", "Women & Pregnancy Episodes",
                new String[]{"Woman Register", "Pregnancy Episode Register", "Woman Episode Report"},
                new Runnable[]{
                        () -> openWindow(new WomanRegister()),
                        () -> openWindow(new EpisodeRegister()),
                        () -> openWindow(new WomanEpisodeReport())
                }
        ));

        // MEMBER 2
        membersPanel.add(createMemberPanel("MEMBER 2", "Facilities & Referrals",
                new String[]{"Facility Register", "Supporting Referrals", "Facility Appointment Participation Report"},
                new Runnable[]{
                        () -> openWindow(new FacilityRegister()),
                        () -> openWindow(new ReferralRegister()),
                        () -> openWindow(new FacilityAppointmentReport())
                }
        ));

        // MEMBER 3
        membersPanel.add(createMemberPanel("MEMBER 3", "Appointments",
                new String[]{"Appointment Register", "Appointment Plan Report"},
                new Runnable[]{
                        () -> openWindow(new AppointmentRegister()),
                        () -> openWindow(new AppointmentPlanReport())
                }
        ));

        // MEMBER 4
        membersPanel.add(createMemberPanel("MEMBER 4", "Contacts",
                new String[]{"Contact Register", "Contact Activity Report"},
                new Runnable[]{
                        () -> openWindow(new ContactRegister()),
                        () -> openWindow(new ContactActivityReport())
                }
        ));

        mainPanel.add(createHeader(), BorderLayout.NORTH);
        mainPanel.add(membersPanel, BorderLayout.CENTER);
        mainPanel.add(createFooter(), BorderLayout.SOUTH);

        add(mainPanel);

        pack();                     // size the window to fit all text, so nothing is clipped
        setMinimumSize(getSize());  // the window cannot be shrunk smaller than that
        setLocationRelativeTo(null);
    }

    // Dark green band at the top with the logo, title and subtitle
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(DARK_GREEN);
        header.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));

        JLabel title = new JLabel("Pregnant Women Health Monitoring System");
        title.setFont(TITLE_FONT);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Main Menu  |  CCINFOM Group 17");
        subtitle.setFont(SUBTITLE_FONT);
        subtitle.setForeground(SAGE_TEXT);

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        textPanel.setOpaque(false);
        textPanel.add(title);
        textPanel.add(subtitle);

        header.add(new Logo(), BorderLayout.WEST);
        header.add(textPanel, BorderLayout.CENTER);
        return header;
    }

    // Small hint text at the bottom of the window
    private JPanel createFooter() {
        JLabel hint = new JLabel("Click a module to open it in a new window.", SwingConstants.CENTER);
        hint.setFont(FOOTER_FONT);
        hint.setForeground(MUTED_TEXT);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(6, 28, 16, 28));
        footer.add(hint, BorderLayout.CENTER);
        return footer;
    }

    // One white card per member: "MEMBER X" label, section title, then the buttons
    private JPanel createMemberPanel(
            String memberName,
            String sectionTitle,
            String[] buttonNames,
            Runnable[] actions
    ) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));

        // "MEMBER X" shown as a small sage pill
        JLabel memberLabel = new JLabel(memberName);
        memberLabel.setFont(LABEL_FONT);
        memberLabel.setForeground(SAGE_DARK);
        memberLabel.setOpaque(true);
        memberLabel.setBackground(SAGE_LIGHT);
        memberLabel.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));

        JPanel pillHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pillHolder.setOpaque(false);
        pillHolder.add(memberLabel);

        JLabel titleLabel = new JLabel(sectionTitle);
        titleLabel.setFont(CARD_TITLE_FONT);
        titleLabel.setForeground(DARK_GREEN);

        JPanel cardHeader = new JPanel(new BorderLayout(0, 8));
        cardHeader.setOpaque(false);
        cardHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),   // thin divider line
                BorderFactory.createEmptyBorder(0, 0, 12, 0)));
        cardHeader.add(pillHolder, BorderLayout.NORTH);
        cardHeader.add(titleLabel, BorderLayout.CENTER);

        // Buttons stacked vertically, all the same size
        JPanel buttonList = new JPanel(new GridLayout(0, 1, 0, 10));
        buttonList.setOpaque(false);

        for (int i = 0; i < buttonNames.length; i++) {
            JButton button = new MenuButton(buttonNames[i]);
            int index = i;
            button.addActionListener(e -> actions[index].run());
            buttonList.add(button);
        }

        // Keep the buttons at their normal height; any extra space stays below them
        JPanel buttonHolder = new JPanel(new BorderLayout());
        buttonHolder.setOpaque(false);
        buttonHolder.add(buttonList, BorderLayout.NORTH);

        card.add(cardHeader, BorderLayout.NORTH);
        card.add(buttonHolder, BorderLayout.CENTER);
        return card;
    }

    private void openWindow(JFrame window) {
        window.setVisible(true);
    }

    // Uses the nicest font available: Segoe UI (Windows), Helvetica Neue (Mac), else Arial / SansSerif
    private static String pickFontName() {
        String[] preferred = {"Segoe UI", "Helvetica Neue", "Arial"};
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();

        for (String name : preferred) {
            for (String font : installed) {
                if (font.equalsIgnoreCase(name)) {
                    return name;
                }
            }
        }
        return "SansSerif";
    }

    // ---------- Custom components ----------

    // A white panel with rounded corners and a light border (used for the member cards)
    private static class RoundedPanel extends JPanel {
        RoundedPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false); // we paint our own background below
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
        }
    }

    // A rounded button that changes color when the mouse hovers over it or presses it
    private static class MenuButton extends JButton {
        MenuButton(String text) {
            super(text);
            setFont(BUTTON_FONT);
            setForeground(DARK_GREEN);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 40)); // right side leaves room for the arrow
            setContentAreaFilled(false); // turn off the default look (same result on Mac and Windows)
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);    // lets getModel().isRollover() detect hovering
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Pick colors based on the button's state
            Color fill = BUTTON_BG;
            Color outline = BORDER;
            if (getModel().isPressed()) {
                fill = SAGE_PRESS;
                outline = SAGE;
            } else if (getModel().isRollover()) {
                fill = SAGE_LIGHT;
                outline = SAGE;
            }
            if (isFocusOwner()) {
                outline = SAGE_DARK; // visible outline when using the keyboard (Tab key)
            }

            // Rounded background and border
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

            // Small arrow on the right side
            g2.setColor(getModel().isRollover() ? SAGE_DARK : SAGE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int x = getWidth() - 24;
            int y = getHeight() / 2;
            g2.drawLine(x, y - 5, x + 5, y);
            g2.drawLine(x + 5, y, x, y + 5);
            g2.dispose();

            super.paintComponent(g); // draws the button text on top
        }
    }

    // Simple healthcare logo: a white cross on a sage circle
    private static class Logo extends JComponent {
        Logo() {
            setPreferredSize(new Dimension(52, 52));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int top = (getHeight() - 52) / 2; // center the circle vertically

            g2.setColor(SAGE);
            g2.fillOval(0, top, 52, 52);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(21, top + 12, 10, 28, 4, 4); // vertical bar of the cross
            g2.fillRoundRect(12, top + 21, 28, 10, 4, 4); // horizontal bar of the cross
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new mainmenu().setVisible(true);
        });
    }
}