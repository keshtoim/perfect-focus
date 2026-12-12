# Perfect Focus

[English](#english) · [Скачать APK / Download APK](https://github.com/keshtoim/perfect-focus/releases/latest) · Android 8.0+

## Русский

> — Загадай любую карту. Только не говори мне какую.<br>
> — А можно я передумаю?<br>
> — Да хоть сейчас.

**Perfect Focus** — карточный фокус для Android. Телефон берёт на себя всю техническую часть. Ваша задача — не заржать раньше времени.

![Четыре рубашки карты в Perfect Focus](docs/cards.png)

### Как выступать

1. Установите APK из [последнего релиза](https://github.com/keshtoim/perfect-focus/releases/latest) и откройте приложение.
2. Попросите зрителя мысленно выбрать карту. Если он спросит, можно ли джокера, разрешите. Сегодня вы в ударе.
3. Покажите телефон. Выдержите паузу. Нажмите **«Перевернуть»**.
4. Молча смотрите зрителю в глаза. Очень важно ничего не объяснять.

<details>
<summary>Секрет фокуса. Зрителям сюда нельзя.</summary>

На белой карте написано **«Твоя карта»**.

Вы обещали показать его карту. Вы показали. Если зритель теперь хочет увидеть семёрку бубен, это уже второй фокус.

Чтобы начать заново, удерживайте белую карту одну секунду. Желательно сменить зрителя.

</details>

### Технический райдер

Нужны телефон и один доверчивый человек. Интернет не нужен. В шестерёнке до переворота можно выбрать язык, одну из четырёх рубашек и одну из пяти иконок. Иконок больше, чем фокусов. Мы в курсе.

Если раньше вы ставили отладочную сборку, удалите её перед установкой релиза: подписи разные. Локальные настройки сбросятся.

## English

> “Think of any card. Don’t tell me what it is.”<br>
> “Can I change my mind?”<br>
> “Take your time. I’m very good at this.”

**Perfect Focus** is an Android card trick. The phone handles the sleight of hand. You handle the straight face.

### Showtime

1. Install the APK from the [latest release](https://github.com/keshtoim/perfect-focus/releases/latest) and open the app.
2. Tap the gear and choose **EN**. Ask someone to think of a card. Yes, even a joker. You’re feeling confident.
3. Show them the phone. Let the silence get a little uncomfortable. Tap **Flip**.
4. Maintain eye contact. Resist the urge to explain.

<details>
<summary>Magicians only. Absolutely no spectators.</summary>

The card says **“Your card”**.

You said you’d show them their card. You did. If they want the seven of diamonds, that’s a different trick.

Hold the white card for one second to reset. For best results, find a new audience.

</details>

### Equipment

One Android phone, one willing spectator, no internet. Before the reveal, tap the gear to switch languages, pick a card back or change the app icon. Four backs. Five icons. One trick. We stand by the budget.

If you installed a debug build, uninstall it first. The release uses a different signing key. This clears your local preferences.

## Сборка / Build

Kotlin · Jetpack Compose · JDK 25 · Android SDK 36

```sh
./gradlew testDebugUnitTest assembleDebug
```

Windows: `gradlew.bat testDebugUnitTest assembleDebug`

APK: `app/build/outputs/apk/debug/app-debug.apk`

**Шрифт / Font:** Focus Pixel — адаптация Pixelify Sans Medium / a modified version of Pixelify Sans Medium ([SIL OFL 1.1](app/src/main/assets/pixelify_license.txt)).
