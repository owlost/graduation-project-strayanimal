# A Helping Paw - Stray Animal Volunteer Platform

> **MSc Graduation Project** 

## Project Overview

**A Helping Paw** is a stray animal rescue platform based on "Computing as a Formalizer" concept. The project turns vague "help animals" requests into clear, trackable rescue tasks. It includes a volunteer credit system to attract many student volunteers for organized rescue work.

### Key Features
- **Volunteer Credit System**: Designed to connect with university credit systems to attract student volunteers
- **AI Animal Recognition**: Uses Google Gemini AI to identify animal types, health status, and emergency levels
- **High-Performance Location Service**: Uses Redis GEO for location queries with O(log N) complexity
- **High Concurrency Control**: Uses pessimistic and optimistic locks to ensure data consistency
- **Complete Volunteer Management**: Activity creation, signup, check-in, notifications and more
- **Four-Level Permission System**: Guest, regular user, volunteer, and admin roles


## Tech Stack
**Backend**: Spring Boot + MyBatis Plus + MySQL + Redis + Google Gemini API  
**Frontend**: Vue 3 + Vite + Element Plus + Leaflet + Axios

**Database Design**: Follows 1NF-3NF normalization principles, includes user management, activity management, signup/check-in, notification system and other core modules

## Quick Start

### 4.1 Required Software
- **JDK 17** - Java development environment
- **Node.js 16+** - Frontend development environment  
- **Maven** - Java project build tool
- **MySQL 8.0+** - Database
- **Redis 6.0+** - Cache database

### 4.2 How to Setup

#### Step 1-3: Project Setup
```bash
# Clone the project
git clone https://github.com/your-username/A-Helping-Paw-Stray-Animal-Rescue-Platform.git
cd A-Helping-Paw-Stray-Animal-Rescue-Platform

# Install backend dependencies
cd backend-strayAnimals
mvn clean install

# Install frontend dependencies
cd ../frontend-strayAnimals
npm install
```

#### Step 4: Database Setup
```bash
# Create database (run in MySQL)
CREATE DATABASE stray_animal_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# Import database structure
mysql -u root -p stray_animal_platform < stray_animal_platform.sql
```

#### Step 5: Configuration Setup
**Rename `application-github.yaml` to `application.yaml`:**
```bash
# Rename config file
mv backend-strayAnimals/src/main/resources/application-github.yaml backend-strayAnimals/src/main/resources/application.yaml
```

**Then edit the configuration in `application.yaml`:**

**Database connection config:**
```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/stray_animal_platform
    username: root                    # Change to your username
    password: your-password           # Change to your password
    type: com.alibaba.druid.pool.DruidDataSource
```

**Redis config:**
```yaml
redis:
  host: localhost                     # Change to your Redis address
  port: 6379                         # Change to your port
  password: your-redis-password       # Change to your Redis password
```

**File upload config:**
```yaml
upload:
  path: ./uploads/                    # Change to your preferred path
```

**Google AI API key:**
**Edit in `application.yaml`:**
```yaml
google:
  api:
    key: your-google-ai-api-key      # Change to your API key
```
*You can get a free API key from [Google AI Studio]*

#### Step 6: Port Configuration
- **Backend port**: `8080`
- **Frontend port**: `5173`

#### Step 7: Run the Application
```bash
# Start backend (in backend-strayAnimals folder)
mvn spring-boot:run

# Start frontend (in frontend-strayAnimals folder)
npm run dev
```

#### Step 8: Access in Browser
Open `http://localhost:5173/` and you can see the application!

