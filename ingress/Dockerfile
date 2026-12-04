FROM nginx:1.27.4
COPY ./nginx.conf /etc/nginx/conf.d/default.conf
HEALTHCHECK \
    --timeout=5s --interval=1m --retries=5 \
    --start-period=30s --start-interval=5s \
    CMD curl --fail --silent http://localhost/ingress-health | grep UP || exit 1
