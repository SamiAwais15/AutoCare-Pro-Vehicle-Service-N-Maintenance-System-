package model;



import java.util.Date;

public class Invoice {
    private int    invoiceId;
    private Date   invoiceDate;
    private double taxAmount;
    private int    partId;
    private double totalAmount;
    private int    serviceId;
    private int    customerId;
    // join fields
    private String customerName;
    private String serviceType;

    public Invoice() {}

    public int    getInvoiceId()             { return invoiceId; }
    public void   setInvoiceId(int v)        { this.invoiceId = v; }

    public Date   getInvoiceDate()           { return invoiceDate; }
    public void   setInvoiceDate(Date v)     { this.invoiceDate = v; }

    public double getTaxAmount()             { return taxAmount; }
    public void   setTaxAmount(double v)     { this.taxAmount = v; }

    public int    getPartId()                { return partId; }
    public void   setPartId(int v)           { this.partId = v; }

    public double getTotalAmount()           { return totalAmount; }
    public void   setTotalAmount(double v)   { this.totalAmount = v; }

    public int    getServiceId()             { return serviceId; }
    public void   setServiceId(int v)        { this.serviceId = v; }

    public int    getCustomerId()            { return customerId; }
    public void   setCustomerId(int v)       { this.customerId = v; }

    public String getCustomerName()          { return customerName; }
    public void   setCustomerName(String v)  { this.customerName = v; }

    public String getServiceType()           { return serviceType; }
    public void   setServiceType(String v)   { this.serviceType = v; }

    @Override
    public String toString() { return "INV-" + invoiceId + " | Rs. " + totalAmount; }
}