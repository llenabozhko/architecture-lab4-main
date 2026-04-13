## Notes App / Цифровий щоденник (REST API)

Це бекенд-застосунок (Spring Boot), який реалізує **цифровий щоденник / нотатник** з сутностями **User**, **Note**, **Category**. Інтерфейс для демонстрації — **Postman**.

Повна технічна специфікація з описом API, прикладами запитів/відповідей, бізнес-правилами та вимогами якості знаходиться у файлі `SPEC.md`.

## Вимоги

- Java: **17**
- Maven:
  - **Варіант A**: системний Maven (`mvn` у PATH)
  - **Варіант B**: локальний Maven у проєкті: `.tools/apache-maven-3.9.6/bin/mvn.cmd` (для Windows)

## Запуск

### 1) Збірка та тести

Якщо Maven у PATH:

```bash
mvn clean test
```

Якщо використовуєте локальний Maven (Windows):

```powershell
.\.tools\apache-maven-3.9.6\bin\mvn.cmd clean test
```

### 2) Запуск застосунку

Maven у PATH:

```bash
mvn spring-boot:run
```

Локальний Maven (Windows):

```powershell
.\.tools\apache-maven-3.9.6\bin\mvn.cmd spring-boot:run
```

Після старту:
- API: `http://localhost:8080`
- H2 console: `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:mem:digital-diary`
  - user/pass: `sa` / `sa`

## Швидкий старт у Postman

1. Імпортуйте колекцію `Notes App.postman_collection.json`.
2. Використовуйте заголовок автентифікації:

```http
X-User-Id: 1
```

## Демо-дані (seed)

При першому старті застосунок створює приклади:
- користувачі: `anna.work` (premium), `ivan.personal` (free), `olena.team` (premium)
- категорії: `Work`, `Personal`
- 3 нотатки: `joint`, `private`, `public`

## Основні ендпоїнти (коротко)

- Users: `POST /users`, `GET /users`, `GET /users/{id}`
- Categories: `POST /categories`, `GET /categories`, `PUT /categories/{id}`
- Notes: `POST /notes`, `GET /notes/{id}`, `PUT /notes/{id}`, `DELETE /notes/{id}`, `GET /notes/search`, `POST /notes/{id}/categories/{categoryId}`

## Де подивитися повну специфікацію

- `SPEC.md`

## ��������� ������

������� ��������� ��������� �� �����, ������ � ����������� 
vakulenko/architecture-lab4 (feature-shape): org.example.account.* �� org.example.flybooking.*.

����� �������� ����� ������, ����� � �������� ����������� ��� **�������� ��������** (users/categories/notes), ��� ���������� flight-booking ��������㳿 � API/payload.

