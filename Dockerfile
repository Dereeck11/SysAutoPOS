FROM php:8.2-apache

RUN docker-php-ext-install pdo pdo_mysql \
    && a2enmod rewrite headers

COPY api-php/ /var/www/html/sysautopos_api/

RUN chown -R www-data:www-data /var/www/html/sysautopos_api

EXPOSE 80
