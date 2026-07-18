package model;

public class Customer {
    private int    customerId;
    private String fullName;
    private String phoneNumber;
    private String email;
    private String cnic;
    private String customerType;

    public Customer(int customerId, String fullName, String phoneNumber,
                    String email, String cnic, String customerType) {
        this.customerId   = customerId;
        this.fullName     = fullName;
        this.phoneNumber  = phoneNumber;
        this.email        = email;
        this.cnic         = cnic;
        this.customerType = customerType;
    }

    public int    getCustomerId()   { return customerId; }
    public void   setCustomerId(int v) { this.customerId = v; }

    public String getFullName()     { return fullName; }
    public void   setFullName(String v) { this.fullName = v; }

    public String getPhoneNumber()  { return phoneNumber; }
    public void   setPhoneNumber(String v) { this.phoneNumber = v; }

    public String getEmail()        { return email; }
    public void   setEmail(String v) { this.email = v; }

    public String getCnic()         { return cnic; }
    public void   setCnic(String v) { this.cnic = v; }

    public String getCustomerType() { return customerType; }
    public void   setCustomerType(String v) { this.customerType = v; }

    @Override
    public String toString() { return customerId + " - " + fullName; }
}
