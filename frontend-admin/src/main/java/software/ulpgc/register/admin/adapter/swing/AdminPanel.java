package software.ulpgc.register.admin.adapter.swing;

import software.ulpgc.register.admin.model.Forms.*;
import software.ulpgc.register.admin.port.AdministrationGateway;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

public final class AdminPanel {
    private record Action(String label, Supplier<CompletableFuture<String>> operation) {}

    private final AdministrationGateway gateway;
    private final JPanel panel = new JPanel(new BorderLayout(0, 10));
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextArea status = new JTextArea(2, 42);
    private boolean pending;

    public AdminPanel(AdministrationGateway gateway) {
        this.gateway = gateway;
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        employeeTab();
        scheduleTab();
        assignmentTab();
        holidayTab();
        historyTab();
        panel.add(tabs, BorderLayout.CENTER);
        panel.add(new JScrollPane(statusArea()), BorderLayout.SOUTH);
    }

    public JComponent component() {
        return panel;
    }

    public boolean canClose() {
        if (pending) status.setText("Hay una operación pendiente. Espera la confirmación antes de cerrar.");
        return !pending;
    }

    private void employeeTab() {
        JTextField id = new JTextField(16);
        JTextField name = new JTextField(24);
        Fields form = new Fields();
        form.row("Código de empleado", id);
        form.row("Nombre del empleado", name);
        addTab("Empleados", form.component(),
                new Action("Crear empleado", () -> {
                    Employee value = new Employee(id.getText(), name.getText());
                    return gateway.createEmployee(value).thenApply(done -> "Empleado creado: " + value.id());
                }),
                new Action("Cambiar nombre", () -> {
                    Rename value = new Rename(id.getText(), name.getText());
                    return gateway.rename(value).thenApply(done -> "Nombre de " + value.employeeId() + " cambiado a " + value.name() + ".");
                }));
    }

    private void scheduleTab() {
        ScheduleEditor editor = new ScheduleEditor();
        addTab("Horarios", editor.component(), new Action("Crear horario", () -> {
            Schedule value = editor.read();
            return gateway.createSchedule(value).thenApply(done -> "Horario creado: " + value.id());
        }));
    }

    private void assignmentTab() {
        JTextField employee = new JTextField(16);
        JTextField schedule = new JTextField(16);
        JTextField from = new JTextField(today());
        JTextField through = new JTextField();
        Fields form = new Fields();
        form.row("Código de empleado", employee);
        form.row("Código de horario", schedule);
        form.row("Desde (AAAA-MM-DD)", from);
        form.row("Hasta (AAAA-MM-DD)", through);
        addTab("Asignaciones", form.component(),
                new Action("Asignar horario", () -> {
                    Assignment value = new Assignment(employee.getText(), schedule.getText(), from.getText(), through.getText());
                    return gateway.assign(value).thenApply(done -> "Horario " + value.scheduleId() + " asignado a "
                            + value.employeeId() + " del " + value.validFrom() + " al " + value.validThrough() + ".");
                }),
                new Action("Acortar asignación", () -> {
                    EndAssignment value = new EndAssignment(employee.getText(), from.getText(), through.getText());
                    return gateway.endAssignment(value).thenApply(done -> "La asignación de " + value.employeeId()
                            + " que empieza el " + value.validFrom() + " termina ahora el " + value.validThrough() + ".");
                }));
    }

    private void holidayTab() {
        JTextField date = new JTextField(today());
        JTextField name = new JTextField(24);
        Fields form = new Fields();
        form.row("Fecha (AAAA-MM-DD)", date);
        form.row("Nombre del festivo", name);
        addTab("Festivos", form.component(), new Action("Registrar festivo", () -> {
            Holiday value = new Holiday(date.getText(), name.getText());
            return gateway.createHoliday(value).thenApply(done -> "Festivo registrado: " + value.date() + " (" + value.name() + ").");
        }));
    }

    private void historyTab() {
        DefaultListModel<String> changes = new DefaultListModel<>();
        JList<String> list = new JList<>(changes);
        list.setVisibleRowCount(10);
        list.getAccessibleContext().setAccessibleName("Historial de cambios");
        addTab("Historial", new JScrollPane(list), new Action("Actualizar historial", () ->
                gateway.changes().thenApply(found -> {
                    SwingUtilities.invokeLater(() -> {
                        changes.clear();
                        found.forEach(change -> changes.addElement(change.describe()));
                    });
                    return found.size() + " cambios registrados.";
                })));
    }

    private void addTab(String title, JComponent editor, Action... actions) {
        JPanel tab = new JPanel(new BorderLayout());
        tab.add(editor, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        for (Action action : actions) {
            JButton button = new JButton(action.label());
            button.addActionListener(e -> submit(action.operation()));
            buttons.add(button);
        }
        tab.add(buttons, BorderLayout.SOUTH);
        tabs.addTab(title, tab);
    }

    private void submit(Supplier<CompletableFuture<String>> operation) {
        if (pending) return;
        try {
            var future = operation.get();
            pending = true;
            enabled(tabs, false);
            status.setText("Esperando confirmación del servidor…");
            future.whenCompleteAsync((message, error) -> {
                pending = false;
                enabled(tabs, true);
                Throwable cause = error;
                while (cause instanceof CompletionException && cause.getCause() != null) cause = cause.getCause();
                status.setText(cause == null ? message : cause.getMessage());
            }, SwingUtilities::invokeLater);
        } catch (RuntimeException error) {
            status.setText(error.getMessage());
        }
    }

    private JTextArea statusArea() {
        status.setEditable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(UIManager.getFont("Label.font"));
        status.getAccessibleContext().setAccessibleName("Resultado de la operación");
        return status;
    }

    private static String today() { return LocalDate.now(ZoneOffset.UTC).toString(); }

    private static void enabled(Component c, boolean enabled) {
        c.setEnabled(enabled);
        if (c instanceof Container group) for (Component child : group.getComponents()) enabled(child, enabled);
    }
}
