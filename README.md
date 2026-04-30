# Shenandoah Wilderness Weather Station — Backend

Spring Boot REST API backend for the Wilderness Weather Station app.

---

## Tech Stack

| Layer          | Technology                  |
|----------------|-----------------------------|
| Framework      | Spring Boot 3.2             |
| Language       | Java 17                     |
| Security       | Spring Security + JWT       |
| Database       | H2 (dev) / MySQL (prod)     |
| ORM            | Spring Data JPA / Hibernate |
| Weather Data   | OpenWeatherMap API          |
| Build Tool     | Maven                       |

---

## Setup & Run

### 1. Prerequisites
- Java 17+
- Maven 3.8+

### 2. Configure your API key
Open `src/main/resources/application.properties` and set:
```
app.weather.api-key=YOUR_OPENWEATHERMAP_API_KEY_HERE
```
Get a free key at https://openweathermap.org/api

### 3. Run the app
```bash
mvn spring-boot:run
```
The server starts at **http://localhost:8080**

### 4. Access H2 Console (dev only)
http://localhost:8080/h2-console  
JDBC URL: `jdbc:h2:mem:weatherstationdb`

---

## Default Users (seeded on startup)

| Username  | Password    | Role    |
|-----------|-------------|---------|
| ranger01  | forest2025  | RANGER  |
| visitor   | explore     | VISITOR |

---

## API Endpoints

### Auth
| Method | Endpoint              | Auth     | Description                  |
|--------|-----------------------|----------|------------------------------|
| POST   | /api/auth/login       | None     | Login, returns JWT token     |
| POST   | /api/auth/register    | None     | Create new account           |

**Login request body:**
```json
{
  "username": "ranger01",
  "password": "forest2025",
  "role": "RANGER"
}
```
**Login response:**
```json
{
  "token": "eyJhbGci...",
  "username": "ranger01",
  "fullName": "Ranger Kim",
  "role": "RANGER",
  "expiresInMs": 3600000
}
```

### Weather
| Method | Endpoint                 | Auth         | Description                       |
|--------|--------------------------|--------------|-----------------------------------|
| GET    | /api/weather/zones       | None         | All zones with current weather    |
| GET    | /api/weather/zones/{id}  | Required     | Single zone weather detail        |
| POST   | /api/weather/refresh     | Ranger only  | Force immediate weather refresh   |

**All zones response:**
```json
{
  "zones": [
    {
      "zoneId": 1,
      "zoneName": "Skyline Drive Summit",
      "temperatureF": 84.2,
      "humidity": 52,
      "windSpeedMph": 7.0,
      "condition": "Partly Sunny",
      "heatAlert": false,
      "freezeAlert": false,
      "heatThresholdF": 95.0,
      "coldThresholdF": 32.0,
      "fetchedAt": "2025-06-01T14:30:00"
    }
  ],
  "activeAlerts": 0,
  "generatedAt": "2025-06-01T14:30:00"
}
```

### Alerts (Ranger only for write operations)
| Method | Endpoint                 | Auth         | Description                       |
|--------|--------------------------|--------------|-----------------------------------|
| GET    | /api/alerts/logs         | Required     | Last 50 alert events              |
| GET    | /api/alerts/thresholds   | Required     | View current thresholds           |
| POST   | /api/alerts/thresholds   | Ranger only  | Update heat/cold thresholds       |
| POST   | /api/alerts/broadcast    | Ranger only  | Broadcast alert to all visitors   |

**Update threshold body:**
```json
{
  "zoneId": null,
  "heatThresholdF": 95.0,
  "coldThresholdF": 32.0
}
```
Set `zoneId` to a zone ID for a per-zone override, or `null` for the global default.

**Broadcast body:**
```json
{
  "zoneId": null,
  "message": "Extreme heat conditions in effect across all zones."
}
```

---

## Calling the API from the Frontend

After login, include the JWT token in every request:
```javascript
const response = await fetch('http://localhost:8080/api/weather/zones', {
  headers: {
    'Authorization': `Bearer ${token}`
  }
});
```

---

## Functional Requirements Covered

- [x] Role-based login (RANGER / VISITOR)
- [x] JWT authentication (stateless, secure)
- [x] Weather data per zone (live via OpenWeatherMap)
- [x] Configurable alert thresholds (per zone or global)
- [x] Alert logging to database
- [x] Ranger-only broadcast endpoint
- [x] Automatic weather refresh every 10 minutes

## Nonfunctional Requirements Covered

- [x] **Security**: BCrypt password hashing, JWT tokens, role enforcement via @PreAuthorize
- [x] **Input validation**: Jakarta Validation on all request bodies
- [x] **Rate limiting**: Session-based login attempt tracking
- [x] **Scalability**: Stateless auth (horizontal scaling friendly)
- [x] **Observability**: SLF4J logging throughout
- [x] **Testability**: Integration tests with MockMvc
