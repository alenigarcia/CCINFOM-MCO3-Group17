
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

    public mainmenu() {
        setTitle("Group 17 - Pregnant Women Health Monitoring System");
        setSize(750, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));

        JLabel title = new JLabel(
                "PREGNANT WOMEN HEALTH MONITORING SYSTEM",
                SwingConstants.CENTER
        );
        title.setFont(new Font("Arial", Font.BOLD, 20));

        JLabel subtitle = new JLabel("MAIN MENU", SwingConstants.CENTER);
        subtitle.setFont(new Font("Arial", Font.PLAIN, 16));

        JPanel headingPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        headingPanel.add(title);
        headingPanel.add(subtitle);

        JPanel membersPanel = new JPanel(new GridLayout(4, 1, 12, 12));

        // MEMBER 1
        membersPanel.add(createMemberPanel("MEMBER 1",
                new String[]{"Woman Register", "Pregnancy Episode Register", "Woman Episode Report"},
                new Runnable[]{
                        () -> openWindow(new WomanRegister()),
                        () -> openWindow(new EpisodeRegister()),
                        () -> openWindow(new WomanEpisodeReport())
                }
        ));

        // MEMBER 2
        membersPanel.add(createMemberPanel("MEMBER 2",
                new String[]{"Facility Register", "Supporting Referrals", "Facility Appointment Participation Report"},
                new Runnable[]{
                        () -> openWindow(new FacilityRegister()),
                        () -> openWindow(new ReferralRegister()),
                        () -> openWindow(new FacilityAppointmentReport())
                }
        ));

        // MEMBER 3
        membersPanel.add(createMemberPanel("MEMBER 3",
                new String[]{"Appointment Register", "Appointment Plan Report"},
                new Runnable[]{
                        () -> openWindow(new AppointmentRegister()),
                        () -> openWindow(new AppointmentPlanReport())
                }
        ));

        // MEMBER 4
        membersPanel.add(createMemberPanel("MEMBER 4",
                new String[]{"Contact Register", "Contact Activity Report"},
                new Runnable[]{
                        () -> openWindow(new ContactRegister()),
                        () -> openWindow(new ContactActivityReport())
                }
        ));

        mainPanel.add(headingPanel, BorderLayout.NORTH);
        mainPanel.add(membersPanel, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel createMemberPanel(
            String memberName,
            String[] buttonNames,
            Runnable[] actions
    ) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(memberName));

        for (int i = 0; i < buttonNames.length; i++) {
            JButton button = new JButton(buttonNames[i]);
            int index = i;
            button.addActionListener(e -> actions[index].run());
            panel.add(button);
        }

        return panel;
    }

    private void openWindow(JFrame window) {
        window.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new mainmenu().setVisible(true);
        });
    }
}
