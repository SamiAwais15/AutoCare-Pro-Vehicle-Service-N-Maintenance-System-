package dao;

import model.Vehicle;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VehicleDAO {

    public boolean addVehicle(Vehicle v) throws SQLException {
        String sql = "INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, v.getLicensePlate());
            ps.setString(2, v.getMake());
            ps.setString(3, v.getModel());
            ps.setInt(4, v.getYearOfManufacture());
            ps.setString(5, v.getColor());
            ps.setInt(6, v.getCustomerId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateVehicle(Vehicle v) throws SQLException {
        String sql = "UPDATE VEHICLE SET LicensePlate=?, Make=?, Model=?, " +
                "YearOfManufacture=?, Color=?, CustomerID=? WHERE VehicleID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, v.getLicensePlate());
            ps.setString(2, v.getMake());
            ps.setString(3, v.getModel());
            ps.setInt(4, v.getYearOfManufacture());
            ps.setString(5, v.getColor());
            ps.setInt(6, v.getCustomerId());
            ps.setInt(7, v.getVehicleId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Cascade-delete a vehicle and all its dependent records:
     * SERVICE_PART -> INVOICE -> SERVICE_RECORD -> APPOINTMENT -> VEHICLE
     */
    public boolean deleteVehicle(int id) throws SQLException {
        Connection con = DBConnection.getConnection();
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // 1. SERVICE_PART rows linked to this vehicle's service records
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SERVICE_PART WHERE ServiceID IN (" +
                            "  SELECT ServiceID FROM SERVICE_RECORD WHERE VehicleID = ?)")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 2. INVOICE rows linked to service records of this vehicle
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM INVOICE WHERE ServiceID IN (" +
                            "  SELECT ServiceID FROM SERVICE_RECORD WHERE VehicleID = ?)")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 3. SERVICE_RECORD rows for this vehicle
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SERVICE_RECORD WHERE VehicleID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 4. APPOINTMENT rows for this vehicle
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM APPOINTMENT WHERE VehicleID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 5. Finally delete the VEHICLE
            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM VEHICLE WHERE VehicleID = ?")) {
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

    public List<Vehicle> getAllVehicles() throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT v.*, c.FullName AS CustomerName FROM VEHICLE v " +
                "JOIN CUSTOMER c ON v.CustomerID = c.CustomerID ORDER BY v.LicensePlate";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Vehicle> getVehiclesByCustomer(int customerId) throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT v.*, c.FullName AS CustomerName FROM VEHICLE v " +
                "JOIN CUSTOMER c ON v.CustomerID = c.CustomerID WHERE v.CustomerID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Vehicle> searchVehicles(String keyword) throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT v.*, c.FullName AS CustomerName FROM VEHICLE v " +
                "JOIN CUSTOMER c ON v.CustomerID = c.CustomerID " +
                "WHERE UPPER(v.LicensePlate) LIKE ? OR UPPER(v.Make) LIKE ? OR UPPER(v.Model) LIKE ?";
        String k = "%" + keyword.toUpperCase() + "%";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, k); ps.setString(2, k); ps.setString(3, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Vehicle mapRow(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle(
                rs.getInt("VehicleID"),
                rs.getString("LicensePlate"),
                rs.getString("Make"),
                rs.getString("Model"),
                rs.getInt("YearOfManufacture"),
                rs.getString("Color"),
                rs.getInt("CustomerID")
        );
        try { v.setCustomerName(rs.getString("CustomerName")); } catch (SQLException ignored) {}
        return v;
    }
}
