# Реалізація критеріїв якості та сценаріїв використання

## Критерії якості (QA)

---

### QA No2 – Performance: Швидка відповідь API

**Файл:** `src/main/java/org/example/notes/repository/NoteRepository.java` (рядки 16-19)

```java
@Query("""
    select count(distinct n)
    from NoteEntity n
    join n.authors a
    where a.id = :userId and n.visibility = :visibility
    """)
long countByAuthorAndVisibility(@Param("userId") Long userId, @Param("visibility") NoteVisibility visibility);
```

**Що реалізовано:**
- Використання JOIN замість підзапитів для швидкого підрахунку
- `distinct` для уникнення дублікатів при множинних авторах
- Оптимізований запит з фільтрацією на рівні БД

**Файл:** `src/main/java/org/example/notes/repository/model/NoteEntity.java` (рядки 43-46)

```java
@Table(name = "notes", indexes = {
    @Index(name = "idx_notes_visibility", columnList = "visibility"),
    @Index(name = "idx_notes_created_at", columnList = "createdAt"),
    @Index(name = "idx_notes_title", columnList = "title")
})
```

---

### QA No3 – Performance: Ефективний пошук і фільтрація

**Файл:** `src/main/java/org/example/notes/service/NoteSpecification.java`

```java
public static Specification<NoteEntity> accessibleTo(Long requesterId) {
    return (root, query, cb) -> {
        query.distinct(true);  // УНИКНЕННЯ ДУБЛІКАТІВ ПРИ JOIN
        return cb.or(
            cb.equal(root.get("visibility"), NoteVisibility.PUBLIC),
            cb.equal(root.join("authors", JoinType.LEFT).get("id"), requesterId)
        );
    };
}

public static Specification<NoteEntity> titleContains(String title) {
    return (root, query, cb) -> title == null || title.isBlank()
        ? cb.conjunction()
        : cb.like(cb.lower(root.get("title")), "%" + title.toLowerCase() + "%");
}
```

**Файл:** `src/main/java/org/example/notes/api/NoteController.java` (рядки 69-82)

```java
@GetMapping("/search")
public PageResponse<NoteResponse> search(
    @RequestHeader(name = "X-User-Id", required = false) Long requesterId,
    NoteSearchRequest request,
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(defaultValue = "createdAt") String sort,
    @RequestParam(defaultValue = "DESC") Sort.Direction direction
) {
    Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sort));
    Page<NoteResponse> responsePage = noteService.search(requesterId, request, pageable)
        .map(apiMapper::toNoteResponse);
    return apiMapper.toPageResponse(responsePage);
}
```

**Що реалізовано:**
- JPA Specifications для динамічного формування запитів
- `distinct(true)` для уникнення дублікатів при JOIN з таблицями authors/categories
- Каскадне застосування фільтрів через `Specification.where().and().and()`
- Пагінація та сортування

---

### QA No6 – Security: Контроль доступу до нотаток

**Файл:** `src/main/java/org/example/notes/service/NoteService.java` (рядки 139-148)

```java
private void ensureCanRead(NoteEntity note, UserEntity requester) {
    if (note.getVisibility() == NoteVisibility.PUBLIC 
        || isAuthor(note, requester.getId())) {
        return;
    }
    throw new AccessDeniedException("You do not have access to note " + note.getId());
}

private void ensureCanEdit(NoteEntity note, UserEntity requester) {
    if (isAuthor(note, requester.getId())) {
        return;
    }
    throw new AccessDeniedException("You do not have edit access to note " + note.getId());
}

private boolean isAuthor(NoteEntity note, Long userId) {
    return note.getAuthors().stream()
        .anyMatch(author -> author.getId().equals(userId));
}
```

**Логіка доступу:**
- `PUBLIC` — доступні всім користувачам
- `PRIVATE` — тільки авторам на читання та редагування
- `JOINT` — тільки авторам на читання та редагування

---

### QA No11 – Fault Tolerance: Обробка помилок

**Файл:** `src/main/java/org/example/notes/api/ApiExceptionHandler.java`

```java
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(...) {
        return build(HttpStatus.NOT_FOUND, exception.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler({BadRequestException.class, MethodArgumentNotValidException.class, 
                       ConstraintViolationException.class})
    public ResponseEntity<ApiErrorResponse> handleBadRequest(...) { ... }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(...) {
        return build(HttpStatus.FORBIDDEN, exception.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessRule(...) {
        return build(HttpStatus.CONFLICT, exception.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(...) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", ...);
    }
}
```

**Файл:** `src/main/java/org/example/notes/api/dto/ApiErrorResponse.java`

```java
@Getter
@Builder
public class ApiErrorResponse {
    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
}
```

**Що реалізовано:**
- Централізований обробник для всіх виключень
- Стандартизована JSON-відповідь
- HTTP статуси: 400, 403, 404, 409, 500
- Валідовані повідомлення для кожного типу помилки

---

## Сценарії використання

---

### 1. Створення спільної нотатки (joint) з перевіркою преміум

**Файл:** `src/main/java/org/example/notes/service/NoteService.java` (рядки 156-168)

```java
@Transactional
public NoteEntity create(Long requesterId, NoteRequest request) {
    UserEntity requester = authContextService.requireUser(requesterId);
    Set<UserEntity> authors = resolveAuthors(request.getAuthors(), requester);
    NoteVisibility visibility = parseVisibility(request.getVisibility());

    // ВАЛІДАЦІЯ JOINT-НОТАТКИ
    validateJointPremium(visibility, requester, authors);

    NoteEntity note = NoteEntity.builder()
        .title(request.getTitle())
        .content(request.getContent())
        .visibility(visibility)
        .authors(authors)
        .categories(categories)
        .build();

    return noteRepository.save(note);
}

private void validateJointPremium(NoteVisibility visibility, UserEntity requester, 
                                  Set<UserEntity> authors) {
    if (visibility != NoteVisibility.JOINT) { return; }

    // Перевірка: чи є користувач, що створює, преміумом
    if (!requester.isPremium()) {
        throw new BusinessRuleException("Only premium users can create joint notes");
    }

    // Перевірка: чи всі автори є преміум
    boolean allPremium = authors.stream().allMatch(UserEntity::isPremium);
    if (!allPremium) {
        throw new BusinessRuleException("All joint note authors must have premium accounts");
    }
}
```

**Перевірка бізнес-правил:**
1. ❌ Звичайний користувач намагається створити joint → `409 Conflict`
2. ❌ Преміум створює joint з не-преміум автором → `409 Conflict`
3. ✅ Преміум створює joint тільки з преміум авторами → `201 Created`

---

### 2. Пошук з фільтрацією

**Файл:** `src/main/java/org/example/notes/api/dto/NoteSearchRequest.java`

```java
@Getter
@Setter
public class NoteSearchRequest {
    private String title;           // Фільтр за назвою (частковий збіг)
    private Long authorId;           // Фільтр за автором
    private Long categoryId;         // Фільтр за категорією
    private String visibility;       // Фільтр за видимістю
    private String from;            // Дата створення (від)
    private String to;              // Дата створення (до)
}
```

**Приклад використання:**

```bash
# Пошук публічних нотаток
curl -X GET "http://localhost:8080/notes/search?visibility=public" \
     -H "X-User-Id: 1"

# Пошук за назвою
curl -X GET "http://localhost:8080/notes/search?title=Sprint" \
     -H "X-User-Id: 1"

# Пошук за категорією
curl -X GET "http://localhost:8080/notes/search?categoryId=1" \
     -H "X-User-Id: 1"

# Пагінація
curl -X GET "http://localhost:8080/notes/search?page=0&size=2&sort=createdAt&direction=DESC" \
     -H "X-User-Id: 1"
```

---

### 3. Ліміт публічних нотаток (10 для звичайного користувача)

**Файл:** `src/main/java/org/example/notes/service/NoteService.java` (рядки 170-180)

```java
private static final long FREE_PUBLIC_NOTES_LIMIT = 10L;

private void validatePublicLimit(NoteVisibility visibility, UserEntity requester, 
                                 NoteEntity existingNote) {
    // Перевірка: чи це публічна нотатка
    if (visibility != NoteVisibility.PUBLIC || requester.isPremium()) {
        return;
    }

    // Підрахунок публічних нотаток користувача
    long publicNotes = noteRepository.countByAuthorAndVisibility(
        requester.getId(), NoteVisibility.PUBLIC);

    // Чи вже була ця нотатка публічною?
    boolean alreadyPublic = existingNote != null 
        && existingNote.getVisibility() == NoteVisibility.PUBLIC;

    // Перевірка ліміту
    if (!alreadyPublic && publicNotes >= FREE_PUBLIC_NOTES_LIMIT) {
        throw new BusinessRuleException(
            "Free users can publish at most 10 public notes");
    }
}
```

**Перевірка бізнес-правил:**
- ✅ Free користувач публікує до 10 нот → `201 Created`
- ❌ Free користувач публікує 11-ту → `409 Conflict`
- ✅ Premium користувач публікує скільки завгодно → `201 Created`
- ✅ При оновленні вже публічної нотатки → дозволено

---

### 4. Додавання нотаток до існуючої категорії

**Файл:** `src/main/java/org/example/notes/api/NoteController.java` (рядки 64-70)

```java
@PostMapping("/{id}/categories/{categoryId}")
public NoteResponse addCategory(
    @RequestHeader(name = "X-User-Id", required = false) Long requesterId,
    @PathVariable Long id,
    @PathVariable Long categoryId
) {
    return apiMapper.toNoteResponse(
        noteService.addCategory(requesterId, id, categoryId));
}
```

**Файл:** `src/main/java/org/example/notes/service/NoteService.java` (рядки 101-108)

```java
@Transactional
public NoteEntity addCategory(Long requesterId, Long noteId, Long categoryId) {
    UserEntity requester = authContextService.requireUser(requesterId);
    NoteEntity note = findNote(noteId);

    // Тільки автор може додавати категорії
    ensureCanEdit(note, requester);

    CategoryEntity category = categoryRepository.findById(categoryId)
        .orElseThrow(() -> new NotFoundException(
            "Category with id " + categoryId + " not found"));

    note.getCategories().add(category);
    return noteRepository.save(note);
}
```

**Приклад:**

```bash
curl -X POST http://localhost:8080/notes/1/categories/2 \
     -H "X-User-Id: 1"
```

---

### 5. Додавання категорій при створенні/редагуванні нотатки

**Файл:** `src/main/java/org/example/notes/api/dto/NoteRequest.java`

```java
@Getter
@Setter
public class NoteRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    @NotEmpty
    private List<Long> authors;

    @NotBlank
    private String visibility;

    // Категорії при створенні/редагуванні
    private List<Long> categoryIds;
}
```

**Файл:** `src/main/java/org/example/notes/service/NoteService.java` (рядки 46-48, 76-85)

```java
@Transactional
public NoteEntity create(Long requesterId, NoteRequest request) {
    // ...
    Set<CategoryEntity> categories = resolveCategories(request.getCategoryIds());

    NoteEntity note = NoteEntity.builder()
        .title(request.getTitle())
        .content(request.getContent())
        .visibility(visibility)
        .authors(authors)
        .categories(categories)  // Категорії при створенні
        .build();

    return noteRepository.save(note);
}

private Set<CategoryEntity> resolveCategories(List<Long> categoryIds) {
    if (categoryIds == null || categoryIds.isEmpty()) {
        return new HashSet<>();
    }

    Set<Long> normalizedIds = new HashSet<>(categoryIds);
    Set<CategoryEntity> categories = new HashSet<>(
        categoryRepository.findAllById(normalizedIds));

    if (categories.size() != normalizedIds.size()) {
        throw new NotFoundException("One or more categories do not exist");
    }
    return categories;
}
```

**Приклад:**

```bash
curl -X POST http://localhost:8080/notes \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "title": "Work Note",
    "content": "Important work task",
    "authors": [1],
    "visibility": "private",
    "categoryIds": [1, 2]
  }'
```

---

## Підсумок

| Критерій/Сценарій | Файл | Статус |
|-------------------|------|--------|
| QA No2 - Швидка відповідь | `NoteRepository.java`, індекси | ✅ |
| QA No3 - Ефективний пошук | `NoteSpecification.java` | ✅ |
| QA No6 - Контроль доступу | `NoteService.java` (ensureCanRead/Edit) | ✅ |
| QA No11 - Обробка помилок | `ApiExceptionHandler.java` | ✅ |
| Сценарій 1 - Joint + Premium | `NoteService.java` (validateJointPremium) | ✅ |
| Сценарій 2 - Пошук/фільтри | `NoteController.java`, `NoteSearchRequest.java` | ✅ |
| Сценарій 3 - Ліміт 10 публічних | `NoteService.java` (validatePublicLimit) | ✅ |
| Сценарій 4 - Додати категорію | `NoteController.java` (addCategory) | ✅ |
| Сценарій 5 - Категорії при CRUD | `NoteRequest.java`, `NoteService.java` | ✅ |
