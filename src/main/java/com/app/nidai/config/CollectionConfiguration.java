package com.app.nidai.config;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.app.nidai.referentiel.CollectionReader;
import com.app.nidai.referentiel.PoemCollection;
import com.app.nidai.referentiel.SampleCollection;
import com.app.nidai.service.EditionCatalog;

/**
 * Charge le recueil en mémoire. L'application refuse de démarrer si le choix est absent ou ambigu,
 * ou si le fichier est invalide : elle ne se rabat jamais d'elle-même sur le recueil fictif.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CollectionProperties.class)
public class CollectionConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(CollectionConfiguration.class);

    /** Nom de l'édition quand le recueil fictif est utilisé. */
    static final String SAMPLE_EDITION = "sample";

    @Bean
    EditionCatalog editionCatalog(CollectionProperties properties) {
        boolean hasFiles = !properties.files().isEmpty();
        if (hasFiles == properties.sample()) {
            throw new IllegalStateException("Recueil à préciser : soit app.collection.files.<édition> (fichiers JSON),"
                    + " soit app.collection.sample=true (recueil fictif)");
        }
        if (properties.sample()) {
            return new EditionCatalog(Map.of(SAMPLE_EDITION, load(SAMPLE_EDITION, SampleCollection.create())));
        }
        Map<String, PoemCollection> editions = new HashMap<>();
        properties.files().forEach((edition, file) ->
                editions.put(edition, load(edition, CollectionReader.read(file))));
        return new EditionCatalog(editions);
    }

    private static PoemCollection load(String edition, PoemCollection collection) {
        LOGGER.info("Recueil chargé : édition {}, version {}, {} chapitres, {} vers", edition,
                collection.version(), collection.chapters().size(), collection.learningOrder().size());
        return collection;
    }

    /**
     * Fait dépendre Flyway du recueil : si celui-ci est refusé, la base n'est pas encore migrée
     * et la version précédente de l'application peut toujours redémarrer.
     */
    @Bean
    FlywayConfigurationCustomizer loadCollectionBeforeMigrations(EditionCatalog catalog) {
        return configuration -> LOGGER.debug("Éditions {} prêtes, migrations autorisées", catalog.names());
    }
}
