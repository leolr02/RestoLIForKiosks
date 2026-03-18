package mx.leolr.restoliforkiosks.constants

object Routes {
    const val GET_USERS_ROUTE = "users/"
    const val GET_LINES_ROUTE = "lines/"
    const val GET_PRODUCTS_ROUTE = "products/"

    const val GET_BEST_SELLERS_ROUTE = "bestSellers/"
    const val GET_SUBPRODUCTS_ROUTE = "groups/"
    const val GET_GROUPS_ROUTE = "variableProductDetail/"
    const val GET_OPTIONS_ROUTE = "options/"
    const val GET_MEDIA_KIOSK_ROUTE = "media/"
    const val PUT_URL = "put/"
}

object ApiConstants {
    const val SUCCESS_MESSAGE = "success"
    const val EMPTY_MESSAGE = "empty"
    const val ERROR_MESSAGE = "error"
    const val ALERT_MESSAGE = "alert"
    const val SUCCESS_CODE = 200
    const val PRINTER_ERROR_CODE = 203
    const val ERROR_CODE = 500
    const val NOT_FOUND_CODE = 404
}

object ApiStaticEndpoints {
    const val SYSTEM_IMAGE_URL = "view/images/"
    const val RECIPES_IMAGE_URL = "view/images/recipes/"
    const val RECIPES_GALLERY_URL = "view/images/gallery/"
    const val HOME_IMAGES_URL = "view/images/kiosk/home/"
    const val HOME_BANNER_MULTIMEDIA_URL = "view/images/kiosk/banner/"
}

object DirectoryConstants {
    const val LOGO_IMAGE_PATH = "system/logo/"
    const val RECIPE_IMAGE_PATH = "system/recipes/"
    const val HOME_KIOSK_GALLERY = "system/media/home/"
    const val BANNER_KIOSK_MEDIA = "system/media/banner/"
    const val STATIC_KIOSK_MEDIA = "system/media/static/"
}

object WorkModes {
    const val FIRST_COMMAND = "first_command_mode"
    const val FIRST_SELECT_MODE = "first_select_mode"
}

object UserServiceMode {
    const val RESTAURANT = "Comer aquí"
    const val TAKE_AWAY = "Para llevar"

    const val NO_DEFINED = "Por definir"
}