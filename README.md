# Samuka Cell — Controle de Estoque

Aplicativo Android (Kotlin + Jetpack Compose + Material 3 + Firebase Firestore/Auth) com identificador `com.cerberuscell.app`.

## Arquivos incluídos para build externo

- **`gradlew` / `gradlew.bat` / `gradle/wrapper/gradle-wrapper.jar`**: Gradle Wrapper (Gradle `9.3.1`) para compilação em Android Studio, terminal ou serviços de CI/CD.
- **`.github/workflows/build-apk.yml`**: workflow pronto do **GitHub Actions** que compila o APK automaticamente na nuvem e disponibiliza o download na aba **Actions > Artifacts** (`SamukaCell-debug-apk`).
- **`debug.keystore.base64`**: chave de assinatura Debug já cadastrada no Firebase (SHA-1 `49:65:DB:15:67:28:55:CE:5A:89:F8:B4:9C:21:F7:73:39:20:92:EF`) para que o **Login com Google** funcione no APK compilado.

---

## Como compilar o APK fora do AI Studio

### 1. Pelo GitHub Actions (mais fácil, direto pelo navegador)
1. Envie o projeto para um repositório no seu GitHub.
2. Abra a aba **Actions** no repositório (ou execute manualmente o workflow **Build Samuka Cell APK**).
3. Ao finalizar, baixe o arquivo **`SamukaCell-debug-apk`** na seção **Artifacts**.

### 2. Pelo Android Studio (Windows, macOS ou Linux)
1. Extraia o `.zip` e abra exatamente a **pasta raiz** onde estão `settings.gradle.kts` e `build.gradle.kts`.
2. Se aparecer o aviso **Trust Project**, clique em **Trust Project**.
3. Em **File > Settings > Build, Execution, Deployment > Build Tools > Gradle**, selecione **JDK 21**.
4. Gere o `debug.keystore` no Terminal do Android Studio antes de compilar:
   - **Windows (PowerShell):**
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw)))
     ```
   - **Linux / macOS:**
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     ```
5. Clique em **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

### 3. Por linha de comando (Linux / macOS)
```bash
base64 -d debug.keystore.base64 > debug.keystore
chmod +x gradlew
./gradlew :app:assembleDebug
```
O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

### Observação sobre builds Release externos
O build `release` espera uma chave de upload própria configurada via variáveis de ambiente (`KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD`, com alias `upload`). Caso assine com outra chave `.jks`, adicione também o **SHA-1** e **SHA-256** dessa nova chave no Console do Firebase (`com.cerberuscell.app`).
