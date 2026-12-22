-- Migration SQL manuelle pour les installations PostgreSQL existantes.
-- Hibernate ddl-auto=update créera également les nouvelles colonnes et la table à l’exécution.
ALTER TABLE club_association
    ADD COLUMN IF NOT EXISTS email VARCHAR(255),
    ADD COLUMN IF NOT EXISTS actif BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS historique_president_club (
    id BIGSERIAL PRIMARY KEY,
    club_id BIGINT NOT NULL REFERENCES club_association(id),
    ancien_president_id BIGINT,
    ancien_president_nom VARCHAR(255),
    nouveau_president_id BIGINT,
    nouveau_president_nom VARCHAR(255),
    date_changement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_historique_president_club_club_date
    ON historique_president_club (club_id, date_changement DESC);
