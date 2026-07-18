package dao;

import model.Appointment;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AppointmentDAO {

    public boolean addAppointment(Appointment a) throws SQLException {
        String sql = "INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setDate(1, new java.sql.Date(a.getAppointmentDate().getTime()));
            ps.setString(2, a.getAppointmentTime());
            ps.setString(3, a.getStatus());
            ps.setInt(4, a.getCustomerId());
            ps.setInt(5, a.getVehicleId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateAppointment(Appointment a) throws SQLException {
        String sql = "UPDATE APPOINTMENT SET AppointmentDate=?, AppointmentTime=?, Status=?, " +
                "CustomerID=?, VehicleID=? WHERE AppointmentID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setDate(1, new java.sql.Date(a.getAppointmentDate().getTime()));
            ps.setString(2, a.getAppointmentTime());
            ps.setString(3, a.getStatus());
            ps.setInt(4, a.getCustomerId());
            ps.setInt(5, a.getVehicleId());
            ps.setInt(6, a.getAppointmentId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int appointmentId, String status) throws SQLException {
        String sql = "UPDATE APPOINTMENT SET Status=? WHERE AppointmentID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        }
    }


    public boolean deleteAppointment(int id) throws SQLException {
        Connection con = DBConnection.getConnection();
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // Nullify appointment references in service records (appointment is optional)
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE SERVICE_RECORD SET AppointmentID = NULL WHERE AppointmentID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM APPOINTMENT WHERE AppointmentID = ?")) {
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

    public List<Appointment> getAllAppointments() throws SQLException {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, c.FullName AS CustomerName, " +
                "v.LicensePlate||' '||v.Make||' '||v.Model AS VehicleInfo " +
                "FROM APPOINTMENT a " +
                "JOIN CUSTOMER c ON a.CustomerID = c.CustomerID " +
                "JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID " +
                "ORDER BY a.AppointmentDate DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Appointment> getAppointmentsByStatus(String status) throws SQLException {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, c.FullName AS CustomerName, " +
                "v.LicensePlate||' '||v.Make||' '||v.Model AS VehicleInfo " +
                "FROM APPOINTMENT a " +
                "JOIN CUSTOMER c ON a.CustomerID = c.CustomerID " +
                "JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID " +
                "WHERE a.Status=? ORDER BY a.AppointmentDate";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Appointment> getTodaysAppointments() throws SQLException {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, c.FullName AS CustomerName, " +
                "v.LicensePlate||' '||v.Make||' '||v.Model AS VehicleInfo " +
                "FROM APPOINTMENT a " +
                "JOIN CUSTOMER c ON a.CustomerID = c.CustomerID " +
                "JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID " +
                "WHERE TRUNC(a.AppointmentDate) = TRUNC(SYSDATE)";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    private Appointment mapRow(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setAppointmentId(rs.getInt("AppointmentID"));
        a.setAppointmentDate(rs.getDate("AppointmentDate"));
        a.setAppointmentTime(rs.getString("AppointmentTime"));
        a.setBookingDate(rs.getDate("BookingDate"));
        a.setStatus(rs.getString("Status"));
        a.setCustomerId(rs.getInt("CustomerID"));
        a.setVehicleId(rs.getInt("VehicleID"));
        try { a.setCustomerName(rs.getString("CustomerName")); } catch (SQLException ignored) {}
        try { a.setVehicleInfo(rs.getString("VehicleInfo"));   } catch (SQLException ignored) {}
        return a;
    }
}
