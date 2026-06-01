# Architecture Overview

## Overview
The Middleware Application is a Spring Boot application that follows a layered architecture pattern. The main components of the application are:

1. **Controller Layer**: Handles HTTP requests and responses.
2. **Service Layer**: Contains business logic and interacts with the repository layer.
3. **Repository Layer**: Interacts with the database to retrieve and store data.
4. **Configuration Layer**: Contains configuration classes for various aspects of the application, such as security, Redis, and Swagger.
5. **DTO Layer**: Contains data transfer objects for transferring data between layers.
6. **Entity Layer**: Contains entity classes that map to database tables.
7. **Filter Layer**: Contains filters for processing HTTP requests and responses.
8. **Metrics Layer**: Contains classes for collecting and exposing metrics.

## Diagram
Below is a high-level diagram of the application architecture:

```
+-------------------+
|   Controller Layer  |
+-------------------+
          |
          v
+-------------------+
|    Service Layer   |
+-------------------+
          |
          v
+-------------------+
|  Repository Layer  |
+----------------端+
          |
          v
+-------------------+
| Configuration Layer |
+-------------------+
          |
          v
+-------------------+
|     DTO Layer      |
+-------------------+
          |
          v
+-------------------+
|    Entity Layer    |
+-------------------+
          |
          v
+-------------------+
|   Filter Layer     |
+-------------------+
          |
          v
+-------------------+
|   Metrics Layer    |
+-------------------+
```

## License
This project is licensed under the terms of the [MIT License](LICENSE.md).