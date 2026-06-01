# Installation Guide

## Prerequisites
Before installing the Middleware Application, make sure you have the following prerequisites installed on your system:

- Java 17 or higher
- Maven 3.8 or higher
- PostgreSQL or any other supported database
- Redis server

## Installation Steps
1. Clone the repository:

```bash
$ git clone https://gitea.example.com/your-username/middleware-application.git
```.

2. Navigate to the project directory:

```bash
$ cd middleware-application
```.

3. Build the project using Maven:

```bash
$ mvnw clean install
```.

4. Configure the database connection in the `application.yml` file.

5. Start the application:

```bash
$ mvnw spring-boot:run
```.

6. Access the application at http://localhost:8080.

## Configuration
For configuration details, please refer to the [CONFIG.md](CONFIG.md) file.

## License
This project is licensed under the terms of the [MIT License](LICENSE.md).