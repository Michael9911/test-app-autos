# Configuration Guide

## Database Configuration
To configure the database, edit the `application.yml` file and set the following properties:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/middleware
    username: your-username
    password: your-password
    driver-class-name: org.postgresql.Driver
```.

## Redis Configuration
To configure Redis, edit the `application.yml` file and set the following properties:

```yaml
spring:
  redis:
    host: localhost
    port: 6379
```.

## Security Configuration
To configure security settings, edit the `application.yml` file and set the following properties:

```yaml
middleware:
  jwt:
    secret-key: your-secret-key
    token-expiration: 3600
```.

## License
This project is licensed under the terms of the [MIT License](LICENSE.md).