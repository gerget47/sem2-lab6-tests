# Лабораторная работа 6

Выполнил Игорь Гергет

## Все тесты

Запустите Docker и выполните команду в папке проекта с JDK 21

```powershell
.\mvnw.cmd test
```

Testcontainers сам поднимет PostgreSQL для интеграционных тестов

## Только unit-тесты

```powershell
.\mvnw.cmd test "-Dtest=*ServiceTest"
```
