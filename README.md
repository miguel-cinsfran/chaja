# Chaja

Chaja avisa cuando la Dirección de Meteorología e Hidrología de Paraguay publica un aviso que afecta a los departamentos seleccionados por el usuario. Es una app Android en español.

El nombre viene del chajá, ave que en la sabiduría popular paraguaya anuncia lluvia al volar alto o al gritar.

## Estado

En desarrollo. Todavía no hay una versión instalable. El repositorio tiene la base de la app: proyecto Android en Kotlin con Jetpack Compose, tema visual y pantalla de controles inicial.

## Qué busca

Chaja está en desarrollo. Por decisión, busca guardar en el teléfono un historial local de avisos que no se borra al finalizar, distinguir los avisos nuevos, actualizados y finalizados, y volver a avisar solo cuando sube la severidad derivada del aviso, sin cuenta ni servidor propio.

## Qué hará la primera versión

- Consultar los avisos oficiales de la Dirección de Meteorología e Hidrología y distinguir cuáles son nuevos, actualizados o finalizados.
- Avisar una sola vez por cada aviso nuevo, o de nuevo cuando suba la severidad derivada del aviso, solo en los departamentos seleccionados por el usuario.
- Guardar un historial de avisos en el teléfono.
- Resolver la configuración dentro de la app, sin cuenta y sin servidor propio.

## Cómo está hecha

- Kotlin con Jetpack Compose y Material 3, en un solo módulo de aplicación.
- Los datos y la configuración quedan en el teléfono.
- Antes de publicar una versión, la interfaz se revisa con TalkBack en el emulador y con SandFly en el teléfono.

## Cómo compilar

Se necesita el SDK de Android 36 y un JDK 17 o posterior. Desde la raíz del repositorio, en Windows:

    gradlew.bat assembleDebug

En Linux o macOS:

    ./gradlew assembleDebug

Para correr las pruebas de unidad:

    gradlew.bat test

o

    ./gradlew test
