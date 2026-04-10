## Звіт тестування API через curl

Дата тестування: 2026-04-10  
Середовище: локальний запуск `http://localhost:8080`  
Інструмент: `curl.exe`

### Мета

Перевірити основні функціональні сценарії Notes App API:
- доступність API;
- use-cases з технічної специфікації;
- контроль доступу;
- обробка помилок;
- ліміт публічних нотаток для non-premium.

### Виконані запити і результати

1. **GET `/users`**  
   - Очікування: 200, список користувачів  
   - Факт: **200 OK**, повернуто seed-користувачів

2. **POST `/categories`** (створення `Study2`)  
   - Очікування: 201  
   - Факт: **201 Created**, повернуто `{ id: 3, name: "Study2" }`

3. **POST `/notes`** (joint note, premium автори `[1,3]`)  
   - Очікування: 201  
   - Факт: **201 Created**, нотатку створено

4. **POST `/notes`** (joint note з free автором `[1,2]`)  
   - Очікування: 409 Conflict  
   - Факт: **409 Conflict**, повідомлення:  
     `All joint note authors must have premium accounts`

5. **GET `/notes/search?title=Public&categoryId=1&page=0&size=5&sort=createdAt&direction=DESC`**  
   - Очікування: 200, коректна фільтрація  
   - Факт: **200 OK**, повернуто релевантний результат

6. **GET `/notes/1`** з `X-User-Id: 2` (не автор)  
   - Очікування: 403 Forbidden  
   - Факт: **403 Forbidden**, повідомлення:  
     `You do not have access to note 1`

7. **GET `/notes/1`** без `X-User-Id`  
   - Очікування: 400 Bad Request  
   - Факт: **400 Bad Request**, повідомлення:  
     `Header X-User-Id is required`

8. **POST `/notes/1/categories/2`**  
   - Очікування: 200, категорію додано  
   - Факт: **200 OK**, `category_ids` містить `[1,2]`

9. **PUT `/notes/3`** (оновлення контенту і категорій)  
   - Очікування: 200  
   - Факт: **200 OK**, оновлену нотатку повернуто

10. **POST `/notes`** для free user (`X-User-Id: 2`) у циклі 11 разів з `visibility=public`  
    - Очікування: перші 10 — 201, 11-та — 409  
    - Факт: **10 успішних створень**, далі **409 Conflict** з повідомленням:  
      `Free users can publish at most 10 public notes`

### Приклади використаних curl-запитів

```bash
curl.exe -s -i "http://localhost:8080/users"
```

```bash
echo {"name":"Study2","description":"Extra category"} | curl.exe -s -i -X POST "http://localhost:8080/categories" -H "Content-Type: application/json" --data-binary "@-"
```

```bash
echo {"title":"Joint test","content":"collab","authors":[1,3],"visibility":"joint","categoryIds":[1]} | curl.exe -s -i -X POST "http://localhost:8080/notes" -H "X-User-Id: 1" -H "Content-Type: application/json" --data-binary "@-"
```

### Висновок

За результатами curl-тестування API працює коректно:
- ключові use-cases виконуються;
- бізнес-правила (premium/joint/public-limit) дотримуються;
- контроль доступу працює;
- помилки повертаються у стандартизованому форматі з правильними HTTP-кодами.

### Архітектура

Проєкт побудований на основі лабораторної роботи `vakulenko/architecture-lab4` з використанням **feature-based shape**: `org.example.account.*` та `org.example.diary.*`. API та бізнес-логіка повністю відповідають вимогам цифрового щоденника.

