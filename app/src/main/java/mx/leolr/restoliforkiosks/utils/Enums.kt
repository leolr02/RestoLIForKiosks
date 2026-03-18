package mx.leolr.restoliforkiosks.utils


enum class ServiceType {
    KTOR_TYPE, PHP_TYPE
}

enum class ComponentType {
    SYSTEM_NAME, KTOR_URL, KTOR_PORT, PHP_URL, PHP_PORT
}

enum class UserServiceType {
    RESTAURANT_SERVICE, TAKE_AWAY_SERVICE
}

enum class AlertType {
    INFO_TYPE, ERROR_TYPE, CONNECTION_TIMEOUT, CONFIRMATION_TYPE, SOCKET_RECONNECTION
}