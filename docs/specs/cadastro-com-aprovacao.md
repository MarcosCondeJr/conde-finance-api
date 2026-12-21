# Spec — Cadastro com aprovação

Status: **implementada** (21/12/2026), ainda sem commit.

## Objetivo

Reabrir o cadastro público, mas a conta nova só usa o sistema depois que um administrador aprovar.

## Decisões

- Situação da conta em um campo `status` com 4 estados (substitui `active`).
- Administrador marcado por uma coluna `admin` no banco.
- Aviso de cadastro novo: contador na tela de admin agora; e-mail na etapa B (depois).

## Modelo

**`users.status`**

| Status | Pode logar | Como chega |
|---|---|---|
| `PENDING` | não | cadastro público |
| `ACTIVE` | sim | admin aprova ou reativa |
| `REJECTED` | não | admin recusa um pendente |
| `BLOCKED` | não | admin bloqueia um ativo |

**`users.admin`**: boolean, padrão `false`. Admin ganha `ROLE_ADMIN` além de `ROLE_USER`.

## Migration V22

- Adiciona `status varchar(20) not null`, com check nos 4 valores.
- Converte: `active = true` → `ACTIVE`; `active = false` → `BLOCKED`. Remove `active`.
- Adiciona `admin boolean not null default false`.
- Índices únicos em `login` e em `lower(email)`. Antes, a migration falha com mensagem clara se houver repetidos.
- **Não** marca admin: o CPF não fica no repositório. O Marco roda uma vez em cada banco (dev e produção):
  `update users set admin = true where login = 'SEU_LOGIN';`

## Backend

### Cadastro: `POST /api/auth/register` (público)

- Corpo: `name`, `email`, `login` (11 dígitos), `password` (mínimo 8). Mesmas validações do cadastro antigo.
- Cria com `status = PENDING` e `admin = false`. O corpo não aceita `status` nem `admin`.
- Login ou e-mail já usado → 409 "Login ou e-mail já cadastrado" (sem dizer qual).
- Resposta 201 com mensagem "Cadastro enviado. Aguarde a aprovação." Não devolve token.

### Login

- O status só é checado **depois** da senha correta. Senha errada sempre dá "Login ou senha inválidos.", para ninguém descobrir o status de um CPF.
- Mensagens (403):
  - `PENDING` → "Cadastro aguardando aprovação."
  - `REJECTED` → "Cadastro não aprovado."
  - `BLOCKED` → "Usuário bloqueado."
- A resposta do login passa a trazer `status` e `admin` no usuário (no lugar de `active`).
- O filtro do token continua barrando quem não está `ACTIVE`: bloquear tem efeito na próxima requisição.

### Admin: `/api/admin/users` (só `ROLE_ADMIN`; outros recebem 403)

| Método | Rota | Ação |
|---|---|---|
| GET | `/api/admin/users?status=PENDING` | lista paginada, filtro opcional por status, mais recentes primeiro |
| GET | `/api/admin/users/pending-count` | número de pendentes (contador do menu) |
| PATCH | `/api/admin/users/{id}/approve` | `PENDING` ou `REJECTED` → `ACTIVE` |
| PATCH | `/api/admin/users/{id}/reject` | `PENDING` → `REJECTED` |
| PATCH | `/api/admin/users/{id}/block` | `ACTIVE` → `BLOCKED` |
| PATCH | `/api/admin/users/{id}/reactivate` | `BLOCKED` → `ACTIVE` |

- Transição fora da tabela → 400 com mensagem.
- Admin não pode bloquear a si mesmo (evita ficar trancado fora).
- Resposta: `id`, `name`, `email`, `login`, `status`, `admin`, `createdAt`. Nunca a senha.
- Para `createdAt`, a V22 também adiciona `created_at timestamp not null default now()`.

## Frontend

- **Cadastro** (`RegisterForm` já existe): depois de enviar, mostra "Cadastro enviado, aguarde a aprovação" e o link para o login.
- **Login**: mostra a mensagem da API para pendente, recusado ou bloqueado.
- **Tela "Usuários"** (rota `/users`, só para admin):
  - abas por status, com Pendentes primeiro;
  - botões Aprovar, Recusar, Bloquear e Reativar, conforme o status, com confirmação.
- **Menu**: item "Usuários" só para admin, com o contador de pendentes.
- Tipos: `UserResponse` troca `active` por `status` e `admin`.

## Etapa B: aviso por e-mail

- Dependência `spring-boot-starter-mail`; SMTP pelas variáveis `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` (opcional), `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` e `APP_FRONTEND_URL` (link do e-mail).
- A cada cadastro novo, e-mail para todos os admins: nome, e-mail, data e link para a tela "Usuários".
- Envio em segundo plano: se o e-mail falhar, o cadastro continua valendo e o erro vai para o log.
- Sem SMTP configurado, o envio é desligado sem erro.
- Para depois: avisar a pessoa por e-mail quando o cadastro for aprovado.

## Fora do escopo

- Recuperar senha, confirmar e-mail, CAPTCHA e limite de tentativas.
- Apagar usuário pela tela.

## Testes

- Cadastro cria `PENDING`; login e e-mail repetidos dão 409; `status`/`admin` no corpo são ignorados.
- Login: senha errada dá a mesma mensagem para qualquer status; cada status dá a mensagem certa.
- Token de usuário bloqueado deixa de funcionar.
- Rotas de admin: 403 para não admin; cada transição válida e inválida; admin não se bloqueia.
- Migration: `active` vira `status` corretamente.

## Ordem dos commits

1. Migration V22 + entidade + login com status.
2. Cadastro público.
3. Rotas de admin.
4. Frontend: cadastro e login.
5. Frontend: tela "Usuários" e menu.
6. Etapa B: e-mail.
