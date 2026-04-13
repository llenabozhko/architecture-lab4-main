## �������� ������������: Notes App / "�������� ��������" (REST API)

### 1) ����������� �� ��� �������

������� ���������� ��� **���������� �� ����� �������** ������������: ������� ������ � ��������� �������.

- **��� ����������**: REST API (������������ ����� Postman)
- **����**: H2 in-memory ���� (���� ���������� ��� �����������)
- **������ �������**: `User`, `Note`, `Category`

### 2) ����������� (Feature-based shape, �� � original lab4)

������� ��������� ����� �������� ���������� ����� `nvakulenko/architecture-lab4`, ��� �����-����� ���������� **�������� ����������**:

- `org.example.account`
  - `api`, `api.dto`
  - `service`, `repository`, `repository.model`
- `org.example.flybooking`
  - `api`, `api.dto`
  - `service`, `service.exception`
  - `repository`, `repository.model`

> ����� `flybooking` ��������������� ���� �� ��������� ������ ������ ��� �������� ����� ���������. API, payload-�, ������� �� ������������ ����������� ��� �������/��������.

### 3) ��������

- Users: `POST /users`, `GET /users`, `GET /users/{id}`
- Categories: `POST /categories`, `GET /categories`, `PUT /categories/{id}`
- Notes: `POST /notes`, `GET /notes/{id}`, `PUT /notes/{id}`, `DELETE /notes/{id}`, `GET /notes/search`, `POST /notes/{id}/categories/{categoryId}`

### 4) ������-�������

- `joint` ������� ���� ���������� ���� premium-����������.
- �� ������ `joint` ������� ����� ���� premium.
- Non-premium ���������� ���� ���� �������� 10 `public` �������.
- ������ �� `private/joint` ����� ����� ������, `public` �������� �� ������� ���.

### 5) ������ �������

������ ������� (`ApiErrorResponse`):

```json
{
  "timestamp": "2026-04-10T10:26:50.366Z",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have access to note 123",
  "path": "/notes/123"
}
```

### 6) ������ � ��������

��� ���������� Maven � ����� ����� (Windows):

```powershell
.\.tools\apache-maven-3.9.6\bin\mvn.cmd clean test
```
