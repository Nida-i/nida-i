package com.app.nidai.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Choix du recueil.
 *
 * @param file   fichier JSON du recueil (format décrit dans library--referentiel)
 * @param sample utiliser le recueil fictif, pour la démo et les tests
 */
@ConfigurationProperties("app.collection")
public record CollectionProperties(Path file, boolean sample) {
}
