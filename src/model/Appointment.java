package model;



import java.util.Date;

public class Appointment {
    private int    appointmentId;
    private Date   appointmentDate;
    private String appointmentTime;
    private Date   bookingDate;
    private String status;
    private int    customerId;
    private int    vehicleId;
    // join fields
    private String customerName;
    private String vehicleInfo;

    public Appointment() {}

    public int    getAppointmentId()              { return appointmentId; }
    public void   setAppointmentId(int v)         { this.appointmentId = v; }

    public Date   getAppointmentDate()            { return appointmentDate; }
    public void   setAppointmentDate(Date v)      { this.appointmentDate = v; }

    public String getAppointmentTime()            { return appointmentTime; }
    public void   setAppointmentTime(String v)    { this.appointmentTime = v; }

    public Date   getBookingDate()                { return bookingDate; }
    public void   setBookingDate(Date v)          { this.bookingDate = v; }

    public String getStatus()                     { return status; }
    public void   setStatus(String v)             { this.status = v; }

    public int    getCustomerId()                 { return customerId; }
    public void   setCustomerId(int v)            { this.customerId = v; }

    public int    getVehicleId()                  { return vehicleId; }
    public void   setVehicleId(int v)             { this.vehicleId = v; }

    public String getCustomerName()               { return customerName; }
    public void   setCustomerName(String v)       { this.customerName = v; }

    public String getVehicleInfo()                { return vehicleInfo; }
    public void   setVehicleInfo(String v)        { this.vehicleInfo = v; }

    @Override
    public String toString() { return appointmentId + " | " + customerName + " | " + status; }
}
