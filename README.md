# Expense Tracker — Microservices (Spring Boot)

An expense tracking system built as independent microservices that talk to each other through Kafka.

## Services

| Service | Folder | Tech | Port |
|---|---|---|---|
| Auth service | `authservice/` | Java, Spring Boot, Spring Security (JWT), MySQL, Kafka producer | 9898 |
| User service | `userservice/` | Java, Spring Boot, MySQL, Kafka consumer | 9810 |
| Expense service | `expenseservice/` | Java, Spring Boot, MySQL, Kafka consumer | 9820 |
| DS service | `dsservice/` | Python, Flask, LangChain (Mistral) | 8010 |
| Infrastructure | `infra/` | Docker Compose, Kafka, MySQL, Kong, CloudFormation | — |

## Features

