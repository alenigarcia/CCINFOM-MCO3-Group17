
package member2.database.referral;

public class Referral {

    private String refNo;
    private String pregNo;
    private String facNo;
    private String refDate;
    private String purpose;
    private String issuedBy;
    private String refStat;
    private String remarks;

    public Referral(String refNo, String pregNo, String facNo,
                    String refDate, String purpose, String issuedBy,
                    String refStat, String remarks) {

        this.refNo = refNo;
        this.pregNo = pregNo;
        this.facNo = facNo;
        this.refDate = refDate;
        this.purpose = purpose;
        this.issuedBy = issuedBy;
        this.refStat = refStat;
        this.remarks = remarks;
    }

    public String getRefNo() {
        return refNo;
    }

    public String getPregNo() {
        return pregNo;
    }

    public String getFacNo() {
        return facNo;
    }

    public String getRefDate() {
        return refDate;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public String getRefStat() {
        return refStat;
    }

    public String getRemarks() {
        return remarks;
    }
}
