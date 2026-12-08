# SHOPORA MySQL Database Deployment Guide

## 1. Import Schema & Seed Data into MySQL 8
Run this single command on your server (or local MySQL 8 instance):

```bash
mysql -u root -p < C:\Project\backend\database\shopora_mysql_full.sql
```
*(Or in MySQL Workbench / phpMyAdmin, open and execute `shopora_mysql_full.sql`.)*

This creates:
- Database: `shopora` (`utf8mb4_unicode_ci`)
- Tables: `users`, `products`, `orders`, `order_items` (with indexes and foreign keys)
- Seeded data: `2` users (`alex.morgan@email.com` / `Shopora@123`, `demo@shopora.com` / `Shopora@123`), `36` products, and `2` sample orders

---

## 2. Optional: Create a Dedicated Production MySQL User
```sql
CREATE USER IF NOT EXISTS 'shopora_user'@'%' IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';
GRANT ALL PRIVILEGES ON shopora.* TO 'shopora_user'@'%';
FLUSH PRIVILEGES;
```

---

## 3. Run Spring Boot Backend Against MySQL
Set your environment variables and activate the `mysql` Spring profile (`application-mysql.properties`):

```powershell
cd C:\Project\backend
$env:DB_URL="jdbc:mysql://localhost:3306/shopora?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
$env:JWT_SECRET="replace-with-a-32-plus-character-random-secret"
java -jar target\shopora-backend-1.0.0.jar --spring.profiles.active=mysql
```
