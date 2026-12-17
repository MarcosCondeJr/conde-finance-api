# Regras de trabalho (obrigatórias)

## Autorização e decisões

- **Peça autorização antes de qualquer alteração.** Explique o que pretende fazer e espere o "ok" antes de criar,
  editar ou apagar arquivos, rodar comandos que mudem o estado do projeto, fazer commit, push ou deploy.
  Ler arquivos e compilar para investigar não precisa de autorização.
- **Mudanças grandes exigem spec aprovada.** Se a implementação for grande (várias classes ou camadas, nova
  funcionalidade, mudança de schema, refatoração ampla, atualização de dependências), apresente antes uma spec
  com: objetivo, o que muda (arquivos/endpoints/migrations), decisões e alternativas, riscos e como será testado.
  Só implemente depois que a spec for aprovada.
- **Apresente as decisões, sempre com uma recomendação.** Quando a implementação tiver pontos com mais de um
  caminho possível, liste as opções com seus prós e contras e indique qual é a recomendada e por quê. Não escolha
  sozinho: espere a decisão do dono antes de seguir.

## Git

- **Nunca faça commit sem permissão explícita.** Ao terminar uma tarefa, deixe as alterações sem commit e
  pergunte se o dono deseja commitar. O mesmo vale para push e merge.
- **Fluxo de branches:** todo desenvolvimento acontece na `develop` (ou em branches criadas a partir dela).
  A `main` só recebe merge da `develop` quando o dono aprovar.
- **Mensagens de commit:** Conventional Commits em português, ex.: `feat: criando endpoint de relatório`,
  `fix: correção no cálculo do saldo`, `refactor: removendo imports desnecessários`, `docs: ...`.

## Deploy

- Todo **push na `main`** dispara `.github/workflows/deploy.yml`: build da imagem → GHCR → SSH no servidor →
  `docker run` com `--env-file /home/ubuntu/apps/condefinance-api.env`. Pushes na `develop` não disparam deploy,
  nem pushes que só alteram arquivos ignorados pelo `paths-ignore` (`*.md`, `.editorconfig`, `.gitattributes`,
  `.gitignore`, `.env.example`).
- Hoje não há servidor, então o passo de SSH falha. Quando houver, merge na `main` = publicar em produção.
- Segredos de produção ficam no servidor e nos *secrets* do GitHub, nunca no repositório.

## Cuidados

- Não leia nem exiba o conteúdo do `.env` (contém credenciais); use `.env.example` como referência.
- Arquivos `hs_err_pid*.log` / `replay_pid*.log` são dumps de crash da JVM (falta de memória), não código.
