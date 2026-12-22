# Kaizen 📆🎯

Welcome to **Kaizen (Innerchange)**, a Compose Multiplatform **(CMP/KMP)** application designed to let you create **yearly challenges** with your friends so they can have your back! 🚀

Changes do not happen in one day. Not even in one week or one month.
That's why with Kaizen you commit yourself into something **you love** for **one year**, **each day**, with **no break**.

This project is both a tool to put a deep change in your life and a great way to bound with your friends (you'll be by their sides for one year at least!).

⚠️ Be careful, this challenge is not meant for everyone. If you really want to add something new in your life, something you've missed for a long time and not succeeded to achieve, Kaizen could be the extra push you need. But do not forget, it is for ONE year.

<br>

## ✨ Features

- **Account creation**: choose a unique username and an avatar, and start your journey.
- **Friends**: send and accept friend requests, and follow your favorites' challenges from the home
  screen.
- **Yearly challenges**: set up a challenge for 365 days, without missing a day or with up to 12
  lives, and pause it when you need to.
- **Daily tracking**: check your day, and see whether your friends checked theirs. A day you only
  forgot to check can still be caught up the next day.
- **Archives**: keep the history of the challenges you finished, failed or gave up.
- **Notifications** (TODO): reminders for your ongoing challenges and news from your friends.

<br>

## 🎥 Preview

| Create Account                                                                                                           | Add Friends                                                                                                              | Watch & Customize                                                                                                        |
|--------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------|
| <img src="https://github.com/user-attachments/assets/cbb45e39-44b7-4839-80d3-5cef6e687e8f" alt="Preview 1" height="500"> | <img src="https://github.com/user-attachments/assets/877303a0-bdc1-4243-960d-9c9b1090b457" alt="Preview 2" height="500"> | <img src="https://github.com/user-attachments/assets/5689c25a-1cc0-464b-bff1-a3a851e3d016" alt="Preview 3" height="500"> |

<br>

## 🛠️ Technologies and Architecture

- **Compose Multiplatform** with Kotlin, for Android and iOS.
- **Navigation 3** for navigation, **Koin** for dependency injection, **kotlinx** coroutines,
  datetime, serialization and immutable collections.
- **Backend**: the app on `develop` runs on an in-memory backend, so nothing is kept after it
  closes. The published version (branch `main`) runs on Firebase, whose Cloud Functions are in
  `functions/`; the next backend is not chosen yet.

### Architecture

One shared module, `composeApp/`, organized by feature:

- `feature/<name>/`: `domain/` (models, repository interfaces), `data/`
  (implementations), `ui/` (Compose screens and ViewModels, unidirectional data flow) and `di/`.
- `core/`: what features share (result and error types, design system, navigation, fake backend).
- `app/`: the entry point that assembles the features.

The choices behind it are in [`docs/decisions.md`](docs/decisions.md).

<br>

## 🤝 Contributing

Contributions are welcome! If you have an idea, improvement, or bug fix, feel free to:

1. **Fork the project**.
2. **Create a new branch for your changes**:
   ```
   git checkout -b feature/feature-name
   ```
4. **Submit a Pull Request**.

Thank you for your help! 🙌
