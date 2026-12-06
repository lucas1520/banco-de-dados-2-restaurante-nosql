const NOME_BANCO = typeof BANCO !== "undefined" ? BANCO : "sysrestaurant";
const conexao = db.getMongo();
const banco = conexao.getDB(NOME_BANCO);

const tipoId = { bsonType: "long" };
const tipoInteiro = { bsonType: ["int", "long"] };
const tipoDecimal = { bsonType: "decimal" };

const colecoes = {
  mesa: {
    required: ["disponivel", "cadeiras"],
    properties: {
      _id: tipoId,
      versao: tipoInteiro,
      disponivel: { bsonType: "bool" },
      cadeiras: tipoInteiro
    }
  },
  funcionario: {
    required: ["nome", "cargo", "cpf", "ativo"],
    properties: {
      _id: tipoId,
      nome: { bsonType: "string" },
      cargo: { bsonType: "string" },
      cpf: { bsonType: "string" },
      ativo: { bsonType: "bool" }
    }
  },
  ingrediente: {
    required: ["nome", "preco", "estoque"],
    properties: {
      _id: tipoId,
      nome: { bsonType: "string" },
      preco: tipoDecimal,
      estoque: tipoInteiro
    }
  },
  pratos: {
    required: ["nome", "valor", "ativo", "composicao"],
    properties: {
      _id: tipoId,
      nome: { bsonType: "string" },
      valor: tipoDecimal,
      tempoPrep: tipoInteiro,
      ativo: { bsonType: "bool" },
      composicao: {
        bsonType: "array",
        items: {
          bsonType: "object",
          required: ["idIngrediente", "quantidade"],
          properties: {
            idIngrediente: tipoId,
            quantidade: tipoDecimal
          }
        }
      }
    }
  },
  clientes: {
    required: ["nome", "pago", "dataChegada"],
    properties: {
      _id: tipoId,
      nome: { bsonType: "string" },
      pago: { bsonType: "bool" },
      dataChegada: { bsonType: "date" },
      idMesa: tipoId
    }
  },
  pedidos: {
    required: ["entregue", "idCliente", "matricula", "itens"],
    properties: {
      _id: tipoId,
      entregue: { bsonType: "bool" },
      idCliente: tipoId,
      matricula: tipoId,
      itens: {
        bsonType: "array",
        items: {
          bsonType: "object",
          required: ["idPrato", "quantidade", "precoUnitario"],
          properties: {
            idPrato: tipoId,
            quantidade: tipoInteiro,
            precoUnitario: tipoDecimal
          }
        }
      }
    }
  },
  contadores: {
    required: ["seq"],
    properties: {
      _id: { bsonType: "string" },
      seq: tipoId
    }
  }
};

const indices = {
  clientes: [{ idMesa: 1 }, { dataChegada: 1 }],
  pedidos: [{ idCliente: 1 }, { matricula: 1 }, { "itens.idPrato": 1 }],
  pratos: [{ "composicao.idIngrediente": 1 }]
};

function iniciarReplicaSet() {
  try {
    rs.status();
    print("replica set ja iniciado");
  } catch (e) {
    rs.initiate({ _id: "rs0", members: [{ _id: 0, host: "localhost:27017" }] });
    print("replica set iniciado");
  }
}

function criarColecoes() {
  const existentes = banco.getCollectionNames();
  Object.entries(colecoes).forEach(([nome, esquema]) => {
    const validador = { $jsonSchema: { bsonType: "object", ...esquema } };
    if (existentes.includes(nome)) {
      banco.runCommand({ collMod: nome, validator: validador, validationLevel: "strict", validationAction: "error" });
      print("colecao atualizada: " + nome);
    } else {
      banco.createCollection(nome, { validator: validador, validationLevel: "strict", validationAction: "error" });
      print("colecao criada: " + nome);
    }
  });
}

function criarIndices() {
  Object.entries(indices).forEach(([nome, chaves]) => {
    chaves.forEach(chave => banco.getCollection(nome).createIndex(chave, { name: Object.keys(chave)[0] }));
    print("indices criados: " + nome);
  });
}

function iniciarContadores() {
  ["mesa", "funcionario", "ingrediente", "pratos", "clientes", "pedidos"].forEach(nome => {
    banco.contadores.updateOne({ _id: nome }, { $setOnInsert: { seq: NumberLong("0") } }, { upsert: true });
  });
  print("contadores iniciados");
}

iniciarReplicaSet();
criarColecoes();
criarIndices();
iniciarContadores();
print("banco " + NOME_BANCO + " pronto");
