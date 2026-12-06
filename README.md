# SysRestaurant

Sistema de gestão de restaurante desenvolvido na UDESC. Cobre o ciclo completo do atendimento: o cliente chega e ocupa uma mesa, faz e altera pedidos, os pedidos são entregues, o cliente paga e a mesa é liberada quando todos os clientes dela tiverem pago.

Monorepo com duas aplicações independentes:

| Pasta | Descrição | Stack |
|---|---|---|
| [`backend/`](backend) | API REST (mesas, clientes, funcionários, pratos, ingredientes, pedidos e itens de pedido) | Java 25, Spring Boot 4, Spring Data MongoDB, MongoDB, Gradle |
| [`frontend/`](frontend) | SPA "Comanda": CRUD de cada entidade e telas do fluxo de atendimento | React 19, TypeScript, Vite, React Router |

## Pré-requisitos

- **JDK 25** (o Gradle usa toolchain Java 25; o wrapper `./gradlew` já vem no repositório, não precisa instalar o Gradle)
- **MongoDB** (replica set) em execução na porta `27017`
- **Node.js** e **npm** (versão compatível com Vite 8, ou seja, Node 20.19+ ou 22.12+)

## Como executar

### 1. Banco de dados

O backend usa **MongoDB**. Ele precisa rodar como *replica set* (mesmo com um só nó), porque o sistema usa transações (abrir mesa, pagar, alterar itens e estoque). A configuração padrão espera:

| Banco | URI | Replica set |
|---|---|---|
| `sysrestaurant` | `mongodb://localhost:27017/sysrestaurant?replicaSet=rs0` | `rs0` |

Exemplo com Docker (o `rs.initiate` só precisa ser feito na primeira vez):

```bash
docker run -d --name sysrestaurant-mongo -p 27017:27017 mongo:8 --replSet rs0 --bind_ip_all
docker exec sysrestaurant-mongo mongosh --eval 'rs.initiate({_id:"rs0",members:[{_id:0,host:"localhost:27017"}]})'
```

O `host` do `rs.initiate` deve ser `localhost:27017` para o backend, que roda fora do container, conseguir se conectar.

O script [`banco/criar-banco.js`](banco/criar-banco.js) cria o banco do zero: inicia o replica set (se ainda não estiver iniciado), cria as coleções com validação de esquema, os índices e os contadores. Para executá-lo:

```bash
docker exec -i sysrestaurant-mongo mongosh --quiet < banco/criar-banco.js
```

Ele é opcional: sem ele, o backend cria as coleções e os índices sozinho na primeira execução.

Para usar outra instância, altere `spring.mongodb.uri` em `backend/src/main/resources/application.properties`.

As coleções e os índices são criados automaticamente, e na primeira execução o `DataSeeder` popula o banco com dados de teste (somente se a coleção `mesa` estiver vazia). Os dados de teste são gerados com a mesma semente de antes, então os IDs e os relatórios do período passado saem idênticos aos da versão em PostgreSQL. Para apagar o banco ou gerar mais dados de teste depois, use a engrenagem no canto inferior esquerdo do frontend (ou `POST /api/admin/limpar-dados` e `POST /api/admin/dados-teste`); essas rotas dependem de `app.dev-tools.enabled=true` e são destrutivas, então desabilite-as fora do desenvolvimento.

Modelo de dados: `mesa`, `funcionario`, `ingrediente`, `clientes`, `pratos` (com a composição embutida), `pedidos` (com os itens embutidos) e `contadores` (gera os IDs numéricos). A API continua devolvendo os mesmos JSONs aninhados de antes, então o frontend não mudou. O MongoDB não tem chaves estrangeiras; por isso a exclusão de mesa, cliente, funcionário, prato e ingrediente é validada pelos serviços e responde `409` quando o registro ainda é usado.

Os dados do `backup.sql` (PostgreSQL) não são importados: ele fica no repositório só como histórico.

### 2. Backend

```bash
cd backend
./gradlew bootRun
```

A API sobe em `http://localhost:8080`. A documentação interativa (Swagger UI, via springdoc) fica em `http://localhost:8080/swagger-ui.html`.

### 3. Frontend

Em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

O Vite exibe no terminal o endereço da aplicação (por padrão `http://localhost:5173`).

Se o backend rodar em outra URL ou porta, ajuste `VITE_API_URL` no `.env`.

## Comandos úteis

**Backend** (dentro de `backend/`)

```bash
./gradlew test      # executa os testes
./gradlew build     # compila e empacota o .jar
```

**Frontend** (dentro de `frontend/`)

```bash
npm run build       # verificação de tipos + build de produção (gera dist/)
npm run preview     # serve o build de produção localmente
npm run lint        # ESLint
```
