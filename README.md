# Breath para Android

Aplicativo nativo para registrar o cotidiano e encontrar apoio ao parar de usar vape. O app inicia sem conta. O uso principal funciona offline. A versão 1.0.0 está em validação e ainda cobre parte do prompt mestre.

- Pacote de distribuição `com.dynasmon.breath`, Android 8.0 (API 26) ou superior, alvo 37.
- Kotlin, Compose Material 3, Navigation Compose, ViewModel, Flow, Room, WorkManager e Glance. A build de debug tem o sufixo `.debug`.
- [Referências, arte e skills](docs/referencias.md) e [testes, resultados e limites](docs/testing.md).

## Instalação

Confira o SHA-256 do APK. Abra o arquivo no telefone e autorize o instalador escolhido se o Android pedir. Depois da instalação, a permissão de instalação de fontes externas pode ser desativada. A permissão de notificações é opcional.

## Ambiente de desenvolvimento

Use JDK 21, SDK Platform 37.0, Platform Tools e Build Tools 36.0.0 e 37.0.0. Configure ANDROID_HOME ou sdk.dir no local.properties. O Wrapper fixa Gradle 9.5.1 e valida o hash da distribuição. A primeira compilação requer acesso aos repositórios Google e Maven Central.

Nesta máquina, o comando abaixo seleciona o JDK e o SDK locais.

```bash
source ~/.local/share/breath-build/env
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
./gradlew lintRelease
./gradlew assembleRelease
./gradlew :app:analyzeReleaseR8Config
```

O APK sai em app/build/outputs/apk/release. Sem chave local, a build release não será assinada. Para atualizações, mantenha o mesmo certificado e aumente versionCode.

## Custódia

A chave privada PKCS12 e a senha ficam no diretório restrito `~/.config/breath/` do proprietário da máquina, fora do Git. O script espera `release.p12`, alias `breath`, e o arquivo local `password`. Mantenha o diretório com modo 700 e arquivos com modo 600. Guarde uma cópia criptografada da chave em mídia segura e a senha em um gerenciador separado. Teste a recuperação comparando o certificado de uma build assinada com o original via apksigner. Perder a chave impede atualizar a instalação existente. Não envie esses arquivos junto com o APK.

## Modelo de dados

Journey.kt reúne eventos com data civil, fuso e instante opcional. O cálculo de indicadores não converte ausência de dados em abstinência. Cada semana usa o teto salvo no início do bloco. O álbum mantém identificadores de marcos mesmo após correções. A jornada tem um identificador próprio.

Vault.kt serializa os dados em um único documento cifrado por AES-256-GCM, com chave no Android Keystore. O Room recebe somente o documento cifrado e seu identificador de linha. Eventos e prêmios são gravados no mesmo upsert. É o primeiro esquema, sem migração anterior. O backup portátil usa sal aleatório e PBKDF2-HMAC-SHA256 com 600 mil iterações, independente da chave do aparelho. CSV é legível. A exclusão local não elimina arquivos que foram exportados.

A conversa guiada usa regras locais. Em aparelhos compatíveis, com o modelo já disponível e autorização na tela de conversa, o ML Kit pode selecionar um assunto. O texto final vem de opções revisadas. Não há download de modelo iniciado pelo app. O reconhecimento de sintomas por palavras-chave é limitado e não substitui atendimento de urgência.

As notificações usam trabalho periódico inexato. O widget mostra apenas atalhos por padrão. O progresso só aparece após opção explícita. O controle de acesso com biometria ou credencial depende de configuração compatível no Android.

## Entrega local

Depois de gerar a release e executar os testes, `scripts/package-release.sh` confere a assinatura, o alinhamento e o manifesto, e coloca a entrega em `dist/`. O ZIP de fontes usa uma lista de caminhos permitidos. Arquivos de assinatura, propriedades locais e caches ficam de fora. As capturas geradas pelos testes são incluídas em um ZIP separado. O nome do APK e as conferências de versão no script correspondem à 1.0.0.
