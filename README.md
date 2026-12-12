# Открытые статьи (Compose Multiplatform)

Каталог научных статей открытого доступа.  
Источник: [DOAJ](https://doaj.org) · API: [doaj.org/api/v4/docs](https://doaj.org/api/v4/docs).

Курс «Кроссплатформенная разработка», группа ПИН-252т.  
Студент: **Дмитрий Моор**. Тема: **Статьи открытого доступа**.

## Вехи

| Веха | Лаба | Содержание |
|------|------|------------|
| В1 | ЛР1 | Каркас: тема, язык, Navigation 3, экраны из состояния, моки |
| В2 | ЛР4 | Живые данные: Ktor, kotlinx.serialization, поиск DOAJ |
| В3 | ЛР5 | Избранное, сохранение настроек, офлайн-кэш и адаптивный каталог |

Тема, язык и избранное сохраняются между запусками. API-ключ DOAJ не нужен.

## Запуск

Desktop (ведущий таргет, **без** Hot Reload):

```bash
./gradlew :desktopApp:run
```

Android — из Android Studio (нужен `INTERNET` в манифесте).  
Web (Wasm):

```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```

Паритет строк ru/en:

```bash
python tools/check-strings.py
```

### Замечание про ~600MB в Studio

Compose Hot Reload качает JetBrains Runtime. Пока окно приложения открыто, Gradle-задача жива и может докачивать файл; закрытие окна обрывает закачку. Hot Reload в проекте отключён — используйте `:desktopApp:run`.

## ЛР5 — Платформа

- Android использует SharedPreferences, Desktop хранит пары ключ–строка в `~/.open-articles`, Web использует localStorage, iOS — UserDefaults.
- Для проверки офлайна откройте каталог и добавьте статью в избранное, затем отключите доступ к DOAJ и перезапустите приложение. При ошибке сети отображается сохранённая первая страница каталога. Избранные статьи можно открыть из хранилища. Последний поисковый запрос имеет отдельный кэш первой страницы.
- Откройте статью и расширьте окно. Navigation 3 покажет список слева, а выбранную статью справа. В узком окне статья открывается на отдельном экране.
- На экране избранного нажмите «Экспорт избранного». В Desktop выберите место сохранения JSON. Путь появится на экране после записи. В Web браузер скачает файл.
- При временном сбое подгрузки следующей страницы приложение повторяет запрос через 1, 2 и 4 секунды. После третьего повтора доступна кнопка «Повторить». Новый поиск отменяет ожидающие повторы.
- В Web URL меняется при переходах. Адрес `#/article/<id>` или `#/journal/<issn>` открывает соответствующую страницу после обновления вкладки. Для офлайн-данных сама страница приложения должна быть доступна браузеру.
- Сборки: `./gradlew :desktopApp:assemble :androidApp:assembleDebug :webApp:wasmJsBrowserDevelopmentWebpack`.

## Подвох DOAJ

Без текста запроса API **не отдаёт список**.  
В поле поиска UI может быть пусто; в сеть уходит дефолтный запрос `open access`, если строка пустая.

## Критерии ЛР4

| Требование | Реализация |
|------------|------------|
| Корутины + StateFlow | ViewModel + `StateFlow` |
| `CancellationException` не глотать | проброс в `catch` |
| HTTP под Android / JVM / wasm | Ktor OkHttp / CIO / Js (Fetch API) |
| DTO ≠ модель экрана, `ignoreUnknownKeys` | `data/remote` → mapper → `Article` |
| Тяжёлая работа не на UI | `Dispatchers.Default` |
| Экраны: state + колбэки | list / detail / journal |
| Список, деталь, переход к журналу | Navigation 3, фильтр по ISSN |
| Android сеть | `INTERNET` в `AndroidManifest` |

## Структура данных в `shared`

```
domain/       Article, Journal, ArticleRepository
data/remote/  DoajConfig, DTO, mapper, HttpClient (expect/actual), DoajArticleRepository
data/         Mock* (не используется в App)
ui/list|detail|journal/
navigation/   ArticleList, ArticleDetail, JournalDetail
```
