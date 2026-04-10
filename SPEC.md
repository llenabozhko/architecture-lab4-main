## Технічна специфікація: Notes App / "Цифровий щоденник" (REST API)

### 1) Опис проєкту

Цей застосунок є прикладом **промислової архітектури з рознесенням за функціональними блоками**: акаунти користувачів та нотатки.

- **Тип застосунку**: REST API (управління через Postman)
- **База даних**: H2 in-memory (готова для підключення Postrges)
- **Основні сутності**: `User`, `Note`, `Category`

### 2) Архітектура (Feature-based shape)

Проєкт побудований на основі лабораторної `vakulenko/architecture-lab4`, де виділено **два функціональних модулі**:

- `org.example.account`
  - `api`, `api.dto`
  - `service`, `repository`, `repository.model`
- `org.example.diary`
  - `api`, `api.dto`
  - `service`, `service.exception`
  - `repository`, `repository.model`

> Пакет `diary` — це окремий функціональний модуль для роботи з нотатками. API, payload-и, правила повністю відповідають вимогам щоденника.

### 3) Ендпоїнти

- Users: `POST /users`, `GET /users`, `GET /users/{id}`
- Categories: `POST /categories`, `GET /categories`, `PUT /categories/{id}`
- Notes: `POST /notes`, `GET /notes/{id}`, `PUT /notes/{id}`, `DELETE /notes/{id}`, `GET /notes/search`, `POST /notes/{id}/categories/{categoryId}`

### 4) Бізнес-правила

- `joint` нотатки мають створюватися лише premium-користувачами.
- Усі автори `joint` нотатки мають бути premium.
- Non-premium користувачі мають ліміт лише 10 `public` нотаток.
- Нотатки з `private/joint` доступні лише авторам, `public` — усім.

### 5) Формат помилок

Стандартна відповідь помилки (`ApiErrorResponse`):

```json
{
  "timestamp": "2026-04-10T10:26:50.366Z",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have access to note 123",
  "path": "/notes/123"
}
```

### 6) Запуск і тести

Для локального Maven у Windows:

```powershell
.\.tools\apache-maven-3.9.6\bin\mvn.cmd clean test
```
