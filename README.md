# Minha Moto

Aplicativo Android nativo em Kotlin e Jetpack Compose para organizar veículos,
abastecimentos, manutenções, despesas e lembretes.

## Recursos implementados

- Cadastro, edição e seleção de vários veículos.
- Persistência offline com Room; o primeiro veículo é criado sem quilometragem
  presumida e sem histórico inventado.
- Lançamentos de abastecimento, manutenção e despesas com hodômetro obrigatório,
  validação de regressão e valores em centavos.
- Itens de manutenção, comprovantes escolhidos pelo seletor de documentos,
  histórico com busca/filtros e exclusão lógica.
- Lembretes por data e/ou quilometragem, notificações Android e conclusão/edição.
- Dashboard, relatórios, exportação CSV/PDF e backup/restauração JSON.
- OAuth Google para Sheets e Drive. A sincronização pode ser acionada
  manualmente; também é tentada ao abrir o app, salvar alterações e por tarefas
  do WorkManager quando há rede e autorização prévia. Os dados locais permanecem
  disponíveis offline e operações pendentes são mantidas para nova tentativa.
- Publicação alternativa dos dados para Google Sheets via Apps Script, sem fluxo
  OAuth no app. Essa opção envia os dados do aplicativo para a planilha; ela não
  importa alterações feitas diretamente na planilha para o aplicativo.
- Novos registros, edições e exclusões são enviados imediatamente quando há
  conexão e a integração está configurada. O WorkManager tenta sincronizar a
  cada 15 minutos no mínimo; o Android pode adiar o trabalho em segundo plano.

## Google Cloud

Para autorizar a conta, configurar no Google Cloud Console:

1. Habilitar **Google Sheets API** e **Google Drive API**.
2. Configurar a tela de consentimento OAuth e adicionar a conta de teste, se o
   app estiver em modo de testes.
3. Criar credencial OAuth do tipo **Android**, usando o `applicationId`
   `com.janioofi.minhamoto` e a impressão digital SHA-1 da chave usada para
   assinar o APK. Para consultar as impressões digitais locais, execute
   `.\gradlew.bat signingReport`.
4. Instalar o APK, abrir **Mais > Configurações**, conectar a conta e sincronizar.
   O ID da planilha é opcional: em branco, o app cria uma planilha Minha Moto.

O APK não contém client secret nem senha. O acesso usa os escopos de planilhas e
arquivos criados pelo próprio app; a autorização é renovada pelo Google quando
possível e pode ser solicitada novamente se expirar ou for revogada.

## Publicação via Apps Script (sem login Google no app)

Essa opção evita configurar OAuth no APK. A configuração inicial ainda exige
entrar no Google para criar a planilha e implantar o script.

1. Crie ou abra a planilha e copie o ID da URL (entre `/d/` e `/edit`).
2. Em [script.google.com](https://script.google.com), crie um projeto e copie o
   conteúdo de `google-apps-script/Code.gs` para o editor.
3. Em **Configurações do projeto > Propriedades do script**, adicione:
   - `MINHA_MOTO_SPREADSHEET_ID`: o ID copiado da planilha.
   - `MINHA_MOTO_TOKEN`: uma chave aleatória forte, gerada por você. Não use
     uma senha Google nem publique essa chave.
4. No editor do Apps Script, selecione `authorizeSpreadsheetAccess` e execute
   uma vez. Revise e conceda a permissão solicitada para acessar a planilha.
5. Selecione **Implantar > Nova implantação > App da Web**, escolha **Executar
   como: eu** e **Quem pode acessar: qualquer pessoa**, e implante. A URL do Web
   App termina em `/exec`. O acesso público é necessário porque o app não usa
   OAuth; a chave de acesso é validada pelo script.
6. No app, em **Mais > Configurações > Publicar sem login Google**, informe a
   URL `/exec`, a mesma chave e o mesmo ID. Toque em **Publicar na planilha**.

O script cria/atualiza as abas de dados e faz inserção/atualização por
identificador, sem duplicar registros em novas publicações. Ele preserva linhas
antigas que não estão mais no app e atualiza exclusões lógicas sem apagar dados
da planilha. Os comprovantes são publicados apenas como metadados; o envio dos
arquivos ao Drive continua disponível pela integração OAuth. A chave é guardada
nas preferências privadas do app e deve ser tratada como uma credencial: quem
tiver a chave e a URL publicada poderá enviar dados à planilha. Se a chave for
exposta, troque `MINHA_MOTO_TOKEN` nas propriedades do script e atualize o app.

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```

O APK de depuração é gerado em
`app\build\outputs\apk\debug\app-debug.apk`.

## APK release

```powershell
.\gradlew.bat :app:assembleRelease
```

O APK release é gerado em `app\build\outputs\apk\release\app-release.apk`.
A chave de assinatura release fica fora do projeto em
`%USERPROFILE%\.android\minhamoto-release.jks`; as credenciais de build ficam
em `local.properties`, que não deve ser versionado. Faça backup seguro do
arquivo `.jks`: todas as atualizações distribuídas precisam ser assinadas com
essa mesma chave. Se perder a chave, não será possível instalar atualizações
por cima desta versão assinada.
