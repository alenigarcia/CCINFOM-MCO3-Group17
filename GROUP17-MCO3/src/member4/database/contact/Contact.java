package member4.database.contact;

import java.time.LocalDateTime;
import java.util.Objects;

// one contact activity = a row in contacts + one row in home_visit, phone_contact or service_attendance
// the fields of the other two kinds just stay null
public class Contact {

    private String contNo;
    private String pregNo;
    private LocalDateTime contDt;     // when the activity actually happened
    private LocalDateTime recordDt;   // when it was entered
    private String conType;           // HomeVisit, Phone or ServiceAttendance
    private String worker;
    private String notes;

    // home visit
    private String visitAdr;
    private String accessNt;

    // phone
    private String contTo;
    private String callOut;

    // service attendance
    private String apptNo;
    private String provider;
    private String attendRf;

    public Contact(String contNo, String pregNo, LocalDateTime contDt, LocalDateTime recordDt,
                   String conType, String worker, String notes) {
        this.contNo = contNo;
        this.pregNo = pregNo;
        this.contDt = contDt;
        this.recordDt = recordDt;
        this.conType = conType;
        this.worker = worker;
        this.notes = notes;
    }

    public void setHomeVisit(String visitAdr, String accessNt) {
        this.visitAdr = visitAdr;
        this.accessNt = accessNt;
    }

    public void setPhone(String contTo, String callOut) {
        this.contTo = contTo;
        this.callOut = callOut;
    }

    public void setAttendance(String apptNo, String provider, String attendRf) {
        this.apptNo = apptNo;
        this.provider = provider;
        this.attendRf = attendRf;
    }

    public String getContNo() { return contNo; }
    public String getPregNo() { return pregNo; }
    public LocalDateTime getContDt() { return contDt; }
    public LocalDateTime getRecordDt() { return recordDt; }
    public String getConType() { return conType; }
    public String getWorker() { return worker; }
    public String getNotes() { return notes; }
    public String getVisitAdr() { return visitAdr; }
    public String getAccessNt() { return accessNt; }
    public String getContTo() { return contTo; }
    public String getCallOut() { return callOut; }
    public String getApptNo() { return apptNo; }
    public String getProvider() { return provider; }
    public String getAttendRf() { return attendRf; }

    public boolean isHomeVisit() { return "HomeVisit".equals(conType); }
    public boolean isPhone() { return "Phone".equals(conType); }
    public boolean isAttendance() { return "ServiceAttendance".equals(conType); }

    // for the stale save check: true if nothing changed compared to the other copy
    public boolean sameAs(Contact other) {
        if (other == null) return false;
        return Objects.equals(contNo, other.contNo)
                && Objects.equals(pregNo, other.pregNo)
                && Objects.equals(contDt, other.contDt)
                && Objects.equals(recordDt, other.recordDt)
                && Objects.equals(conType, other.conType)
                && Objects.equals(worker, other.worker)
                && Objects.equals(notes, other.notes)
                && Objects.equals(visitAdr, other.visitAdr)
                && Objects.equals(accessNt, other.accessNt)
                && Objects.equals(contTo, other.contTo)
                && Objects.equals(callOut, other.callOut)
                && Objects.equals(apptNo, other.apptNo)
                && Objects.equals(provider, other.provider)
                && Objects.equals(attendRf, other.attendRf);
    }
}
