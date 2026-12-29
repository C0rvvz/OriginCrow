// Integración continua de Origin Crow (RNF12) con análisis de calidad en SonarQube (RNF13).
// Requisitos en Jenkins: agente con Docker, credencial "sonar-token" (Secret text) y,
// opcionalmente, la variable SONAR_HOST_URL (por defecto http://sonarqube:9000).
pipeline {
  agent any
  options {
    timestamps()
    timeout(time: 60, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '15'))
    disableConcurrentBuilds()
  }
  environment {
    SONAR_HOST_URL = "${env.SONAR_HOST_URL ?: 'http://sonarqube:9000'}"
    MAVEN_IMG = 'maven:3.9-eclipse-temurin-21'
    NODE_IMG = 'node:22-alpine'
  }
  stages {
    stage('Secretos fuera del repositorio') {
      steps {
        // Falla si alguien subió un .env o las credenciales de Cypress.
        sh '''
          if git ls-files | grep -E '(^|/)\\.env$|cypress\\.env\\.json$'; then
            echo "Hay archivos con secretos en el repositorio"; exit 1
          fi
        '''
      }
    }
    stage('Backend: pruebas y cobertura') {
      steps {
        script {
          def servicios = ['auth-service', 'catalog-service', 'garment-service', 'qr-service',
                           'production-service', 'inventory-service', 'sales-service',
                           'report-service', 'api-gateway', 'config-service']
          def ramas = [:]
          servicios.each { s ->
            ramas[s] = {
              docker.image(env.MAVEN_IMG).inside('-v maven-repo:/root/.m2') {
                dir("backend/${s}") {
                  sh 'mvn -B -q verify -Pnube'
                }
              }
            }
          }
          parallel ramas
        }
      }
      post {
        always {
          junit allowEmptyResults: true, testResults: 'backend/*/target/surefire-reports/*.xml'
        }
      }
    }
    stage('Frontend: lint, pruebas y build') {
      steps {
        docker.image(env.NODE_IMG).inside {
          dir('frontend') {
            sh 'npm ci --no-audit --no-fund'
            sh 'npm run lint'
            sh 'npm run test:cobertura'
            sh 'npm audit --omit=dev --audit-level=high'
            sh 'npm run build'
          }
        }
      }
    }
    stage('SonarQube') {
      steps {
        withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
          sh '''
            docker run --rm --network host \
              -e SONAR_HOST_URL="$SONAR_HOST_URL" -e SONAR_TOKEN="$SONAR_TOKEN" \
              -v "$PWD:/usr/src" sonarsource/sonar-scanner-cli:11 \
              -Dsonar.qualitygate.wait=true
          '''
        }
      }
    }
    stage('Imágenes Docker') {
      when { anyOf { branch 'main'; branch 'master' } }
      steps {
        sh 'docker compose build'
        sh 'docker build --build-arg BASE=nginxinc/nginx-unprivileged:1.27-alpine --build-arg PUERTO=8080 -t ghcr.io/c0rvvz/origincrow-web:1.0.0-k8s frontend'
      }
    }
  }
  post {
    always { cleanWs(deleteDirs: true, notFailBuild: true) }
  }
}
