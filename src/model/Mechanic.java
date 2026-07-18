package model;



public class Mechanic {
    private int    mechanicId;
    private String fullName;
    private String specialization;
    private String phoneNumber;
    private int    yearsOfExperience;
    private String shiftNumber;

    public Mechanic() {}

    public Mechanic(int mechanicId, String fullName, String specialization,
                    String phoneNumber, int yearsOfExperience, String shiftNumber) {
        this.mechanicId        = mechanicId;
        this.fullName          = fullName;
        this.specialization    = specialization;
        this.phoneNumber       = phoneNumber;
        this.yearsOfExperience = yearsOfExperience;
        this.shiftNumber       = shiftNumber;
    }

    public int    getMechanicId()             { return mechanicId; }
    public void   setMechanicId(int v)        { this.mechanicId = v; }

    public String getFullName()               { return fullName; }
    public void   setFullName(String v)       { this.fullName = v; }

    public String getSpecialization()         { return specialization; }
    public void   setSpecialization(String v) { this.specialization = v; }

    public String getPhoneNumber()            { return phoneNumber; }
    public void   setPhoneNumber(String v)    { this.phoneNumber = v; }

    public int    getYearsOfExperience()      { return yearsOfExperience; }
    public void   setYearsOfExperience(int v) { this.yearsOfExperience = v; }

    public String getShiftNumber()            { return shiftNumber; }
    public void   setShiftNumber(String v)    { this.shiftNumber = v; }

    @Override
    public String toString() { return mechanicId + " - " + fullName + " (" + specialization + ")"; }
}