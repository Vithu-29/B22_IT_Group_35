pipeline {
    agent any

    tools {
        jdk 'JDK 21'
        maven 'Maven 3.9'
    }

    stages {
        stage('Checkout') {
            steps {
                git branch: 'main', url: 'https://github.com/Vithu-29/qa-automation-group35.git'
            }
        }
        stage('Run Automated Tests') {
            steps {
                bat 'mvn clean test -Dheadless=true -Dcucumber.filter.tags="not @manual-empty-sales and not @manual-db-dates and not @manual-client-purchase and not @manual-inactive-user and not @manual-new-client"'
            }
        }
    }

    post {
        always {
            allure([
                includeProperties: false,
                jdk: '',
                properties: [],
                reportBuildPolicy: 'ALWAYS',
                results: [[path: 'target/allure-results']]
            ])
        }
    }
}