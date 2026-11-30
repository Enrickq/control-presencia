package software.ulpgc.register.frontend.adapter.swing;

import software.ulpgc.register.frontend.application.PresenceController;
import software.ulpgc.register.frontend.application.PunchController;
import software.ulpgc.register.frontend.model.CurrentPresence;
import software.ulpgc.register.frontend.model.PunchReceipt;
import software.ulpgc.register.frontend.model.PunchType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static software.ulpgc.register.frontend.adapter.swing.PunchStyle.*;
import software.ulpgc.register.frontend.adapter.swing.PunchSection.Input;

public final class PunchPanel implements PunchController.View, PresenceController.View {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    private final JPanel panel = new JPanel(new BorderLayout(0, 20));
    private final JTextField employeeId = field("employeeId");
    private final JTextField employeeName = field("employeeName");
    private final JTextField placeId = field("placeId");
    private final JTextField placeName = field("placeName");
    private final JButton entry = button("Registrar entrada", "entry", GREEN);
    private final JButton exit = button("Registrar salida", "exit", NAVY);
    private final JButton presence = button("Ver estado actual", "presence", MUTED);
    private final JTextArea status = new JTextArea(5, 40);

    public PunchPanel() {
        panel.setBackground(new Color(244, 247, 250));
        panel.setBorder(new EmptyBorder(28, 32, 26, 32));
        panel.add(heading(), BorderLayout.NORTH);
        panel.add(form(), BorderLayout.CENTER);
        panel.add(result(), BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(650, 650));
    }

    public JComponent component() {
        return panel;
    }

    private JPanel heading() {
        JPanel heading = column();
        heading.add(text("Control de presencia", Font.BOLD, 28, NAVY));
        heading.add(Box.createVerticalStrut(6));
        heading.add(text("Registra tu entrada o salida del centro de trabajo.", Font.PLAIN, 14, MUTED));
        return heading;
    }

    private JPanel form() {
        JPanel content = column();
        content.add(new PunchSection("Empleado", new Input("Identificador del empleado", employeeId),
                new Input("Nombre del empleado", employeeName)).build());
        content.add(Box.createVerticalStrut(16));
        content.add(new PunchSection("Centro de trabajo", new Input("Identificador del centro", placeId),
                new Input("Nombre del centro", placeName)).build());
        content.add(Box.createVerticalStrut(20));
        content.add(actions());
        return content;
    }

    private JPanel actions() {
        JPanel actions = new JPanel(new GridLayout(1, 3, 12, 0));
        actions.setOpaque(false);
        actions.add(entry);
        actions.add(exit);
        actions.add(presence);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        return actions;
    }

    private JScrollPane result() {
        styleStatus();
        JScrollPane result = new JScrollPane(status,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        result.setBorder(BorderFactory.createEmptyBorder());
        result.setPreferredSize(new Dimension(580, 128));
        return result;
    }

    private void styleStatus() {
        status.setName("status");
        status.setEditable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(font(Font.PLAIN, 14));
        status.setBackground(Color.WHITE);
        status.setForeground(MUTED);
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(216, 226, 235)),
                new EmptyBorder(12, 14, 12, 14)));
        status.getAccessibleContext().setAccessibleName("Resultado del fichaje");
        status.setText("Completa los cuatro campos y elige entrada o salida.\n"
                + "La hora del fichaje se asigna en el servidor.");
    }

    public void bind(PunchController controller) {
        entry.addActionListener(event -> submit(controller, PunchType.IN));
        exit.addActionListener(event -> submit(controller, PunchType.OUT));
    }

    public void bind(PresenceController controller) {
        presence.addActionListener(event -> controller.check(employeeId.getText()));
    }

    @Override
    public void showPresence(CurrentPresence current) {
        status.setForeground(current.inside() ? GREEN : NAVY);
        status.setText(current.describe());
        status.setCaretPosition(0);
    }

    private void submit(PunchController controller, PunchType type) {
        controller.submit(employeeId.getText(), employeeName.getText(),
                placeId.getText(), placeName.getText(), type);
    }

    @Override
    public void setBusy(boolean busy) {
        List.of(employeeId, employeeName, placeId, placeName, entry, exit, presence)
                .forEach(component -> component.setEnabled(!busy));
        if (busy) {
            status.setForeground(MUTED);
            status.setText("Enviando el fichaje…\nEspera la confirmación antes de cerrar la ventana.");
        }
    }

    @Override
    public void showReceipt(PunchReceipt receipt) {
        status.setForeground(GREEN);
        String action = receipt.type() == PunchType.IN ? "Entrada registrada" : "Salida registrada";
        status.setText(action + " correctamente.\n"
                + "Empleado: " + receipt.employeeId() + " · Centro: " + receipt.placeId() + "\n"
                + "Hora del servidor: " + TIME.format(receipt.timestamp()));
        status.setCaretPosition(0);
    }

    @Override
    public void showError(String message) {
        status.setForeground(RED);
        status.setText(message);
        status.setCaretPosition(0);
    }
}
