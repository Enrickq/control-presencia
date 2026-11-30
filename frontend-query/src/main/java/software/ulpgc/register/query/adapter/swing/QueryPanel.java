package software.ulpgc.register.query.adapter.swing;

import software.ulpgc.register.query.application.QueryController;
import software.ulpgc.register.query.model.DailyIndicators;
import software.ulpgc.register.query.model.DayQuery;
import software.ulpgc.register.query.model.Punch;

import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public final class QueryPanel implements QueryController.View {
    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withZone(ZoneOffset.UTC);
    private final JPanel panel = new JPanel(new BorderLayout(8, 12));
    private final JTextField employee = new JTextField(14);
    private final JTextField date = new JTextField(LocalDate.now(ZoneOffset.UTC).toString(), 10);
    private final JTextField through = new JTextField(10);
    private final JButton search = new JButton("Consultar");
    private final JLabel context = new JLabel("Introduce el empleado y la fecha de la consulta.");
    private final JTextArea summary = readOnlyText(4);
    private final JTextArea incidents = readOnlyText(2);
    private final JLabel punchStatus = new JLabel(" ");
    private final DefaultTableModel rows = new DefaultTableModel(new String[]{"Fecha y hora (UTC)", "Tipo", "Lugar"}, 0);

    public QueryPanel() {
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));
        panel.add(header(), BorderLayout.NORTH);
        panel.add(results(), BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(730, 460));
    }

    public JComponent component() {
        return panel;
    }

    private JPanel header() {
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        addField(form, "Empleado", employee);
        addField(form, "Fecha (AAAA-MM-DD)", date);
        JPanel period = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 2));
        addField(period, "Hasta (opcional, AAAA-MM-DD)", through);
        period.add(search);
        JPanel header = new JPanel(new GridLayout(0, 1));
        header.add(form);
        header.add(period);
        header.add(context);
        return header;
    }

    private JPanel results() {
        JPanel indicators = new JPanel(new GridLayout(1, 2, 8, 0));
        indicators.add(section("Indicadores de asistencia", new JScrollPane(summary)));
        indicators.add(section("Incidencias", new JScrollPane(incidents)));
        JPanel results = new JPanel(new BorderLayout(0, 10));
        results.add(indicators, BorderLayout.NORTH);
        results.add(punches(), BorderLayout.CENTER);
        return results;
    }

    private JPanel punches() {
        JTable table = new JTable(rows);
        table.setDefaultEditor(Object.class, null);
        table.setFillsViewportHeight(true);
        table.getAccessibleContext().setAccessibleName("Fichajes del día UTC");
        JPanel punches = section("Fichajes (UTC)", new JScrollPane(table));
        punches.add(punchStatus, BorderLayout.SOUTH);
        return punches;
    }

    private static JPanel section(String title, JComponent component) {
        JPanel box = new JPanel(new BorderLayout());
        box.setBorder(BorderFactory.createTitledBorder(title));
        box.add(component, BorderLayout.CENTER);
        return box;
    }

    private static JTextArea readOnlyText(int lines) {
        JTextArea area = new JTextArea(lines, 20);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UIManager.getFont("Label.font"));
        return area;
    }

    private static void addField(JPanel form, String text, JTextField field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        form.add(label);
        form.add(field);
    }

    public void bind(QueryController controller) {
        search.addActionListener(event -> controller.search(employee.getText(), date.getText(), through.getText()));
        employee.addActionListener(event -> search.doClick());
        date.addActionListener(event -> search.doClick());
        through.addActionListener(event -> search.doClick());
    }

    @Override public void begin(DayQuery query) {
        setFormEnabled(false);
        context.setText("Empleado " + query.employeeId() + "   ·   " + query.date() + " (UTC)");
        rows.setRowCount(0);
        summary.setText("Consultando indicadores…");
        incidents.setText("Consultando incidencias…");
        punchStatus.setText("Consultando fichajes…");
    }

    @Override public void beginPeriod(DayQuery query, LocalDate throughDate) {
        setFormEnabled(false);
        context.setText("Fichajes de " + query.employeeId() + " del " + query.date() + " al " + throughDate + " (UTC)");
        rows.setRowCount(0);
        summary.setText("Para ver los indicadores diarios, consulta una sola fecha.");
        incidents.setText("");
        punchStatus.setText("Consultando fichajes.");
    }

    @Override public void invalidInput(String message) {
        rows.setRowCount(0);
        summary.setText("");
        incidents.setText("");
        punchStatus.setText(" ");
        context.setText(message);
    }

    @Override public void indicators(DailyIndicators value) {
        summary.setText("Estado: " + statusLabel(value.status())
                + "\nPrevistos: " + value.expectedMinutes() + " min   ·   Trabajados: " + value.workedMinutes() + " min"
                + "\nRetraso: " + value.lateMinutes() + " min   ·   Salida anticipada: " + value.earlyMinutes() + " min"
                + "\nBalance: " + value.balanceMinutes() + " min");
        incidents.setText(value.incidents().map(codes -> codes.isEmpty() ? "Sin incidencias."
                        : codes.stream().map(QueryPanel::incidentLabel).collect(Collectors.joining("\n")))
                .orElse("Esta versión del servidor no detalla incidencias."));
    }

    private static String statusLabel(String code) {
        return switch (code) {
            case "PRESENT" -> "Presente";
            case "ABSENT" -> "Ausente";
            case "OFF" -> "Día libre";
            case "UNSCHEDULED" -> "Trabajo fuera de horario";
            case "INCOMPLETE" -> "Fichaje incompleto";
            default -> code;
        };
    }

    private static String incidentLabel(String code) {
        return switch (code) {
            case "ABSENCE" -> "Ausencia en jornada prevista";
            case "INCOMPLETE_PUNCHES" -> "Secuencia de fichajes incompleta";
            case "UNSCHEDULED_WORK" -> "Trabajo en día sin jornada prevista";
            case "LATE_ARRIVAL" -> "Llegada con retraso";
            case "EARLY_DEPARTURE" -> "Salida antes de la hora";
            default -> code;
        };
    }

    @Override public void attendanceError(String message) {
        summary.setText(message);
        incidents.setText("Incidencias no disponibles.");
    }

    @Override public void punches(List<Punch> events) {
        rows.setRowCount(0);
        for (Punch event : events)
            rows.addRow(new Object[]{UTC.format(event.timestamp()), event.type() == Punch.Type.IN ? "Entrada" : "Salida", event.placeId()});
        punchStatus.setText(events.isEmpty() ? "Sin fichajes en las fechas consultadas." : "Fichajes: " + events.size());
    }

    @Override public void punchesError(String message) {
        rows.setRowCount(0);
        punchStatus.setText(message);
    }

    @Override public void finish() {
        setFormEnabled(true);
    }

    private void setFormEnabled(boolean enabled) {
        employee.setEnabled(enabled);
        date.setEnabled(enabled);
        through.setEnabled(enabled);
        search.setEnabled(enabled);
    }
}
