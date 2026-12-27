# Как работать с fluffyGram

Практическая инструкция по этому репозиторию. Жёсткий чеклист для правок в коде — в `AGENTS.md`. Этот файл объясняет, куда класть изменения и какими командами пользоваться.

Репозиторий — форк Telegram для Android. Своя логика живёт отдельно от ядра Telegram, чтобы обновление апстрима не размазывало diff по всему дереву.

Основная ветка доставки — `main`. Локальная работа держится вровень с `origin/main`.

## Карта репозитория

| Путь | Что это |
| --- | --- |
| `TMessagesProj/src/main/java/org/telegram/` | Ядро Telegram. Сюда только короткие вызовы хуков. |
| `TMessagesProj/src/main/java/org/ushastoe/fluffy/` | Вся своя логика: патчи, хуки, утилиты, экраны настроек. |
| `TMessagesProj/src/main/res/values/fluffy_strings.xml` | Английские строки Fluffy. |
| `TMessagesProj/src/main/res/values-ru/fluffy_strings.xml` | Русские строки Fluffy. |
| `fluffyGram_dev/` | Приватный submodule: реестр настроек и секреты релиза. Не коммитить локальные пути к ключам в workflow. |
| `scripts/` | Индекс проекта, дельты обновлений, служебные скрипты. |
| `gradle.properties` | Базовая версия Telegram и `FLUFFY_PATCH_VERSION`. |
| `.github/workflows/build-release.yml` | Единственный источник GitHub-релизов и `update.json`. |

Пакеты своего кода:

- `org.ushastoe.fluffy.patches` — логика фичи или фикса
- `org.ushastoe.fluffy.hooks` — тонкий мост, который вызывается из Telegram
- `org.ushastoe.fluffy.utils` — общее
- `org.ushastoe.fluffy.ui` — экраны настроек Fluffy

## Как устроена правка

1. В классе `org.telegram...` оставить один короткий вызов.
2. Хук в `org.ushastoe.fluffy.hooks` только пробрасывает вызов в патч.
3. Вся логика — в `org.ushastoe.fluffy.patches`.
4. Имя патча совпадает с фичей или багфиксом.

```java
// org.telegram...
private void applyFluffyPatch() {
    FluffyFeatureHook.apply(this);
}
```

```java
// org.ushastoe.fluffy.hooks
public final class FluffyFeatureHook {
    private FluffyFeatureHook() {}

    public static void apply(Object target) {
        FluffyFeaturePatch.apply(target);
    }
}
```

```java
// org.ushastoe.fluffy.patches
public final class FluffyFeaturePatch {
    private FluffyFeaturePatch() {}

    public static void apply(Object target) {
        // своя логика
    }
}
```

При конфликте с апстримом сохраняй вызов хука и переноси расхождение в патч. Diff в файлах Telegram должен оставаться маленьким.

## Как искать код

Перед широким поиском по дереву:

```bash
python3 scripts/project_index.py 'ClassOrMethod'
```

Индекс лежит в `.project-index.json`: путь файла и номер строки объявления. Это эвристика по тексту, не AST компилятора. Ссылки, перегрузки и пропущенные объявления добирай `rg` уже по найденным путям.

После правок исходников обнови индекс. Неизменённые файлы берутся из кэша:

```bash
python3 scripts/project_index.py --update
```

Скрипт можно звать по абсолютному пути из любой директории. Содержимое submodule индексируется из своего checkout. Старый `fluffy_symbol_index.json` покрывает только часть Fluffy и полным индексом не является.

## Настройки

Любой новый ключ Fluffy в конфиге или в своём `SharedPreferences` записывается в том же изменении в оба файла:

- `fluffyGram_dev/fluffy_config_registry.md`
- `fluffyGram_dev/fluffy_config_registry.json`

У записи должны быть: имя ключа, хранилище, тип, значение по умолчанию, `sync` или `local-only`, scope. Если ключ зависит от пользователя или аккаунта, укажи шаблон, например `prefix_<userId>`.

JSON — источник для скриптов синхронизации. Смысл полей в markdown и JSON должен совпадать.

Экран настроек собирается из ячеек Telegram: `HeaderCell`, `TextSettingsCell`, `TextCheckCell`, `TextInfoPrivacyCell`, `ShadowSectionCell`. Серую поясняющую строку добавляй только когда без неё настройка непонятна. Заголовки экранов Fluffy в `ActionBar`: `Fluffy Settings`, `Appearance`, `Debug`. Имя приложения бери из `R.string.AppName` / `R.string.AppNameBeta`, не пиши `Telegram` вручную.

Выравнивание заголовка берётся из настройки Appearance (`AppearanceSettingsPatch`, `DialogsCenteredTitlePatch` и хуки рядом). На новом экране с собственным `ActionBar` подключайся к этому пути, а не считай отступ заново.

Строки фичи клади в `fluffy_strings.xml` (база и `values-ru`, если русский текст нужен отдельно).

## Сборка и установка

Для обычной проверки на устройстве:

```bash
./build_and_deploy_fast.sh
```

Это подписанный `org.ushastoe.fluffy` с одним проходом R8 на приложении. Минификация библиотечных модулей для `release` / `standalone` выключена специально: второй проход R8 занимает ещё 2–3 минуты.

Бета без R8, пакет с суффиксом `.beta`:

```bash
./build_and_deploy_debug.sh
```

Полезные флаги fast-скрипта: `--serial <adb-serial>`, `--no-launch`, `--clean`. `--skip-r8` или `-PFLUFFY_FAST_BUILD=true` отключает и app R8. На этом дереве неминифицированный dex часто собирается дольше, чем один проход R8. Пропускай R8 только когда отлаживаешь сам R8.

Не подменяй эти скрипты голым `gradlew install...`: в скриптах уже выбраны Java, устройство и тип сборки.

Для телефона по ADB через VPN используй `build_and_install_debug_remote.ps1 -Serial <host:port>`. Там отдельно `gradlew assemble`, `adb push` и session install (`install-create` / `install-write` / `install-commit`), поэтому видно, где оборвалась связь.

Ускорение нативного кода: поставь `ccache` и экспортируй `NDK_CCACHE=ccache`.

После изменения кода ставь сборку на устройство этими скриптами, если явно не сказано обойтись без билда.

## Релизы

Релиз публикует `.github/workflows/build-release.yml`. В один GitHub Release должны попасть:

- `fluffyGram-<version>.apk`
- `update.json`

Клиент читает манифест с

`https://github.com/ushst/fluffyGram/releases/latest/download/update.json`

и страницу релиза

`https://github.com/ushst/fluffyGram/releases/latest`.

Код обновлятора:

- `TMessagesProj_App/src/main/java/org/telegram/messenger/ApplicationLoaderImpl.java`
- `TMessagesProj_App/src/main/java/org/ushastoe/fluffy/updates/FluffyCustomUpdateManager.java`

Версии:

- базовую версию Telegram в `gradle.properties` не трогай
- для релиза только патчей Fluffy увеличивай `FLUFFY_PATCH_VERSION`
- тег совпадает с публичной версией, например `fluffy-v12.5.1` или `fluffy-v12.5.1.1`

Перед повторным запуском релиза на уже существующий тег сначала переставь тег на нужный коммит. Иначе CI соберёт старый код, даже если `main` уже исправлен.

Дельта-обновление — формат `BSZ40` (BSDIFF40, но ZLIB вместо BZIP2). Натив: `TMessagesProj/jni/third_party/bsdiff.c`. Мост: `FluffyPatchUtils.java` и `fluffy_patch_utils.cpp`. CI сам качает предыдущий APK, зовёт `scripts/generate_delta.py` и дописывает массив `deltas` в `update.json`. Вручную этот массив не правь, пока CI не сломался. Если патч на устройстве не встал, смотри logcat по `FluffyPatchUtils`: клиент скачает полный APK.

Секреты релиза берутся из submodule `fluffyGram_dev` или из секретов CI. Локальные пути к ключам в workflow не прописывай.

## Submodule

```bash
git submodule update --init --recursive
```

`fluffyGram_dev` — приватный репозиторий (`git@github.com:krolchonok/fluffyGram_dev`, ветка `main`). Без него нет реестра настроек и части релизных файлов. Остальные submodule — нативные зависимости Telegram (td, boringssl, ffmpeg и другие). Их не форкай «заодно» с фичей Fluffy.

## Git

Коммить только то, что относится к текущей задаче. UI, брендинг и систему сборки не смешивай в один коммит, если они не связаны.

Формат сообщения:

```text
<type>(<scope>): <short summary>

Why:
- ...

What:
- ...

Patch points:
- org.telegram...

Patch files:
- TMessagesProj/src/main/java/org/ushastoe/fluffy/...

Risk:
- ...

Tests:
- not run

Upstream:
- <hash or n/a>
```

`type`: `feat`, `fix`, `refactor`, `perf`, `chore`, `build`, `docs`, `revert`, `sync`.

`scope`: `fluffy-patch`, `hook`, `telegram-core`, `build`, `deps`, `ui`, `assets`.

В `main` не пушь силой. Не двигай git config и не пропускай хуки, пока это явно не попросили.

## UI, на которое легко наступить

- «Это всё ещё ваш номер?» — карточка-предложение внутри Settings (`SettingsActivity`, `SuggestionCell`, `pendingSuggestions` / `VALIDATE_PHONE_NUMBER`), не системное уведомление и не диалог.
- Свои строки бренда: `fluffyGram` и `fluffyGram Beta`. Если локаль переопределяет `AppName` или `AppNameBeta`, правь и её `strings.xml`.
