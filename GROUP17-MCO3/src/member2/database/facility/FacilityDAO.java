package member2.database.facility;
import member2.database.DBconnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class FacilityDAO {
    //get all registered facilities
    public List<Object[]> getAllFacilities() {
        List<Object[]> facilities = new ArrayList<>();

        String sql = """ 
                         SELECT f.fac_no, f.facname, ft.ft_name, f.address,
                                c.cityname, f.contact, f.phone, f.facstat
                         FROM   facilities f
                         JOIN   factype ft ON f.ft_code = ft.ft_code
                         JOIN   city c ON f.citycode = c.citycode
                         ORDER BY  f.facname, f.fac_no
                         """;

        try(Connection connection = DBconnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet rs = statement.executeQuery()){
            while(rs.next()){
                Object[] row = {rs.getString("fac_no"),
                                rs.getString("facname"),
                                rs.getString("ft_name"),
                                rs.getString("address"),
                                rs.getString("cityname"),
                                rs.getString("contact"),
                                rs.getString("phone"),
                                rs.getString("facstat")
                };
                facilities.add(row);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return facilities;

    }

    //search
    public List<Object[]> searchFacilities(String keyword){
        List<Object[]> facilities = new ArrayList<>();

        String sql = """
                SELECT f.fac_no, f.facname, ft.ft_name, f.address,
                        c.cityname, f.contact, f.phone, f.facstat
                FROM   facilities f
                JOIN factype ft ON f.ft_code = ft.ft_code
                JOIN   city c ON f.citycode = c.citycode
                WHERE f.fac_no LIKE ?
                OR f.facname LIKE ?
                OR ft.ft_name LIKE ?
                OR f.address LIKE ?
                OR c.cityname LIKE ?
                OR f.contact LIKE ?
                OR LOWER(f.facstat) = LOWER(?)
                ORDER BY f.facname, f.fac_no
                """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String search = "%" + keyword.trim() + "%";

            for (int i = 1; i <= 6; i++) {
                statement.setString(i, search);
            }
            statement.setString(7, keyword.trim());

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Object[] row = {
                            rs.getString("fac_no"),
                            rs.getString("facname"),
                            rs.getString("ft_name"),
                            rs.getString("address"),
                            rs.getString("cityname"),
                            rs.getString("contact"),
                            rs.getString("phone"),
                            rs.getString("facstat")
                    };
                    facilities.add(row);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return facilities;
    }

    //gets referrals and appts linked to a member2.database.facility for coordination tracking
    public List<String> getLinkedCoordinationReferences(String facNo) {
        List<String> references = new ArrayList<>();
        String sql = """
                SELECT 'Referral' AS record_type,
                   ref_no AS reference_no,
                   preg_no,
                   refdate AS record_date,
                   refstat AS record_state
            FROM referrals
            WHERE fac_no = ?
            UNION ALL
            SELECT 'Appointment' AS record_type,
                   appt_no AS reference_no,
                   preg_no,
                   schedat AS record_date,
                   apptstat AS record_state
            FROM appointments
            WHERE fac_no = ?
            ORDER BY record_date DESC, reference_no
            """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, facNo);
            statement.setString(2, facNo);
            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    String record = rs.getString("record_type")
                            + " | Reference: " + rs.getString("reference_no")
                            + " | Episode: " + rs.getString("preg_no")
                            + " | Date: " + rs.getString("record_date")
                            + " | State: " + rs.getString("record_state");

                    references.add(record);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return references;
    }

    //retrieves complete saved details using facNo
    public Facility getFacilityById(String facNo) {
        String sql = """
            SELECT fac_no, facname, ft_code, address,
                   citycode, contact, phone, facstat
            FROM facilities
            WHERE fac_no = ?
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, facNo);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new Facility(
                            rs.getString("fac_no"), rs.getString("facname"), rs.getString("ft_code"),
                            rs.getString("address"), rs.getString("citycode"), rs.getString("contact"),
                            rs.getString("phone"), rs.getString("facstat")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    //updates facility
    public boolean updateFacility(Facility facility, Facility originalFacility) {
        String sql = """
            UPDATE facilities
            SET facname = ?,
                ft_code = ?,
                address = ?,
                citycode = ?,
                contact = ?,
                phone = ?,
                facstat = ?
            WHERE fac_no = ?
              AND facname <=> ?
              AND ft_code <=> ?
              AND address <=> ?
              AND citycode <=> ?
              AND contact <=> ?
              AND phone <=> ?
              AND facstat <=> ?
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // New values
            statement.setString(1, facility.getFacName());
            statement.setString(2, facility.getFtCode());
            statement.setString(3, facility.getAddress());
            statement.setString(4, facility.getCityCode());
            statement.setString(5, facility.getContact());
            statement.setString(6, facility.getPhone());
            statement.setString(7, facility.getFacStat());
            statement.setString(8, facility.getFacNo());

            // Original values
            statement.setString(9, originalFacility.getFacName());
            statement.setString(10, originalFacility.getFtCode());
            statement.setString(11, originalFacility.getAddress());
            statement.setString(12, originalFacility.getCityCode());
            statement.setString(13, originalFacility.getContact());
            statement.setString(14, originalFacility.getPhone());
            statement.setString(15, originalFacility.getFacStat());

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    //add new member2.database.facility
    public boolean addFacility(Facility facility) {
        String sql = """
                INSERT INTO facilities
                (fac_no, facname, ft_code,
                 address, citycode, contact, phone, facstat)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try(Connection connection = DBconnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setString(1, facility.getFacNo());
            statement.setString(2, facility.getFacName());
            statement.setString(3, facility.getFtCode());
            statement.setString(4, facility.getAddress());
            statement.setString(5, facility.getCityCode());
            statement.setString(6, facility.getContact());

            if(facility.getPhone()==null || facility.getPhone().isBlank()){
                statement.setNull(7, Types.VARCHAR);
            } else{
                statement.setString(7, facility.getPhone());
            }

            statement.setString(8, facility.getFacStat());
            return statement.executeUpdate() == 1;
        }  catch (SQLException e){
            e.printStackTrace();
            return false;
        }
    }

    //delete
    public boolean deleteFacility(String facNo) {
        String sql = """
                DELETE FROM facilities
                WHERE fac_no = ?
        """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, facNo);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //chec if member2.database.facility has linked appts and referrals. true if ya to prevent deleting
    public boolean hasLinkedRecords(String facNo) {
        String sql = """
                SELECT
                (SELECT COUNT(*) FROM appointments
                WHERE fac_no = ?) + 
                (SELECT COUNT(*) FROM referrals
                WHERE fac_no = ?) AS total
        """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, facNo);
            statement.setString(2, facNo);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total") > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    //get active member2.database.facility types for dropdown
    public List<LookupItem> getFacilityTypes(){
        List<LookupItem> facilityTypes = new ArrayList<>();

        String sql = """
                SELECT ft_code, ft_name
                FROM factype
                WHERE active = 1
                ORDER BY ft_code 
                """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()){
            while(rs.next()){
              facilityTypes.add(new LookupItem(rs.getString("ft_code"), rs.getString("ft_name")));
            }
        } catch(SQLException e){
            e.printStackTrace();
        }
        return facilityTypes;
    }

    public List<LookupItem> getFacilityTypesForEdit() {
        List<LookupItem> facilityTypes = new ArrayList<>();

        String sql = """
            SELECT ft_code, ft_name
            FROM factype
            ORDER BY ft_code
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                facilityTypes.add(
                        new LookupItem(
                                rs.getString("ft_code"),
                                rs.getString("ft_name")
                        )
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return facilityTypes;
    }


    //get cities for dropdown
    public List<LookupItem> getCities(){
        List<LookupItem> cities = new ArrayList<>();
        String sql = """
                SELECT citycode, cityname
                FROM city
                ORDER BY cityname
        """;
        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()){
            while(rs.next()){
               cities.add(new LookupItem(rs.getString("citycode"), rs.getString("cityname")));
            }
        } catch(SQLException e){
            e.printStackTrace();
        }
        return cities;
    }
}
