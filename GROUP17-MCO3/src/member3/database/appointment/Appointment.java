package member3.database.appointment;

import java.time.LocalDateTime;
import java.util.Objects;

public class Appointment {
    private final String apptNo;
    private final String pregNo;
    private final String facNo;
    private final LocalDateTime bookedAt;
    private final LocalDateTime schedAt;
    private final String svcCode;
    private final String refNo;
    private final String state;
    private final String remarks;

    public Appointment(String apptNo, String pregNo, String facNo, LocalDateTime bookedAt, LocalDateTime schedAt, String svcCode, String refNo, String state, String remarks) {
        this.apptNo = apptNo;
        this.pregNo = pregNo;
        this.facNo = facNo;
        this.bookedAt = bookedAt;
        this.schedAt = schedAt;
        this.svcCode = svcCode;
        this.refNo = refNo;
        this.state = state;
        this.remarks = remarks;
    }

    public String getApptNo() {
        return apptNo;
    }

    public String getPregNo() {
        return pregNo;
    }

    public String getFacNo() {
        return facNo;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public LocalDateTime getSchedAt() {
        return schedAt;
    }

    public String getSvcCode() {
        return svcCode;
    }

    public String getRefNo() {
        return refNo;
    }

    public String getState() {
        return state;
    }

    public String getRemarks() {
        return remarks;
    }

    // Compare saved values to detect changes before updating.

    public boolean sameValues(Appointment other) {
        return other != null && Objects.equals(apptNo, other.apptNo) && Objects.equals(pregNo, other.pregNo) && Objects.equals(facNo, other.facNo) && Objects.equals(bookedAt, other.bookedAt) && Objects.equals(schedAt, other.schedAt) && Objects.equals(svcCode, other.svcCode) && Objects.equals(refNo, other.refNo) && Objects.equals(state, other.state) && Objects.equals(remarks, other.remarks);
    }
}
