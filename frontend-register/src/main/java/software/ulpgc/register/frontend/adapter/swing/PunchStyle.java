package software.ulpgc.register.frontend.adapter.swing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class PunchStyle {
    static final Color NAVY = new Color(27, 49, 75);
    static final Color MUTED = new Color(86, 101, 119);
    static final Color GREEN = new Color(25, 111, 84);
    static final Color RED = new Color(151, 47, 37);

    private PunchStyle() {}

    static JLabel text(String value, int style, int size, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    static JLabel label(String text, JTextField target) {
        JLabel label = text(text, Font.PLAIN, 12, MUTED);
        label.setLabelFor(target);
        return label;
    }

    static JTextField field(String name) {
        JTextField field = new JTextField(18);
        field.setName(name);
        field.setFont(font(Font.PLAIN, 15));
        field.setMargin(new Insets(8, 9, 8, 9));
        return field;
    }

    static JButton button(String text, String name, Color color) {
        JButton button = new JButton(text);
        button.setName(name);
        button.setFont(font(Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setMargin(new Insets(14, 16, 14, 16));
        return button;
    }

    static JPanel column() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    static JPanel card() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }
}
