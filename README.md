# SHOPORA — Java Spring Boot + MySQL Backend

Spring Boot 3 + Spring Security + BCrypt + JWT + JavaMailSender + Spring Data JPA + MySQL 8 backend for the **SHOPORA – Your Daily Edit** E-Commerce platform.

## Tech Stack
- **Java 17+** & **Spring Boot 3.4**
- **Spring Security** (`BCryptPasswordEncoder`, `AuthenticationManager`, `UserDetailsService`, CORS, Stateless JWT Filter)
- **Spring Data JPA** + **MySQL 8**
- **JavaMailSender** (SMTP Email OTP verification via environment variables)

## Database Setup (MySQL)
1. Ensure MySQL 8 is running on port `3306`.
2. Run [database/schema.sql](database/schema.sql) and [database/seed.sql](database/seed.sql):
   ```sql
   SOURCE database/schema.sql;
   SOURCE database/seed.sql;
   ```
3. Copy `.env.example` to `.env` (or export environment variables):
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
   - `JWT_SECRET`
   - `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `SMTP_FROM`

## Run Locally
```bash
mvn spring-boot:run
```
Server runs on `http://localhost:8080`.
