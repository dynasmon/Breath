# Validação do Breath 1.0.0

## Ambiente e reprodução

O repositório inicial não tinha código ou testes. Usei Linux x86_64, JDK 21, SDK Android 37, Gradle 9.5.1 e AGP 9.3.3. Os comandos estão no [README](../README.md). O APK de teste é independente da instalação de produção. O teste de primeiro acesso pressupõe instalação nova do pacote de debug. Dados de exemplo aparecem apenas nos testes.

| Camada | Verificação |
|---|---|
| Domínio | Oito testes JUnit. Limites semanais, progressão, ausência de dados, correção tardia, aniversários, datas mensais, marcos até 390 dias, duplicidade, reposição, horário de verão, padrões locais, turno noturno, backup correto e senha incorreta. |
| Interface local | Dois testes Compose com Robolectric 4.16.1 e renderização nativa no SDK 35. Acesso à pausa pelo botão global, navegação de volta e geração de 56 imagens em 360 × 800 dp e 640 × 960 dp, claro e escuro, pt-BR e en-US. Dados de dezembro de 2026 com relógio fixo. |
| Emulador | AVD AOSP Android 11, API 30 x86_64, sem KVM, execução por software. Os testes instrumentados exercitam Room em memória com Keystore e o caminho da abertura até o registro de uma pausa e recriação de Activity. |

Os PNG em `screens/` no ZIP de capturas foram gerados pelo desenho da janela Android nos testes locais. Não representam um telefone físico. A pasta `device/` é reservada para screencap do AVD. Para repetir a comparação de pixels use `scripts/check-screens.sh` na mesma plataforma. O script compara o SHA-256 dos arquivos capturados, sensível a alterações de fontes, fuso e renderizador. Revise mudanças antes de atualizar as referências. O teste não faz comparação perceptual. A tipografia foi corrigida após a primeira revisão visual. Foram geradas instâncias estáticas de Manrope 700 e Nunito Sans 450 com fontTools 4.69.1 a partir das fontes variáveis oficiais.

## R8

A versão de distribuição ativa a minificação e a remoção de recursos com o perfil otimizado padrão. A análise de configuração com a tarefa do AGP, conversão do protobuf e análise por regra registrou 98,27% disponíveis para otimização, 98,58% para remoção de código e 98,71% para ofuscação. São indicadores de alcance das regras. O percentual não mede a redução do tamanho do APK.

Nenhuma desativação global. A maior regra padrão do AGP preserva 574 métodos de propriedades de View, impacto de 0,57%. Não adicionei preservação genérica por pacote. Uma primeira execução otimizada revelou que o construtor do CommonComponentRegistrar era removido apesar de sua descoberta dinâmica pelo ML Kit. A regra local em app/proguard-rules.pro mantém uma classe e um construtor, permitindo otimização. A análise não indicou regra que a substitua.

## Limites da versão

- O jardim e os sete companheiros têm arte em camadas, expressões e movimentos básicos. Faltam parte das poses, a coreografia individual da dupla, interações específicas com cada presente, objetos reposicionáveis e a direção de câmera das festas. Os itens recorrentes compartilham arte e as variações visuais têm limite. As cenas semestrais usam textos e cenas reaproveitáveis, sem arquivo independente de cartas personalizadas.
- Há controles de idioma e tema internos. Alguns seletores e textos do sistema seguem o Android. Não foi feita revisão linguística integral ou auditoria de TalkBack, fonte ampliada, paisagem, telas dobráveis e navegação por gestos. Alguns alvos de calendário em telas compactas ficam abaixo de 48 dp de largura.
- As atividades de relaxamento usam avanço por toque. A biblioteca contém leituras curtas. O assistente tem memória de uma mensagem e classificação opcional com modelo local pré-instalado. O mecanismo de palavras-chave não é triagem clínica e não detecta todas as situações graves.
- A rotina aceita dias, horários e exceções simples. Falta o editor completo de turnos, ícones, cores e exceções. O adiamento altera o horário recorrente. O mapa usa três dias distintos em 14, sem modelo de evolução ponderada. Não há monitoramento de outros apps.
- O resumo mostra indicadores e blocos recentes. Faltam comparações semanais detalhadas, parte das conquistas por hora, foto de meta e conversão entre moedas. A estimativa usa dias confirmados e os custos vigentes. O CSV exporta parte dos campos dos eventos. Para transferência completa use o backup criptografado.
- O widget é redimensionável, com texto e links. Não tem as três composições ilustradas previstas. As notificações usam janelas periódicas. Faltam adiamento pela notificação, redução adaptativa de frequência e parte das ações rápidas. Não foram validados reinício, Doze, entrega, permissão negada e troca de fuso do sistema.
- O armazenamento regrava o documento criptografado completo. O volume de dados em histórico longo não foi medido. Apenas o esquema inicial está disponível. Restauração por seletor de arquivos, credenciais do aparelho, narração, IA local disponível, memória, bateria, inicialização e fluidez precisam de verificação adicional em aparelhos físicos. Não houve publicação externa.

## Execução de 16/12/2026

- `testDebugUnitTest` passou com 11 testes ao todo, incluindo um terceiro teste local de interface que percorre o primeiro acesso em português, registra o dia, inicia e encerra uma pausa, informa o resultado, registra uso e desfaz. Esse percurso valida eventos em memória. As 56 imagens voltaram a coincidir com os hashes de referência após nova execução.
- `lintRelease` terminou com zero erros e 21 avisos, principalmente de versões de dependências. `assembleRelease` e `:app:analyzeReleaseR8Config` concluíram. A regra do ML Kit aparece no relatório e o construtor está presente no mapeamento final.
- O APK tem 3.724.102 bytes e cobre armeabi-v7a, arm64-v8a, x86 e x86_64. `apksigner verify` validou a assinatura v2. `zipalign -c -P 16 4` passou e o manifesto final não solicita INTERNET. SHA-256 do APK em `Breath-v1.0.0.apk.sha256`. O certificado público tem impressão SHA-256 `5283cfd407265bc45265b61333123de013b547fe089a2a49562c22f12bef7185`.
- Instalação pelo ADB em modo avião e atualização da primeira build assinada para a build final com `adb install -r` passaram no AVD. As duas builds usam o mesmo versionCode. O teste não representa migração de versão de banco.
- Execução instrumentada com AndroidJUnitRunner no APK de debug inicial. O teste encryptedRoundTrip passou. O teste welcomeCheckInAndHelp foi interrompido em um evento de foco com keyDispatchingTimedOut após 5.005 ms. A interface do sistema também exibiu uma janela de falta de resposta nesse emulador sem aceleração. Não há aprovação ponta a ponta instrumentada.
- Conferência manual da release final no AVD em modo avião, sem conta e sem solicitar permissões. Abertura em inglês, escolha de português, pular primeiro acesso, Hoje, confirmação do dia sem uso, abertura do apoio, início e interrupção de uma pausa de três minutos, resposta “Passou”, encerramento forçado e reabertura. A jornada voltou direto para Hoje em português, com a indicação “Sem vape até agora” e o ponto de vontade no dia. Essa execução foi separada do teste instrumentado interrompido. O AVD estava em 360 × 720 mdpi com animações do sistema reduzidas. Não houve medição de desempenho representativa.
- Também abri Calendário, Apoio e Breath Garden no APK final. O ZIP contém nove capturas diretas desse AVD e 56 imagens locais de teste.
