-- One-time setup for a new, empty database: creates the first administrator (admin / Admin@123).
-- Start the application once so the tables exist, close it, then run this file in MySQL.
INSERT INTO freshmart.administrators (username, full_name, password_hash, position)
VALUES ('admin', 'FreshMart Administrator', '600000:GBskNjziaS47/JdeNRMIQw==:FIwEmH0K7hgU9hz6J/AxYnjyvZqTE3TbXzVjHj1uj4o=', 0);
