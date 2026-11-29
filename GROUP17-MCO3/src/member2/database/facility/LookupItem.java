package member2.database.facility;

public class LookupItem {
    private String code;
    private String name;

    public LookupItem(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}