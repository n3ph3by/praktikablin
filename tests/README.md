# Тестирование

Ответственный: Киселев А. В.

| Что | Где |
|---|---|
| Unit-тесты (JUnit 4, 93 теста, 10 классов) | `tests/unit/java/ru/pm01/passwordmanager/core/` |
| Запуск unit-тестов | `gradlew :core:test` |
| HTML-отчёт после запуска | `src/core/build/reports/tests/test/index.html` |
| Ручная проверка ядра в консоли (день 3) | `gradlew :core:manualCheck`, результаты - `docs/day3/manual_check.md` |
| Тест-план | `docs/day7/test_plan.md` |
| Тест-кейсы (40) и итоговая таблица прогона | `docs/day7/test_cases.md` |
| Отчёт по unit-тестам | `docs/day7/unit_tests.md` |
| Баг-репорты (6) | `docs/day7/bug_reports.md` |

Каталог `tests/unit/java` подключён к модулю `core` в `src/core/build.gradle`:

```groovy
sourceSets {
    test {
        java.srcDirs = ['../../tests/unit/java']
    }
}
```

Android Studio показывает эти тесты в модуле `core`; запустить их можно правой кнопкой мыши по папке
`tests/unit/java` → Run 'Tests in…'.
