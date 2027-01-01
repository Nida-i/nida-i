package com.app.nidai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.app.nidai.referentiel.CollectionReader;
import com.app.nidai.referentiel.PoemCollection;
import com.app.nidai.referentiel.SampleCollection;

/**
 * Charge le recueil en mémoire. L'application refuse de démarrer si le choix est absent ou ambigu,
 * ou si le fichier est invalide : elle ne se rabat jamais d'elle-même sur le recueil fictif.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CollectionProperties.class)
public class CollectionConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(CollectionConfiguration.class);

    @Bean
    PoemCollection poemCollection(CollectionProperties properties) {
        // Une propriété vide donne un chemin vide
        boolean hasFile = properties.file() != null && !properties.file().toString().isEmpty();
        if (hasFile == properties.sample()) {
            throw new IllegalStateException(
                    "Recueil à préciser : soit app.collection.file (fichier JSON), soit app.collection.sample=true (recueil fictif)");
        }
        PoemCollection collection = hasFile ? CollectionReader.read(properties.file()) : SampleCollection.create();
        LOGGER.info("Recueil chargé : version {}, {} chapitres, {} vers",
                collection.version(), collection.chapters().size(), collection.learningOrder().size());
        return collection;
    }

    /**
     * Fait dépendre Flyway du recueil : si celui-ci est refusé, la base n'est pas encore migrée
     * et la version précédente de l'application peut toujours redémarrer.
     */
    @Bean
    FlywayConfigurationCustomizer loadCollectionBeforeMigrations(PoemCollection collection) {
        return configuration -> LOGGER.debug("Recueil {} prêt, migrations autorisées", collection.version());
    }
}
