package model;



import java.util.Date;

public class ServiceRecord {
    private int    serviceId;
    private String serviceType;
    private String description;
    private double totalCost;
    private int    appointmentId;
    private int    vehicleId;
    private int    mechanicId;
    private Date   serviceDate;
    private int    mileage;
    // join fields
    private String vehicleInfo;
    private String mechanicName;

    public ServiceRecord() {}

    public int    getServiceId()              { return serviceId; }
    public void   setServiceId(int v)         { this.serviceId = v; }

    public String getServiceType()            { return serviceType; }
    public void   setServiceType(String v)    { this.serviceType = v; }

    public String getDescription()            { return description; }
    public void   setDescription(String v)    { this.description = v; }

    public double getTotalCost()              { return totalCost; }
    public void   setTotalCost(double v)      { this.totalCost = v; }

    public int    getAppointmentId()          { return appointmentId; }
    public void   setAppointmentId(int v)     { this.appointmentId = v; }

    public int    getVehicleId()              { return vehicleId; }
    public void   setVehicleId(int v)         { this.vehicleId = v; }

    public int    getMechanicId()             { return mechanicId; }
    public void   setMechanicId(int v)        { this.mechanicId = v; }

    public Date   getServiceDate()            { return serviceDate; }
    public void   setServiceDate(Date v)      { this.serviceDate = v; }

    public int    getMileage()                { return mileage; }
    public void   setMileage(int v)           { this.mileage = v; }

    public String getVehicleInfo()            { return vehicleInfo; }
    public void   setVehicleInfo(String v)    { this.vehicleInfo = v; }

    public String getMechanicName()           { return mechanicName; }
    public void   setMechanicName(String v)   { this.mechanicName = v; }

    @Override
    public String toString() { return serviceId + " - " + serviceType; }
}
