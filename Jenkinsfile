pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 150, unit: 'MINUTES')
    }

    // Declenchement par le webhook GitHub (via ngrok)
    triggers {
        githubPush()
        pollSCM('H/5 * * * *')
    }
    environment {
        TF_REGISTRY_CLIENT_TIMEOUT  = '60'
        TF_REGISTRY_DISCOVERY_RETRY = '5'
        IMAGE_TAG           = "1.${BUILD_NUMBER}-${env.GIT_COMMIT.take(7)}"
        KUBECONFIG          = '/var/lib/jenkins/.kube/campusflow'
        K8S_AUTH_KUBECONFIG = '/var/lib/jenkins/.kube/campusflow'
        TF_STATE            = '/var/lib/jenkins/tfstate/campusflow.tfstate'
        TRIVY_IMAGE         = 'aquasec/trivy:0.76.0'
    }

    stages {
        stage('1. Terraform') {
            environment {
                TF_VAR_db_password = credentials('db-password')
                TF_VAR_jwt_secret  = credentials('jwt-secret')
            }
            steps {
                dir('infra/devops') {
                    sh '''
                        terraform init -input=false -reconfigure -backend-config="path=$TF_STATE"
                        terraform apply -input=false -auto-approve
                        kubectl wait --for=condition=Ready nodes --all --timeout=180s
                    '''
                }
            }
        }

        stage('2. Ansible + Helm') {
            environment {
                SONAR_PASSWORD   = credentials('sonar-password')
                GRAFANA_PASSWORD = credentials('grafana-password')
            }
            steps { sh 'ansible-playbook ansible/platform.yml' }
        }

        stage('3. Compilation et tests') {
            steps {
                dir('backend') { sh 'mvn -B clean verify' }
            }
            post {
                always {
                    junit testResults: 'backend/target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('4. SonarQube') {
            environment { SONAR_PASSWORD = credentials('sonar-password') }
            steps {
                sh '''
                    URL=http://localhost:9000
                    for i in $(seq 1 60); do
                        curl -s $URL/api/system/status | grep -q '"UP"' && break
                        sleep 5
                    done

                    # Utile au premier lancement seulement
                    curl -s -u admin:admin -X POST $URL/api/users/change_password \
                        --data-urlencode login=admin --data-urlencode previousPassword=admin \
                        --data-urlencode "password=$SONAR_PASSWORD" > /dev/null || true

                    curl -s -u "admin:$SONAR_PASSWORD" -X POST $URL/api/user_tokens/revoke -d name=jenkins > /dev/null
                    SONAR_TOKEN=$(curl -sf -u "admin:$SONAR_PASSWORD" -X POST $URL/api/user_tokens/generate -d name=jenkins \
                        | jq -r .token)
                    export SONAR_TOKEN

                    cd backend
                    mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                        -Dsonar.host.url=$URL \
                        -Dsonar.projectKey=campusflow-backend \
                        -Dsonar.qualitygate.wait=true
                '''
            }
        }

        stage('5. Docker Build') {
            environment { DOCKER = credentials('dockerhub-credentials') }
            steps {
                sh '''
                    docker build -t $DOCKER_USR/campusflowdeops:$IMAGE_TAG backend
                    docker build -t $DOCKER_USR/campusflowdeops-frontend:$IMAGE_TAG frontend
                '''
            }
        }

        stage('6. Trivy et push') {
            environment { DOCKER = credentials('dockerhub-credentials') }
            steps {
                sh '''
                    for APP in campusflowdeops campusflowdeops-frontend; do
                        docker run --rm -v /var/run/docker.sock:/var/run/docker.sock \
                            -v trivy-cache:/root/.cache $TRIVY_IMAGE image \
                            --timeout 30m --scanners vuln \
                            --severity CRITICAL --ignore-unfixed --exit-code 1 \
                            $DOCKER_USR/$APP:$IMAGE_TAG
                    done

                    echo "$DOCKER_PSW" | docker login -u "$DOCKER_USR" --password-stdin
                    docker push $DOCKER_USR/campusflowdeops:$IMAGE_TAG
                    docker push $DOCKER_USR/campusflowdeops-frontend:$IMAGE_TAG
                    docker logout
                '''
            }
        }

        stage('7. Deploiement') {
            environment { DOCKER = credentials('dockerhub-credentials') }
            steps {
                sh 'ansible-playbook ansible/deploy.yml -e docker_user=$DOCKER_USR -e image_tag=$IMAGE_TAG'
            }
        }

        stage('8. OWASP ZAP') {
            steps {
                sh '''
                    mkdir -p zap && chmod 777 zap
                    docker run --rm --network host -v "$WORKSPACE/zap:/zap/wrk" \
                        ghcr.io/zaproxy/zaproxy:stable \
                        zap-baseline.py -t http://localhost:3000 -r zap-report.html -I
                '''
            }
            post {
                always {
                    archiveArtifacts artifacts: 'zap/zap-report.html', allowEmptyArchive: true
                }
            }
        }

        stage('9. Verification finale') {
            steps {
                sh '''
                    kubectl wait --for=condition=Available deployment --all -n campusflow --timeout=300s
                    kubectl get pods -A
                    curl -sf http://localhost:3000 > /dev/null
                    curl -sf http://localhost:3000/api/actuator/health
                    curl -sf http://localhost:3001/api/health

                    for i in $(seq 1 60); do
                        STATE=$(curl -sf http://localhost:9090/api/v1/targets \
                            | jq -r '.data.activeTargets[] | select(.labels.job=="campusflow-backend") | .health' || true)
                        [ "$STATE" = "up" ] && exit 0
                        sleep 10
                    done
                    echo "Cible Prometheus campusflow-backend non UP"
                    exit 1
                '''
            }
        }

        stage('10. Promotion vers main') {
            when { expression { env.GIT_BRANCH == 'origin/dev' } }
            steps {
                withCredentials([usernamePassword(credentialsId: 'github-credentials',
                        usernameVariable: 'GH_USER', passwordVariable: 'GH_TOKEN')]) {
                    sh '''
                        git -c credential.helper='!f() { echo "username=$GH_USER"; echo "password=$GH_TOKEN"; }; f' \
                            push origin HEAD:main
                    '''
                }
            }
        }
    }
}
