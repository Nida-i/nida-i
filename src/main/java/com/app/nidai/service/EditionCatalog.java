package com.app.nidai.service;

import java.util.Map;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

import com.app.nidai.referentiel.PoemCollection;

/**
 * Les éditions du recueil, par nom. Chaque élève en suit une : un même numéro de vers
 * peut désigner un autre vers dans une autre édition.
 */
public class EditionCatalog {

    private final SortedMap<String, PoemCollection> editions;

    public EditionCatalog(Map<String, PoemCollection> editions) {
        if (editions.isEmpty()) {
            throw new IllegalArgumentException("Au moins une édition du recueil est nécessaire");
        }
        this.editions = new TreeMap<>(editions);
    }

    /** Une édition inconnue signale une configuration qui ne correspond pas à la base. */
    public PoemCollection get(String edition) {
        PoemCollection collection = editions.get(edition);
        if (collection == null) {
            throw new IllegalStateException("Édition absente de la configuration : " + edition);
        }
        return collection;
    }

    /** Noms des éditions, par ordre alphabétique. */
    public SortedSet<String> names() {
        return new TreeSet<>(editions.keySet());
    }
}
