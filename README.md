# pFlight - REST

### Description

This is a complete example of a REST application built using pFlight that conforms to the UP and King Service standards.
It includes all the necessary modules as dependencies and a sample API to get started with.

### Getting Started

In order to get started you must execute these two steps:

* `git init .` - initialise a local Git repository
* `chmod +x gradlew` - allow executing the Gradle wrapper

After this, you can open the project using your IDE of choice (eg: IntelliJ).


### Build

You can build the project by executing:

- `./gradlew clean build`

This compiles and tests the project, including unit and integration tests.

In order to start the project you can do:

- `./gradlew run`


### Usage

The sample REST API is available at `localhost:8080/rest/sample` and is provided by the `SampleResource` class.
By executing a `GET` request against it, you get a wonderful `hello world` back.

You can also access the REST endpoints via Swagger at `localhost:8080/rest/docs`.

The recipe also includes an integration test (in `src/integration/java`) that shows how easy it is to get started with more complete tests
that require the framework to run.

### Reference Documentation

For further reference, please consider the following sections:
* [pFlight](https://github.int.midasplayer.com/pages/king-shared/pFlight/asciidoc/html5/pflight.html)
* [pFlight-addons](https://github.int.midasplayer.com/pages/king-shared/pFlight-addons/asciidoc/html5/pflight-addons.html)

### Additional Links

These additional references should also help you:
* [King Gradle plugins](https://github.int.midasplayer.com/pages/BuildGuild/king-gradle-java/asciidoc/html5/gradle-plugins.html)
