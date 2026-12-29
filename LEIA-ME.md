# Magnus Launcher

Versão não oficial modificada do [Zalith Launcher 2](https://github.com/ZalithLauncher/ZalithLauncher2), licença GPL-3.0.
Base: commit 38c3e644389bd7f6659ec62c0234910e9d63f768. Mudanças: pasta `magnus/`.

## Compilar no GitHub
1. Crie um repositório **público** (ex.: `magnus-launcher`).
2. Extraia o zip. Em *Add file > Upload files*, arraste a pasta `magnus`, o `eventos.json` e o `LEIA-ME.md`. Confirme em *Commit changes*.
3. *Add file > Create new file*, no nome escreva `.github/workflows/build.yml`, cole o conteúdo do arquivo `build.yml` e confirme.
4. Aba *Actions* > *Compilar Magnus* (se não começar sozinho, *Run workflow*).
5. Com o ícone verde, abra a execução e baixe **MagnusLauncher-apk** em *Artifacts*.
6. Extraia, passe o `.apk` para o celular e instale (libere "fontes desconhecidas").

Se der erro (ícone vermelho), abra o passo vermelho, copie o final do log e mande no chat.

## Marcar eventos
Edite `eventos.json` no GitHub (ícone de lápis). O primeiro da lista aparece na tela inicial.

    [
      { "nome": "PvP de sábado", "data": "10/01 às 20h", "descricao": "Arena no spawn" },
      { "nome": "Caça ao tesouro", "data": "17/01 às 19h", "descricao": "Prêmio surpresa" }
    ]

## Botões extras nos controles
Controles > escolha um layout > editar > adicionar botão > editar o botão > eventos de tecla > nova tecla.
Abre um teclado completo (letras, F1 a F12, numérico).

## Login Microsoft (opcional)
Precisa de um Client ID da Azure aprovado pela Mojang, salvo em *Settings > Secrets > Actions* como `OAUTH_CLIENT_ID`.
