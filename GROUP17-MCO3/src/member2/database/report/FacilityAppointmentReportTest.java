package member2.database.report;

import java.time.LocalDate;
import java.util.List;

public class FacilityAppointmentReportTest {

    public static void main(String[] args) {
        FacilityAppointmentReportDAO dao = new FacilityAppointmentReportDAO();
        List<Object[]> results = dao.getFacilityAppointmentReport(LocalDate.of(2024, 1, 1),
                LocalDate.of(2026, 12, 31), 0, null, null, null,
                null, null);

        System.out.println("FACILITY APPOINTMENT PARTICIPATION");
        System.out.println("--------------------------------------------------");

        for (Object[] row : results) {
            System.out.println(
                    row[0] + " | " +
                            row[1] + " | " +
                            row[2] + " | " +
                            row[3] + " | " +
                            row[4] + " | " +
                            row[5] + " | " +
                            row[6]
            );
        }

        System.out.println("--------------------------------------------------");
        System.out.println("Total facilities: " + results.size());
    }
}

