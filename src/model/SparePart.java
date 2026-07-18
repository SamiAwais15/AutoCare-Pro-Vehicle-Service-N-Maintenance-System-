package model;



public class SparePart{
    private int    partId;
    private String partName;
    private String category;
    private double unitPrice;
    private int    stockQuantity;
    private int    supplierId;
    private String supplierName; // join field

    public SparePart() {}

    public SparePart(int partId, String partName, String category,
                     double unitPrice, int stockQuantity, int supplierId) {
        this.partId        = partId;
        this.partName      = partName;
        this.category      = category;
        this.unitPrice     = unitPrice;
        this.stockQuantity = stockQuantity;
        this.supplierId    = supplierId;
    }

    public int    getPartId()              { return partId; }
    public void   setPartId(int v)         { this.partId = v; }

    public String getPartName()            { return partName; }
    public void   setPartName(String v)    { this.partName = v; }

    public String getCategory()            { return category; }
    public void   setCategory(String v)    { this.category = v; }

    public double getUnitPrice()           { return unitPrice; }
    public void   setUnitPrice(double v)   { this.unitPrice = v; }

    public int    getStockQuantity()       { return stockQuantity; }
    public void   setStockQuantity(int v)  { this.stockQuantity = v; }

    public int    getSupplierId()          { return supplierId; }
    public void   setSupplierId(int v)     { this.supplierId = v; }

    public String getSupplierName()        { return supplierName; }
    public void   setSupplierName(String v){ this.supplierName = v; }

    @Override
    public String toString() { return partId + " - " + partName + " (Qty: " + stockQuantity + ")"; }
}