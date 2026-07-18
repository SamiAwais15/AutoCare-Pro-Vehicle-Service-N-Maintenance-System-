package dao;



import model.Supplier;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {

    public boolean addSupplier(Supplier s) throws SQLException {
        String sql = "INSERT INTO SUPPLIER (SupplierName, ContactPerson, PhoneNumber, Email) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, s.getSupplierName());
            ps.setString(2, s.getContactPerson());
            ps.setString(3, s.getPhoneNumber());
            ps.setString(4, s.getEmail());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateSupplier(Supplier s) throws SQLException {
        String sql = "UPDATE SUPPLIER SET SupplierName=?, ContactPerson=?, PhoneNumber=?, Email=? WHERE SupplierID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, s.getSupplierName());
            ps.setString(2, s.getContactPerson());
            ps.setString(3, s.getPhoneNumber());
            ps.setString(4, s.getEmail());
            ps.setInt(5, s.getSupplierId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteSupplier(int id) throws SQLException {
        String sql = "DELETE FROM SUPPLIER WHERE SupplierID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Supplier> getAllSuppliers() throws SQLException {
        List<Supplier> list = new ArrayList<>();
        String sql = "SELECT * FROM SUPPLIER ORDER BY SupplierName";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        return new Supplier(
                rs.getInt("SupplierID"),
                rs.getString("SupplierName"),
                rs.getString("ContactPerson"),
                rs.getString("PhoneNumber"),
                rs.getString("Email")
        );
    }
}