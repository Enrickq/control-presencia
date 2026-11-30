package software.ulpgc.register.admin.adapter.swing;

import software.ulpgc.register.admin.model.Forms.*;
import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.*;

final class ScheduleEditor extends JPanel {
    private static final Locale SPANISH = Locale.forLanguageTag("es");
    private final JTextField id = new JTextField(14);
    private final JTextField name = new JTextField(24);
    private final JComboBox<String> type = new JComboBox<>(new String[]{"Continuo", "Partido", "Por turnos", "Guardia presencial", "Guardia localizada"});
    private final JTextField continuous = new JTextField("08:00-16:00");
    private final JTextField split = new JTextField("08:00-12:00, 13:00-17:00");
    private final Map<DayOfWeek, JCheckBox> days = new EnumMap<>(DayOfWeek.class);
    private final Map<DayOfWeek, JTextField> shifts = new EnumMap<>(DayOfWeek.class);
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);

    ScheduleEditor() {
        super(new BorderLayout());
        Fields fields = new Fields();
        fields.row("Código de horario", id);
        fields.row("Nombre del horario", name);
        fields.row("Tipo de horario", type);
        CardLayout timeLayout = new CardLayout();
        JPanel times = new JPanel(timeLayout);
        cards.add(regularCard(times), "regular");
        cards.add(shiftCard(), "turnos");
        add(fields, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);
        type.addActionListener(e -> {
            boolean weeklyType = type.getSelectedIndex() >= 2;
            layout.show(cards, weeklyType ? "turnos" : "regular");
            if (!weeklyType) timeLayout.show(times, (String) type.getSelectedItem());
        });
    }

    private Fields regularCard(JPanel times) {
        JPanel calendar = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 0));
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox check = new JCheckBox(day.getDisplayName(TextStyle.SHORT, SPANISH), day.getValue() <= 5);
            days.put(day, check);
            calendar.add(check);
        }
        times.add(continuous, "Continuo");
        times.add(split, "Partido");
        Fields regular = new Fields();
        regular.row("Días de trabajo", calendar);
        regular.row("Tramos (HH:mm-HH:mm)", times);
        return regular;
    }

    private JPanel shiftCard() {
        Fields weekly = new Fields();
        for (DayOfWeek day : DayOfWeek.values()) {
            JTextField shift = new JTextField();
            shifts.put(day, shift);
            weekly.row(day.getDisplayName(TextStyle.FULL, SPANISH), shift);
        }
        JPanel turnos = new JPanel(new BorderLayout());
        turnos.add(new JLabel("Un tramo por día (08:00-16:00). Deja en blanco los días libres."), BorderLayout.NORTH);
        turnos.add(weekly, BorderLayout.CENTER);
        return turnos;
    }

    Schedule read() {
        EnumSet<DayOfWeek> working = EnumSet.noneOf(DayOfWeek.class);
        days.forEach((day, box) -> { if (box.isSelected()) working.add(day); });
        return switch (type.getSelectedIndex()) {
            case 0 -> Schedule.continuous(id.getText(), name.getText(), Slot.parse(continuous.getText()), working);
            case 1 -> Schedule.split(id.getText(), name.getText(),
                    Arrays.stream(split.getText().split(",", -1)).map(Slot::parse).toList(), working);
            case 2 -> Schedule.shift(id.getText(), name.getText(), weeklySlots());
            case 3 -> Schedule.onSiteDuty(id.getText(), name.getText(), weeklySlots());
            default -> Schedule.onCallDuty(id.getText(), name.getText(), weeklySlots());
        };
    }

    private Map<DayOfWeek, Slot> weeklySlots() {
        Map<DayOfWeek, Slot> weekly = new EnumMap<>(DayOfWeek.class);
        shifts.forEach((day, field) -> {
            if (!field.getText().isBlank()) weekly.put(day, Slot.parse(field.getText()));
        });
        return weekly;
    }
}
