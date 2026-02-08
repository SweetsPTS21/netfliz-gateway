# Netfliz Gateway

API Gateway cho hệ thống Netfliz - xử lý authentication, rate limiting và routing requests đến các microservices.

## 🚀 Công nghệ sử dụng

| Công nghệ | Phiên bản | Mục đích |
|-----------|-----------|----------|
| **Spring Boot** | 4.0.2 | Framework chính |
| **Spring Security** | - | JWT Authentication |
| **Spring WebFlux** | - | HTTP Client (WebClient) |
| **Redis** | - | Rate Limiting (distributed) |
| **Bucket4j** | 8.7.0 | Token bucket algorithm |
| **JJWT** | 0.12.3 | JWT processing |

## 📋 Chức năng chính

### 1. Authentication (JWT)
- Xác thực requests bằng JWT token
- Forward user info đến downstream services qua header `X-User-Id`
- Public endpoints không yêu cầu authentication

### 2. Rate Limiting
- Giới hạn số requests/phút cho mỗi user hoặc IP
- Sử dụng Redis cho distributed rate limiting
- Fallback sang in-memory khi Redis không khả dụng
- Response headers: `X-RateLimit-Remaining`

### 3. Routing
- Dynamic routing dựa trên path patterns
- Forward requests đến các downstream services
- Hỗ trợ strip prefix và keep original path

## 🔗 Routes Configuration

| Path | Service | Auth | Mô tả |
|------|---------|------|-------|
| `/api/v1/auth/**` | api-service:8080 | ❌ | Login, register |
| `/api/v1/main/**` | api-service:8080 | ✅ | Main API |
| `/api/v1/encoding/**` | encoder-service:8081 | ✅ | Encoding jobs |
| `/graphql` | api-service:8080 | ✅ | GraphQL endpoint |

## ⚙️ Configuration

### Environment Variables

```bash
# Server
SERVER_PORT=9000

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

# JWT
JWT_SECRET=your-secret-key

# Services
API_SERVICE_URL=http://localhost:8080
ENCODER_SERVICE_URL=http://localhost:8081
```

## 🏃 Chạy ứng dụng

### Prerequisites
- Java 17+
- Redis server
- Maven

### Development

```bash
# Start Redis
docker run -d -p 6379:6379 redis:alpine

# Run gateway
./mvnw spring-boot:run
```

### Production

```bash
./mvnw clean package -DskipTests
java -jar target/netfliz-gateway-0.0.1-SNAPSHOT.jar
```

## 📁 Cấu trúc project

```
src/main/java/com/netfliz/gateway/
├── auth/           # JWT authentication
├── ratelimit/      # Rate limiting với Redis
├── route/          # Request routing
└── common/         # Shared utilities
```

## 📡 Health Check

```bash
curl http://localhost:9000/health
```

Response:
```json
{
  "success": true,
  "data": "healthy",
  "message": "Gateway is running"
}
```
