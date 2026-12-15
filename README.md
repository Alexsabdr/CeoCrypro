# CeoCrypto

Симулятор криптобиржи: торговля, позиции с плечом, P2P и переводы между пользователями через собственный мини-блокчейн. Все деньги виртуальные, карты и выводы ненастоящие.

Написан на Java без Spring Boot и ORM: сервлеты, JSP, чистый JDBC и PostgreSQL.

## Возможности

- **Рынок** — при запуске цены загружаются с Bybit, дальше меняются симуляцией каждые 5 секунд. Есть избранное.
- **Торговля** — покупка и продажа монет за USDT.
- **Позиции** — long и short с плечом от 1 до 20, автоматическая ликвидация, график со свечами, ценой входа и ликвидации.
- **P2P** — объявления о покупке и продаже между пользователями, цена в пределах ±10% от рынка.
- **Переводы** — отправка монет по адресу кошелька. Переводы раз в минуту собираются в блок (proof-of-work, SHA-256), целостность цепочки можно проверить на сайте.
- **Кошелёк** — пополнение и вывод с проверкой карты (алгоритм Луна, срок действия).
- **Аккаунт** — регистрация, восстановление пароля по фразе из 12 слов, аватар.
- **Поддержка** — обращения с чатом и вложениями.
- **Админка** — монеты, блокировка пользователей, обращения.

## Технологии

| Часть | Что используется |
|---|---|
| Backend | Java 25, Servlet API 4, JSP, JSTL, JDBC, Lombok |
| База данных | PostgreSQL |
| Frontend | jQuery 3.7 (AJAX), SVG-графики без библиотек, CSS |
| Безопасность | BCrypt, фильтры доступа, проверка типа загружаемых файлов |
| Сборка и запуск | Maven, Tomcat 9 |

## Запуск

Нужны JDK 25, Maven, PostgreSQL и **Tomcat 9**. Tomcat 10 и новее не подойдёт: проект использует пакеты `javax.servlet`.

1. Создать базу и загрузить схему с данными:

   ```bash
   createdb -U postgres ceocrypto
   psql -U postgres -d ceocrypto -f src/main/resources/schema.sql
   psql -U postgres -d ceocrypto -f src/main/resources/data.sql
   ```

   `schema.sql` удаляет таблицы и создаёт их заново, поэтому запускайте его только на отдельной базе.

2. Создать файл с настройками и вписать в него пароль от PostgreSQL:

   ```bash
   cp src/main/resources/db.properties.example src/main/resources/db.properties
   ```

   Вместо файла можно задать переменные окружения `DB_URL`, `DB_USERNAME` и `DB_PASSWORD`.

3. Собрать проект:

   ```bash
   mvn clean package
   ```

4. Положить `target/ceocrypto.war` в папку `webapps` Tomcat, запустить его и открыть <http://localhost:8080/ceocrypto/>.

### Тестовые аккаунты

| Email | Пароль | Роль |
|---|---|---|
| admin@ceocrypto.local | admin12345 | администратор |
| vasya@mail.ru | password123 | пользователь |
| petya@mail.ru | password123 | пользователь |

Аккаунты создаёт `data.sql`, они только для локального запуска.

## Настройки

В `src/main/resources/app.properties` или через переменные окружения:

| Параметр | Переменная | По умолчанию |
|---|---|---|
| `blockchain.difficulty` | `BLOCKCHAIN_DIFFICULTY` | 4 |
| `liquidation.interval.seconds` | `LIQUIDATION_INTERVAL_SECONDS` | 5 |
| `upload.dir` | `UPLOAD_DIR` | `~/.ceocrypto/uploads` |

## Структура

```
src/main/java
├── servlet/      обработка запросов
├── filter/       проверка входа и роли
├── service/      бизнес-логика
├── repository/   SQL-запросы через JDBC
├── model/, dto/  данные
├── listener/     запуск приложения и фоновые задачи
└── util/         хеширование, транзакции, история цен
src/main/webapp   JSP, CSS, JS
src/main/resources   схема БД, данные, настройки
```
