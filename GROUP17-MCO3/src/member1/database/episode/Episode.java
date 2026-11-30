package member1.database.episode;

import java.time.LocalDate;

public class Episode {
    private String preg_no;
    private String woman_no;
    private LocalDate enrolldt;
    private LocalDate edd;
    private String eddsrc;
    private String brgy_code;
    private String leadwrk;
    private String pregstat;
    private LocalDate closedt;
    private String closersn;
    private String remarks;

    public Episode(String preg_no, String woman_no, LocalDate enrolldt, LocalDate edd,
                   String eddsrc, String brgy_code, String leadwrk, String pregstat,
                   LocalDate closedt, String closersn, String remarks) {
        this.preg_no = preg_no;
        this.woman_no = woman_no;
        this.enrolldt = enrolldt;
        this.edd = edd;
        this.eddsrc = eddsrc;
        this.brgy_code = brgy_code;
        this.leadwrk = leadwrk;
        this.pregstat = pregstat;
        this.closedt = closedt;
        this.closersn = closersn;
        this.remarks = remarks;
    }

    public String getPreg_no() { return preg_no; }
    public String getWoman_no() { return woman_no; }
    public LocalDate getEnrolldt() { return enrolldt; }
    public LocalDate getEdd() { return edd; }
    public String getEddsrc() { return eddsrc; }
    public String getBrgy_code() { return brgy_code; }
    public String getLeadwrk() { return leadwrk; }
    public String getPregstat() { return pregstat; }
    public LocalDate getClosedt() { return closedt; }
    public String getClosersn() { return closersn; }
    public String getRemarks() { return remarks; }
}
