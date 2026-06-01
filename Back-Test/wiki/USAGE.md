# Usage Guide

## Overview
The Middleware Application provides a REST API with various endpoints for user authentication, IP banning, and other functionalities. Below are some examples of how to use the API:

## Authentication
To authenticate, send a POST request to the `/auth/login` endpoint with the following JSON payload:

```json
{
  "username": "your-username",
  "password": "your-password"
}
```

Upon successful authentication, you will receive a JWT token in the response. Use this token to access protected endpoints by including it in the `Authorization` header as a Bearer token.

## IP Ban
To ban an IP address, send a POST request to the `/ip-ban/ban` endpoint with the following JSON payload:

```json
{
  "ipAddress": "192.168.1.1"
}
```

## Metrics
To view metrics, send a GET request to the `/metrics` endpoint.

## Swagger Documentation
Access the Swagger documentation at http://localhost:8080/swagger-ui.html to explore the available endpoints and their parameters.

## License
This project is licensed under the terms of the [MIT License](LICENSE.md).