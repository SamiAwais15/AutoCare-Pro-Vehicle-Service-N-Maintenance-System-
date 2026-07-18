package dao;

import model.Customer;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    public boolean addCustomer(Customer c) throws SQLException {
        String sql = "INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, c.getFullName());
            ps.setString(2, c.getPhoneNumber());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getCnic());
            ps.setString(5, c.getCustomerType());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateCustomer(Customer c) throws SQLException {
        String sql = "UPDATE CUSTOMER SET FullName=?, PhoneNumber=?, Email=?, CNIC=?, CustomerType=? " +
                "WHERE CustomerID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, c.getFullName());
            ps.setString(2, c.getPhoneNumber());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getCnic());
            ps.setString(5, c.getCustomerType());
            ps.setInt(6, c.getCustomerId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Cascade-delete a customer and all dependent records in the correct order:
     * SERVICE_PART -> INVOICE -> SERVICE_RECORD -> APPOINTMENT -> VEHICLE -> CUSTOMER
     */
    public boolean deleteCustomer(int id) throws SQLException {
        Connection con = DBConnection.getConnection();
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // 1. Delete SERVICE_PART rows linked to services for this customer's vehicles
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SERVICE_PART WHERE ServiceID IN (" +
                            "  SELECT sr.ServiceID FROM SERVICE_RECORD sr" +
                            "  JOIN VEHICLE v ON sr.VehicleID = v.VehicleID" +
                            "  WHERE v.CustomerID = ?)")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 2. Delete INVOICE rows for this customer
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM INVOICE WHERE CustomerID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 3. Delete SERVICE_RECORD rows for this customer's vehicles
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SERVICE_RECORD WHERE VehicleID IN (" +
                            "  SELECT VehicleID FROM VEHICLE WHERE CustomerID = ?)")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 4. Delete APPOINTMENT rows for this customer
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM APPOINTMENT WHERE CustomerID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 5. Delete VEHICLE rows for this customer
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM VEHICLE WHERE CustomerID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }

            // 6. Finally delete the CUSTOMER
            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM CUSTOMER WHERE CustomerID = ?")) {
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

    public Customer getCustomerById(int id) throws SQLException {
        String sql = "SELECT * FROM CUSTOMER WHERE CustomerID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public List<Customer> getAllCustomers() throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT * FROM CUSTOMER ORDER BY FullName";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Customer> searchCustomers(String keyword) throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT * FROM CUSTOMER WHERE UPPER(FullName) LIKE ? OR PhoneNumber LIKE ? OR CNIC LIKE ? ORDER BY FullName";
        String k = "%" + keyword.toUpperCase() + "%";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, k); ps.setString(2, k); ps.setString(3, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getInt("CustomerID"),
                rs.getString("FullName"),
                rs.getString("PhoneNumber"),
                rs.getString("Email"),
                rs.getString("CNIC"),
                rs.getString("CustomerType")
        );
    }
}
