# TP5 — Déploiement de CampusFlow sur Kubernetes

## 1. Introduction

Ce TP consiste à déployer une application sur un cluster Kubernetes local avec Minikube. L'application utilisée est **CampusFlow**, qui reprend les noms du dépôt et des images utilisés dans les travaux précédents.

Elle est composée de :

- un frontend React/Vite servi par Nginx ;
- un backend Spring Boot exposant l'API sur le port 8080 ;
- une base PostgreSQL 16 ;
- des paramètres Kubernetes configurés avec une ConfigMap ;
- des informations sensibles configurées avec un Secret.


## 2. Architecture Kubernetes retenue

Les ressources déployées sont organisées dans le namespace `campusflow` :

| Élément | Fichier | Rôle |
|---|---|---|
| Namespace | `k8s/namespace.yaml` | Isole les ressources du TP |
| ConfigMap | `k8s/configmap.yaml` | Contient les paramètres non sensibles |
| Secret | `k8s/secret.example.yaml` | Fournit un modèle pour les données sensibles |
| PostgreSQL | `k8s/postgres.yaml` | Déploie PostgreSQL avec un PVC |
| Backend | `k8s/backend.yaml` | Déploie trois répliques Spring Boot |
| Frontend | `k8s/frontend.yaml` | Déploie deux répliques Nginx |
| Kustomize | `k8s/kustomization.yaml` | Applique les manifestes ensemble |

Le backend possède également un Service interne nommé `api`, utilisé par Nginx pour relayer les requêtes `/api/` vers le backend.

## 3. Préparation du cluster local

### 3.1 Démarrage de Minikube

Docker Desktop doit être démarré avant Minikube. Les commandes utilisées sont :

```powershell
minikube start
minikube status
kubectl get nodes
kubectl get nodes -o wide
```

Le nœud doit apparaître avec le statut `Ready`.

### 3.2 Différence entre Minikube et kubectl

- **Minikube** est l'outil qui crée et gère un cluster Kubernetes local, généralement dans Docker ou dans une autre machine virtuelle.
- **kubectl** est l'outil de commande utilisé pour communiquer avec le cluster. Il permet d'appliquer les manifestes, de consulter les Pods, les Services et les déploiements, et d'exécuter les opérations de mise à jour.

Dans ce TP :

```text
Docker Desktop → pilote d'exécution
Minikube → crée le cluster Kubernetes local
kubectl → envoie les commandes au cluster
```

L'hôte Windows ne voit pas nécessairement une image Docker locale depuis Minikube. Il faut donc charger explicitement les images locales avec `minikube image load`.

## 4. Organisation des manifestes

Le dossier `k8s/` contient les manifestes nécessaires au déploiement. Chaque fichier YAML est structuré avec :

- `apiVersion` : version de l'API Kubernetes utilisée ;
- `kind` : type de ressource Kubernetes ;
- `metadata` : nom et namespace de la ressource ;
- `spec` : comportement attendu de la ressource ;
- `data` ou `stringData` : données de configuration ou de secrets.

Les manifestes utilisent des espaces pour l'indentation. Les tabulations ne sont pas utilisées, car elles ne sont pas acceptées correctement dans un fichier YAML.

## 5. Déploiement des trois répliques du backend

Le backend est nommé `campusflow-backend` dans `k8s/backend.yaml`.

Ses propriétés principales sont :

```yaml
spec:
  replicas: 3
  selector:
    matchLabels:
      app.kubernetes.io/name: backend
```

Chaque Pod du backend est créé à partir du Pod template contenant les labels correspondants :

```yaml
template:
  metadata:
    labels:
      app.kubernetes.io/name: backend
```

Les valeurs du `selector` correspondent aux labels du template. Kubernetes peut ainsi associer le Deployment à ses Pods.

Le conteneur nommé `backend` utilise :

```yaml
containers:
  - name: backend
    image: campusflowdeops:1.1
    ports:
      - name: http
        containerPort: 8080
```

Le backend écoute donc réellement sur le port 8080. La valeur `targetPort: 8080` du Service correspond à ce port.

La mise en place et la vérification sont réalisées avec :

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/postgres.yaml
kubectl apply -f k8s/backend.yaml
kubectl apply -f k8s/frontend.yaml

kubectl get deployments,pods -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
kubectl get deployment campusflow-backend -n campusflow
```

Il faut attendre trois Pods backend dont l'état est `Running` et dont la colonne `READY` affiche `1/1`.

Si un Pod échoue :

```powershell
kubectl describe pod <nom-du-pod> -n campusflow
kubectl logs <nom-du-pod> -n campusflow
kubectl get events -n campusflow --sort-by=.lastTimestamp
```

Les trois répliques permettent de conserver plusieurs instances du backend sans état. Le frontend possède également deux répliques dans `k8s/frontend.yaml`.

## 6. Images Docker locales

Les images locales utilisées sont :

- `campusflowdeops:1.0` pour une première version du backend ;
- `campusflowdeops:1.1` pour une deuxième version du backend ;
- `campusflowdeops-frontend:1.0` et `campusflowdeops-frontend:1.1` pour le frontend.

Comme une image construite dans Docker Desktop n'est pas automatiquement disponible dans le cache du nœud Minikube, il faut la charger :

```powershell
docker build -t campusflowdeops:1.0 backend
docker build -t campusflowdeops:1.1 backend
minikube image load campusflowdeops:1.0
minikube image load campusflowdeops:1.1

minikube image ls
```

Les versions peuvent également être publiées sur Docker Hub. Dans ce cas, l'image Kubernetes doit utiliser le dépôt complet, par exemple `UTILISATEUR/campusflowdeops:1.1`.

## 7. Exposition avec les Services

### 7.1 Service du backend

Le manifest expose le backend avec deux Services internes :

- `campusflow-backend` : nom explicite du backend ;
- `api` : alias utilisé par Nginx.

Ils utilisent tous les deux un `ClusterIP` et sont accessibles uniquement depuis le réseau du cluster.

Extrait du Service :

```yaml
spec:
  type: ClusterIP
  selector:
    app.kubernetes.io/name: backend
  ports:
    - name: http
      port: 8080
      targetPort: http
```

- `port: 8080` est le port du Service ;
- `targetPort: http` désigne le port HTTP nommé du conteneur, associé à `containerPort: 8080` ;
- `selector` permet au Service de trouver tous les Pods ayant le label `backend`.

Le test peut être réalisé avec :

```powershell
kubectl port-forward -n campusflow deployment/campusflow-backend 8080:8080
```

Dans un autre terminal :

```powershell
Invoke-WebRequest http://localhost:8080/api/actuator/health
```

### 7.2 Service du frontend

Le frontend utilise un Service `NodePort` :

```yaml
spec:
  type: NodePort
  selector:
    app.kubernetes.io/name: frontend
  ports:
    - port: 80
      targetPort: http
      nodePort: 30080
```

Les ports ont des rôles différents :

- `80` est le port du Service ;
- `30080` est le port rendu accessible depuis Minikube ;
- `targetPort: http` redirige vers le port 80 du conteneur Nginx.

L'ouverture locale peut être réalisée avec :

```powershell
minikube service campusflow-frontend -n campusflow
```

Une autre méthode est :

```powershell
kubectl port-forward -n campusflow service/campusflow-frontend 3000:80
```

Puis ouvrir `http://localhost:3000`.

## 8. Séparation configuration et secrets

### 8.1 ConfigMap

Le fichier `k8s/configmap.yaml` crée `campusflow-config`. Il contient, entre autres :

- `SPRING_PROFILES_ACTIVE=kubernetes` : active le profil Kubernetes ;
- `PORT=8080` : définit le port du backend ;
- `DB_URL=jdbc:postgresql://campusflow-postgres:5432/campusflow` : donne l'adresse du Service PostgreSQL ;
- `POSTGRES_DB=campusflow` : nom de la base ;
- `POSTGRES_USER=campus` : utilisateur PostgreSQL ;
- `JWT_EXPIRATION_MS=86400000` : durée de validité du JWT.

Ces valeurs proviennent de la section `data` de la ConfigMap et sont injectées dans les conteneurs avec des `configMapKeyRef`.

Exemple pour le backend :

```yaml
- name: PORT
  valueFrom:
    configMapKeyRef:
      name: campusflow-config
      key: PORT
```

### 8.2 Secret

Le fichier `k8s/secret.example.yaml` fournit uniquement des valeurs factices :

- `POSTGRES_PASSWORD` : mot de passe PostgreSQL ;
- `DB_PASSWORD` : mot de passe utilisé par Spring ;
- `JWT_SECRET` : clé utilisée pour signer les JWT.

Il est conseillé de ne pas placer le Secret réel dans Git. Le Secret réel peut être créé localement :

```powershell
kubectl -n campusflow create secret generic campusflow-secret `
  --from-literal=POSTGRES_PASSWORD='MOT_DE_PASSE_LOCAL' `
  --from-literal=DB_PASSWORD='MOT_DE_PASSE_LOCAL' `
  --from-literal=JWT_SECRET='CLE_JWT_LOCALE_LONGUE_ET_SECRETE'
```

Le backend lit les données sensibles avec `secretKeyRef` :

```yaml
- name: DB_PASSWORD
  valueFrom:
    secretKeyRef:
      name: campusflow-secret
      key: DB_PASSWORD
```

Une modification de la ConfigMap ou du Secret ne redémarre pas automatiquement les Pods existants. Il faut généralement redémarrer ou refaire un rollout :

```powershell
kubectl rollout restart deployment/campusflow-backend -n campusflow
kubectl rollout status deployment/campusflow-backend -n campusflow
```

## 9. Vérification de la santé des conteneurs

Le backend Spring Boot utilise Actuator. La route configurée dans les sondes est :

```text
/api/actuator/health
```

Cette route est rendue possible par `spring-boot-starter-actuator`, ajouté au backend.

Le backend possède trois types de sondes :

- **startupProbe** : attend que Spring Boot ait terminé son démarrage ;
- **readinessProbe** : vérifie que le Pod peut recevoir du trafic ;
- **livenessProbe** : vérifie que le processus reste vivant.

Le comportement attendu est :

- si le readiness échoue, le Pod est retiré temporairement du Service ;
- si le liveness échoue plusieurs fois, Kubernetes redémarre le conteneur ;
- si le startup échoue, Kubernetes attend ou redémarre selon les paramètres configurés.

Les commandes de diagnostic sont :

```powershell
kubectl get pods -n campusflow
kubectl describe pod -n campusflow -l app.kubernetes.io/name=backend
kubectl logs -n campusflow -l app.kubernetes.io/name=backend --tail=100
kubectl rollout status deployment/campusflow-backend -n campusflow
```

PostgreSQL utilise également des sondes `pg_isready`. Le PVC nommé `campusflow-postgres-pvc` conserve les données PostgreSQL sur une durée supérieure à celle d'un simple redémarrage du Pod.

## 10. Mise à l'échelle

Le backend est configuré pour trois répliques afin de garder un minimum de disponibilité.

La mise à l'échelle temporaire peut être réalisée avec :

```powershell
kubectl scale deployment campusflow-backend --replicas=5 -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
kubectl scale deployment campusflow-backend --replicas=3 -n campusflow
```

Cette modification faite avec `kubectl scale` reste temporaire. Pour conserver cinq répliques définitivement, il faut modifier `replicas: 5` dans `k8s/backend.yaml`, puis exécuter :

```powershell
kubectl apply -f k8s/backend.yaml
```

## 11. Mise à jour progressive

Une deuxième version du backend est construite et chargée dans Minikube :

```powershell
docker build -t campusflowdeops:1.1 backend
minikube image load campusflowdeops:1.1
```

La mise à jour est déclenchée avec :

```powershell
kubectl set image deployment/campusflow-backend `
  backend=campusflowdeops:1.1 `
  -n campusflow
```

Kubernetes utilise une stratégie `RollingUpdate` :

```yaml
strategy:
  type: RollingUpdate
  rollingUpdate:
    maxUnavailable: 1
    maxSurge: 1
```

Cela signifie que Kubernetes peut :

- créer un nouveau Pod avant de supprimer tous les anciens ;
- laisser au maximum un Pod indisponible ;
- attendre que le nouveau Pod soit prêt avant de poursuivre.

Vérifications :

```powershell
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
kubectl get deployment campusflow-backend -n campusflow `
  -o jsonpath='{.spec.template.spec.containers[0].image}'
```

`kubectl rollout status` indique si le déploiement est terminé. `kubectl rollout history` affiche les révisions enregistrées. `kubectl rollout history` ne contient pas les anciens fichiers Docker : il conserve principalement les anciennes configurations du Pod template et leurs références d'image.

## 12. Rollback vers une version antérieure

En cas de problème avec la version 1.1, le retour à la version précédente est réalisé avec :

```powershell
kubectl rollout undo deployment/campusflow-backend -n campusflow
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
kubectl get deployment campusflow-backend -n campusflow `
  -o jsonpath='{.spec.template.spec.containers[0].image}'
```

Le rollback utilise l'ancienne configuration enregistrée par Kubernetes. Il remplace donc progressivement :

- l'image `campusflowdeops:1.1` ;
- par l'image antérieure, par exemple `campusflowdeops:1.0`.

Pour sélectionner une révision précise :

```powershell
kubectl rollout undo deployment/campusflow-backend `
  --to-revision=1 `
  -n campusflow
```

Le rollback ne fonctionne correctement que si l'image précédente reste disponible :

- dans le cache Minikube ;
- sur Docker Hub ;
- ou dans un autre registre Docker.

Il est donc recommandé de conserver les images avec des tags uniques comme `1.0` ou `1.1`, plutôt que de remplacer continuellement le même tag `latest`.

Important : Kubernetes ne restaure pas automatiquement les données PostgreSQL. Un rollback backend peut échouer si la nouvelle version a modifié la base et si l'ancienne version n'est pas compatible avec le nouveau schéma. Le rollback doit donc être accompagné d'une stratégie de migration ou de sauvegarde de la base.

## 13. Résultats attendus à présenter

Le rapport doit être accompagné des captures ou résultats suivants :

1. `kubectl get nodes` avec le nœud en état `Ready`.
2. `kubectl get deployments,pods -n campusflow` avec les trois répliques backend disponibles.
3. `kubectl get services -n campusflow` avec les Services backend, API, PostgreSQL et frontend.
4. `kubectl describe pod <nom> -n campusflow` montrant les événements de démarrage.
5. `kubectl logs <nom> -n campusflow` montrant le démarrage de Spring Boot.
6. Une capture du frontend après accès avec `minikube service` ou port-forward.
7. `kubectl rollout history` montrant les révisions du Deployment.
8. Le résultat de `kubectl rollout undo` montrant le retour à l'ancienne image.
9. Une explication entre `port`, `targetPort` et `nodePort`.

## 14. Conclusion

Le déploiement réalise les exigences principales du TP :

- Minikube fournit un cluster Kubernetes local ;
- le backend est maintenu avec trois répliques ;
- les Pods backend sont accessibles par un Service interne ;
- le frontend est accessible par un NodePort ou un port-forward ;
- PostgreSQL utilise un stockage persistant ;
- les paramètres non sensibles sont séparés dans une ConfigMap ;
- les mots de passe sont séparés dans un Secret ;
- les sondes Kubernetes vérifient la santé des applications ;
- les révisions permettent de revenir à une version précédente.

Le système utilise le nom CampusFlow de façon cohérente avec l'application déjà développée. Le principe décrit par le sujet avec SmartCampus reste identique : trois répliques, Service, sondes, configuration séparée et rollback.
