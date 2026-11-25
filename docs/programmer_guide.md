# Руководство программиста

## Среда разработки и сборка

Таблица: Инструменты разработки

| Компонент | Версия |
|---|---|
| JDK | 17 или 21 (в Android Studio: Settings → Build Tools → Gradle → Gradle JDK) |
| Android Studio | Koala и новее |
| Android Gradle Plugin | 8.5.2 |
| Gradle (wrapper) | 8.7 |
| Android SDK | compileSdk 34, minSdk 26, targetSdk 34 |
| Библиотеки | androidx.appcompat 1.7.0, material 1.12.0, junit 4.13.2 |

Команды (из корня репозитория):

```bash
gradlew :core:test            # unit-тесты модуля бизнес-логики (93)
gradlew :core:manualCheck     # консольная проверка основных сценариев ядра (19)
gradlew :app:assembleDebug    # отладочный APK
gradlew :app:installDebug     # установка на подключённое устройство или эмулятор
```

## Структура исходного кода

```
src/
├── core/                                   модуль бизнес-логики (java-library)
│   ├── build.gradle                        сборка, задачи test и manualCheck
│   └── src/main/java/ru/pm01/passwordmanager/core/
│       ├── model/      PasswordEntry, Category, EntryValidator, ValidationException, RussianPlural
│       ├── generator/  PasswordGenerator, GeneratorOptions, StrengthEvaluator, PasswordStrength
│       ├── crypto/     CryptoService, AesGcmCryptoService, KeyParams, PasswordMasker,
│       │               WrongMasterPasswordException, VaultFormatException
│       ├── storage/    VaultStorage, FileVaultStorage, InMemoryVaultStorage, VaultSerializer
│       ├── vault/      PasswordVault, EntrySearch, VaultLockedException
│       └── demo/       ConsoleCheck - консольная проверка ядра (день 3)
└── app/                                    Android-приложение
    └── src/main/
        ├── java/ru/pm01/passwordmanager/
        │   PasswordManagerApp, BaseVaultActivity, LoginActivity, MainActivity, EntryAdapter,
        │   EntryDetailActivity, EntryEditActivity, GeneratorActivity, ClipboardHelper, StrengthUi
        ├── res/layout/   разметка экранов
        ├── res/values/   строки, цвета, тема
        └── AndroidManifest.xml
tests/
└── unit/java/ru/pm01/passwordmanager/core/  unit-тесты JUnit (10 классов, 93 теста)
```

## Программный интерфейс модуля core

Таблица: Основные методы класса PasswordVault

| Метод | Описание | Исключения |
|---|---|---|
| `boolean isCreated()` | Существует ли файл хранилища | - |
| `boolean isUnlocked()` | Открыто ли хранилище | - |
| `void create(char[] master)` | Создать пустое хранилище | IllegalArgumentException (короткий пароль), IllegalStateException (уже создано), IOException |
| `void unlock(char[] master)` | Расшифровать хранилище | WrongMasterPasswordException, VaultFormatException, IOException |
| `void lock()` | Удалить ключ и записи из памяти | - |
| `PasswordEntry add(PasswordEntry e)` | Добавить запись, вернуть копию | ValidationException, VaultLockedException, IOException |
| `PasswordEntry update(PasswordEntry e)` | Изменить запись | NoSuchElementException, ValidationException, IOException |
| `boolean delete(String id)` | Удалить запись | IOException |
| `PasswordEntry get(String id)` | Копия записи или null | VaultLockedException |
| `List<PasswordEntry> search(String q, Category c)` | Поиск и фильтр, сортировка по названию | VaultLockedException |
| `void changeMasterPassword(char[] old, char[] new)` | Перешифровать новым ключом | WrongMasterPasswordException, IOException |
| `void reset()` | Удалить хранилище | IOException |

Пример использования модуля вне Android (например, в тесте или консольной утилите):

```java
PasswordVault vault = new PasswordVault(
        new FileVaultStorage(new File("vault.pmv")),
        new AesGcmCryptoService());
vault.create("Practice2026".toCharArray());
vault.add(PasswordEntry.newEntry("Почта", "ivan@mail.ru",
        new PasswordGenerator().generate(GeneratorOptions.defaults().length(20)),
        "https://mail.ru", "", Category.EMAIL));
List<PasswordEntry> found = vault.search("почта", null);
vault.lock();
```

## Расширение программы

- **новый способ хранения** (облако, SQLite): реализовать интерфейс `VaultStorage` и передать объект в
  конструктор `PasswordVault`. Требование контракта - атомарность метода `write`;
- **другой алгоритм шифрования**: реализовать `CryptoService`; для совместимости со старыми файлами
  увеличить версию в сигнатуре (`PMV2`) и уметь читать `PMV1`;
- **новая категория**: добавить элемент в перечисление `Category` (имя хранится в файле, поэтому
  переименовывать существующие элементы нельзя - неизвестное имя превращается в `OTHER`);
- **новое поле записи**: добавить поле в `PasswordEntry`, увеличить версию формата `PMDATA;2` в
  `VaultSerializer` и поддержать чтение версии 1.

## Правила кодирования

- имена классов - существительные в UpperCamelCase, методов - глаголы в lowerCamelCase;
- пароли передаются как `char[]` и затираются после использования; пароль не выводится в журналы;
- длительные операции в UI - только через `runAsync`;
- новая логика сопровождается unit-тестами в `tests/unit/java`;
- работа ведётся в ветках `feature/<название>` и `fix/<название>`, слияние в `main` - через
  `git merge --no-ff`; сообщения коммитов - Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`,
  `refactor:`, `chore:`); релизы отмечаются аннотированными тегами (`v1.0`).

## Отладка

- журнал приложения: `adb logcat -s PasswordManager` (время создания/разблокировки хранилища);
- просмотр файла хранилища на эмуляторе (отладочная сборка):
  `adb shell run-as ru.pm01.passwordmanager xxd files/vault.pmv`;
- в отладочной сборке в меню есть пункт «Добавить демо-записи» для быстрого наполнения списка.
