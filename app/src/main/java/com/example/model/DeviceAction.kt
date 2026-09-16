package com.example.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class DeviceAction {

    @Serializable
    @SerialName("open_app")
    data class OpenApp(
        val packageName: String
    ) : DeviceAction()

    @Serializable
    @SerialName("click_text")
    data class ClickText(
        val text: String
    ) : DeviceAction()

    @Serializable
    @SerialName("type_text")
    data class TypeText(
        val text: String
    ) : DeviceAction()

    @Serializable
    @SerialName("swipe")
    data class Swipe(
        val direction: String
    ) : DeviceAction()

    @Serializable
    @SerialName("press_back")
    data object PressBack : DeviceAction()

    @Serializable
    @SerialName("take_screenshot")
    data object TakeScreenshot : DeviceAction()

    @Serializable
    @SerialName("open_settings")
    data class OpenSettings(
        val settingsAction: String
    ) : DeviceAction()

    @Serializable
    @SerialName("ask_confirmation")
    data class AskConfirmation(
        val reason: String
    ) : DeviceAction()
}
