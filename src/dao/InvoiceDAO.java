package dao;



import model.Invoice;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDAO {

    public boolean addInvoice(Invoice inv) throws SQLException {
        String sql = "INSERT INTO INVOICE (InvoiceDate, TaxAmount, TotalAmount, ServiceID, CustomerID) " +
                "VALUES (SYSDATE, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setDouble(1, inv.getTaxAmount());
            ps.setDouble(2, inv.getTotalAmount());
            ps.setInt(3, inv.getServiceId());
            ps.setInt(4, inv.getCustomerId());
            return ps.executeUpdate() > 0;
        }
    }

    public List<Invoice> getAllInvoices() throws SQLException {
        List<Invoice> list = new ArrayList<>();
        String sql = "SELECT i.*, c.FullName AS CustomerName, sr.ServiceType " +
                "FROM INVOICE i " +
                "JOIN CUSTOMER c      ON i.CustomerID = c.CustomerID " +
                "JOIN SERVICE_RECORD sr ON i.ServiceID = sr.ServiceID " +
                "ORDER BY i.InvoiceDate DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Invoice> getInvoicesByCustomer(int customerId) throws SQLException {
        List<Invoice> list = new ArrayList<>();
        String sql = "SELECT i.*, c.FullName AS CustomerName, sr.ServiceType " +
                "FROM INVOICE i " +
                "JOIN CUSTOMER c       ON i.CustomerID = c.CustomerID " +
                "JOIN SERVICE_RECORD sr ON i.ServiceID  = sr.ServiceID " +
                "WHERE i.CustomerID=? ORDER BY i.InvoiceDate DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    /** Dashboard summary: total revenue this month */
    public double getMonthlyRevenue() throws SQLException {
        String sql = "SELECT NVL(SUM(TotalAmount), 0) FROM INVOICE " +
                "WHERE TRUNC(InvoiceDate, 'MM') = TRUNC(SYSDATE, 'MM')";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble(1);
        }
        return 0;
    }

    /** Dashboard: count pending appointments */
    public int countByStatus(String table, String column, String value) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE " + column + "=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    private Invoice mapRow(ResultSet rs) throws SQLException {
        Invoice inv = new Invoice();
        inv.setInvoiceId(rs.getInt("InvoiceID"));
        inv.setInvoiceDate(rs.getDate("InvoiceDate"));
        inv.setTaxAmount(rs.getDouble("TaxAmount"));
        inv.setTotalAmount(rs.getDouble("TotalAmount"));
        inv.setServiceId(rs.getInt("ServiceID"));
        inv.setCustomerId(rs.getInt("CustomerID"));
        try { inv.setCustomerName(rs.getString("CustomerName")); } catch (SQLException ignored) {}
        try { inv.setServiceType(rs.getString("ServiceType"));   } catch (SQLException ignored) {}
        return inv;
    }
}