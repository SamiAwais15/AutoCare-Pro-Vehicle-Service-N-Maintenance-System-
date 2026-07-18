BEGIN
 EXECUTE IMMEDIATE 'DROP TABLE SERVICE_PART CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE INVOICE CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE SERVICE_RECORD CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE APPOINTMENT CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE SPARE_PARTS CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE SUPPLIER CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE MECHANIC CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE VEHICLE CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP TABLE CUSTOMER CASCADE CONSTRAINTS';
EXCEPTION WHEN OTHERS THEN NULL; END;


BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_customer'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_vehicle'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_mechanic'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_appointment'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_service'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_supplier'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_parts'; EXCEPTION WHEN OTHERS THEN NULL; END;

BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_invoice'; EXCEPTION WHEN OTHERS THEN NULL; END;

CREATE SEQUENCE seq_customer  START WITH 1001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_vehicle   START WITH 2001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_mechanic  START WITH 3001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_appointment START WITH 4001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_service   START WITH 5001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_supplier  START WITH 6001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_parts     START WITH 7001 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_invoice   START WITH 8001 INCREMENT BY 1 NOCACHE;

CREATE TABLE CUSTOMER (
   CustomerID    NUMBER PRIMARY KEY,
   FullName      VARCHAR2(100) NOT NULL,
   PhoneNumber   VARCHAR2(20)  NOT NULL,
   Email         VARCHAR2(100) UNIQUE,
   CNIC          VARCHAR2(15)  UNIQUE NOT NULL,
   CustomerType  VARCHAR2(20)  DEFAULT 'Regular'
                 CHECK (CustomerType IN ('Regular','VIP','Corporate'))
);


CREATE TABLE VEHICLE (
   VehicleID        NUMBER PRIMARY KEY,
   LicensePlate     VARCHAR2(20) NOT NULL UNIQUE,
   Make             VARCHAR2(50) NOT NULL,
   Model            VARCHAR2(50) NOT NULL,
   YearOfManufacture NUMBER(4)   NOT NULL,
   Color            VARCHAR2(30),
   CustomerID       NUMBER NOT NULL,
   CONSTRAINT fk_vehicle_customer FOREIGN KEY (CustomerID) REFERENCES CUSTOMER(CustomerID)
);


CREATE TABLE MECHANIC (
   MechanicID        NUMBER PRIMARY KEY,
   FullName          VARCHAR2(100) NOT NULL,
   Specialization    VARCHAR2(100),
   PhoneNumber       VARCHAR2(20),
   YearsOfExperience NUMBER(2),
   ShiftNumber       VARCHAR2(10)
                     CHECK (ShiftNumber IN ('Shift-1','Shift-2','Shift-3'))
);


CREATE TABLE SUPPLIER (
   SupplierID    NUMBER PRIMARY KEY,
   SupplierName  VARCHAR2(100) NOT NULL,
   ContactPerson VARCHAR2(100),
   PhoneNumber   VARCHAR2(20),
   Email         VARCHAR2(100)
);


CREATE TABLE SPARE_PARTS (
   PartID        NUMBER PRIMARY KEY,
   PartName      VARCHAR2(100) NOT NULL,
   Category      VARCHAR2(50),
   UnitPrice     NUMBER(10,2)  NOT NULL CHECK (UnitPrice >= 0),
   StockQuantity NUMBER(6)     DEFAULT 0 NOT NULL CHECK (StockQuantity >= 0),
   SupplierID    NUMBER,
   CONSTRAINT fk_parts_supplier FOREIGN KEY (SupplierID)
       REFERENCES SUPPLIER(SupplierID)
);

CREATE TABLE APPOINTMENT (
   AppointmentID   NUMBER PRIMARY KEY,
   AppointmentDate DATE         NOT NULL,
   AppointmentTime VARCHAR2(10) NOT NULL,
   BookingDate     DATE         DEFAULT SYSDATE,
   Status          VARCHAR2(20) DEFAULT 'Scheduled'
                   CHECK (Status IN ('Scheduled','In Progress','Completed','Cancelled')),
   CustomerID      NUMBER NOT NULL,
   VehicleID       NUMBER NOT NULL,
   CONSTRAINT fk_appt_customer FOREIGN KEY (CustomerID) REFERENCES CUSTOMER(CustomerID),
   CONSTRAINT fk_appt_vehicle  FOREIGN KEY (VehicleID)  REFERENCES VEHICLE(VehicleID)
);


CREATE TABLE SERVICE_RECORD (
   ServiceID     NUMBER PRIMARY KEY,
   ServiceType   VARCHAR2(100) NOT NULL,
   Description   VARCHAR2(500),
   TotalCost     NUMBER(10,2) DEFAULT 0,
   AppointmentID NUMBER,
   VehicleID     NUMBER NOT NULL,
   MechanicID    NUMBER,
   ServiceDate   DATE DEFAULT SYSDATE,
   Mileage       NUMBER(10),
   CONSTRAINT fk_sr_appointment FOREIGN KEY (AppointmentID) REFERENCES APPOINTMENT(AppointmentID),
   CONSTRAINT fk_sr_vehicle     FOREIGN KEY (VehicleID)     REFERENCES VEHICLE(VehicleID),
   CONSTRAINT fk_sr_mechanic    FOREIGN KEY (MechanicID)    REFERENCES MECHANIC(MechanicID)
);


CREATE TABLE SERVICE_PART (
   ServiceID    NUMBER        NOT NULL,
   PartID       NUMBER        NOT NULL,
   QuantityUsed NUMBER(5)     NOT NULL CHECK (QuantityUsed > 0),
   Price        NUMBER(10,2)  NOT NULL,
   PRIMARY KEY (ServiceID, PartID),
   CONSTRAINT fk_sp_service FOREIGN KEY (ServiceID)
       REFERENCES SERVICE_RECORD(ServiceID),
   CONSTRAINT fk_sp_part    FOREIGN KEY (PartID)
       REFERENCES SPARE_PARTS(PartID)
);


CREATE TABLE INVOICE (
   InvoiceID   NUMBER        PRIMARY KEY,
   InvoiceDate DATE          DEFAULT SYSDATE,
   TaxAmount   NUMBER(10,2)  DEFAULT 0,
   PartID      NUMBER,
   TotalAmount NUMBER(10,2)  NOT NULL,
   ServiceID   NUMBER        NOT NULL,
   CustomerID  NUMBER        NOT NULL,
   CONSTRAINT fk_inv_part     FOREIGN KEY (PartID)
       REFERENCES SPARE_PARTS(PartID),
   CONSTRAINT fk_inv_service  FOREIGN KEY (ServiceID)
       REFERENCES SERVICE_RECORD(ServiceID),
   CONSTRAINT fk_inv_customer FOREIGN KEY (CustomerID)
       REFERENCES CUSTOMER(CustomerID)
);


CREATE OR REPLACE TRIGGER trg_customer_id
BEFORE INSERT ON CUSTOMER FOR EACH ROW
BEGIN
 IF :NEW.CustomerID IS NULL THEN
   SELECT seq_customer.NEXTVAL INTO :NEW.CustomerID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_vehicle_id
BEFORE INSERT ON VEHICLE FOR EACH ROW
BEGIN
 IF :NEW.VehicleID IS NULL THEN
   SELECT seq_vehicle.NEXTVAL INTO :NEW.VehicleID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_mechanic_id
BEFORE INSERT ON MECHANIC FOR EACH ROW
BEGIN
 IF :NEW.MechanicID IS NULL THEN
   SELECT seq_mechanic.NEXTVAL INTO :NEW.MechanicID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_supplier_id
BEFORE INSERT ON SUPPLIER FOR EACH ROW
BEGIN
 IF :NEW.SupplierID IS NULL THEN
   SELECT seq_supplier.NEXTVAL INTO :NEW.SupplierID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_parts_id
BEFORE INSERT ON SPARE_PARTS FOR EACH ROW
BEGIN
 IF :NEW.PartID IS NULL THEN
   SELECT seq_parts.NEXTVAL INTO :NEW.PartID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_appointment_id
BEFORE INSERT ON APPOINTMENT FOR EACH ROW
BEGIN
 IF :NEW.AppointmentID IS NULL THEN
   SELECT seq_appointment.NEXTVAL INTO :NEW.AppointmentID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_service_id
BEFORE INSERT ON SERVICE_RECORD FOR EACH ROW
BEGIN
 IF :NEW.ServiceID IS NULL THEN
   SELECT seq_service.NEXTVAL INTO :NEW.ServiceID FROM DUAL;
 END IF;
END;


CREATE OR REPLACE TRIGGER trg_invoice_id
BEFORE INSERT ON INVOICE FOR EACH ROW
BEGIN
 IF :NEW.InvoiceID IS NULL THEN
   SELECT seq_invoice.NEXTVAL INTO :NEW.InvoiceID FROM DUAL;
 END IF;
END;


-- Trigger to reduce stock when part is used in a service
CREATE OR REPLACE TRIGGER trg_reduce_stock
AFTER INSERT ON SERVICE_PART FOR EACH ROW
BEGIN
 UPDATE SPARE_PARTS
 SET StockQuantity = StockQuantity - :NEW.QuantityUsed
 WHERE PartID = :NEW.PartID;
END;

--
--COMMIT;
INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType)
VALUES ('Ali Hassan', '0300-1234567', 'ali.hassan@email.com', '35202-1234567-1', 'Regular');

INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType)
VALUES ('Sara Khan', '0321-9876543', 'sara.khan@email.com', '35202-9876543-2', 'VIP');

INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType)
VALUES ('Usman Tariq', '0333-5556677', 'usman.t@corp.com', '35202-5556677-3', 'Corporate');

INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType)
VALUES ('Fatima Noor', '0345-1112233', 'fatima.n@email.com', '35202-1112233-4', 'Regular');

INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType)
VALUES ('Bilal Ahmed', '0311-4445566', 'bilal.a@email.com', '35202-4445566-5', 'VIP');

INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID)
VALUES ('LHR-1234', 'Toyota', 'Corolla', 2019, 'White', 1001);

INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID)
VALUES ('ISB-5678', 'Honda', 'Civic', 2021, 'Black', 1002);

INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID)
VALUES ('RWP-9012', 'Suzuki', 'Alto', 2020, 'Silver', 1003);

INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID)
VALUES ('KHI-3456', 'Hyundai', 'Tucson', 2022, 'Blue', 1004);

INSERT INTO VEHICLE (LicensePlate, Make, Model, YearOfManufacture, Color, CustomerID)
VALUES ('LHR-7890', 'Toyota', 'Fortuner', 2023, 'Grey', 1005);

INSERT INTO MECHANIC (FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber)
VALUES ('Kamran Ali', 'Engine Repair', '0300-1111111', 8, 'Shift-1');

INSERT INTO MECHANIC (FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber)
VALUES ('Zubair Sheikh', 'Brake Systems', '0321-2222222', 5, 'Shift-2');

INSERT INTO MECHANIC (FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber)
VALUES ('Naeem Butt', 'Electrical Systems', '0333-3333333', 10, 'Shift-1');

INSERT INTO MECHANIC (FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber)
VALUES ('Tariq Mahmood', 'AC & Cooling', '0345-4444444', 6, 'Shift-3');

---- SUPPLIERS
INSERT INTO SUPPLIER (SupplierName, ContactPerson, PhoneNumber, Email)
VALUES ('AutoParts Plus', 'Raza Malik', '042-1234567', 'raza@autoparts.pk');

INSERT INTO SUPPLIER (SupplierName, ContactPerson, PhoneNumber, Email)
VALUES ('Premier Motors Supply', 'Aslam Khan', '051-9876543', 'aslam@premier.pk');

INSERT INTO SUPPLIER (SupplierName, ContactPerson, PhoneNumber, Email)
VALUES ('FastFix Parts', 'Irfan Javed', '021-5556677', 'irfan@fastfix.pk');


INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Engine Oil Filter', 'Filters', 850.00, 50, 6001);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Air Filter', 'Filters', 1200.00, 40, 6001);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Brake Pads (Set)', 'Brakes', 3500.00, 25, 6002);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Spark Plugs (Set of 4)', 'Ignition', 2200.00, 60, 6002);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Engine Oil 5W-30 (4L)', 'Lubricants', 2800.00, 100, 6003);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Coolant 1L', 'Lubricants', 950.00, 80, 6003);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Wiper Blades', 'Accessories', 600.00, 30, 6001);

INSERT INTO SPARE_PARTS (PartName, Category, UnitPrice, StockQuantity, SupplierID)
VALUES ('Battery 12V', 'Electrical', 12000.00, 15, 6002);

INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID)
VALUES (SYSDATE + 1, '09:00 AM', 'Scheduled', 1001, 2001);

INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID)
VALUES (SYSDATE + 2, '11:00 AM', 'Scheduled', 1002, 2002);

INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID)
VALUES (SYSDATE - 3, '10:00 AM', 'Completed', 1003, 2003);

INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID)
VALUES (SYSDATE - 1, '02:00 PM', 'In Progress', 1004, 2004);

INSERT INTO SERVICE_RECORD (ServiceType, Description, TotalCost, AppointmentID, VehicleID, MechanicID, ServiceDate, Mileage)
VALUES ('Oil Change', 'Full synthetic oil change with filter replacement', 3650.00, 4003, 2003, 3001, SYSDATE - 3, 45200);

INSERT INTO SERVICE_RECORD (ServiceType, Description, TotalCost, AppointmentID, VehicleID, MechanicID, ServiceDate, Mileage)
VALUES ('Brake Service', 'Front brake pad replacement and rotor inspection', 5500.00, 4004, 2004, 3002, SYSDATE - 1, 62000);

-- SERVICE_PART entries
INSERT INTO SERVICE_PART (ServiceID, PartID, QuantityUsed, Price)
VALUES (5001, 7001, 1, 850.00);

INSERT INTO SERVICE_PART (ServiceID, PartID, QuantityUsed, Price)
VALUES (5001, 7005, 1, 2800.00);

INSERT INTO SERVICE_PART (ServiceID, PartID, QuantityUsed, Price)
VALUES (5002, 7003, 1, 3500.00);

INVOICES
INSERT INTO INVOICE (InvoiceDate, TaxAmount, TotalAmount, ServiceID, CustomerID)
VALUES (SYSDATE - 3, 182.50, 3832.50, 5001, 1003);

INSERT INTO INVOICE (InvoiceDate, TaxAmount, TotalAmount, ServiceID, CustomerID)
VALUES (SYSDATE - 1, 275.00, 5775.00, 5002, 1004);

--COMMIT;

