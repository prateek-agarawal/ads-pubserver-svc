APP ?= ads-pubserver-svc
IMAGE_BASE ?= gcr.io/abm-build-prod/$(APP)
BRANCH ?= $(shell git symbolic-ref --short HEAD | tr '[:upper:]' '[:lower:]')
USER ?= $(shell whoami)
SHA ?= $(shell git log -1 --pretty=format:%h)

build:
	./gradlew jibDockerBuild -PPUBLISHER_SERVER_IMAGE=$(IMAGE_BASE)/$(BRANCH) -PBUILD_ENV=local -Djib.from.image='gcr.io/abm-build-prod/java/adoptopenjdk' -Djib.to.credHelper='gcr' -Djib.to.tags='commit-$(SHA)','commit-$(SHA)-local-$(USER)'

build_and_push:
	./gradlew jib -PPUBLISHER_SERVER_IMAGE=$(IMAGE_BASE)/$(BRANCH) -PBUILD_ENV=local -Djib.to.tags='commit-$(SHA)','commit-$(SHA)-local-$(USER)'
