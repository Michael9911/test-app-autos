# Security Guide

## Overview
The Middleware Application follows best practices for security to ensure that the application is protected against common threats such as SQL injection, cross-site scripting (XSS), and cross-site request forgery (CSRF).

## Security Features
- **JWT Authentication**: The application uses JWT tokens for authentication, which are signed and encrypted to ensure their integrity and confidentiality.
- **IP Ban Service**: The application includes an IP ban service to prevent unauthorized access from specific IP addresses.
- **CSRF Protection**: The application includes CSRF protection to prevent cross-site request forgery attacks.
- **Security Headers**: The application sets various security headers to enhance the security of HTTP communications.
- **Input Validation**: The application includes input validation to prevent SQL injection and other types of attacks.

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