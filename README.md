# 🚀 Запуск проекта: Spring Boot + Ollama + PostgreSQL

## 📦 Требования
- Docker + Docker Compose
- JDK 21
- Gradle (или использовать `./gradlew`)

---

## ⚙️ Шаг 1. Запуск контейнеров

Создай файл `docker-compose.yml`:

```bash
  docker compose up -d
```

Проверка, что база есть

```bash
  docker exec -it postgres psql -U postgres -c "\l"
```

Если базы ragdb нет:

```bash
  docker exec -it postgres createdb -U postgres ragdb
```
---

## ⚙️ Шаг 2. Настройка Ollama

Проверить список моделей:

```bash
  docker exec -it ollama ollama list
```

Должно быть что-то типо:

```
  gemma3:4b
  mxbai-embed-large:latest
```

Проверить API:

```bash
  curl http://localhost:11431/api/tags | jq
```

---

## ⚙️ Шаг 3. Проверка работы

Выполнить запрос к Ollama по API:

```bash
  curl http://localhost:11431/api/generate -d '{
  "model": "gemma3:4b",
  "prompt": "Привет! Сколько стран в мире?"
}'
```

- **Чат**: http://localhost:8080
- **PgAdmin**: http://localhost:5050
- **Ollama API**: http://localhost:11431
---

## Выключение

```bash
  docker-compose down
```
С форматированием (удалит все данные)
  ```bash
  docker-compose down -v
```
---

## Если что-то пошло не так

- Порт занят? Поменяйте в `docker-compose.yml`
- Ollama не отвечает? `docker-compose logs ollama`, попробовать выключить VPN
- Spring Boot ругается? Проверьте, что Docker контейнеры запущены
