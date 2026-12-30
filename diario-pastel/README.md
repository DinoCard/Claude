# Meu Diário 📔

Diário digital para Android, com visual pastel e animado: fundo em degradê que "respira", bolhas/estrelas/corações flutuando e uma paisagem com sol pulsando e nuvens à deriva no topo da tela inicial.
Feito em **Kotlin + Jetpack Compose**, dados salvos **no próprio aparelho** (Room/SQLite) — nada vai para a internet.

## Como rodar
1. Abra a pasta `diario-pastel` no **Android Studio** (Koala ou mais novo) e aguarde o *Gradle Sync*.
2. Escolha um emulador ou um celular com depuração USB e clique em ▶ **Run**.
   Para gerar o APK: *Build ▸ Build Bundle(s) / APK(s) ▸ Build APK(s)*.

Requisitos: Android 8.0 (API 26) ou superior, JDK 17.

## O que o app faz

**Tela principal**
- Lupa 🔍 no topo para buscar. Barra flutuante embaixo: estatísticas · **+ novo registro** · favoritos.
- Resumo: dias seguidos escrevendo, total de registros e humor mais comum.
- Registros agrupados por mês, em cartões na cor do tema de página usado naquele dia.
- Filtro por tag, favoritar ❤ e excluir deslizando o cartão para a esquerda (com confirmação).

**Página do dia**
- Data grande e título à esquerda; no canto superior direito o botão **Salvar** e, logo abaixo, o seletor de **humor com 10 rostinhos** desenhados no app.
- Toque na data para mudar o dia do registro.
- Barra de ferramentas na parte inferior:
  - **Tema** – 15 páginas em 4 categorias: *Simples* (papel, pautado, quadriculado, pontilhado), *Cartas* (aérea, de amor, pergaminho), *Memos* (amarelo, espiral, com fita washi) e *Decorativos* (jardim, céu de algodão, noite estrelada, kraft, aquarela).
  - **Imagem** – escolhe uma foto da galeria; arraste, amplie e gire com dois dedos.
  - **Adesivos** – 12 adesivos desenhados em código (coração, estrela, flor, nuvem, sol, lua, borboleta, gatinho, cogumelo, arco-íris, cupcake, fita washi) + 24 emojis. Arraste, amplie, gire; toque para selecionar e use o ✕ para remover.
  - **Fonte** – cor, tamanho, estilo (padrão, serifada, cursiva, máquina, limpa), negrito, itálico e posição do texto (esquerda/centro/direita e mais acima/ao centro/mais abaixo).
  - **Tag** – cria um chip de borda tracejada `# |`: digite o nome e confirme (Ok, espaço ou vírgula). As tags viram chips `# nome` com ✕ para remover e servem de filtro na tela inicial e na busca.
- Ao sair com alterações não salvas, o app pergunta se você quer salvar ou descartar.

**Busca**: por texto, título ou `#tag` (ignora acentos e maiúsculas), com filtro por humor e por favoritos.

**Estatísticas**: sequência atual e maior sequência, total de palavras, gráfico de humores e tags mais usadas.

## Estrutura
```
app/src/main/java/com/diario/pastel/
├─ MainActivity.kt, DiaryViewModel.kt
├─ data/   DiaryEntry, EntryDao, AppDatabase, PageItem (adesivos/imagens), Moods
└─ ui/     HomeScreen, EditorScreen, SearchScreen, StatsScreen, EntryCard,
           PageThemes (temas de página), Stickers (adesivos), PageItemsLayer,
           AnimatedBackground, Theme, EditorState, Util
```
Para criar novos **temas de página**, adicione um `PageTheme` em `PageThemes.all` e um `case` em `drawPage`.
Para novos **adesivos**, adicione um `Sticker(...)` em `Stickers.all`.

## Ideias para a próxima versão
Bloqueio por PIN/biometria, lembrete diário, backup/exportar em PDF, fontes manuscritas próprias (arquivos `.ttf` em `res/font`), formatação por trecho do texto.
