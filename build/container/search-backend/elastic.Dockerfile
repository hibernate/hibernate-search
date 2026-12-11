# Elasticsearch
# https://hub.docker.com/r/elastic/elasticsearch/tags
#
# IMPORTANT! When updating the version of Elasticsearch in this Dockerfile, make sure to
#  * update `version.org.elasticsearch.latest` property in a POM file.
#  * update the tags for 'elasticsearch-current' and 'elasticsearch-next' builds in .github/workflows/dependency-update-build.yaml
#
FROM docker.io/elastic/elasticsearch:9.6.0@sha256:af6b869f3145a0f58406a780a6a212e50f54ab52f7eee94b402790d45858cb17
