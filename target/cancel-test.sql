CREATE TABLE users (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50), email VARCHAR(100), password VARCHAR(100), firstName VARCHAR(50), lastName VARCHAR(50), created_at TIMESTAMP);
INSERT INTO shop_orders(session_id,items,amount_ore,payment_status,customer_email) VALUES ('cs_preview','1 x Matte Clay',16900,'paid','buyer@example.org');
INSERT INTO purchases(user_id,session_id,ordered_at) VALUES (1,'cs_preview',CURRENT_TIMESTAMP);
INSERT INTO bookings(user_id,starts_at,beard) VALUES (1,DATEADD('DAY',1,CURRENT_DATE)+TIME '12:00:00',false),(2,DATEADD('DAY',2,CURRENT_DATE)+TIME '11:00:00',true);
