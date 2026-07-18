package dao;

import model.SparePart;
import model.Supplier;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SparePartDAO {

    public boolean addSparePart(SparePart p) throws SQLException {
        String sql = "INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, p.getPartName());
            ps.setString(2, p.getCategory());
            ps.setDouble(3, p.getUnitPrice());
            ps.setInt(4, p.getStockQuantity());
            if (p.getSupplierId() > 0) ps.setInt(5, p.getSupplierId());
            else ps.setNull(5, Types.INTEGER);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateSparePart(SparePart p) throws SQLException {
        String sql = "UPDATE SPARE_PARTS SET PartName=?, Category=?, UnitPrice=?, " +
                "StockQuantity=?, SupplierID=? WHERE PartID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, p.getPartName());
            ps.setString(2, p.getCategory());
            ps.setDouble(3, p.getUnitPrice());
            ps.setInt(4, p.getStockQuantity());
            if (p.getSupplierId() > 0) ps.setInt(5, p.getSupplierId());
            else ps.setNull(5, Types.INTEGER);
            ps.setInt(6, p.getPartId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteSparePart(int id) throws SQLException {
        Connection con = DBConnection.getConnection();
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // Remove usage records for this part
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SERVICE_PART WHERE PartID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }
            // Nullify invoice PartID references (PartID is nullable in INVOICE)
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE INVOICE SET PartID = NULL WHERE PartID = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }
            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM SPARE_PARTS WHERE PartID = ?")) {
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

    public List<SparePart> getAllSpareParts() throws SQLException {
        List<SparePart> list = new ArrayList<>();
        String sql = "SELECT sp.*, s.SupplierName FROM SPARE_PARTS sp " +
                "LEFT JOIN SUPPLIER s ON sp.SupplierID = s.SupplierID ORDER BY sp.PartName";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                SparePart p = mapRow(rs);
                try { p.setSupplierName(rs.getString("SupplierName")); } catch (SQLException ignored) {}
                list.add(p);
            }
        }
        return list;
    }

    public List<SparePart> getLowStockParts(int threshold) throws SQLException {
        List<SparePart> list = new ArrayList<>();
        String sql = "SELECT sp.*, s.SupplierName FROM SPARE_PARTS sp " +
                "LEFT JOIN SUPPLIER s ON sp.SupplierID = s.SupplierID " +
                "WHERE sp.StockQuantity <= ? ORDER BY sp.StockQuantity";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SparePart p = mapRow(rs);
                    try { p.setSupplierName(rs.getString("SupplierName")); } catch (SQLException ignored) {}
                    list.add(p);
                }
            }
        }
        return list;
    }

    public boolean restockPart(int partId, int quantity) throws SQLException {
        String sql = "UPDATE SPARE_PARTS SET StockQuantity = StockQuantity + ? WHERE PartID=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, quantity); ps.setInt(2, partId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<SparePart> searchSpareParts(String keyword) throws SQLException {
        List<SparePart> list = new ArrayList<>();
        String sql = "SELECT sp.*, s.SupplierName FROM SPARE_PARTS sp " +
                "LEFT JOIN SUPPLIER s ON sp.SupplierID = s.SupplierID " +
                "WHERE UPPER(sp.PartName) LIKE ? OR UPPER(sp.Category) LIKE ?";
        String k = "%" + keyword.toUpperCase() + "%";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, k); ps.setString(2, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SparePart p = mapRow(rs);
                    try { p.setSupplierName(rs.getString("SupplierName")); } catch (SQLException ignored) {}
                    list.add(p);
                }
            }
        }
        return list;
    }

    private SparePart mapRow(ResultSet rs) throws SQLException {
        return new SparePart(
                rs.getInt("PartID"),
                rs.getString("PartName"),
                rs.getString("Category"),
                rs.getDouble("UnitPrice"),
                rs.getInt("StockQuantity"),
                rs.getInt("SupplierID")
        );
    }
}
