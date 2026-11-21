# Обработка ошибок

Ответственный: Черноштан Н. Б. Проверка: Киселев А. В.

В программе нет «голых» исключений: каждая ошибка слоя данных превращается в понятное сообщение на русском
языке или в безопасное поведение по умолчанию. Исключения бизнес-логики объявлены отдельными классами,
поэтому интерфейс различает причины ошибок (`WrongMasterPasswordException`, `VaultFormatException`,
`ValidationException`, `VaultLockedException`, `IOException`).

Таблица: Ошибочные ситуации и реакции программы

| № | Ситуация | Где обнаруживается | Реакция программы | Как проверено |
|---|---|---|---|---|
| 1 | Файла хранилища нет (первый запуск) | `FileVaultStorage.exists()` | Открывается экран «Создать хранилище» | TC-01 |
| 2 | Файл пустой (0 байт) | `FileVaultStorage.exists()` | Считается отсутствующим, предлагается создать хранилище | Unit-тест `emptyFileIsNotAVault` |
| 3 | Файл повреждён или имеет чужой формат (нет сигнатуры PMV1, обрезан, испорчены данные) | `AesGcmCryptoService.readKeyParams()`, `VaultSerializer.deserialize()` → `VaultFormatException` | Сообщение «Файл хранилища повреждён», приложение продолжает работу | TC-35, unit-тесты `arbitraryFileIsRejected`, `truncatedContainerIsRejected`, `brokenBase64IsRejected` |
| 4 | Неверный мастер-пароль или подмена данных (тег GCM не совпал) | `AesGcmCryptoService.decrypt()` → `WrongMasterPasswordException` | «Неверный мастер-пароль. Осталось попыток: N», поле ввода очищается | TC-09, unit-тесты `wrongPasswordIsDetected`, `modifiedCiphertextIsDetected` |
| 5 | Пять неверных попыток подряд (подбор пароля) | `LoginActivity` | Кнопка недоступна 30 с, отсчёт «Подождите N с» | TC-10, TC-11 |
| 6 | Ошибка записи на диск (нет места, нет прав) | `FileVaultStorage.write()` → `IOException` | Изменение в памяти отменяется, Snackbar «Ошибка: …», файл остаётся прежним | Unit-тесты `failedWriteRollsBackAdd`, `failedWriteRollsBackDelete` |
| 7 | Сбой питания или завершение процесса во время записи | Порядок записи в `FileVaultStorage.write()` | Временный файл + `fsync()` + атомарный `rename()`: на диске остаётся либо старая, либо новая версия | Обеспечено устройством записи; unit-тест `temporaryFileIsRemovedAfterWrite` |
| 8 | Каталог для файла отсутствует | `FileVaultStorage.write()` | Каталог создаётся; если создать нельзя - `IOException` с путём | Unit-тест `createsMissingParentDirectories` |
| 9 | Файл больше 16 МБ | `FileVaultStorage.read()` | Чтение отклоняется с сообщением, память не исчерпывается | Защитная проверка в коде |
| 10 | Пустое название или пароль, превышение длины полей | `EntryValidator` → `ValidationException`, проверка в форме | Поле подсвечивается красным с подсказкой, запись не сохраняется | TC-13…TC-15, unit-тесты `EntryValidatorTest` |
| 11 | Короткий мастер-пароль или несовпадение подтверждения | `LoginActivity`, `PasswordVault.checkMasterPassword()` | «Не менее 8 символов», «Пароли не совпадают» | TC-03, TC-05 |
| 12 | Обращение к данным заблокированного хранилища (сработала автоблокировка) | `PasswordVault.requireUnlocked()` → `VaultLockedException`, `BaseVaultActivity.onResume()` | Переход на экран входа | TC-39, unit-тест `lockClearsDataAndForbidsAccess` |
| 13 | Нет приложения для открытия ссылки | `EntryDetailActivity.openUrl()` → `ActivityNotFoundException` | Snackbar «Нет приложения для открытия ссылки» | Обработка в коде |
| 14 | Нет доступа к буферу обмена (приложение в фоне, Android 10+) | `ClipboardHelper.clearIfStillOurs()` | Буфер очищается без чтения; `SecurityException` перехватывается | Обработка в коде |
| 15 | Неизвестная категория в файле (файл от более новой версии) | `Category.fromName()` | Запись загружается с категорией «Другое» | Unit-тест `unknownCategoryBecomesOther` |

## Сообщения и журнал

- все сообщения пользователю вынесены в `res/values/strings.xml` и написаны на русском языке;
- в журнал (`logcat`, тег `PasswordManager`) пишется только время создания и разблокировки хранилища;
  пароли, логины и содержимое записей в журнал не попадают (метод `PasswordEntry.toString()` пароль не выводит);
- ресурсы освобождаются автоматически: потоки записи открываются в `try-with-resources`, а массивы с
  открытыми данными и мастер-паролем затираются в блоках `finally`.
