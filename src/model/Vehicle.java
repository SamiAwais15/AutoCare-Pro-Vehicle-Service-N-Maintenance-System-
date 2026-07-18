package model;



public class Vehicle {
    private int    vehicleId;
    private String licensePlate;
    private String make;
    private String model;
    private int    yearOfManufacture;
    private String color;
    private int    customerId;
    private String customerName; // join field

    public Vehicle() {}

    public Vehicle(int vehicleId, String licensePlate, String make, String model,
                   int yearOfManufacture, String color, int customerId) {
        this.vehicleId         = vehicleId;
        this.licensePlate      = licensePlate;
        this.make              = make;
        this.model             = model;
        this.yearOfManufacture = yearOfManufacture;
        this.color             = color;
        this.customerId        = customerId;
    }

    public int    getVehicleId()          { return vehicleId; }
    public void   setVehicleId(int v)     { this.vehicleId = v; }

    public String getLicensePlate()       { return licensePlate; }
    public void   setLicensePlate(String v) { this.licensePlate = v; }

    public String getMake()               { return make; }
    public void   setMake(String v)       { this.make = v; }

    public String getModel()              { return model; }
    public void   setModel(String v)      { this.model = v; }

    public int    getYearOfManufacture()  { return yearOfManufacture; }
    public void   setYearOfManufacture(int v) { this.yearOfManufacture = v; }

    public String getColor()              { return color; }
    public void   setColor(String v)      { this.color = v; }

    public int    getCustomerId()         { return customerId; }
    public void   setCustomerId(int v)    { this.customerId = v; }

    public String getCustomerName()       { return customerName; }
    public void   setCustomerName(String v) { this.customerName = v; }

    @Override
    public String toString() { return vehicleId + " - " + licensePlate + " (" + make + " " + model + ")"; }
}