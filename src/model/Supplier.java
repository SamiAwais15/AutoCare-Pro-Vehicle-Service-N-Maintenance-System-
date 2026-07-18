package model;


public class Supplier {
    private int    supplierId;
    private String supplierName;
    private String contactPerson;
    private String phoneNumber;
    private String email;

    public Supplier() {}

    public Supplier(int supplierId, String supplierName, String contactPerson,
                    String phoneNumber, String email) {
        this.supplierId    = supplierId;
        this.supplierName  = supplierName;
        this.contactPerson = contactPerson;
        this.phoneNumber   = phoneNumber;
        this.email         = email;
    }

    public int    getSupplierId()             { return supplierId; }
    public void   setSupplierId(int v)        { this.supplierId = v; }

    public String getSupplierName()           { return supplierName; }
    public void   setSupplierName(String v)   { this.supplierName = v; }

    public String getContactPerson()          { return contactPerson; }
    public void   setContactPerson(String v)  { this.contactPerson = v; }

    public String getPhoneNumber()            { return phoneNumber; }
    public void   setPhoneNumber(String v)    { this.phoneNumber = v; }

    public String getEmail()                  { return email; }
    public void   setEmail(String v)          { this.email = v; }

    @Override
    public String toString() { return supplierId + " - " + supplierName; }
}
