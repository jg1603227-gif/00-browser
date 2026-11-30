# 00 Browser

Navegador experimental para Android TV e Google TV, com interface escura e detalhes azuis.

## Recursos da primeira versão
- Interface adaptada para TV e controle remoto
- Barra de pesquisa e endereço
- Navegação por páginas usando Android WebView
- Atalhos para Google, YouTube e Wikipedia
- Voltar, avançar, recarregar e voltar ao início
- Compilação automática de APK pelo GitHub Actions

## Como baixar o APK
1. Abra a aba **Actions** deste repositório.
2. Selecione a execução mais recente de **Build Android APK**.
3. Aguarde o processo terminar com sucesso.
4. Na área **Artifacts**, baixe `00-browser-debug`.

## Tecnologias
- Kotlin
- Android SDK
- Android System WebView
- Gradle e GitHub Actions

## Observação importante
O mecanismo de páginas é o Android System WebView instalado no dispositivo, não o Chromium completo do Google Chrome. A compatibilidade com sites e reprodução de vídeos depende da versão do WebView, do Android e das regras de cada site.
