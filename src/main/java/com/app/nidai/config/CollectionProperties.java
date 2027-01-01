package com.app.nidai.config;

import java.nio.file.Path;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Choix du recueil.
 *
 * @param files  fichier JSON de chaque édition, par nom d'édition (format décrit dans library--referentiel)
 * @param sample utiliser le recueil fictif, pour la démo et les tests
 */
@ConfigurationProperties("app.collection")
public record CollectionProperties(Map<String, Path> files, boolean sample) {

    public CollectionProperties {
        files = files == null ? Map.of() : Map.copyOf(files);
    }
}
