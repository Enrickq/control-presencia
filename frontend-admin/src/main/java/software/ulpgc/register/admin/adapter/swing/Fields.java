package software.ulpgc.register.admin.adapter.swing;

import javax.swing.*;
import java.awt.*;

final class Fields {
    private final JPanel panel = new JPanel(new GridBagLayout());

    Fields() {
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    JPanel component() {
        return panel;
    }

    void row(String title, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = panel.getComponentCount() / 2;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.LINE_START;
        c.gridx = 0;
        JLabel label = new JLabel(title);
        label.setLabelFor(field);
        panel.add(label, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(field, c);
    }
}
