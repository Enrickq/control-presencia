package software.ulpgc.register.frontend.adapter.swing;

import javax.swing.*;
import java.awt.*;

record PunchSection(String title, Input first, Input second) {
    record Input(String label, JTextField field) {}

    JPanel build() {
        JPanel card = PunchStyle.card();
        card.add(PunchStyle.text(title, Font.BOLD, 16, PunchStyle.NAVY), at(0, 0, 2, new Insets(0, 0, 12, 0)));
        place(card, first, 0);
        place(card, second, 1);
        return card;
    }

    private static void place(JPanel card, Input input, int column) {
        int gap = column == 0 ? 12 : 0;
        card.add(PunchStyle.label(input.label(), input.field()), at(column, 1, 1, new Insets(0, 0, 6, gap)));
        card.add(input.field(), at(column, 2, 1, new Insets(0, 0, 0, gap)));
    }

    private static GridBagConstraints at(int x, int y, int width, Insets insets) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = x;
        cell.gridy = y;
        cell.gridwidth = width;
        cell.weightx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = insets;
        return cell;
    }
}
