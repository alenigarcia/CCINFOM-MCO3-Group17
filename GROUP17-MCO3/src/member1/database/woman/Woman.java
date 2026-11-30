package member1.database.woman;

import java.time.LocalDate;

public class Woman {
    private String womanNo;
    private String lastname;
    private String firstname;
    private String midname;
    private LocalDate birthdt;
    private String address;
    private String brgyCode;
    private String phone;
    private LocalDate regdate;
    private String regstat;

    public Woman(String womanNo, String lastname, String firstname, String midname,
                 LocalDate birthdt, String address, String brgyCode,
                 String phone, LocalDate regdate, String regstat) {
        this.womanNo = womanNo;
        this.lastname = lastname;
        this.firstname = firstname;
        this.midname = midname;
        this.birthdt = birthdt;
        this.address = address;
        this.brgyCode = brgyCode;
        this.phone = phone;
        this.regdate = regdate;
        this.regstat = regstat;
    }

    public String getWomanNo() {return womanNo;}
    public String getLastname() { return lastname;}
    public String getFirstname() { return firstname;}
    public String getMidname() {return midname;}
    public LocalDate getBirthdt() {return birthdt;}
    public String getAddress() {return address;}
    public String getBrgyCode() {return brgyCode;}
    public String getPhone() {return phone;}
    public LocalDate getRegdate() {return regdate;}
    public String getRegstat() {return regstat;}
}
