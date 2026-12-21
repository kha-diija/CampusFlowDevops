-- Les anciennes versions stockaient les bornes temporelles sur la table parent `reservation`.
-- Le modèle actuel utilise des sous-tables (reservation_ponctuelle / reservation_recurrente).
-- Ces colonnes héritées ne sont donc pas renseignées lors d’une insertion et doivent être nullables.
ALTER TABLE reservation
    ALTER COLUMN date_debut DROP NOT NULL,
    ALTER COLUMN date_fin DROP NOT NULL;
