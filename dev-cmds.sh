#!/bin/sh

function dev_up () {
    docker compose --profile dev up --remove-orphans --build -d
}

function dev_down () {
    docker compose --profile dev down
}

function prod_up () {
    DOCKER_SOCKET=/var/run/docker.sock EXTERNAL_URL=http://localhost:20100 docker compose --env-file .env.prod up --build --remove-orphans -d
}

function prod_down () {
    dev_down 
}