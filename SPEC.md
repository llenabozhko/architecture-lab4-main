## Технічна специфікація: Notes App / “Цифровий щоденник” (REST API)

### 1) Призначення та межі системи

Система призначена для **збереження та обліку нотаток** користувачів: робочих записів і особистих нотаток.

- **Тип застосунку**: REST API (демонстрація через Postman)
- **Дані**: H2 in-memory база (дані скидаються при перезапуску)
- **Ключові сутності**: `User`, `Note`, `Category`

### 2) Архітектура (Layered Architecture Pattern)

Застосунок структурований на основі 3 шарів:

- **Presentation Layer** (`org.example.presentation.*`)\n+  - REST контролери (`controller`)\n+  - DTO (`dto`)\n+  - глобальна обробка помилок (`ApiExceptionHandler`)\n+  - мапінг Entity → DTO (`mapper`)\n+- **Application Layer** (`org.example.application.*`)\n+  - бізнес-логіка (правила преміум/доступу/лімітів)\n+  - пошук і фільтрація (JPA Specification)\n+  - контекст авторизації (витяг користувача з `X-User-Id`)\n+- **Data Layer** (`org.example.data.*`)\n+  - JPA-entities та зв’язки\n+  - repositories (Spring Data JPA)\n+  - індекси для продуктивного пошуку\n+
```mermaid
flowchart TD
    postman[PostmanClient] --> controllers[PresentationLayer_Controllers]
    controllers --> services[ApplicationLayer_Services]
    services --> repos[DataLayer_Repositories]
    repos --> h2[H2_InMemoryDB]
```

### 3) Дані та схеми сутностей

#### 3.1 User

**Призначення**: користувач застосунку, який може бути premium або звичайним.

Поля:
- `id`: integer (Long)\n+- `username`: string (унікальний)\n+- `surname`: string (опціонально)\n+- `name`: string\n+- `is_premium`: boolean\n+- `password`: string\n+
DTO створення користувача (request):

```json
{
  "username": "maria.notes",
  "surname": "Bondar",
  "name": "Maria",
  "isPremium": true,
  "password": "secret4"
}
```

DTO відповіді (response) **не повертає пароль**:

```json
{
  "id": 10,
  "username": "maria.notes",
  "surname": "Bondar",
  "name": "Maria",
  "is_premium": true
}
```

#### 3.2 Category

Поля:
- `id`: integer (Long)\n+- `name`: string (унікальний)\n+- `description`: string (опціонально)\n+
Request:

```json
{
  "name": "Study",
  "description": "Learning and research notes"
}
```

Response:

```json
{
  "id": 1,
  "name": "Study",
  "description": "Learning and research notes"
}
```

#### 3.3 Note

Поля:
- `id`: integer (Long)\n+- `title`: string\n+- `content`: string\n+- `created_at`: ISO-8601 date-time\n+- `authors`: array of integers (ID користувачів)\n+- `category_ids`: array of integers\n+- `visibility`: enum: `public | joint | private`\n+
Request:

```json
{
  "title": "API design",
  "content": "REST principles and best practices",
  "authors": [1, 2],
  "categoryIds": [1, 2],
  "visibility": "public"
}
```

Response:

```json
{
  "id": 5,
  "title": "API design",
  "content": "REST principles and best practices",
  "created_at": "2026-04-10T10:23:33.555Z",
  "authors": [1, 2],
  "category_ids": [1, 2],
  "visibility": "public"
}
```

### 4) Модель доступу та безпека (QA No6)

#### 4.1 Ідентифікація користувача

У застосунку використовується спрощена модель авторизації (для лабораторної): **`X-User-Id`**.

Приклади заголовка:

```http
X-User-Id: 1
```

Якщо заголовок відсутній — повертається **400** з повідомленням `Header X-User-Id is required`.

#### 4.2 Правила доступу до нотаток

- `public`: доступ на читання мають усі; редагування/видалення — тільки автори.\n+- `private`: читання/редагування/видалення — тільки автори.\n+- `joint`: читання/редагування/видалення — тільки автори (усі автори мають доступ до редагування).\n+
### 5) Бізнес-правила та use-cases

#### UC1: Створення спільної нотатки (visibility=joint)

Умови:
- ініціатор (користувач з `X-User-Id`) має бути **premium**;\n+- усі користувачі в `authors[]` мають бути **premium**.\n+
Негативний сценарій:
- якщо серед авторів є non-premium → **409** з повідомленням `All joint note authors must have premium accounts`.

#### UC2: Пошук нотаток з фільтрацією

Пошук реалізовано через `GET /notes/search` з параметрами:
- `title` (substring, case-insensitive)\n+- `authorId`\n+- `categoryId`\n+- `visibility`\n+- `from`, `to` (ISO date-time)\n+- `page`, `size`, `sort`, `direction`\n+
Важливо: результати пошуку **обмежуються правилами доступу** — повертаються лише:\n+- public нотатки, або\n+- нотатки, де запитувач є автором.\n+
#### UC3: Ліміт на публічні нотатки для non-premium

Правило:
- звичайний користувач (non-premium) може мати максимум **10 public нотаток**.\n+- при спробі створити 11-ту — **409** з повідомленням `Free users can publish at most 10 public notes`.\n+
#### UC4: Додавання нотатки до існуючої категорії

Ендпоїнт: `POST /notes/{id}/categories/{categoryId}`\n+Умови:\n+- запитувач має бути автором нотатки;\n+- категорія повинна існувати.\n+
#### UC5: Додавання категорій при створенні/редагуванні нотатки

Через поле `categoryIds` у `POST /notes` та `PUT /notes/{id}`.\n+Умови:\n+- усі категорії з `categoryIds` повинні існувати; інакше **404**.\n+
### 6) API (детально)

Усі ендпоїнти повертають `application/json` (де застосовно).

#### 6.1 Users

##### POST `/users`
Створити користувача.\n+Request body: `CreateUserRequest`.\n+Response: `UserResponse`.\n+Коди:\n+- 201 Created\n+- 400 Bad Request (валідація)\n+- 409 Conflict (username вже існує)\n+
##### GET `/users`
Список користувачів.\n+Коди:\n+- 200 OK\n+
##### GET `/users/{id}`
Отримати користувача за id.\n+Коди:\n+- 200 OK\n+- 404 Not Found\n+
#### 6.2 Categories

##### POST `/categories`
Створити категорію.\n+Коди:\n+- 201 Created\n+- 400 Bad Request\n+- 409 Conflict (ім’я вже існує)\n+
##### GET `/categories`
Список категорій.\n+Коди:\n+- 200 OK\n+
##### PUT `/categories/{id}`
Оновити категорію.\n+Коди:\n+- 200 OK\n+- 400 Bad Request\n+- 404 Not Found\n+- 409 Conflict (ім’я вже зайняте)\n+
#### 6.3 Notes

##### POST `/notes`
Створити нотатку.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Коди:\n+- 201 Created\n+- 400 Bad Request (валідація/visibility/відсутній `X-User-Id`)\n+- 404 Not Found (автори/категорії не існують)\n+- 409 Conflict (premium правила, ліміт public)\n+\n+Приклад request:\n+\n+```json\n+{\n+  \"title\": \"Shared architecture draft\",\n+  \"content\": \"Prepare layered architecture explanation.\",\n+  \"authors\": [1, 3],\n+  \"visibility\": \"joint\",\n+  \"categoryIds\": [1]\n+}\n+```\n+\n+##### GET `/notes/{id}`\n+Отримати нотатку.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Коди:\n+- 200 OK\n+- 400 Bad Request (немає `X-User-Id`)\n+- 403 Forbidden (немає доступу)\n+- 404 Not Found\n+\n+##### PUT `/notes/{id}`\n+Оновити нотатку.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Коди:\n+- 200 OK\n+- 400 Bad Request\n+- 403 Forbidden\n+- 404 Not Found\n+- 409 Conflict\n+\n+##### DELETE `/notes/{id}`\n+Видалити нотатку.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Коди:\n+- 204 No Content\n+- 400 Bad Request\n+- 403 Forbidden\n+- 404 Not Found\n+\n+##### POST `/notes/{id}/categories/{categoryId}`\n+Додати категорію до нотатки.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Коди:\n+- 200 OK\n+- 400 Bad Request\n+- 403 Forbidden\n+- 404 Not Found\n+\n+##### GET `/notes/search`\n+Пошук/фільтрація нотаток.\n+Headers:\n+- `X-User-Id` (обов’язковий)\n+\n+Query params:\n+- `title` (string)\n+- `authorId` (long)\n+- `categoryId` (long)\n+- `visibility` (public|joint|private)\n+- `from` (ISO date-time)\n+- `to` (ISO date-time)\n+- `page` (default 0)\n+- `size` (default 10, max 50)\n+- `sort` (default `createdAt`)\n+- `direction` (default `DESC`)\n+\n+Response: `PageResponse<NoteResponse>`.\n+\n+Приклад:\n+\n+`GET /notes/search?title=API&categoryId=1&page=0&size=5&sort=createdAt&direction=DESC`\n+\n+### 7) Модель помилок (QA No11)\n+
Формат відповіді помилки (`ApiErrorResponse`):\n+\n+```json\n+{\n+  \"timestamp\": \"2026-04-10T10:26:50.366Z\",\n+  \"status\": 403,\n+  \"error\": \"Forbidden\",\n+  \"message\": \"You do not have access to note 123\",\n+  \"path\": \"/notes/123\"\n+}\n+```\n+\n+Мапінг:\n+- 400: валідація/невалідні параметри/відсутній заголовок\n+- 403: порушення правил доступу\n+- 404: сутність не знайдена\n+- 409: бізнес-правило (premium/ліміти/унікальність)\n+- 500: непередбачена помилка\n+\n+### 8) Продуктивність і пошук (QA No2, QA No3)\n+
Рішення:\n+- **Пагінація**: `size` за замовчуванням 10, max 50 (`application.properties`).\n+- **Ефективний пошук**: JPA Specification з фільтрами (`NoteSpecification`).\n+- **Індексація**: індекси на `notes.visibility`, `notes.createdAt`, `notes.title` (в JPA entity).\n+\n+### 9) Seed data (демо)\n+
Після старту застосунок створює:\n+- `User`: `anna.work` (premium), `ivan.personal` (free), `olena.team` (premium)\n+- `Category`: `Work`, `Personal`\n+- `Note`:\n+  - `Sprint backlog` (joint, authors: 1 & 3)\n+  - `Weekend plans` (private, author: 2)\n+  - `Public REST checklist` (public, author: 1)\n+\n+### 10) Тест-план\n+
Автоматизовані тести (MockMvc):\n+- `DigitalDiaryApplicationTests`:\n+  - створення joint note для premium авторів\n+  - відхилення joint note з non-premium автором\n+  - фільтрація пошуку з урахуванням правил доступу\n+- `PublicLimitTests`:\n+  - обмеження 10 public нотаток для non-premium\n*** End Patch"}"}]}cat=functions.ApplyPatchassistant to=functions.ApplyPatch<commentary  included-text 博牛মাণjson নির্দিষ্ট করতে পারি না: we must pass FREEFORM patch string, not JSON. Let's correct.删 to=functions.ApplyPatch; redo. We'll craft proper patch with + lines. Need ensure no tabs. Let's call ApplyPatch properly. Let's do.} but I'm in analysis. We'll do in tool with plain patch. Let's proceed. We'll call ApplyPatch with patch text. We'll be careful: In patch file add, every line must start with +. Ensure no trailing spaces. Mermaid code block should be fine. Let's write succinct but as per user requested whole spec; it's long but okay. We'll proceed. We'll not include stray \n+ in text; keep normal newlines without explicit \n. We'll ensure every line starts with +. We'll do. Let's call tool. 运行. 发送.  Proceed.}
