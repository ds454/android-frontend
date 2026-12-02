// Recursively checkout the repo.
def checkoutWithSubmodules() {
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

pipeline {
  agent {
    kubernetes {
      yaml '''
        apiVersion: v1
        kind: Pod
        spec:
          containers:
          - name: test
            image: ghcr.io/cirruslabs/android-sdk:36
            command: ["sleep"]
            args: ["infinity"]
          - name: build-debug
            image: ghcr.io/cirruslabs/android-sdk:36
            command: ["sleep"]
            args: ["infinity"]
          - name: build-release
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
  }
  stages {
    stage('Checkout') {
      steps {
        script {
          checkoutWithSubmodules()
        }
      }
    }
    stage('Check Existing Releases') {
      when { buildingTag() }
      steps {
        container('release') {
          withCredentials([
            string(credentialsId: 'github-releases-token', variable: 'GH_TOKEN')
          ]) {
            sh 'apk update && apk add github-cli'
            script {
              env.RELEASE_ALREADY_EXISTS = sh(
                script: 'gh release view "$TAG_NAME" --repo "$GH_RELEASE_OWNER" >/dev/null 2>&1',
                returnStatus: true
              ) == 0 ? 'true' : 'false'
              if (env.RELEASE_ALREADY_EXISTS == 'true') echo "Release ${env.TAG_NAME} already exists, skipping pipeline..."
            }
          }
        }
      }
    }
    stage('Test') {
      // Only run if we aren't working with a pre-existing release.
      when {
        expression {
          env.RELEASE_ALREADY_EXISTS != 'true'
        }
      }
      steps {
        container('test') {
          sh '''
            chmod +x gradlew
            ./gradlew test
          '''
        }
      }
    }
    stage('Build') {
      // Only run when we are building a tagged commit whos release isn't already on Github
      when {
        allOf {
          buildingTag()
          expression { env.RELEASE_ALREADY_EXISTS == 'false' }
        }
      }
      failFast true
      parallel {
        stage('Build Debug') {
          steps {
            container('build-debug') {
              dir('build-debug') {
                script {
                  checkoutWithSubmodules()
                }
                sh '''
                  chmod +x gradlew
                  ./gradlew assembleDebug
                '''
              }
            }
          }
        }
        stage('Build Release') {
          steps {
            container('build-release') {
              dir('build-release') {
                script {
                  checkoutWithSubmodules()
                }
                withCredentials([
                  file(credentialsId: 'android-build-keystore', variable: 'LOCOMOTIVE_KEYSTORE_FILE'),
                  string(credentialsId: 'android-build-keystore-password', variable: 'LOCOMOTIVE_KEYSTORE_PASSWORD'),
                  string(credentialsId: 'android-build-key-password', variable: 'LOCOMOTIVE_KEY_PASSWORD')
                ]) {
                  sh '''
                    chmod +x gradlew
                    LOCOMOTIVE_KEY_ALIAS=locomotive ./gradlew assembleRelease
                  '''
                }
              }
            }
          }
        }
      }
    }
    stage('Release') {
      // Only run when we are building a tagged commit whos release isn't already on Github
      when {
        allOf {
          buildingTag()
          expression { env.RELEASE_ALREADY_EXISTS == 'false' }
        }
      }
      steps {
        container('release') {
          withCredentials([
            string(credentialsId: 'github-releases-token', variable: 'GH_TOKEN')
          ]) {
            sh '''
              set -u
              apk update && apk add github-cli
              cp build-debug/app/build/outputs/apk/debug/app-debug.apk locomotive-debug.apk
              cp build-release/app/build/outputs/apk/release/app-release.apk locomotive.apk
              gh release create "$TAG_NAME" \
                locomotive-debug.apk \
                locomotive.apk \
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
