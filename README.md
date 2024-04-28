# pFlight - Ads Beacon Server

### Description
Ads Pubserver Server is the beacon tracking api and VAST processing api

| Environment | LB Endpoint                       |
| ----------- |-----------------------------------|
| Live        | ams.king.com                      |
| QA          | pubserver-qa.cloud.abminfra.net   |

### Getting Started


### Build

You can build the project by executing below:

- `./gradlew clean build`

This compiles and tests the project, including unit and integration tests.

In order to start the project you can do:

- `./gradlew run`

### Build Jenkins

https://jenkins-sfo.ess.midasplayer.com/job/Ads/job/Ads%20PubServer%20Service/

### Usage

The recipe also includes an integration test (in `src/integration/java`) that shows how easy it is to get started with more complete tests
that require the framework to run.

### Reference Documentation

For further reference, please consider the following sections:
* [pFlight](https://github.int.midasplayer.com/pages/king-shared/pFlight/asciidoc/html5/pflight.html)
* [pFlight-addons](https://github.int.midasplayer.com/pages/king-shared/pFlight-addons/asciidoc/html5/pflight-addons.html)

### Additional Links

These additional references should also help you:
* [King Gradle plugins](https://github.int.midasplayer.com/pages/BuildGuild/king-gradle-java/asciidoc/html5/gradle-plugins.html)

# Building Locally
With the usage of `make` commands on the CLI, you, as a developer can quickly build and push built images of your current local branch.

## Prerequisites
* `gcloud` installed and setup.
* gcloud component `docker-credential-gcr` installed
  * If gcloud is installed with the homebrew cask, this can be installed and setup by running the following commands: 
    1. `gcloud components install docker-credential-gcr` 
    2. `ln -s /usr/local/Caskroom/google-cloud-sdk/latest/google-cloud-sdk/bin/docker-credential-gcr /usr/local/bin/`
    3. `docker-credential-gcr configure-docker`
* `docker` installed and running.

## Build
Run `make build`. This just builds the image, you can see it locally with `docker image ls`.

## Build and Push
Run `make build_and_push`. This pushes the image to the GCR in the `abm-build-prod` GCP project. Look at your command line output for the full name and tag.

## Run in Local
- Java 11
- component: Pubserver-server-main
- main class: com.abm.pubserver.AdsPubServer 
- VM args: -Dio.netty.transport.noNative=true 
- env variables: GOOGLE_APPLICATION_CREDENTIALS={path} 
- For M1 Macs add `System.setProperty("io.lettuce.core.kqueue", "false");` to `AdsPubServerInjectorModule` module

## Sonarqube
[https://sonarqube.ess.midasplayer.com/dashboard?id=ads_pubserver_svc](https://sonarqube.ess.midasplayer.com/dashboard?id=ads-pubserver-svc)
## Ref:
Jib: https://github.com/GoogleContainerTools/jib/tree/master/jib-gradle-plugin
