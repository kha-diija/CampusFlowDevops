# TP5 — Analyse et rapport de nettoyage

## Fichiers existants analysés

- `compose.yaml`
- `Jenkinsfile`
- `backend/Dockerfile`
- `frontend/Dockerfile`
- `backend/pom.xml`
- `backend/src/main/resources/application.properties`
- `backend/src/main/java/com/example/campusflow/security/SecurityConfig.java`
- `frontend/nginx.conf`
- `frontend/src/services/api.ts`
- `.gitignore`
- `frontend/.gitignore`
- `backend/src/test/resources/application-test.properties`

## Fichiers conservés sans modification

- `compose.yaml`
- `Jenkinsfile`
- `backend/Dockerfile`
- `frontend/Dockerfile`
- `backend/src/main/resources/application.properties`
- `.gitignore`
- `frontend/.gitignore`
- Tous les fichiers métier de CampusFlow non concernés

## Fichiers modifiés

- `backend/pom.xml` : ajout de `spring-boot-starter-actuator` pour fournir `/api/actuator/health`.
- `backend/src/main/java/com/example/campusflow/security/SecurityConfig.java` : autorisation des chemins Actuator.
- `frontend/nginx.conf` : il conserve le hostname `api:8080`; un Service Kubernetes `api` ajoute cet alias dans le namespace `campusflow`.

## Nouveaux fichiers

- `k8s/namespace.yaml`
- `k8s/configmap.yaml`
- `k8s/secret.example.yaml`
- `k8s/postgres.yaml`
- `k8s/backend.yaml`
- `k8s/frontend.yaml`
- `k8s/kustomization.yaml`
- `docs/TP5-Kubernetes.md`
- `docs/TP5-Analyse-Nettoyage.md`

## Éléments obsolètes ou à vérifier

- Aucun fichier existant n'a été identifié comme obsolète avec certitude.
- `secret.example.yaml` doit être remplacé en usage réel par un Secret créé localement et exclu du dépôt.
- Le tag local `campusflowdeops:1.0` correspond exactement au backend Compose; aucune vérification automatisée des images n'a pu être faite, Docker Desktop étant indisponible lors de l'analyse.
- Le `DOCKERHUB_USER = 'ton-utilisateur-dockerhub'` dans `Jenkinsfile` reste un placeholder à remplacer seulement après validation humaine.
- Le Jenkinsfile n'a pas été modifié afin de préserver le pipeline Compose existant. Une évolution Kubernetes est proposée dans la documentation, sans configuration réseau automatique.

## Propositions de suppression après validation humaine

Aucune suppression n'est recommandée actuellement.

Des suppressions ne doivent être envisagées que si ces éléments sont explicitement confirmés comme inutiles :

1. `backend/target/` : artefacts Maven générés.
   - Risque : faible, mais peut supprimer un JAR déjà construit nécessaire à une reconstruction locale ou présentation.
2. `frontend/dist/` : sortie de build éventuelle, ignorée normalement par Git.
   - Risque : faible, reconstruction locale possible.
3. Anciens fichiers JAR ou scripts locaux temporaires, seulement si une recherche ultérieure les confirme.
   - Risque : possible perte d'artefacts demandés au TP.

## Gestion des secrets

Aucun mot de passe réel n'a été copié dans les fichiers nouveaux. Les valeurs du Secret sont uniquement des placeholders. Les vrais secrets doivent être créés avec `kubectl -n campusflow create secret` ou un fichier local ignoré.

Il est recommandé d'ajouter une règle Git explicite pour `k8s/secret.yaml` si ce fichier local est utilisé. Cette modification du `.gitignore` n'a pas été effectuée sans validation préalable.
