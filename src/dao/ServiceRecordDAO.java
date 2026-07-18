package dao;

import model.ServiceRecord;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ServiceRecordDAO {

    public boolean addServiceRecord(ServiceRecord sr) throws SQLException {
        String sql = "INSERT INTO SERVICE_RECORD (ServiceType, Description, TotalCost, AppointmentID, " +
                "VehicleID, MechanicID, ServiceDate, Mileage) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, sr.getServiceType());
            ps.setString(2, sr.getDescription());
            ps.setDouble(3, sr.getTotalCost());
            if (sr.getAppointmentId() > 0) ps.setInt(4, sr.getAppointmentId());
            else ps.setNull(4, Types.INTEGER);
            ps.setInt(5, sr.getVehicleId());
            if (sr.getMechanicId() > 0) ps.setInt(6, sr.getMechanicId());
            else ps.setNull(6, Types.INTEGER);
            ps.setDate(7, sr.getServiceDate() != null
                    ? new java.sql.Date(sr.getServiceDate().getTime())
                    : new java.sql.Date(System.currentTimeMillis()));
            ps.setInt(8, sr.getMileage());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateServiceRecord(ServiceRecord sr) throws SQLException {
        String sql = "UPDATE SERVICE_RECORD SET ServiceType=?, Description=?, TotalCost=?, " +
                "MechanicID=?, ServiceDate=?, Mileage=? WHERE ServiceID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, sr.getServiceType());
            ps.setString(2, sr.getDescription());
            ps.setDouble(3, sr.getTotalCost());
            if (sr.getMechanicId() > 0) ps.setInt(4, sr.getMechanicId());
            else ps.setNull(4, Types.INTEGER);
            ps.setDate(5, new java.sql.Date(sr.getServiceDate().getTime()));
            ps.setInt(6, sr.getMileage());
            ps.setInt(7, sr.getServiceId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteServiceRecord(int id) throws SQLException {
        // Delete service_part entries first
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM SERVICE_PART WHERE ServiceID=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        }
        String sql = "DELETE FROM SERVICE_RECORD WHERE ServiceID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<ServiceRecord> getAllServiceRecords() throws SQLException {
        List<ServiceRecord> list = new ArrayList<>();
        String sql = "SELECT sr.*, v.LicensePlate||' '||v.Make||' '||v.Model AS VehicleInfo, " +
                "m.FullName AS MechanicName FROM SERVICE_RECORD sr " +
                "LEFT JOIN VEHICLE  v ON sr.VehicleID  = v.VehicleID " +
                "LEFT JOIN MECHANIC m ON sr.MechanicID = m.MechanicID " +
                "ORDER BY sr.ServiceDate DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<ServiceRecord> getServicesByVehicle(int vehicleId) throws SQLException {
        List<ServiceRecord> list = new ArrayList<>();
        String sql = "SELECT sr.*, v.LicensePlate||' '||v.Make||' '||v.Model AS VehicleInfo, " +
                "m.FullName AS MechanicName FROM SERVICE_RECORD sr " +
                "LEFT JOIN VEHICLE  v ON sr.VehicleID  = v.VehicleID " +
                "LEFT JOIN MECHANIC m ON sr.MechanicID = m.MechanicID " +
                "WHERE sr.VehicleID=? ORDER BY sr.ServiceDate DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vehicleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int getLastInsertedServiceId() throws SQLException {
        String sql = "SELECT seq_service.CURRVAL FROM DUAL";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        }
        return -1;
    }

    private ServiceRecord mapRow(ResultSet rs) throws SQLException {
        ServiceRecord sr = new ServiceRecord();
        sr.setServiceId(rs.getInt("ServiceID"));
        sr.setServiceType(rs.getString("ServiceType"));
        sr.setDescription(rs.getString("Description"));
        sr.setTotalCost(rs.getDouble("TotalCost"));
        sr.setAppointmentId(rs.getInt("AppointmentID"));
        sr.setVehicleId(rs.getInt("VehicleID"));
        sr.setMechanicId(rs.getInt("MechanicID"));
        sr.setServiceDate(rs.getDate("ServiceDate"));
        sr.setMileage(rs.getInt("Mileage"));
        try { sr.setVehicleInfo(rs.getString("VehicleInfo"));   } catch (SQLException ignored) {}
        try { sr.setMechanicName(rs.getString("MechanicName")); } catch (SQLException ignored) {}
        return sr;
    }
}