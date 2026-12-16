# Referências do Breath

Revisão de 16 de dezembro de 2026.

## Saúde

A [revisão Cochrane CD016058](https://www.cochrane.org/evidence/CD016058_what-are-effects-treatments-help-people-stop-vaping-nicotine) avaliou intervenções para interromper o uso de vape com nicotina. Os estudos de mensagens em jovens têm alcance limitado. Os resultados não estabelecem eficácia para o Breath. O [CDC](https://www.cdc.gov/tobacco/e-cigarettes/quitting.html) descreve a dependência de nicotina e os possíveis sintomas de abstinência. O app evita previsões sobre a saúde e separa reposição de uso.

As pausas voluntárias, a mudança de ambiente e o contato de apoio usam o [Smokefree](https://smokefree.gov/quit-vaping-resources/dealing-with-vape-cravings) como referência comportamental. O [INCA](https://www.gov.br/inca/pt-br/assuntos/gestor-e-profissional-de-saude/programa-nacional-de-controle-do-tabagismo/tratamento) e o [Ministério da Saúde](https://linhasdecuidado.saude.gov.br/portal/tabagismo/sou-paciente/) orientam sobre a rede de cuidado no Brasil. A biblioteca não recomenda doses ou alterações no tratamento. Os limites semanais são regras de jogo. O mapa descreve associações da amostra informada, sem prever risco individual.

## Experiência

- [Finch](https://finchcare.com/about-finch) inspirou a escolha de companheiros e pequenas ações. O jardim preserva conquistas durante ausências.
- [My QuitBuddy](https://www.health.gov.au/resources/apps-and-tools/my-quitbuddy-app) orientou o acesso imediato à pausa e [I Am Sober](https://iamsober.com/en/site/faq) motivou a revisão de dias anteriores.
- [Headspace](https://www.headspace.com/meditation/breathing-exercises) e [Calm](https://support.calm.com/hc/en-us/articles/115002586308-How-to-Breathe-During-Meditation-Breathing-Techniques) inspiraram um ritmo visual opcional e respiração confortável.
- [Duolingo](https://blog.duolingo.com/achievement-badges/) e [Kwit](https://kwit.app/en) informaram o álbum de conquistas. [Apple Health](https://support.apple.com/en-gb/guide/iphone/iphe3d379c32/27/ios/27) e [Smoke Free](https://smokefreeapp.com/) orientaram a organização de indicadores por período.
- As ilustrações vetoriais são originais do projeto e estão em `Scene.kt` e `res/drawable/sprout.xml`. O titular do projeto pode usar, modificar e distribuir essa arte junto com o app. Os ícones de interface são do AndroidX Material Icons (Apache 2.0). Manrope e Nunito Sans vêm do [Google Fonts](https://github.com/google/fonts/tree/main/ofl), com licenças SIL OFL embarcadas em `app/src/main/assets`.

## Skills

O repositório estava vazio, sem instrução local, histórico ou infraestrutura de testes. O comando `android` não estava no PATH. A leitura foi direta, a partir do [catálogo do Android](https://developer.android.com/tools/agents/android-skills) e dos repositórios de origem. A revisão oficial foi [android/skills be1f788](https://github.com/android/skills/tree/be1f7881aa19e20341208930ef7527eaca102d83), Apache 2.0. A comunitária foi [wshobson/agents ec7a90c](https://github.com/wshobson/agents/tree/ec7a90c03fcb6a453bf79e14de611b23d04c1c53/plugins/ui-design/skills/mobile-android-design), MIT.

| Skill | Fonte | Aplicação e verificação |
|---|---|---|
| mobile-android-design | wshobson | Material 3, estado elevado, previews e [semântica do Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults). |
| testing-setup | Android | JUnit, Compose, Robolectric, relógio fixo, teste de Room em memória, testes em dispositivo. Injeção manual. Captura nativa no teste local em vez de plugins de imagem. |
| jetpack-compose-performance | Android | Relógio da animação lido no desenho, agrupamento de eventos por dia, opção de reduzir movimento. Sem benchmark físico. |
| glance-appwidget-updates-and-memory | Android | Estado do widget via DataStore e atualização explícita. O widget usa texto, sem bitmaps grandes. |
| r8-analyzer | Android | Build com R8 completo, análise de configuração e verificação das regras. Resultados em testing.md. |

A arte está implementada em Kotlin para manter as camadas animáveis. A pesquisa de skills locais não identificou uma específica de tradução pt-BR ou criação deste tipo de vetor Compose. Foram consultados também os guias de [SDK 37](https://developer.android.com/about/versions/17/setup-sdk) e de [processamento local](https://developers.google.com/ml-kit/genai/prompt/android).
