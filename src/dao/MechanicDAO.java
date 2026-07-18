package dao;

import model.Mechanic;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MechanicDAO {

    public boolean addMechanic(Mechanic m) throws SQLException {
        String sql = "INSERT INTO MECHANIC (FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, m.getFullName());
            ps.setString(2, m.getSpecialization());
            ps.setString(3, m.getPhoneNumber());
            ps.setInt(4, m.getYearsOfExperience());
            ps.setString(5, m.getShiftNumber());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateMechanic(Mechanic m) throws SQLException {
        String sql = "UPDATE MECHANIC SET FullName=?, Specialization=?, PhoneNumber=?, " +
                "YearsOfExperience=?, ShiftNumber=? WHERE MechanicID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, m.getFullName());
            ps.setString(2, m.getSpecialization());
            ps.setString(3, m.getPhoneNumber());
            ps.setInt(4, m.getYearsOfExperience());
            ps.setString(5, m.getShiftNumber());
            ps.setInt(6, m.getMechanicId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Safe-delete a mechanic: nullify FK references in SERVICE_RECORD first,
     * then delete the mechanic row.
     */
    public boolean deleteMechanic(int id) throws SQLException {
        Connection con = DBConnection.getConnection();
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // Nullify mechanic references in service records (mechanic is optional)
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE SERVICE_RECORD SET MechanicID = NULL WHERE MechanicID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM MECHANIC WHERE MechanicID = ?")) {
                ps.setInt(1, id);
                rows = ps.executeUpdate();
            }

            con.commit();
            return rows > 0;
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            con.setAutoCommit(autoCommit);
        }
    }

    public List<Mechanic> getAllMechanics() throws SQLException {
        List<Mechanic> list = new ArrayList<>();
        String sql = "SELECT * FROM MECHANIC ORDER BY FullName";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Mechanic> searchMechanics(String keyword) throws SQLException {
        List<Mechanic> list = new ArrayList<>();
        String sql = "SELECT * FROM MECHANIC WHERE UPPER(FullName) LIKE ? OR UPPER(Specialization) LIKE ?";
        String k = "%" + keyword.toUpperCase() + "%";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, k); ps.setString(2, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Mechanic mapRow(ResultSet rs) throws SQLException {
        return new Mechanic(
                rs.getInt("MechanicID"),
                rs.getString("FullName"),
                rs.getString("Specialization"),
                rs.getString("PhoneNumber"),
                rs.getInt("YearsOfExperience"),
                rs.getString("ShiftNumber")
        );
    }
}
