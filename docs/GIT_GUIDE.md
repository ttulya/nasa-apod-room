# Как работать с GitHub Desktop

1. Примите приглашение в репозиторий GitHub.
2. В GitHub Desktop: File → Clone repository → `ttulya/nasa-apod-room` → Clone. На Windows выберите папку с латинскими символами во всём пути, например `C:\AndroidProjects\nasa-apod-room`.
3. Откройте эту же папку в Android Studio.
4. Перед началом: Current Branch → `main` → Fetch origin → Pull origin.
5. Создайте свою ветку от `main` (имя указано в [TEAM_TASKS.md](TEAM_TASKS.md)).
6. Сделайте небольшой кусок работы в Android Studio, проверьте сборку.
7. В GitHub Desktop: Changes → проверьте файлы → напишите Summary → Commit to your branch → Push origin.
8. На GitHub создайте Pull Request в `main`, попросите другую участницу посмотреть код.
9. После Merge каждая выбирает `main` → Fetch origin → Pull origin, чтобы получить общий результат.

Commit хранится на вашем компьютере. Push отправляет его на GitHub. После Merge PR и Pull изменения попадают на компьютеры остальных. Не коммитьте ключ API, `local.properties`, APK или build-файлы.
