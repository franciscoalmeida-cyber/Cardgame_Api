# ⚔️ CardGame — API REST + Interface Web

Trabalho Prático 2: sistema Cliente-Servidor para gerenciar as **cartas** de um card game, agrupadas em **coleções**.

- **Backend:** Java 17+, Spring Boot 3.3 (Web, Data JPA, Validation), H2
- **Frontend:** HTML5, CSS3 e JavaScript puro (Fetch API)
- A interface conversa com o backend **exclusivamente via HTTP**.

```
cardgame-fullstack/
├── backend/    API Spring Boot (porta 8080)
└── frontend/   index.html, style.css, app.js
```

---

## 1. Como rodar

### Backend (API)
Pré-requisitos: JDK 17+ e Maven.

```bash
cd backend
mvn test                # testes automatizados (opcional)
mvn spring-boot:run     # sobe em http://localhost:8080
```

No IntelliJ: abra a pasta **`backend`** (a que contém o `pom.xml`) e rode `CardGameApplication`.

Ao iniciar, são criadas 3 coleções e 4 cartas de exemplo (desligue com `app.seed.enabled=false`).
Console do banco: <http://localhost:8081/h2-console> — JDBC URL `jdbc:h2:mem:cartasdb`, usuário `sa`, senha vazia.

### Frontend (Interface Gráfica)
Com o backend rodando, escolha uma opção:

https://franciscoalmeida-cyber.github.io/Cardgame_Api/

```bash
# Opção A: abrir o arquivo diretamente no navegador
frontend/index.html          (duplo clique)

# Opção B: servidor estático local (recomendado)
cd frontend
python -m http.server 5500   # depois acesse http://localhost:5500
```

No IntelliJ: clique com o botão direito em `frontend/index.html` > **Open in > Browser**.
No VS Code: extensão **Live Server**.

O indicador no topo da tela mostra se a API está online. Se o backend usar outra porta, altere `API_URL` no início de `frontend/app.js`.

> O backend libera **CORS** para `/api/**` (`WebConfig.java`), permitindo que o frontend em outra origem/porta o acesse.

---

## 2. Entidades e relacionamento

**1 Coleção possui N Cartas** (`Carta` → `@ManyToOne` → `Colecao`).

### `Colecao` (tabela `colecoes`)
| Campo       | Tipo   | Regras                                   |
|-------------|--------|------------------------------------------|
| `id`        | Long   | PK, auto-incremento                      |
| `nome`      | String | **Obrigatório**, 2–100, **único**        |
| `descricao` | String | Opcional, até 200 caracteres             |

### `Carta` (tabela `cartas`)
| Campo         | Tipo          | Regras                                                         |
|---------------|---------------|----------------------------------------------------------------|
| `id`          | Long          | PK, auto-incremento                                            |
| `nome`        | String        | **Obrigatório**, 2–100, **único**                              |
| `tipo`        | Enum          | **Obrigatório**: `CRIATURA`, `FEITICO`, `ARTEFATO`             |
| `raridade`    | Enum          | **Obrigatório**: `COMUM`, `INCOMUM`, `RARA`, `EPICA`, `LENDARIA` |
| `custoMana`   | Integer       | **Obrigatório**, 0 a 10                                        |
| `ataque`      | Integer       | Opcional, 0 a 99                                               |
| `defesa`      | Integer       | Opcional, 0 a 99                                               |
| `descricao`   | String        | Opcional, até 300 caracteres                                   |
| `colecaoId`*  | Long          | **Obrigatório** (FK `colecao_id` → `colecoes.id`)              |
| `dataCriacao` | LocalDateTime | Gerado automaticamente                                         |

\* `colecaoId` é enviado na requisição; na **resposta**, a coleção vem aninhada em `colecao: { id, nome, descricao }`.

---

## 3. Rotas

### Cartas — CRUD completo
| Verbo    | Rota               | Descrição                                      | Sucesso | Erros               |
|----------|--------------------|------------------------------------------------|---------|---------------------|
| `GET`    | `/api/cartas`      | Lista (filtros `?nome=` e `?raridade=`)        | 200     | 400                 |
| `GET`    | `/api/cartas/{id}` | Busca por ID                                   | 200     | 400, 404            |
| `POST`   | `/api/cartas`      | Cria                                           | 201     | 400, 404, 409       |
| `PUT`    | `/api/cartas/{id}` | Atualiza completamente                         | 200     | 400, 404, 409       |
| `PATCH`  | `/api/cartas/{id}` | Atualiza parcialmente (bônus)                  | 200     | 400, 404, 409       |
| `DELETE` | `/api/cartas/{id}` | Remove                                         | 204     | 404                 |

### Coleções
| Verbo    | Rota                  | Descrição                                          | Sucesso | Erros         |
|----------|-----------------------|----------------------------------------------------|---------|---------------|
| `GET`    | `/api/colecoes`       | Lista (ordenada por nome)                          | 200     | —             |
| `GET`    | `/api/colecoes/{id}`  | Busca por ID                                       | 200     | 404           |
| `POST`   | `/api/colecoes`       | Cria                                               | 201     | 400, 409      |
| `DELETE` | `/api/colecoes/{id}`  | Remove (**bloqueado se houver cartas vinculadas**) | 204     | 404, **409**  |

Códigos de erro: **400** validação/JSON inválido · **404** recurso (ou coleção informada em `colecaoId`) não encontrado · **409** nome duplicado ou coleção com cartas.

---

## 4. Exemplos de JSON

### POST `/api/cartas` → 201
```json
{
  "nome": "Cavaleiro Sombrio",
  "tipo": "CRIATURA",
  "raridade": "EPICA",
  "custoMana": 5,
  "ataque": 6,
  "defesa": 4,
  "descricao": "Ataca duas vezes se houver outra criatura aliada.",
  "colecaoId": 2
}
```
Resposta:
```json
{
  "id": 5,
  "nome": "Cavaleiro Sombrio",
  "tipo": "CRIATURA",
  "raridade": "EPICA",
  "custoMana": 5,
  "ataque": 6,
  "defesa": 4,
  "descricao": "Ataca duas vezes se houver outra criatura aliada.",
  "colecao": {
    "id": 2,
    "nome": "Bosque Sombrio",
    "descricao": "Goblins, feitiços e artefatos esquecidos."
  },
  "dataCriacao": "2026-12-01T10:05:00.456"
}
```

### PATCH `/api/cartas/1` → 200 (troca de coleção)
```json
{ "colecaoId": 2 }
```

### POST `/api/colecoes` → 201
```json
{ "nome": "Mares Profundos", "descricao": "Criaturas abissais." }
```

### Erro 400 — validação
```json
{
  "timestamp": "2026-12-01T10:10:00.000",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Erro de validação dos dados enviados",
  "caminho": "/api/cartas",
  "campos": {
    "nome": "O nome é obrigatório",
    "custoMana": "O custo de mana máximo é 10",
    "colecaoId": "A coleção é obrigatória"
  }
}
```

### Erro 409 — excluir coleção com cartas
```json
{
  "timestamp": "2026-12-01T10:12:00.000",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Não é possível excluir a coleção 'Chamas Ancestrais': existem cartas vinculadas a ela",
  "caminho": "/api/colecoes/1"
}
```

Mais requisições prontas em `backend/requests.http` (IntelliJ / VS Code REST Client).

---

## 5. Interface gráfica

- **Aba Cartas:** formulário de cadastro/edição com `<select>` de **Coleção** (carregado de `GET /api/colecoes`), tabela com a coluna *Coleção* vinda do JOIN, filtros por nome e raridade e botões **Editar** / **Excluir**.
- **Aba Coleções:** cadastro e exclusão de coleções. Ao tentar excluir uma coleção com cartas, a API retorna 409 e a tela exibe a mensagem.
- **Erros tratados:** `400` marca os campos inválidos em vermelho com a mensagem da API; `409`/`404` aparecem como alertas (toasts); API fora do ar mostra aviso amigável sem travar a tela.
- Os campos obrigatórios têm `*` e são validados no backend (o formulário usa `novalidate` para exibir as mensagens da API).

## 6. Arquitetura (MVC / camadas)

```
backend/src/main/java/com/cardgame
├── controller/   CartaController, ColecaoController
├── service/      CartaService, ColecaoService   (regras de negócio)
├── repository/   CartaRepository, ColecaoRepository (JpaRepository)
├── model/        Carta, Colecao, TipoCarta, Raridade
├── dto/          Requests e Responses
├── exception/    GlobalExceptionHandler + exceções de domínio
└── config/       WebConfig (CORS), DataLoader (dados iniciais)
```
