pipeline {
  agent {
    kubernetes {
      yaml '''
        apiVersion: v1
        kind: Pod
        spec:
          containers:
          - name: build
            image: ghcr.io/cirruslabs/android-sdk:36
            command: ["sleep"]
            args: ["infinity"]
          - name: release
            image: alpine:3.24.4
            command: ["sleep"]
            args: ["infinity"]
      '''
    }
  }
  options {
    skipDefaultCheckout(true)
  }
  environment {
    GH_RELEASE_OWNER = 'ds454/android-frontend'
    APK_PATH         = 'app/build/outputs/apk/debug/app-debug.apk'
    RELEASE_APK      = 'locomotive-debug.apk'
  }
  stages {
    stage('Checkout') {
      steps {
        checkout([
          $class: 'GitSCM',
          branches: scm.branches,
          userRemoteConfigs: scm.userRemoteConfigs,
          extensions: [[
            $class: 'SubmoduleOption',
            disableSubmodules: false,
            recursiveSubmodules: true,
            parentCredentials: true,
            trackingSubmodules: false,
            reference: '',
            timeout: 30
          ]]
        ])
      }
    }
    stage('Build') {
      steps {
        container('build') {
          script {
            sh """
              chmod +x gradlew
              ./gradlew assembleDebug
          """
          }
        }
      }
    }

    stage('Release') {
      when {
        // Only run on tagged pushes
        buildingTag()
      }
      steps {
        container('release') {
          script {
            withCredentials([string(
              credentialsId: 'github-releases-token',
              variable: 'GH_TOKEN'
            )]) {
              // Single-quoted so the token is expanded by the shell, not Groovy
              sh '''
                apk update && apk add github-cli
                cp "$APK_PATH" "$RELEASE_APK"
                gh release create "$TAG_NAME" \
                  "$RELEASE_APK" \
                  --title "$TAG_NAME" \
                  --repo "$GH_RELEASE_OWNER" \
                  --generate-notes
              '''
            }
          }
        }
      }
    }
  }
}
