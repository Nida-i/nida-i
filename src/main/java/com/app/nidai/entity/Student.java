package com.app.nidai.entity;

import java.util.Optional;

import com.app.nidai.referentiel.VerseReference;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity 
@Table(name = "student")
@Getter @Setter @NoArgsConstructor 
public class Student {

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "short_id", nullable = false, unique = true, length = 10)
    private String shortId;

    @Column(name = "current_palier", nullable = false)
    private Integer currentPalier = 0;

    @ManyToOne
    @JoinColumn(name = "group_id")
    private StudentGroup group;

    // Édition du recueil suivie par l'élève (voir EditionCatalog)
    @Column(name = "edition", nullable = false, length = 30)
    private String edition;

    // Référence du dernier vers validé dans cette édition (library--referentiel) : les deux champs vont ensemble
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE)
    @Column(name = "last_validated_poem")
    private Integer lastValidatedPoem;

    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE)
    @Column(name = "last_validated_verse")
    private Integer lastValidatedVerse;

    /** Vide si l'élève n'a encore rien validé. */
    public Optional<VerseReference> getLastValidated() {
        return lastValidatedPoem == null
                ? Optional.empty()
                : Optional.of(new VerseReference(lastValidatedPoem, lastValidatedVerse));
    }

    public void setLastValidated(VerseReference reference) {
        this.lastValidatedPoem = reference.poem();
        this.lastValidatedVerse = reference.verse();
    }
}
