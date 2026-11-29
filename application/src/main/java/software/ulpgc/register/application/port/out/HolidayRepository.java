package software.ulpgc.register.application.port.out;

import software.ulpgc.register.domain.model.calendar.Holiday;

import java.util.List;

public interface HolidayRepository {

    void save(Holiday holiday);

    List<Holiday> findAll();
}
