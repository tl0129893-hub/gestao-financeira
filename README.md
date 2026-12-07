# Gestão Financeira

Sistema web para controlar contas, categorias, receitas, despesas e transferências. Cada usuário vê somente os próprios dados.

| Pasta | Tecnologias |
| --- | --- |
| `backend` | Java 21, Quarkus 3.40, Hibernate ORM com Panache, H2 em memória |
| `frontend` | Angular 22, Angular Material |

## Como rodar

**Requisitos:** Java 21 e Node.js 22.22+, 24.15+ ou 26+. O Maven não precisa ser instalado: o projeto inclui o Maven Wrapper (`mvnw`).

Use dois terminais, ambos abertos na raiz do projeto. Os comandos são para o PowerShell; no Linux ou macOS, troque `.\mvnw.cmd` por `./mvnw` e `npm.cmd` por `npm`.

### 1. Backend

```powershell
cd backend
.\mvnw.cmd quarkus:dev
```

A API fica em `http://localhost:8080/api`. Na primeira vez, o Maven baixa as dependências, o que pode levar alguns minutos.

### 2. Frontend

```powershell
cd frontend
npm.cmd install
npm.cmd start
```

Abra `http://localhost:4200`. O `install` só é necessário na primeira vez.

### Testes e build

| | Testes | Build |
| --- | --- | --- |
| Backend | `.\mvnw.cmd test` | `.\mvnw.cmd package` |
| Frontend | `npm.cmd test -- --watch=false` | `npm.cmd run build` |

## Acesso padrão

| E-mail | Senha | Perfil |
| --- | --- | --- |
| `admin@gestao.local` | `admin123` | Administrador |

Esse usuário é criado ao iniciar o backend em desenvolvimento e não existe em produção.

### Dados de exemplo

Em desenvolvimento, o administrador já começa com 3 contas, 7 categorias, 25 lançamentos e 3 transferências, distribuídos entre o mês atual e os dois anteriores. Para começar com o sistema vazio:

```powershell
.\mvnw.cmd quarkus:dev "-Dapp.dados-exemplo=false"
```

> **Atenção:** o banco fica em memória. Ao reiniciar o backend, o que foi cadastrado é apagado, e o administrador e os dados de exemplo são recriados.

## Funcionalidades

- **Início:** receitas, despesas e resultado do mês, saldo geral e saldo de cada conta.
- **Lançamentos:** criar, editar e excluir, com filtros por mês, categoria e conta.
- **Transferências:** movimentação entre duas contas do usuário, com lista por mês e exclusão.
- **Contas e Categorias:** cadastro completo, com o saldo atual de cada conta.
- **Usuários:** só o administrador cadastra pessoas e redefine senhas. A senha inicial é provisória, e a tela exige a troca no primeiro acesso.

### Como os saldos são calculados

- **Saldo da conta** = saldo inicial + receitas − despesas + transferências recebidas − transferências enviadas, considerando os movimentos **até hoje**.
- **Saldo geral** = soma dos saldos de todas as contas do usuário.
- **Totais do mês** = todos os lançamentos do mês escolhido, inclusive os com data futura.

Por isso, um lançamento com data futura aparece nos totais do mês, mas só altera o saldo quando a data chega. Os valores são calculados no backend com `BigDecimal`, sem erros de arredondamento.

### Como a transferência se mantém consistente

Cada transferência é **um único registro**, com origem, destino, valor e data. Os saldos não ficam gravados: são calculados a partir dos movimentos. Por isso, não existe a situação em que o dinheiro sai de uma conta e não entra na outra. O método também usa `@Transactional`: se algo falhar, nada é gravado.

Uma transferência não é receita nem despesa, então não altera o saldo geral nem os totais do mês.

## Autenticação: JWT em cookie HttpOnly

### O fluxo

1. O usuário envia e-mail e senha para `POST /api/auth/login`.
2. O backend compara a senha com o hash **bcrypt** guardado no banco.
3. Se estiver correta, gera um **JWT** assinado com chave privada (RS256). Ele contém o id, o e-mail e o perfil do usuário, e vale por 1 hora.
4. O token volta em um **cookie**, não no corpo da resposta:

   ```http
   Set-Cookie: access_token=<jwt>; Path=/api; Max-Age=3600; HttpOnly; SameSite=Strict
   ```

5. O navegador envia o cookie automaticamente em cada chamada à API. O Quarkus verifica a assinatura, o emissor e a validade antes de executar o endpoint.
6. O id do usuário é lido do token, e as consultas financeiras são filtradas por ele. É isso que isola os dados de cada pessoa.
7. `POST /api/auth/logout` apaga o cookie.

### Por que não usar o `localStorage`?

Tudo o que está no `localStorage` pode ser lido por qualquer JavaScript da página. Se um script malicioso for injetado (XSS), ele consegue copiar o token e usá-lo em outro lugar. Com `HttpOnly`, o JavaScript não tem acesso ao cookie, nem mesmo o do próprio Angular.

| Proteção | Para que serve |
| --- | --- |
| `HttpOnly` | Impede que o JavaScript leia o token |
| `SameSite=Strict` | O navegador não envia o cookie em requisições vindas de outros sites (CSRF) |
| `Secure` | Envia o cookie só por HTTPS. Ativo em produção; em desenvolvimento usamos HTTP |
| CORS restrito | Só `http://localhost:4200` pode chamar a API com credenciais pelo navegador |

### Como o Angular sabe quem está logado?

Como não consegue ler o token, ele pergunta à API: ao abrir a página, chama `GET /api/auth/me`, que devolve os dados do usuário ou `401`. Um interceptor adiciona `withCredentials: true` às chamadas, para que o navegador envie o cookie.

### Onde está no código

| Arquivo | Papel |
| --- | --- |
| `backend/src/main/java/br/com/gestaofinanceira/auth/AuthResource.java` | Login, logout, criação do token e do cookie |
| `backend/src/main/java/br/com/gestaofinanceira/auth/UsuarioAtual.java` | Lê o id do usuário no token |
| `backend/src/main/resources/application.properties` | Leitura do JWT pelo cookie, CORS e validade |
| `frontend/src/app/core/credentials.interceptor.ts` | Envio do cookie nas chamadas |
| `frontend/src/app/core/auth.service.ts` | Login, logout e restauração da sessão |

## Limites desta versão

Ficaram para depois do MVP: banco de dados permanente, limite de tentativas de login, encerramento imediato de sessões (um token copiado vale até expirar) e desativação de usuários.

Em produção, o backend exige as variáveis `CORS_ORIGINS`, `JWT_PUBLIC_KEY_LOCATION` e `JWT_PRIVATE_KEY_LOCATION`.
