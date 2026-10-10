# Migração da feature `ScheduleCentral` (SCHEDULE) para MVVM — Tarefa 05

> **Ajuste posterior:** a tela **não usa Fragment** — todo o layout e toda a lógica de UI vivem
> diretamente na `ScheduleCentralActivity` (conforme solicitação do usuário).

## Arquivos criados
- `app/src/main/java/br/com/policlinsaude/ui/activities/scheduleCentral/ScheduleCentralActivity.kt`
  (Activity completa: toolbar, back, conteúdo, loading, listeners, intents — sem fragment)
- `app/src/main/java/br/com/policlinsaude/ui/activities/scheduleCentral/ScheduleCentralViewModel.kt`

## Arquivos modificados
- `app/src/main/AndroidManifest.xml` — declara `ScheduleCentralActivity`.
- `app/src/main/java/br/com/policlinsaude/di/AppModules.kt` — registra `ScheduleCentralViewModel` no Koin (`viewModel { ScheduleCentralViewModel(get(), get()) }`).
- `app/src/main/java/br/com/policlinsaude/ui/fragments/home/HomeFragment.kt` — tile SCHEDULE agora abre `ScheduleCentralActivity` (antes: Toast "Em construção"); mantido o gate de modo convidado (`isGuestMode`).
- `app/src/main/res/values/strings.xml` — add `title_schedule_central` ("Central de Informação").

## Layouts
- `activity_schedule_central.xml` — reescrito unindo a toolbar + todo o conteúdo que antes estava em
  `fragment_schedule_central.xml` (aviso, botões telefone/e-mail/whatsapp e ProgressBar), sem
  NavHostFragment/Navigation Component e sem container de fragment.
- `fragment_schedule_central.xml` — **removido do app** e devolvido a `_legacy/res/layout`
  (o conteúdo foi mesclado no layout da Activity).

## Arquivos removidos
- `app/src/main/java/br/com/policlinsaude/ui/fragments/scheduleCentral/ScheduleCentralFragment.kt`
  — removido: a tela passou a ser 100% Activity (sem Fragment).

## Fluxo antigo (legado — stack `com.policlinsaude.newfeature`)
```
ScheduleCentralActivity (NavHostFragment + Navigation Component)
  ↓
ScheduleCentralFragment
  ↓
ScheduleCentralViewModel (LiveData<ViewModelResponse<ScheduleCentralResponseModel, ServerErrorResponse>>)
  ↓
TicketRepository (otherFeatures) → TicketService (Retrofit) — apiGetDadosCentral
```
DI: Koin (módulo `otherFeatures`). Token: `SharedPreferences.getToken()`.

## Fluxo novo (MVVM — sem fragment)
```
UI (ScheduleCentralActivity — binding, conteúdo direto no layout da Activity)
  ↓ eventos
ScheduleCentralViewModel (LiveData loading/data + SingleLiveEvent error)
  ↓ suspend
AppRepository.onGetScheduleCentral
  ↓
AppService.apiGetDadosCentral → RetrofitProvider
```
- Aviso + contatos (telefone/whatsapp/e-mail) renderizados diretamente na Activity conforme resposta
  da API; botão oculto quando o respectivo campo vem vazio (`GONE`), igual ao legado.
- Navegação externa (ligação `tel:`, WhatsApp web, e-mail) na UI via Intents (mesmo do legado).
- Erros exibidos via `DialogHelper.showErrorDialog`.
- `viewModel` injetado com Koin (`by viewModel()` na Activity).

## Responsabilidades
- Activity: binding, toolbar (título "Central de Informação" com o mesmo ajuste visual de 16sp do legado),
  botão voltar, loading, renderização de dados, listeners, diálogo de erro e navegação externa.
- ViewModel: `onGetData()` → `AppRepository`, token via `SessionManager`, expõe `loading`/`data`/`event`.
  Não referencia View/Activity/Fragment/Binding e não navega.

## Validação
- `./gradlew :app:assembleDebug` → **BUILD SUCCESSFUL**
- Teste manual no device/emulador ainda pendente (abertura da tela, carregamento, sucesso, erro, navegação externa).

## Pendências
1. **Loading ativado**: no legado o `showLoading()`/`hideLoading()` estavam comentados (ProgressBar nunca aparecia).
   Na versão nova o loading foi ativado usando o `progress_bar_schedule_central` já presente no layout
   (comportamento funcional mais fiel à intenção da tela; anotado para confirmar).
2. **Ajuste visual `getChildAt(0).textSize = 16f`**: o legado aplicava isso diretamente no filho da toolbar
   (frágil). Na versão nova o título é definido via `supportActionBar?.title` e o mesmo ajuste de 16sp é
   aplicado de forma segura (`as? TextView`).
3. **`schedule_central_nav_graph.xml`** permanece em `_legacy/res/navigation` (referência do legado).
   Segue o padrão das features já migradas (notifications/tickets/token) que não usam mais Navigation Component;
   será removido na limpeza final do legado (Fase 6 do MIGRATION_MAP).
4. A feature legada `ScheduleCentral` já era MVVM (`otherFeatures`) — não havia Presenter/Navigator/interface View
   para remover; a migração reaproveitou `AppRepository`/`AppService`/`SessionManager`/`SingleLiveEvent`.
