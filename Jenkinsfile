pipeline {
    agent any // demander a jenkins dexecuter nimporte quel agent disponible , agant : c la machine ou lenvironemeet dexecution du travail

    tools {   // les outils necessaire du pipeline
        maven 'maven-3.9.6'
    }

    environment {
        // Nom de l'image et version (le numéro de build rend chaque image unique)
        IMAGE_BACKEND  = 'campusflowdeops'
        IMAGE_FRONTEND = 'campusflowdeops-frontend'
        IMAGE_TAG      = "1.${BUILD_NUMBER}"  // version attribué aux images pour chaque build
        // Dépôt GitHub utilisé pour pousser vers main (sans https://)
        REPO_URL       = 'github.com/kha-diija/CampusFlowDevops.git'
    }

    triggers {
        githubPush()
        pollSCM('H/5 * * * *') //verifie environ de chaque 5 min si le depot github est changé ou nn
    }

    stages { // les etapes du pipeline

        stage('Checkout') { // cree une etape nommé chechkout
            steps { // contient les actions executées pendant cette etape
                checkout scm // recupere le code source asspocié a cette job
            }
        }

        stage('Build') {
            steps {
                dir('backend') { // execute les cmds suivante dans le dossier de backend
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        stage('Test') {
            steps {
                dir('backend') {
                    sh 'mvn -B test' // b cad active le mode nn interactif pratique pour latomotisation
                }
            }
            post {
                always {
                    junit allowEmptyResults: true,
                          testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Promote to main') { // si build + tests OK sur dev, on pousse le code vers main
            steps {
                withCredentials([usernamePassword(
                        credentialsId: 'github-credentials',
                        usernameVariable: 'GIT_USER',
                        passwordVariable: 'GIT_TOKEN')]) {
                    sh 'git push "https://${GIT_USER}:${GIT_TOKEN}@${REPO_URL}" HEAD:main'
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                // Le Dockerfile du backend copie le JAR produit par l'étape Build
                sh "docker build -t ${IMAGE_BACKEND}:${IMAGE_TAG} -t ${IMAGE_BACKEND}:latest backend"
                // Le Dockerfile du frontend compile lui-même l'application (multi-étapes)
                sh "docker build -t ${IMAGE_FRONTEND}:${IMAGE_TAG} -t ${IMAGE_FRONTEND}:latest frontend"
            }
        }

        stage('Push Docker Image') { //publier les images sur docker hub
            steps {
                // 'dockerhub-credentials' = identifiant créé dans Jenkins
                // (Manage Jenkins > Credentials, type "Username with password")
                withCredentials([usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'REG_USER',
                        passwordVariable: 'REG_PASS')]) {
                    sh '''
                        echo "$REG_PASS" | docker login -u "$REG_USER" --password-stdin

                        docker tag ${IMAGE_BACKEND}:${IMAGE_TAG}  $REG_USER/${IMAGE_BACKEND}:${IMAGE_TAG}
                        docker tag ${IMAGE_BACKEND}:latest        $REG_USER/${IMAGE_BACKEND}:latest
                        docker tag ${IMAGE_FRONTEND}:${IMAGE_TAG} $REG_USER/${IMAGE_FRONTEND}:${IMAGE_TAG}
                        docker tag ${IMAGE_FRONTEND}:latest       $REG_USER/${IMAGE_FRONTEND}:latest

                        docker push $REG_USER/${IMAGE_BACKEND}:${IMAGE_TAG}
                        docker push $REG_USER/${IMAGE_BACKEND}:latest
                        docker push $REG_USER/${IMAGE_FRONTEND}:${IMAGE_TAG}
                        docker push $REG_USER/${IMAGE_FRONTEND}:latest

                        docker logout
                    '''
                }
            }
        }

        stage('Deploy') {
            // Optionnel : relance toute l'application avec Docker Compose
            steps {
                sh 'docker compose up -d --build'
                sh 'docker compose ps' // gere les services et les conteneurs geres par ce compose
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'backend/target/*.jar',
                             fingerprint: true
        }
        failure {
            echo 'Pipeline en échec : consulte les logs du stage concerné.'
        }
        always {
            sh 'docker image prune -f || true'
        }
    }
}
