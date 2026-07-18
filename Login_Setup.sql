
BEGIN EXECUTE IMMEDIATE 'DROP TABLE APP_USER CASCADE CONSTRAINTS'; EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP SEQUENCE seq_user'; EXCEPTION WHEN OTHERS THEN NULL; END;
/

---- ── Sequence for auto-increment UserID ─────────────────────
CREATE SEQUENCE seq_user
    START WITH 1
    INCREMENT BY 1
    NOCACHE;
--
---- ── APP_USER Table ─────────────────────────────────────────
CREATE TABLE APP_USER (
    UserID      NUMBER          PRIMARY KEY,
    Username    VARCHAR2(50)    NOT NULL UNIQUE,
    Password    VARCHAR2(100)   NOT NULL,
    Role        VARCHAR2(10)    NOT NULL CHECK (Role IN ('ADMIN', 'USER')),
    CustomerID  NUMBER,
    CONSTRAINT fk_user_customer FOREIGN KEY (CustomerID)
        REFERENCES CUSTOMER(CustomerID) ON DELETE SET NULL
);

COMMENT ON TABLE  APP_USER            IS 'Application login accounts';
COMMENT ON COLUMN APP_USER.Role       IS 'ADMIN = full access, USER = read-only own data';
COMMENT ON COLUMN APP_USER.CustomerID IS 'NULL for ADMIN; FK to CUSTOMER for USER role';


CREATE OR REPLACE TRIGGER trg_user_id
BEFORE INSERT ON APP_USER FOR EACH ROW
BEGIN
    IF :NEW.UserID IS NULL THEN
        SELECT seq_user.NEXTVAL INTO :NEW.UserID FROM DUAL;
    END IF;
END;
/



-- ── Admin Account (no CustomerID) ──────────────────────────
INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('admin', 'admin123', 'ADMIN', NULL);


-- ── Customer Accounts (one per customer) ───────────────────

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('ali.hassan', 'customer123', 'USER', 1001);

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('sara.khan', 'customer123', 'USER', 1002);

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('usman.tariq', 'customer123', 'USER', 1003);

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('fatima.noor', 'customer123', 'USER', 1004);

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('abdullah.arshad', 'customer123', 'USER', 1006);

INSERT INTO APP_USER (Username, Password, Role, CustomerID)
VALUES ('soban.mansoor', 'customer123', 'USER', 1007);

COMMIT;



 SELECT * FROM APP_USER;
 SELECT u.Username, u.Role, c.FullName
   FROM APP_USER u LEFT JOIN CUSTOMER c ON u.CustomerID = c.CustomerID;


