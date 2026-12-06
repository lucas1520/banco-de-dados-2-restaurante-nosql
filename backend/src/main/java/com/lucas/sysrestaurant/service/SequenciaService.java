package com.lucas.sysrestaurant.service;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.stereotype.Service;

@Service
public class SequenciaService {

    public static final String COLECAO = "contadores";

    private final MongoDatabaseFactory factory;

    public SequenciaService(MongoDatabaseFactory factory) {
        this.factory = factory;
    }

    public long proximo(String nome) {
        Document contador = factory.getMongoDatabase().getCollection(COLECAO).findOneAndUpdate(
                Filters.eq("_id", nome),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        return ((Number) contador.get("seq")).longValue();
    }

    public void reiniciar() {
        factory.getMongoDatabase().getCollection(COLECAO).deleteMany(new Document());
    }
}
