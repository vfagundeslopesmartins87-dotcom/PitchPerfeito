# PitchPerfeito

**PitchPerfeito** é um aplicativo Android desenvolvido em Kotlin e Jetpack Compose para criar, gerenciar e gravar roteiros de pitch, ganchos virais e mensagens prontas para WhatsApp com apoio de inteligência artificial.

## Funcionalidades principais

- **Criação guiada com IA:** questionário rápido em 4 passos (público/formato, problema, oferta e tom/estrutura) ou modelos prontos para gerar gancho (0–3s), desenvolvimento, chamada para ação (CTA), variações de gancho e texto para WhatsApp.
- **Banco de Dados e CRUD completo (aba Dados):**
  - Barra de busca em tempo real por título, categoria, formato, tom, gancho, desenvolvimento ou CTA.
  - Filtros rápidos por categoria (*Todos*, *Criadores*, *Vendedores*, *Startups*) e *Favoritos*.
  - Tabela responsiva com ordenação por colunas e alternância para visualização em cartões.
  - Formulário completo para **criar** novos registros, **editar** qualquer campo existente e **excluir** com diálogo de confirmação.
- **Estúdio Teleprompter:** leitura em alto contraste com contagem regressiva, controle de velocidade (`0.7x`, `1x`, `1.4x`), ajuste de fonte e cronômetro.
- **Autenticação e sincronização:** login com conta Google e armazenamento isolado por usuário no Cloud Firestore.

## Estrutura do projeto

- `app/src/main/java/com/example/model/` — modelos de dados, constantes e lógica de filtro/ordenação.
- `app/src/main/java/com/example/data/` — repositórios do Firestore e geração de roteiros com Gemini (Firebase AI Logic).
- `app/src/main/java/com/example/ui/` — telas em Jetpack Compose (`auth`, `home`, `database`, `questionnaire`, `pitch`, `teleprompter`, `plans`, `theme`) e `PitchViewModel`.
- `app/src/test/java/com/example/` — testes unitários e testes de interface com Robolectric.
- `firestore.rules` e `firestore.test.js` — regras de segurança do Firestore e suíte de validação.

## Como usar o aplicativo

1. **Entrar:** na tela inicial de autenticação, toque em **Entrar com Google** para acessar sua biblioteca na nuvem.
2. **Gerar um pitch com IA:** toque em **Responder perguntas** (ou escolha um dos **Modelos para começar**), preencha os 4 passos e toque em **Gerar pitch agora**.
3. **Consultar, buscar e filtrar registros:** abra a aba **Dados** na barra inferior (ou toque em **Tabela & CRUD** na tela inicial) para pesquisar na barra de busca, filtrar por categoria ou favoritos, ordenar colunas e alternar entre tabela e cartões.
4. **Criar, editar e excluir (CRUD):**
   - Toque em **Novo registro** para cadastrar um pitch manualmente.
   - Toque no ícone de edição (**lápis**) na linha da tabela, no cartão ou no menu superior da tela de detalhes para alterar qualquer campo.
   - Toque no ícone de exclusão (**lixeira**) e confirme na janela de diálogo para remover um registro.
5. **Gravar no teleprompter ou compartilhar:** abra qualquer pitch para copiar o roteiro, compartilhar a mensagem pronta no WhatsApp ou tocar em **Gravar agora** para abrir o teleprompter.

## Build, testes e geração do AAB

- Rodar testes unitários e Robolectric:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- Gerar o pacote Android App Bundle (`.aab`):
  - No **AI Studio**, abra o menu de **Configurações** (ícone de engrenagem) e selecione a opção para gerar e baixar o **AAB** (ou enviar o código ao **GitHub**).
  - Para publicar o arquivo `.aab` no GitHub sem versionar binários no código-fonte, crie uma nova **Release** no seu repositório e anexe o `.aab` baixado.

## Uso no Termux (Terminal)

A interface gráfica nativa do app usa Android Jetpack Compose e exige um APK instalado no aparelho. Para usar o **PitchPerfeito** diretamente no terminal do Termux, o projeto inclui uma versão CLI em Python (`termux/pitch_cli.py`) sem dependências externas:

```bash
pkg update && pkg install python git -y
git clone https://github.com/vfagundeslopesmartins87-dotcom/PitchPerfeito.git
cd PitchPerfeito
python termux/pitch_cli.py
```

- **O que funciona no Termux CLI:** busca, filtros por categoria e favoritos, ordenação, tabela responsiva para tela de celular, visualização completa e CRUD completo (criar, editar e excluir com confirmação) salvos localmente em `termux/pitches_db.json`.
- **Geração com IA no terminal (opcional):** defina `export GEMINI_API_KEY="sua_chave"` antes de iniciar e use a opção `[10] Gerar com IA`.
- **Abrir o app Android pelo Termux (se o APK estiver instalado):**
  ```bash
  am start -n com.aistudio.pitchperfeito.mrxqvk/com.example.MainActivity
  ```
