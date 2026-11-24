# Репозитории, сайты и синхронизация GitHub ↔ GitLab

Проверено: 24 ноября 2026 года.

## 1. Подключённые GitHub-репозитории

GitHub App installation активна на аккаунте `glitchbpn16-sys`, режим выбора репозиториев — **All repositories**. В доступе обнаружены:

| GitHub repository | Visibility | Роль |
|---|---|---|
| https://github.com/glitchbpn16-sys/Glitchik | Private | Основной Android-проект, Glitch Agent Connect, Jelly Bridge, UI и документация |
| https://github.com/glitchbpn16-sys/Gemini-on-ds | Public | Discord/Telegram AI bridge |
| https://github.com/glitchbpn16-sys/OpenCode-Cloud | Private | Документация и удалённая среда OpenCode |

GitHub App installation предоставляет доступ к репозиториям и событиям PR/коммитов. В default branch `main` добавлен ручной workflow `.github/workflows/agent-apps.yml` для Android unit tests + APK builds; успешного запуска на актуальной feature-ветке пока нет. Секреты внешних API автоматически не подключаются.

## 2. Подключённый GitLab и найденные пустые проекты

GitLab connector успешно читает аккаунт и проекты. Найдены два private-проекта, оба с `empty_repo=true`, `commit_count=0`, без import URL и без истории:

| Предлагаемое назначение | GitLab project path | Project ID | Статус |
|---|---|---:|---|
| Glitchik | `glitch-group6423546/glitch-project` | `88912521` | Пустой target, default branch `main` |
| Gemini-on-ds | `glitch-group2343546/glitch-project` | `88912518` | Пустой target, default branch `main` |

Это предложенное сопоставление по порядку обнаружения, а не существующее зеркало. Репозиторий OpenCode-Cloud пока не имеет отдельного GitLab target project. Не создавать третье назначение в чужой/неподтверждённый namespace.

## 3. Безопасный GitHub → GitLab sync

Workflow `.github/workflows/mirror-to-gitlab.yml` добавлен в default branch `main` для Glitchik, Gemini-on-ds и OpenCode-Cloud. Для первых двух target paths прописаны заранее; для OpenCode-Cloud владелец вводит созданный GitLab project path вручную. Все три workflow запускаются только вручную через GitHub Actions.

Что делает workflow:
- берёт полную историю исходного GitHub-репозитория;
- отправляет все ветки и tags в соответствующий GitLab project;
- **не использует `git push --mirror` и не удаляет удалённые refs**;
- при конфликте/non-fast-forward останавливается, не форсирует перезапись GitLab-веток;
- не печатает токен и не хранит его в Git.

### Однократная настройка владельцем

**Важно по тарифу GitLab.com:** Project Access Tokens на GitLab.com требуют Premium/Ultimate. Для этих Free-проектов используй Personal Access Token (PAT) с единственным scope `write_repository`, коротким сроком действия (например, 30 дней) и без `api`, `read_api`, `sudo` и других scope. GitLab разрешает Git over HTTPS с любым непустым username; workflow использует `oauth2` как username и PAT как пароль. Этот scope может писать в любой GitLab repository, к которому у твоего пользователя уже есть write-доступ, поэтому не оставляй его без необходимости.

Однократно открой GitLab → Preferences → Access Tokens и создай PAT с именем вроде `github-mirror-short-lived`, scope только `write_repository` и короткой датой истечения. Скопируй токен сразу: GitLab не показывает его повторно.

В каждом GitHub-репозитории-источнике открой:
Settings → Secrets and variables → Actions → New repository secret

Имя секрета:
`GITLAB_MIRROR_TOKEN`

Значение:
созданный PAT. Добавь его в Glitchik и Gemini-on-ds; в OpenCode-Cloud — только когда будет создан его target project. Не отправляй PAT в чат и не коммить его.

**Никогда не вставляй значение токена в чат, README, issue, commit или workflow.** Не публикуй его в скриншотах. Если GitLab потребует минимальный возраст или согласие представителя, соблюдай условие; не обходи проверку.

После сохранения секрета:
Actions → Mirror to GitLab → Run workflow.

В каждом репозитории путь target GitLab уже задан workflow-файлом. Если ветка в GitLab не пуста или расходится с GitHub, workflow завершится ошибкой без force-push; сначала нужно изучить различия.

## 4. OpenCode-Cloud

GitHub repo подключён и доступен. Третьего пустого GitLab target project сейчас нет, поэтому зеркалирование OpenCode-Cloud не включено. Для него потребуется создать новый private GitLab project в нужном namespace и только после этого задать точный target path. Не перенаправлять OpenCode-Cloud в один из двух уже назначенных проектов.

## 5. Подключённые сайты и API-провайдеры

В Glitch Agent Connect добавлены 11 новых международных API profiles. Для каждого профиля приложение показывает ссылку на официальную документацию и может открыть её из настроек:

- Asia: Alibaba Cloud Model Studio, Volcano Engine Ark, Z.AI / GLM, Moonshot AI / Kimi.
- Europe: Scaleway Generative APIs, OVHcloud AI Endpoints.
- USA/global: Cerebras, DeepInfra, Together AI, Fireworks AI, Perplexity Sonar.

Всего в каталоге **31 профиль**, включая локальный Ollama и custom endpoint. Описание URL, региона и типа бесплатности — в `docs/LLM_API_CATALOG.md`.

Профиль не создаёт аккаунт, не добывает API key, не подтверждает eligibility и не включает платный план. Ключи вводятся владельцем и сохраняются отдельно в Android Keystore. Free beta, trial, one-time credit и pay-as-you-go разделены в notes; автоматический платный fallback не включается.

## 6. Что фактически подключено сейчас

- GitHub: доступна работа с тремя исходными репозиториями.
- GitLab: API-доступ к двум пустым private projects есть.
- GitHub ↔ GitLab: ручные workflow находятся в default branches трёх GitHub-репозиториев; реальные GitLab push пока не выполнялись, потому что secret `GITLAB_MIRROR_TOKEN` не добавлен. Для GitLab.com Free нужен PAT с одним scope `write_repository`; Project Access Token там требует Premium/Ultimate. Для OpenCode-Cloud target project ещё нужно создать.
- Provider docs: официальные URL добавлены в каталог и открываются из Agent Connect.
- Provider accounts: ключи владельца ещё не введены и реальные запросы к внешним провайдерам не проверены.
