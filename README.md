<h1 align="center">CampusFlow</h1>
<p align="center">Gestion de campus, livrée par un pipeline DevOps CI/CD</p>

<p align="center">
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/react/react-original.svg" alt="React" title="React" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/typescript/typescript-original.svg" alt="TypeScript" title="TypeScript" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/spring/spring-original.svg" alt="Spring" title="Spring" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/java/java-original.svg" alt="Java" title="Java" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/postgresql/postgresql-original.svg" alt="PostgreSQL" title="PostgreSQL" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/nginx/nginx-original.svg" alt="Nginx" title="Nginx" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/maven/maven-original.svg" alt="Maven" title="Maven" width="48" height="48"/>
</p>

## Présentation
CampusFlow gère les salles, les réservations, les emplois du temps, les incidents et les annonces.
Trois rôles : **administrateur**, **enseignant** et **étudiant**.

| Couche | Technologie |
|---|---|
| Frontend | React, TypeScript, Vite, servi par Nginx |
| Backend | Spring Boot 4, Java 21 (API sous `/api`) |
| Base de données | PostgreSQL 16 |

## Outils DevOps

<p align="center">
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/jira/jira-original.svg" alt="Jira" title="Jira" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/git/git-original.svg" alt="Git" title="Git" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/github/github-original.svg" alt="GitHub" title="GitHub" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/jenkins/jenkins-original.svg" alt="Jenkins" title="Jenkins" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/docker/docker-original.svg" alt="Docker" title="Docker" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/kubernetes/kubernetes-plain.svg" alt="Kubernetes" title="Kubernetes" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/terraform/terraform-original.svg" alt="Terraform" title="Terraform" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/ansible/ansible-original.svg" alt="Ansible" title="Ansible" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/helm/helm-original.svg" alt="Helm" title="Helm" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/sonarqube/sonarqube-original.svg" alt="SonarQube" title="SonarQube" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/prometheus/prometheus-original.svg" alt="Prometheus" title="Prometheus" width="48" height="48"/>
  <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/grafana/grafana-original.svg" alt="Grafana" title="Grafana" width="48" height="48"/>
</p>

Le projet utilise aussi **Kind**, **Trivy**, **OWASP ZAP** et **ngrok**.

## Pipeline CI/CD
<img width="1600" height="1145" alt="devops" src="https://github.com/user-attachments/assets/363da24f-3dbb-4460-a632-74035bafdec1" />

```mermaid
flowchart LR
  A[feature] -->|pull request| B[dev] -->|webhook via ngrok| J[Jenkins]
  J --> S1[1 Terraform] --> S2[2 Ansible + Helm] --> S3[3 Tests] --> S4[4 SonarQube] --> S5[5 Docker build]
  S5 --> S6[6 Trivy + push] --> S7[7 Déploiement] --> S8[8 ZAP] --> S9[9 Vérification] --> S10[10 Promotion main]
```

| # | Stage | Rôle |
|---|---|---|
| 1 | Terraform | Cluster Kind, namespace, Secret |
| 2 | Ansible + Helm | SonarQube, Prometheus, Grafana |
| 3 | Compilation et tests | `mvn -B clean verify` |
| 4 | SonarQube | Analyse du backend et Quality Gate |
| 5 | Docker Build | Images backend et frontend |
| 6 | Trivy et push | Scan, puis publication sur Docker Hub |
| 7 | Déploiement | Ansible et modèles Jinja2 |
| 8 | OWASP ZAP | Scan passif de l'application |
| 9 | Vérification | Santé de l'application et cible Prometheus |
| 10 | Promotion | `dev` vers `main` après succès |

## Architecture dans le cluster

```mermaid
flowchart LR
  U[Navigateur :3000] --> F
  subgraph campusflow
    F[Frontend Nginx x2] -->|/api| K[Backend :8080] --> D[(PostgreSQL)]
  end
  subgraph monitoring
    P[Prometheus] --> G[Grafana]
  end
  P -->|métriques| K
```

## Structure du dépôt
```text
Jenkinsfile          pipeline
infra/devops/        Terraform
ansible/             platform.yml, deploy.yml, templates/
k8s/                 ConfigMap, PostgreSQL, exemple de Secret
backend/             API Spring Boot
frontend/            interface React
compose.yaml         exécution locale (non utilisé par le pipeline)
```

## Installation du pipeline

### Prérequis
Ubuntu 24.04, 4 CPU minimum, 12 Go de RAM recommandés, 4 Go de swap, environ 50 Go de disque.
Outils : Jenkins, Java 21, Maven, Git, Docker, Terraform, Ansible (`python3-kubernetes`), Helm 3, kubectl, curl, jq, ngrok.

```bash
sudo usermod -aG docker jenkins && sudo systemctl restart jenkins
printf 'vm.max_map_count=524288\nfs.file-max=131072\nfs.inotify.max_user_watches=524288\nfs.inotify.max_user_instances=512\n' | sudo tee /etc/sysctl.d/99-campusflow.conf
sudo sysctl --system
```

### Identifiants Jenkins
| ID | Type |
|---|---|
| `db-password` | Secret text |
| `jwt-secret` | Secret text (32 caractères minimum) |
| `sonar-password` | Secret text (12 caractères, majuscule, minuscule, chiffre, symbole) |
| `grafana-password` | Secret text |
| `dockerhub-credentials` | Username / token |
| `github-credentials` | Username / token avec droit d'écriture |

### Job et webhook
1. Plugins : Pipeline, Git, GitHub, Credentials Binding, JUnit.
2. Créer un job « Pipeline script from SCM », branche `*/dev`, script `Jenkinsfile`.
3. Cocher **GitHub hook trigger for GITScm polling**.
4. Lancer `ngrok http 8080`.
5. Dans GitHub, ajouter le webhook `https://<adresse-ngrok>/github-webhook/` (`application/json`, événement push).
6. Lancer **Build Now**.

## Accès (depuis la VM)
| Service | Adresse | Identifiant |
|---|---|---|
| Application | http://localhost:3000 | comptes ci-dessous |
| Jenkins | http://localhost:8080 | votre compte |
| SonarQube | http://localhost:9000 | `admin` / `sonar-password` |
| Grafana | http://localhost:3001 | `admin` / `grafana-password` |
| Prometheus | http://localhost:9090 | aucun |

Comptes de démonstration (profil `dev`, usage local uniquement) :

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@campusflow.ma | Admin@123 |
| Enseignant | prof@campusflow.ma | Prof@123 |
| Étudiant | etudiant@campusflow.ma | Etudiant@123 |

## Commandes utiles
```bash
K="sudo -u jenkins kubectl --kubeconfig /var/lib/jenkins/.kube/campusflow"
$K get pods -A
$K logs -n campusflow deploy/campusflow-backend --tail=50
$K exec -n campusflow deploy/campusflow-postgres -- psql -U campus -d campusflow -c '\dt'
```

## Sécurité
- Secrets gérés par Jenkins Credentials et un Secret Kubernetes.
- Quality Gate SonarQube (backend).
- Trivy bloque les failles critiques disposant d'un correctif.
- Scan passif OWASP ZAP (les avertissements ne bloquent pas).
- Ne jamais versionner les fichiers `*.tfstate` : ils contiennent les secrets.

## Limites et améliorations
- Pas de HTTPS, comptes de démonstration actifs : ne pas exposer sur Internet.
- Un seul nœud : pas de tolérance aux pannes.
- SonarQube n'analyse pas le frontend.
- « Mot de passe oublié » : routes absentes du backend.
- La tâche Prometheus/Grafana doit passer à `no_log: true`.

## Équipe
Aya El Azzouzi · Imane Marzouk · Fatima Ezzahra Khalil · Khadija El Kartouch

Encadrant : Pr. Karoum · ENSA Khouribga · 2026/2027
