
--View 1: Full customer summary with vehicle count and total revenue
CREATE OR REPLACE VIEW VW_CUSTOMER_SUMMARY AS
SELECT
   c.CustomerID,
   c.FullName,
   c.PhoneNumber,
   c.Email,
   c.CustomerType,
   COUNT(DISTINCT v.VehicleID)   AS TotalVehicles,
   COUNT(DISTINCT a.AppointmentID) AS TotalAppointments,
   NVL(SUM(i.TotalAmount), 0)    AS TotalRevenue
FROM CUSTOMER c
LEFT JOIN VEHICLE     v ON c.CustomerID = v.CustomerID
LEFT JOIN APPOINTMENT a ON c.CustomerID = a.CustomerID
LEFT JOIN INVOICE     i ON c.CustomerID = i.CustomerID
GROUP BY c.CustomerID, c.FullName, c.PhoneNumber, c.Email, c.CustomerType;


-- View 2: Active appointment details with customer and vehicle info
CREATE OR REPLACE VIEW VW_ACTIVE_APPOINTMENTS AS
SELECT
   a.AppointmentID,
   a.AppointmentDate,
   a.AppointmentTime,
   a.Status,
   a.BookingDate,
   c.FullName    AS CustomerName,
   c.PhoneNumber AS CustomerPhone,
   v.LicensePlate,
   v.Make || ' ' || v.Model AS VehicleModel,
   v.Color
FROM APPOINTMENT a
JOIN CUSTOMER c ON a.CustomerID = c.CustomerID
JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID
WHERE a.Status IN ('Scheduled', 'In Progress')
ORDER BY a.AppointmentDate, a.AppointmentTime;

--
---- View 3: Service record details with mechanic and vehicle info
CREATE OR REPLACE VIEW VW_SERVICE_DETAILS AS
SELECT
    sr.ServiceID,
    sr.ServiceDate,
    sr.ServiceType,
    sr.Description,
    sr.TotalCost,
    sr.Mileage,
    v.LicensePlate,
    v.Make || ' ' || v.Model AS VehicleModel,
    c.FullName   AS OwnerName,
    m.FullName   AS MechanicName,
    m.Specialization
FROM SERVICE_RECORD sr
JOIN VEHICLE  v ON sr.VehicleID  = v.VehicleID
JOIN CUSTOMER c ON v.CustomerID  = c.CustomerID
LEFT JOIN MECHANIC m ON sr.MechanicID = m.MechanicID
ORDER BY sr.ServiceDate DESC;
/

---- View 4: Low stock spare parts with supplier contact
CREATE OR REPLACE VIEW VW_LOW_STOCK_ALERT AS
SELECT
    sp.PartID,
    sp.PartName,
    sp.Category,
    sp.StockQuantity,
    sp.UnitPrice,
    s.SupplierName,
    s.PhoneNumber  AS SupplierPhone,
    s.Email        AS SupplierEmail,
    CASE
        WHEN sp.StockQuantity = 0  THEN 'OUT OF STOCK'
        WHEN sp.StockQuantity <= 5 THEN 'CRITICAL'
        ELSE 'LOW'
    END AS StockStatus
FROM SPARE_PARTS sp
LEFT JOIN SUPPLIER s ON sp.SupplierID = s.SupplierID
WHERE sp.StockQuantity <= 10
ORDER BY sp.StockQuantity ASC;
/
--
---- View 5: Monthly revenue summary
CREATE OR REPLACE VIEW VW_MONTHLY_REVENUE AS
SELECT
    TO_CHAR(i.InvoiceDate, 'YYYY-MM') AS YearMonth,
    COUNT(i.InvoiceID)                AS InvoiceCount,
    NVL(SUM(i.TotalAmount), 0)        AS TotalRevenue,
    NVL(SUM(i.TaxAmount), 0)          AS TotalTax,
    NVL(SUM(i.TotalAmount - i.TaxAmount), 0) AS BaseRevenue
FROM INVOICE i
GROUP BY TO_CHAR(i.InvoiceDate, 'YYYY-MM')
ORDER BY YearMonth DESC;
--/
----
------ View 6: Mechanic workload - how many services each mechanic has done
CREATE OR REPLACE VIEW VW_MECHANIC_WORKLOAD AS
SELECT
    m.MechanicID,
    m.FullName,
    m.Specialization,
    m.ShiftNumber,
    COUNT(sr.ServiceID)       AS TotalServices,
    NVL(SUM(sr.TotalCost), 0) AS TotalRevenue,
    MAX(sr.ServiceDate)       AS LastServiceDate
FROM MECHANIC m
LEFT JOIN SERVICE_RECORD sr ON m.MechanicID = sr.MechanicID
GROUP BY m.MechanicID, m.FullName, m.Specialization, m.ShiftNumber
ORDER BY TotalServices DESC;

---- Procedure 1: Book a new appointment (validates date and customer)
CREATE OR REPLACE PROCEDURE SP_BOOK_APPOINTMENT(
    p_CustomerID      IN NUMBER,
    p_VehicleID       IN NUMBER,
    p_AppointmentDate IN DATE,
    p_AppointmentTime IN VARCHAR2,
    p_Status          IN VARCHAR2 DEFAULT 'Scheduled',
    p_AppointmentID   OUT NUMBER
) AS
    v_count NUMBER;
BEGIN
--    -- Validate customer exists
    SELECT COUNT(*) INTO v_count FROM CUSTOMER WHERE CustomerID = p_CustomerID;
    IF v_count = 0 THEN
        RAISE_APPLICATION_ERROR(-20001, 'Customer ID ' || p_CustomerID || ' does not exist.');
    END IF;

    -- Validate vehicle belongs to customer
    SELECT COUNT(*) INTO v_count FROM VEHICLE
    WHERE VehicleID = p_VehicleID AND CustomerID = p_CustomerID;
    IF v_count = 0 THEN
        RAISE_APPLICATION_ERROR(-20002, 'Vehicle does not belong to this customer.');
    END IF;

    -- Validate appointment date is not in the past
    IF TRUNC(p_AppointmentDate) < TRUNC(SYSDATE) THEN
        RAISE_APPLICATION_ERROR(-20003, 'Appointment date cannot be in the past.');
    END IF;

    INSERT INTO APPOINTMENT
        (AppointmentDate, AppointmentTime, Status, CustomerID, VehicleID)
    VALUES
        (p_AppointmentDate, p_AppointmentTime, p_Status, p_CustomerID, p_VehicleID);

    SELECT seq_appointment.CURRVAL INTO p_AppointmentID FROM DUAL;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('Appointment #' || p_AppointmentID || ' booked successfully.');
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        RAISE;
END SP_BOOK_APPOINTMENT;
/

---- Procedure 2: Complete a service and auto-generate invoice
CREATE OR REPLACE PROCEDURE SP_COMPLETE_SERVICE_AND_INVOICE(
    p_ServiceID  IN NUMBER,
    p_TaxRate    IN NUMBER DEFAULT 0.05,
    p_InvoiceID  OUT NUMBER
) AS
    v_TotalCost  NUMBER;
    v_CustomerID NUMBER;
    v_TaxAmount  NUMBER;
    v_TotalAmount NUMBER;
    v_count      NUMBER;
BEGIN
    -- Validate service exists
    SELECT COUNT(*) INTO v_count FROM SERVICE_RECORD WHERE ServiceID = p_ServiceID;
    IF v_count = 0 THEN
        RAISE_APPLICATION_ERROR(-20010, 'Service ID ' || p_ServiceID || ' does not exist.');
    END IF;

    -- Get service cost and customer
    SELECT sr.TotalCost, c.CustomerID
    INTO v_TotalCost, v_CustomerID
    FROM SERVICE_RECORD sr
    JOIN VEHICLE  v ON sr.VehicleID  = v.VehicleID
    JOIN CUSTOMER c ON v.CustomerID  = c.CustomerID
    WHERE sr.ServiceID = p_ServiceID;

    v_TaxAmount   := ROUND(v_TotalCost * p_TaxRate, 2);
    v_TotalAmount := v_TotalCost + v_TaxAmount;

    -- Check if invoice already exists for this service
    SELECT COUNT(*) INTO v_count FROM INVOICE WHERE ServiceID = p_ServiceID;
    IF v_count > 0 THEN
        RAISE_APPLICATION_ERROR(-20011, 'Invoice already exists for Service #' || p_ServiceID);
    END IF;

    INSERT INTO INVOICE (InvoiceDate, TaxAmount, TotalAmount, ServiceID, CustomerID)
    VALUES (SYSDATE, v_TaxAmount, v_TotalAmount, p_ServiceID, v_CustomerID);

    SELECT seq_invoice.CURRVAL INTO p_InvoiceID FROM DUAL;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('Invoice #' || p_InvoiceID || ' generated. Total: Rs ' || v_TotalAmount);
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        RAISE;
END SP_COMPLETE_SERVICE_AND_INVOICE;
/
--
---- Procedure 3: Restock spare part and raise alert if still low
CREATE OR REPLACE PROCEDURE SP_RESTOCK_PART(
    p_PartID   IN NUMBER,
    p_Quantity IN NUMBER
) AS
    v_NewStock NUMBER;
    v_PartName VARCHAR2(100);
BEGIN
    IF p_Quantity <= 0 THEN
        RAISE_APPLICATION_ERROR(-20020, 'Restock quantity must be positive.');
    END IF;

    UPDATE SPARE_PARTS
    SET StockQuantity = StockQuantity + p_Quantity
    WHERE PartID = p_PartID
    RETURNING StockQuantity, PartName INTO v_NewStock, v_PartName;

    IF SQL%ROWCOUNT = 0 THEN
        RAISE_APPLICATION_ERROR(-20021, 'Part ID ' || p_PartID || ' not found.');
    END IF;

    COMMIT;

    -- Raise alert if still low stock after restock
    IF v_NewStock <= 10 THEN
        DBMS_ALERT.SIGNAL('LOW_STOCK_ALERT',
            'Part "' || v_PartName || '" (ID:' || p_PartID ||
            ') still low after restock. Current qty: ' || v_NewStock);
        COMMIT;
    END IF;

    DBMS_OUTPUT.PUT_LINE('Part "' || v_PartName || '" restocked. New stock: ' || v_NewStock);
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        RAISE;
END SP_RESTOCK_PART;
/
--
---- Procedure 4: Cancel all scheduled appointments for a vehicle
CREATE OR REPLACE PROCEDURE SP_CANCEL_VEHICLE_APPOINTMENTS(
    p_VehicleID    IN NUMBER,
    p_CancelledCount OUT NUMBER
) AS
BEGIN
    UPDATE APPOINTMENT
    SET Status = 'Cancelled'
    WHERE VehicleID = p_VehicleID
      AND Status IN ('Scheduled', 'In Progress');

    p_CancelledCount := SQL%ROWCOUNT;
    COMMIT;

    DBMS_OUTPUT.PUT_LINE(p_CancelledCount || ' appointment(s) cancelled for Vehicle #' || p_VehicleID);
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        RAISE;
END SP_CANCEL_VEHICLE_APPOINTMENTS;
/
--
---- Procedure 5: Get full customer history report
CREATE OR REPLACE PROCEDURE SP_CUSTOMER_HISTORY(
    p_CustomerID IN NUMBER,
    p_cursor     OUT SYS_REFCURSOR
) AS
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM CUSTOMER WHERE CustomerID = p_CustomerID;
    IF v_count = 0 THEN
        RAISE_APPLICATION_ERROR(-20030, 'Customer ID ' || p_CustomerID || ' not found.');
    END IF;

    OPEN p_cursor FOR
        SELECT
            sr.ServiceID,
            sr.ServiceDate,
            sr.ServiceType,
            sr.Description,
            sr.TotalCost,
            v.LicensePlate,
            v.Make || ' ' || v.Model AS Vehicle,
            m.FullName AS Mechanic,
            i.InvoiceID,
            i.TotalAmount AS InvoiceTotal
        FROM SERVICE_RECORD sr
        JOIN VEHICLE  v ON sr.VehicleID  = v.VehicleID
        LEFT JOIN MECHANIC m ON sr.MechanicID = m.MechanicID
        LEFT JOIN INVOICE  i ON sr.ServiceID  = i.ServiceID
        WHERE v.CustomerID = p_CustomerID
        ORDER BY sr.ServiceDate DESC;
END SP_CUSTOMER_HISTORY;
--/
--
--

---- Alert trigger: fires when a new appointment is booked
CREATE OR REPLACE TRIGGER TRG_ALERT_NEW_APPOINTMENT
AFTER INSERT ON APPOINTMENT
FOR EACH ROW
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'New appointment #' || :NEW.AppointmentID ||
             ' scheduled for ' || TO_CHAR(:NEW.AppointmentDate, 'DD-Mon-YYYY') ||
             ' at ' || :NEW.AppointmentTime ||
             ' (Customer: ' || :NEW.CustomerID || ')';
    DBMS_ALERT.SIGNAL('NEW_APPOINTMENT_ALERT', v_msg);
    COMMIT;
END TRG_ALERT_NEW_APPOINTMENT;
/
--
---- Alert trigger: fires when spare part stock drops to 10 or below
CREATE OR REPLACE TRIGGER TRG_ALERT_LOW_STOCK
AFTER UPDATE OF StockQuantity ON SPARE_PARTS
FOR EACH ROW
WHEN (NEW.StockQuantity <= 10 AND OLD.StockQuantity > 10)
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'LOW STOCK WARNING: Part "' || :NEW.PartName ||
             '" (ID:' || :NEW.PartID ||
             ') has dropped to ' || :NEW.StockQuantity || ' units.';
    DBMS_ALERT.SIGNAL('LOW_STOCK_ALERT', v_msg);
    COMMIT;
END TRG_ALERT_LOW_STOCK;
/
--
---- Alert trigger: fires when an invoice is created
CREATE OR REPLACE TRIGGER TRG_ALERT_INVOICE_CREATED
AFTER INSERT ON INVOICE
FOR EACH ROW
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'Invoice #' || :NEW.InvoiceID ||
             ' created for Customer #' || :NEW.CustomerID ||
             '. Total Amount: Rs ' || :NEW.TotalAmount;
    DBMS_ALERT.SIGNAL('INVOICE_CREATED_ALERT', v_msg);
    COMMIT;
END TRG_ALERT_INVOICE_CREATED;
/

COMMIT;

-- Alert trigger: fires when a new appointment is booked
CREATE OR REPLACE TRIGGER TRG_ALERT_NEW_APPOINTMENT
AFTER INSERT ON APPOINTMENT
FOR EACH ROW
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'New appointment #' || :NEW.AppointmentID ||
             ' scheduled for ' || TO_CHAR(:NEW.AppointmentDate, 'DD-Mon-YYYY') ||
             ' at ' || :NEW.AppointmentTime ||
             ' (Customer: ' || :NEW.CustomerID || ')';
    DBMS_ALERT.SIGNAL('NEW_APPOINTMENT_ALERT', v_msg);
    -- *** REMOVED COMMIT — illegal inside a DML trigger (ORA-04092) ***
END TRG_ALERT_NEW_APPOINTMENT;

-- Alert trigger: fires when spare part stock drops to 10 or below
CREATE OR REPLACE TRIGGER TRG_ALERT_LOW_STOCK
AFTER UPDATE OF StockQuantity ON SPARE_PARTS
FOR EACH ROW
WHEN (NEW.StockQuantity <= 10 AND OLD.StockQuantity > 10)
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'LOW STOCK WARNING: Part "' || :NEW.PartName ||
             '" (ID:' || :NEW.PartID ||
             ') has dropped to ' || :NEW.StockQuantity || ' units.';
    DBMS_ALERT.SIGNAL('LOW_STOCK_ALERT', v_msg);
    
END TRG_ALERT_LOW_STOCK;

-- Alert trigger: fires when an invoice is created
CREATE OR REPLACE TRIGGER TRG_ALERT_INVOICE_CREATED
AFTER INSERT ON INVOICE
FOR EACH ROW
DECLARE
    v_msg VARCHAR2(500);
BEGIN
    v_msg := 'Invoice #' || :NEW.InvoiceID ||
             ' created for Customer #' || :NEW.CustomerID ||
             '. Total Amount: Rs ' || :NEW.TotalAmount;
    DBMS_ALERT.SIGNAL('INVOICE_CREATED_ALERT', v_msg);
   
END TRG_ALERT_INVOICE_CREATED;

COMMIT;
