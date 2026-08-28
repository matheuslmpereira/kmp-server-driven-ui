FROM gradle:8.13-jdk21-alpine AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon :backend:installDist

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /workspace/backend/build/install/backend/ ./
USER app
EXPOSE 8080
ENTRYPOINT ["/app/bin/backend"]
