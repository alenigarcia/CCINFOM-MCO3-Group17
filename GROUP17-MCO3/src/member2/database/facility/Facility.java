package member2.database.facility;

public class Facility {
    private String facNo;
    private String facName;
    private String ftCode;
    private String address;
    private String cityCode;
    private String contact;
    private String phone;
    private String facStat;

    public Facility(String facNo,String facName, String ftCode,
                    String address, String cityCode, String contact,
                    String phone, String facStat) {
        this.facNo = facNo;
        this.facName = facName;
        this.ftCode = ftCode;
        this.address = address;
        this.cityCode = cityCode;
        this.contact = contact;
        this.phone = phone;
        this.facStat = facStat;
    }
    public String getFacNo() {return facNo;}
    public String getFacName() {return facName;}
    public String getFtCode() { return ftCode; }
    public String getAddress() { return address; }
    public String getCityCode() { return cityCode; }
    public String getContact() { return contact; }
    public String getPhone() { return phone; }
    public String getFacStat() { return facStat; }

}
